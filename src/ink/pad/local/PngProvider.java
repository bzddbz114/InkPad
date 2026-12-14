package ink.pad.local;

import android.content.*;
import android.database.*;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import java.io.*;
import java.util.UUID;

/** Only randomly named PNG files inside the private export directory are readable. */
public final class PngProvider extends ContentProvider {
    static final String AUTH="ink.pad.local.images";
    static final long TTL=24*60*60*1000L;
    private static File folder(Context c){return new File(c.getCacheDir(),"exports");}
    static void expire(Context c){
        File[] files=folder(c).listFiles();
        if(files!=null) for(File f:files)if(f.lastModified()<System.currentTimeMillis()-TTL)f.delete();
    }
    static void write(Bitmap b,OutputStream stream)throws IOException {
        try(OutputStream out=stream){
            if(out==null||!b.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("PNG export failed");
        }
    }
    static Uri stage(Context c,Bitmap b)throws IOException {
        expire(c);
        File dir=folder(c);
        if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Cache unavailable");
        String name=UUID.randomUUID()+".png";
        File file=new File(dir,name);
        try{write(b,new FileOutputStream(file));}
        catch(IOException|RuntimeException e){file.delete();throw e;}
        return Uri.parse("content://"+AUTH+"/"+name);
    }
    static Uri save(Context context,Bitmap b)throws IOException {
        ContentResolver r=context.getContentResolver();
        ContentValues values=new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME,"Ink-"+System.currentTimeMillis()+".png");
        values.put(MediaStore.Images.Media.MIME_TYPE,"image/png");
        values.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/InkPad");
        values.put(MediaStore.Images.Media.IS_PENDING,1);
        Uri u=r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
        if(u==null)throw new IOException("Gallery unavailable");
        try{
            write(b,r.openOutputStream(u));
            values.clear();
            values.put(MediaStore.Images.Media.IS_PENDING,0);
            if(r.update(u,values,null,null)!=1)throw new IOException("Cannot publish image");
            return u;
        }catch(IOException|RuntimeException e){r.delete(u,null,null);throw e;}
    }
    @Override public boolean onCreate(){return true;}
    private File file(Uri uri)throws FileNotFoundException{
        String name=uri.getLastPathSegment();
        if(!AUTH.equals(uri.getAuthority())||uri.getPathSegments().size()!=1||name==null)throw new FileNotFoundException();
        return cached(getContext(),name);
    }
    static File cached(Context c,String name)throws FileNotFoundException{
        if(name==null||!name.matches("[a-f0-9]{8}(-[a-f0-9]{4}){3}-[a-f0-9]{12}\\.png"))
            throw new FileNotFoundException();
        File f=new File(folder(c),name);
        if(!f.isFile()||f.lastModified()<System.currentTimeMillis()-TTL)throw new FileNotFoundException();
        return f;
    }
    @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
        if(!"r".equals(mode))throw new FileNotFoundException();
        return ParcelFileDescriptor.open(file(uri),ParcelFileDescriptor.MODE_READ_ONLY);
    }
    @Override public String getType(Uri u){return "image/png";}
    @Override public Cursor query(Uri uri,String[] projection,String s,String[] args,String order){
        String[] cols=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;
        MatrixCursor cursor=new MatrixCursor(cols);
        try {
            File f=file(uri);
            MatrixCursor.RowBuilder row=cursor.newRow();
            for(String col:cols){
                if(OpenableColumns.DISPLAY_NAME.equals(col)) row.add(f.getName());
                else if(OpenableColumns.SIZE.equals(col))row.add(f.length());
                else if("mime_type".equals(col))row.add("image/png");
                else row.add(null);
            }
        }catch(FileNotFoundException ignored){}
        return cursor;
    }
    @Override public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    @Override public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
    @Override public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
}
