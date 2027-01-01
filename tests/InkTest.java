package ink.pad.dual;
import static org.junit.Assert.*;
import android.content.*;
import android.content.pm.*;
import android.provider.DocumentsContract.Document;
import android.database.Cursor;
import static org.robolectric.Shadows.shadowOf;
import android.graphics.*;
import android.net.Uri;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.*;
import org.robolectric.util.ReflectionHelpers;
import android.widget.*;
import android.os.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import java.io.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34,qualifiers="zh-rCN-sw800dp-w1280dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class InkTest {
    Context c;
    @Before public void before(){c=RuntimeEnvironment.getApplication();}
    private EditorInfo info(String... types){
        EditorInfo e=new EditorInfo();e.packageName=Client.CHATGPT.pkg;e.inputType=InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE;e.contentMimeTypes=types;return e;
    }
    @Test public void inputRouting(){
        assertFalse(InkService.supports(info()));
        assertTrue(InkService.supports(info("image/png")));
        assertTrue(InkService.supports(info("image/*")));
        assertTrue(InkService.supports(info("*/*")));
        assertFalse(InkService.supports(info("image/jpeg")));
        EditorInfo e=info("image/*");e.inputType|=InputType.TYPE_TEXT_VARIATION_PASSWORD;
        assertFalse(InkService.eligible(e));
        e=info("image/png");e.packageName="other";assertFalse(InkService.eligible(e));
    }
    private void motion(Paper paper,int event,int x,int y){
        MotionEvent m=MotionEvent.obtain(0,0,event,x,y,0);paper.onTouchEvent(m);m.recycle();
    }
    Paper sample(){
        Paper p=new Paper(c,new Paper.Book());
        p.layout(0,0,900,300);
        motion(p,0,40,40);motion(p,2,80,80);motion(p,1,140,140);
        return p;
    }
    @Test public void ink(){
        Paper p=sample();
        assertEquals(1,p.book.lines.size());
        Bitmap b=p.book.export();assertEquals(420,b.getWidth());assertEquals(420,b.getHeight());
        assertEquals(Color.WHITE,b.getPixel(0,0));assertEquals(Paper.BLACK,b.getPixel(210,210));
        motion(p,0,90,90);motion(p,3,100,100);assertEquals(1,p.book.lines.size());
        p.erase=true;motion(p,0,110,110);motion(p,1,110,110);
        assertTrue(p.book.lines.isEmpty());p.book.undo();assertEquals(1,p.book.lines.size());
        p.book.redo();assertTrue(p.book.lines.isEmpty());p.book.undo();
        p.book.clear();assertTrue(p.book.lines.isEmpty());p.book.undo();assertEquals(1,p.book.lines.size());
        p.stylusOnly=true;motion(p,0,70,70);motion(p,1,70,70);
        assertEquals(1,p.book.lines.size());
    }
    @Test public void tempFile() throws Exception{
        Bitmap b=sample().book.export();
        Uri u=PngProvider.stage(c,b);
        PngProvider provider=Robolectric.buildContentProvider(PngProvider.class).create(PngProvider.AUTH).get();
        try(ParcelFileDescriptor f=provider.openFile(u,"r")){
            assertEquals(420,BitmapFactory.decodeFileDescriptor(f.getFileDescriptor()).getWidth());
        }
        assertThrows(FileNotFoundException.class,()->provider.openFile(u,"w"));
        assertThrows(FileNotFoundException.class,()->provider.openFile(Uri.withAppendedPath(u,".."),"r"));
    }
    @Test public void panelSize(){
        Panel p=new Panel(c,new Paper.Book(),null,Client.CHATGPT);
        p.measure(View.MeasureSpec.makeMeasureSpec(760,1073741824),View.MeasureSpec.makeMeasureSpec(364,1073741824));
        p.layout(0,0,760,364);assertTrue(p.paper.getHeight()>190);
    }

    @Test public void keyboard()throws Exception{
        InkService service=Robolectric.setupService(InkService.class);
        FrameLayout root=(FrameLayout)service.onCreateInputView();
        Panel panel=(Panel)root.getChildAt(0);
        service.onStartInput(info(),false);
        assertEquals(View.VISIBLE,panel.getVisibility());
        for(int width:new int[]{1100,600,420}){
            root.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(780,View.MeasureSpec.AT_MOST));
            root.layout(0,0,width,root.getMeasuredHeight());
            assertTrue(panel.paper.getHeight()>160);
            Bitmap b=Bitmap.createBitmap(width,root.getMeasuredHeight(),Bitmap.Config.ARGB_8888);
            root.draw(new Canvas(b));
            PngProvider.write(b,new FileOutputStream("ime-"+width+".png"));
        }
        EditorInfo other=info();other.packageName="outside";service.onStartInput(other,false);
        assertEquals(View.GONE,panel.getVisibility());
    }

    @Test public void setupPage()throws Exception{
        Setup a=Robolectric.buildActivity(Setup.class).setup().get();
        View root=a.findViewById(android.R.id.content);
        int w=1050,h=940;
        root.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
        root.layout(0,0,w,h);
        Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        TextView enable=(TextView)org.robolectric.util.ReflectionHelpers.getField(a,"enable");
        assertTrue(enable.getGlobalVisibleRect(new Rect()));
        assertTrue(enable.getWidth()>70);
        b.eraseColor(0xfff4f7f6);
        root.draw(new Canvas(b));PngProvider.write(b,new FileOutputStream("setup.png"));
    }

    @Test public void simulatedEditor()throws Exception{
        InkService ime=Robolectric.setupService(InkService.class);
        EditorInfo editor=info("image/*");
        ReflectionHelpers.setField(ime,"mInputEditorInfo",editor);
        Uri picture=PngProvider.stage(c,sample().book.export());
        class Editor extends BaseInputConnection {
            int calls;
            Editor(){super(new View(c),true);}
            @Override public boolean commitContent(InputContentInfo img,int flags,Bundle opts){
                assertEquals(picture,img.getContentUri());
                assertTrue(img.getDescription().hasMimeType("image/png"));
                assertEquals(INPUT_CONTENT_GRANT_READ_URI_PERMISSION,flags);
                calls++;return true;
            }
        }
        Editor ic=new Editor();
        ReflectionHelpers.setField(ime,"mStartedInputConnection",ic);
        ReflectionHelpers.setField(ime,"mInputConnection",ic);
        FrameLayout root=(FrameLayout)ime.onCreateInputView();
        Panel p=(Panel)root.getChildAt(0);
        TextView b=ReflectionHelpers.getField(p,"attach");
        assertEquals(View.VISIBLE,b.getVisibility());
        assertFalse(b.isEnabled());
        root.measure(View.MeasureSpec.makeMeasureSpec(900,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(800,View.MeasureSpec.AT_MOST));
        root.layout(0,0,900,root.getMeasuredHeight());
        motion(p.paper,0,100,50);motion(p.paper,1,200,150);
        assertTrue(b.isEnabled());
        assertTrue(ime.attach(picture));assertEquals(1,ic.calls);
        assertTrue(ime.insert("转写"));assertEquals("转写",ic.getEditable().toString());
        editor.contentMimeTypes=null;p.updateTarget();
        assertEquals(View.GONE,b.getVisibility());
        assertFalse(ime.attach(picture));assertEquals(1,ic.calls);
    }

    public static class Album extends ContentProvider {
        File image;boolean published,deleted,reject;
        @Override public boolean onCreate(){return true;}
        @Override public Uri insert(Uri u,ContentValues vals){
            assertEquals("Pictures/InkPad",vals.getAsString("relative_path"));
            assertEquals(1,(int)vals.getAsInteger("is_pending"));
            assertEquals("image/png",vals.getAsString("mime_type"));
            return ContentUris.withAppendedId(u,501);
        }
        @Override public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
            image=new File(getContext().getCacheDir(),"album.png");
            return ParcelFileDescriptor.open(image,ParcelFileDescriptor.MODE_CREATE|ParcelFileDescriptor.MODE_TRUNCATE|ParcelFileDescriptor.MODE_WRITE_ONLY);
        }
        @Override public int update(Uri u,ContentValues v,String s,String[] a){
            if(reject)return 0;
            published=v.getAsInteger("is_pending")==0;return 1;
        }
        @Override public int delete(Uri u,String s,String[] a){deleted=true;return 1;}
        @Override public android.database.Cursor query(Uri u,String[] p,String s,String[] a,String o){return null;}
        @Override public String getType(Uri u){return "image/png";}
    }
    @Test public void gallery()throws Exception{
        Album album=Robolectric.buildContentProvider(Album.class).create("media").get();
        Bitmap b=sample().book.export();
        assertEquals(501,ContentUris.parseId(PngProvider.save(c,b)));
        assertTrue(album.published);assertFalse(album.deleted);
        assertEquals(Paper.BLACK,BitmapFactory.decodeFile(album.image.toString()).getPixel(210,210));
        album.reject=true;
        assertThrows(IOException.class,()->PngProvider.save(c,b));
        assertTrue(album.deleted);
    }

    @Test public void shareIsReadOnlyAndTargeted()throws Exception{
        Uri u=PngProvider.stage(c,sample().book.export());
        InkService ime=Robolectric.setupService(InkService.class);
        Transfer.share(ime,u,Client.CHATGPT);
        Intent intent=shadowOf(RuntimeEnvironment.getApplication()).getNextStartedActivity();
        assertEquals(Intent.ACTION_SEND,intent.getAction());
        assertEquals(Client.CHATGPT.pkg,intent.getPackage());
        assertEquals("image/png",intent.getType());
        assertEquals(u,intent.getParcelableExtra(Intent.EXTRA_STREAM,Uri.class));
        assertEquals(u,intent.getClipData().getItemAt(0).getUri());
        assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_ACTIVITY_NEW_TASK,intent.getFlags());
        assertFalse(intent.hasExtra(Intent.EXTRA_TEXT));
        assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION,Transfer.shareIntent(u,false,Client.CHATGPT).getFlags());
    }
    @Test public void copyImageNotPlainText()throws Exception{
        Uri u=PngProvider.stage(c,sample().book.export());
        Transfer.copy(c,u);
        ClipData clip=c.getSystemService(android.content.ClipboardManager.class).getPrimaryClip();
        assertTrue(clip.getDescription().hasMimeType("image/png"));
        assertTrue(clip.getDescription().getExtras().getBoolean(ClipDescription.EXTRA_IS_SENSITIVE));
        assertEquals(u,clip.getItemAt(0).getUri());
        assertNull(clip.getItemAt(0).getText());
    }
    private InkFiles picker()throws Exception{
        ProviderInfo info=c.getPackageManager().resolveContentProvider(InkFiles.AUTH,0);
        assertEquals("android.permission.MANAGE_DOCUMENTS",info.readPermission);
        assertEquals("android.permission.MANAGE_DOCUMENTS",info.writePermission);
        assertTrue(info.grantUriPermissions);
        return Robolectric.buildContentProvider(InkFiles.class).create(info).get();
    }
    @Test public void pickerOnlyListsChosenImage()throws Exception{
        InkFiles files=picker();
        Bitmap b=sample().book.export();
        Uri old=PngProvider.stage(c,b);
        try(Cursor rows=files.queryChildDocuments(InkFiles.DIR,null,(String)null)){assertEquals(0,rows.getCount());}
        InkFiles.prepare(c,old);
        Uri latest=PngProvider.stage(c,b);
        InkFiles.prepare(c,latest);
        String id=latest.getLastPathSegment();
        try(Cursor rows=files.queryChildDocuments(InkFiles.DIR,null,(String)null)){
            assertEquals(1,rows.getCount());assertTrue(rows.moveToFirst());
            assertEquals(id,rows.getString(rows.getColumnIndexOrThrow(Document.COLUMN_DOCUMENT_ID)));
            assertEquals("image/png",rows.getString(rows.getColumnIndexOrThrow(Document.COLUMN_MIME_TYPE)));
            assertEquals("本次手写.png",rows.getString(rows.getColumnIndexOrThrow(Document.COLUMN_DISPLAY_NAME)));
        }
        try(ParcelFileDescriptor fd=files.openDocument(id,"r",null)){
            assertEquals(Paper.BLACK,BitmapFactory.decodeFileDescriptor(fd.getFileDescriptor()).getPixel(210,210));
        }
        assertThrows(FileNotFoundException.class,()->files.openDocument(old.getLastPathSegment(),"r",null));
        assertThrows(FileNotFoundException.class,()->files.openDocument(id,"rw",null));
        assertThrows(FileNotFoundException.class,()->files.openDocument("../other.png","r",null));
        assertTrue(PngProvider.cached(c,id).setLastModified(System.currentTimeMillis()-PngProvider.TTL-5000L));
        assertThrows(FileNotFoundException.class,()->files.openDocument(id,"r",null));
        try(Cursor rows=files.queryChildDocuments(InkFiles.DIR,null,(String)null)){assertEquals(0,rows.getCount());}
    }
    private void flush()throws Exception{
        Panel.IO.submit(()->{}).get(10,java.util.concurrent.TimeUnit.SECONDS);
        shadowOf(Looper.getMainLooper()).idle();
    }
    @Test public void pictureFlowWithoutGallery()throws Exception{
        Album album=Robolectric.buildContentProvider(Album.class).create("media").get();
        InkService ime=Robolectric.setupService(InkService.class);
        EditorInfo editor=info("image/*");
        ReflectionHelpers.setField(ime,"mInputEditorInfo",editor);
        class Editor extends BaseInputConnection {
            int calls;
            Editor(){super(new View(c),true);}
            @Override public boolean commitContent(InputContentInfo img,int flags,Bundle opts){
                calls++;return true;
            }
        }
        Editor ic=new Editor();ReflectionHelpers.setField(ime,"mStartedInputConnection",ic);
        ReflectionHelpers.setField(ime,"mInputConnection",ic);
        Setup a=Robolectric.buildActivity(Setup.class).setup().get();
        Panel p=new Panel(a,sample().book,ime,Client.CHATGPT);
        a.setContentView(p);
        assertTrue(p.isAttachedToWindow());
        p.output(Transfer.Way.INSERT);flush();assertEquals(1,ic.calls);
        p.output(Transfer.Way.INSERT);ime.onStartInput(info(),false);flush();assertEquals(1,ic.calls);
        p.output(Transfer.Way.COPY);flush();
        assertNotNull(a.getSystemService(android.content.ClipboardManager.class).getPrimaryClip());
        p.output(Transfer.Way.SHARE);flush();
        assertEquals(Client.CHATGPT.pkg,shadowOf(a).getNextStartedActivity().getPackage());
        p.output(Transfer.Way.PICKER);flush();
        try(Cursor rows=picker().queryChildDocuments(InkFiles.DIR,null,(String)null)){assertEquals(1,rows.getCount());}
        assertNull(album.image);
        assertFalse(p.book.lines.isEmpty());
    }

    @Test public void directShareButtonWhenReceiverIsAvailable()throws Exception{
        ResolveInfo r=new ResolveInfo();
        r.activityInfo=new ActivityInfo();
        r.activityInfo.packageName=Client.CHATGPT.pkg;
        r.activityInfo.name="TestReceiver";
        r.activityInfo.exported=true;
        r.activityInfo.applicationInfo=new ApplicationInfo();
        r.activityInfo.applicationInfo.packageName=Client.CHATGPT.pkg;
        r.isDefault=true;
        Intent intent=new Intent(Intent.ACTION_SEND).setType("image/png").setPackage(Client.CHATGPT.pkg);
        shadowOf(c.getPackageManager()).addResolveInfoForIntent(intent,r);
        assertTrue(Transfer.canShare(c,Client.CHATGPT));
        InkService ime=Robolectric.setupService(InkService.class);
        ReflectionHelpers.setField(ime,"mInputEditorInfo",info());
        Panel panel=new Panel(c,sample().book,ime,Client.CHATGPT);
        TextView share=ReflectionHelpers.getField(panel,"share"),attach=ReflectionHelpers.getField(panel,"attach");
        assertEquals(View.VISIBLE,share.getVisibility());assertTrue(share.isEnabled());
        assertEquals(View.GONE,attach.getVisibility());
        for(int w:new int[]{1000,420}){
            panel.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(800,View.MeasureSpec.AT_MOST));
            panel.layout(0,0,w,panel.getMeasuredHeight());
            Bitmap b=Bitmap.createBitmap(w,panel.getHeight(),Bitmap.Config.ARGB_8888);
            panel.draw(new Canvas(b));
            PngProvider.write(b,new FileOutputStream("share-"+w+".png"));
        }
        ReflectionHelpers.setField(ime,"mInputEditorInfo",info("image/png"));panel.updateTarget();
        assertEquals(View.VISIBLE,attach.getVisibility());
        assertEquals(View.GONE,share.getVisibility());
    }

    private EditorInfo claude(String... types){
        EditorInfo editor=info(types);
        editor.packageName="com.anthropic.claude";
        return editor;
    }
    private void focus(InkService ime,EditorInfo e){
        ReflectionHelpers.setField(ime,"mInputEditorInfo",e);
        ime.onStartInput(e,false);
    }
    @Test public void claudeRouting(){
        assertTrue(InkService.eligible(claude()));
        assertTrue(InkService.supports(claude("image/*")));
        assertFalse(InkService.supports(claude("text/plain")));
        EditorInfo e=claude("image/png");
        e.inputType=InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD;
        assertFalse(InkService.eligible(e));
        e=claude();e.packageName+=".other";assertFalse(InkService.eligible(e));
    }
    @Test public void separateDrafts(){
        InkService ime=Robolectric.setupService(InkService.class);
        FrameLayout root=(FrameLayout)ime.onCreateInputView();
        focus(ime,info());
        Panel chat=(Panel)root.getChildAt(0);
        chat.book.edit(sample().book.lines);
        focus(ime,claude("image/png"));
        Panel second=(Panel)root.getChildAt(0);
        assertEquals(Client.CLAUDE,second.client);
        assertTrue(second.book.lines.isEmpty());
        assertTrue(second.book.past.isEmpty());
        TextView share=ReflectionHelpers.getField(second,"altShare");
        assertEquals("分享给 Claude",share.getText().toString());
        focus(ime,info());
        Panel restored=(Panel)root.getChildAt(0);
        assertSame(chat.book,restored.book);
        assertEquals(1,restored.book.lines.size());
    }
    @Test public void claudeTransferAndSwitch()throws Exception{
        InkService ime=Robolectric.setupService(InkService.class);
        focus(ime,claude("image/png"));
        class Receiver extends BaseInputConnection {
            int calls;
            Receiver(){super(new View(c),true);}
            @Override public boolean commitContent(InputContentInfo img,int flags,Bundle opts){
                assertTrue(img.getDescription().hasMimeType("image/png"));
                assertEquals(PngProvider.AUTH,img.getContentUri().getAuthority());
                calls++;return true;
            }
        }
        Receiver ic=new Receiver();
        ReflectionHelpers.setField(ime,"mStartedInputConnection",ic);
        ReflectionHelpers.setField(ime,"mInputConnection",ic);
        Setup a=Robolectric.buildActivity(Setup.class).setup().get();
        Panel p=new Panel(a,sample().book,ime,Client.CLAUDE);
        a.setContentView(p);
        assertTrue(ime.insert("检查步骤"));assertEquals("检查步骤",ic.getEditable().toString());
        p.output(Transfer.Way.INSERT);flush();assertEquals(1,ic.calls);
        p.output(Transfer.Way.SHARE);flush();
        Intent send=shadowOf(a).getNextStartedActivity();
        assertEquals("com.anthropic.claude",send.getPackage());
        assertEquals("image/png",send.getType());
        p.output(Transfer.Way.SHARE);focus(ime,info("image/png"));flush();
        assertNull(shadowOf(a).getNextStartedActivity());
        p.output(Transfer.Way.INSERT);flush();assertEquals(1,ic.calls);
    }
    @Test public void claudePreview()throws Exception{
        InkService ime=Robolectric.setupService(InkService.class);
        focus(ime,claude("image/png"));
        Panel panel=new Panel(c,sample().book,ime,Client.CLAUDE);
        int w=1000;
        panel.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(800,View.MeasureSpec.AT_MOST));
        panel.layout(0,0,w,panel.getMeasuredHeight());
        TextView button=ReflectionHelpers.getField(panel,"attach");
        assertTrue(button.isEnabled());assertEquals(View.VISIBLE,button.getVisibility());
        Bitmap b=Bitmap.createBitmap(w,panel.getHeight(),Bitmap.Config.ARGB_8888);
        panel.draw(new Canvas(b));
        PngProvider.write(b,new FileOutputStream("claude.png"));
    }
}
