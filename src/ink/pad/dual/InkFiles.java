package ink.pad.dual;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.*;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.provider.DocumentsContract.Root;
import android.provider.DocumentsProvider;
import java.io.*;

/** The system picker lists just the last PNG explicitly prepared for file selection.
 *  The ID changes with every export so an old URI never resolves to a new sketch. */
public final class InkFiles extends DocumentsProvider {
    static final String AUTH="ink.pad.dual.documents", DIR="ink", TITLE="墨页手写双端版";
    private static final String[] ROOT_COLS={Root.COLUMN_ROOT_ID,Root.COLUMN_DOCUMENT_ID,
        Root.COLUMN_TITLE,Root.COLUMN_ICON,Root.COLUMN_FLAGS,Root.COLUMN_MIME_TYPES};
    private static final String[] FILE_COLS={Document.COLUMN_DOCUMENT_ID,Document.COLUMN_DISPLAY_NAME,
        Document.COLUMN_MIME_TYPE,Document.COLUMN_FLAGS,Document.COLUMN_SIZE,Document.COLUMN_LAST_MODIFIED};
    private static SharedPreferences prefs(Context c){
        return c.getSharedPreferences("file-picker",Context.MODE_PRIVATE);
    }
    private static Uri children(){return DocumentsContract.buildChildDocumentsUri(AUTH,DIR);}
    static void prepare(Context c,Uri png)throws IOException{
        String name=png.getLastPathSegment();
        PngProvider.cached(c,name);
        if(!prefs(c).edit().putString("chosen",name).commit())throw new IOException("Cannot prepare file");
        c.getContentResolver().notifyChange(children(),null);
    }
    @Override public boolean onCreate(){return true;}
    private File chosen(String id)throws FileNotFoundException{
        if(id==null||!id.equals(prefs(getContext()).getString("chosen",null)))throw new FileNotFoundException();
        return PngProvider.cached(getContext(),id);
    }
    @Override public Cursor queryRoots(String[] projection){
        String[] cols=projection!=null?projection:ROOT_COLS;
        MatrixCursor cursor=new MatrixCursor(cols);
        MatrixCursor.RowBuilder row=cursor.newRow();
        for(String col:cols)switch(col){
            case Root.COLUMN_ROOT_ID:case Root.COLUMN_DOCUMENT_ID:row.add(DIR);break;
            case Root.COLUMN_TITLE:row.add(TITLE);break;
            case Root.COLUMN_ICON:row.add(R.drawable.logo);break;
            case Root.COLUMN_FLAGS:row.add(Root.FLAG_LOCAL_ONLY);break;
            case Root.COLUMN_MIME_TYPES:row.add("image/png");break;
            default:row.add(null);
        }
        return cursor;
    }
    private void add(MatrixCursor cursor,String id)throws FileNotFoundException{
        boolean dir=DIR.equals(id);
        File file=dir?null:chosen(id);
        MatrixCursor.RowBuilder row=cursor.newRow();
        for(String col:cursor.getColumnNames())switch(col){
            case Document.COLUMN_DOCUMENT_ID:row.add(id);break;
            case Document.COLUMN_DISPLAY_NAME:row.add(dir?TITLE:"本次手写.png");break;
            case Document.COLUMN_MIME_TYPE:row.add(dir?Document.MIME_TYPE_DIR:"image/png");break;
            case Document.COLUMN_FLAGS:row.add(0);break;
            case Document.COLUMN_SIZE:row.add(dir?null:file.length());break;
            case Document.COLUMN_LAST_MODIFIED:row.add(dir?null:file.lastModified());break;
            default:row.add(null);
        }
    }
    @Override public Cursor queryDocument(String id,String[] projection)throws FileNotFoundException{
        MatrixCursor cursor=new MatrixCursor(projection!=null?projection:FILE_COLS);
        add(cursor,id);
        return cursor;
    }
    @Override public Cursor queryChildDocuments(String parent,String[] projection,String sort)throws FileNotFoundException{
        if(!DIR.equals(parent))throw new FileNotFoundException();
        MatrixCursor cursor=new MatrixCursor(projection!=null?projection:FILE_COLS);
        cursor.setNotificationUri(getContext().getContentResolver(),children());
        String id=prefs(getContext()).getString("chosen",null);
        if(id!=null)try{add(cursor,id);}catch(FileNotFoundException expired){/* Expired or evicted. */}
        return cursor;
    }
    @Override public ParcelFileDescriptor openDocument(String id,String mode,CancellationSignal signal)throws FileNotFoundException{
        if(!"r".equals(mode))throw new FileNotFoundException();
        if(signal!=null)signal.throwIfCanceled();
        return ParcelFileDescriptor.open(chosen(id),ParcelFileDescriptor.MODE_READ_ONLY);
    }
}
