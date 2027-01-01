package ink.pad.dual;

import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.PersistableBundle;

final class Transfer {
    enum Way { INSERT, SHARE, COPY, PICKER, ALBUM }

    private static Intent shareTarget(Client client){
        return new Intent(Intent.ACTION_SEND).setPackage(client.pkg).setType("image/png");
    }
    static boolean canShare(Context c,Client client){
        return c.getPackageManager().resolveActivity(shareTarget(client),PackageManager.MATCH_DEFAULT_ONLY)!=null;
    }
    static ClipData image(Uri uri){
        return new ClipData("墨页手写",new String[]{"image/png"},new ClipData.Item(uri));
    }
    static Intent shareIntent(Uri uri,boolean newTask,Client client){
        Intent intent=shareTarget(client);
        intent.putExtra(Intent.EXTRA_STREAM,uri);
        intent.setClipData(image(uri));
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        if(newTask)intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return intent;
    }
    static void share(Context c,Uri uri,Client client){
        c.startActivity(shareIntent(uri,!(c instanceof Activity),client));
    }
    static void copy(Context c,Uri uri){
        ClipData clip=image(uri);
        PersistableBundle extras=new PersistableBundle();
        extras.putBoolean("android.content.extra.IS_SENSITIVE",true);
        clip.getDescription().setExtras(extras);
        c.getSystemService(ClipboardManager.class).setPrimaryClip(clip);
    }
    private Transfer(){}
}
