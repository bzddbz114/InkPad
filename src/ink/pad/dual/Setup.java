package ink.pad.dual;

import android.app.Activity;
import android.content.*;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;

public final class Setup extends Activity {
    private Ui ui;
    private TextView enable,pick,status;
    private InputMethodManager input;
    private static final class Draft {final Paper.Book book=new Paper.Book(); Client target=Client.CHATGPT;}
    private Draft draft;
    private LinearLayout content;
    private Panel trial;
    private final java.util.EnumMap<Client,TextView> targets=new java.util.EnumMap<>(Client.class);
    @Override public Object onRetainNonConfigurationInstance(){return draft;}
    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        ui=new Ui(this);
        input=getSystemService(InputMethodManager.class);
        draft=(Draft)getLastNonConfigurationInstance();
        if(draft==null){
            draft=new Draft();
            if(getPackageManager().getLaunchIntentForPackage(Client.CLAUDE.pkg)!=null)
                draft.target=Client.CLAUDE;
        }
        ScrollView scroll=new ScrollView(this);
        scroll.setOnApplyWindowInsetsListener((v,in)->{
            v.setPadding(in.getSystemWindowInsetLeft(),in.getSystemWindowInsetTop(),in.getSystemWindowInsetRight(),in.getSystemWindowInsetBottom());
            return in;
        });
        LinearLayout wrap=ui.column();wrap.setGravity(Gravity.CENTER_HORIZONTAL);
        scroll.addView(wrap);
        content=ui.column();
        wrap.addView(content,Math.min(getResources().getDisplayMetrics().widthPixels,ui.dp(830)),-2);
        content.setPadding(ui.dp(20),ui.dp(24),ui.dp(20),ui.dp(34));
        LinearLayout header=ui.row();content.addView(header);
        ImageView icon=new ImageView(this);icon.setImageResource(R.drawable.logo);
        header.addView(icon,ui.dp(52),ui.dp(52));
        header.addView(ui.text("  墨页手写双端版",26,Ui.INK));
        status=ui.text("",15,Ui.GREEN);status.setPadding(0,ui.dp(14),0,ui.dp(10));content.addView(status);
        LinearLayout actions=ui.row();ui.scrollRow(content,actions);
        enable=ui.add(actions,"1  启用键盘",this::settings);
        pick=ui.add(actions,"2  切换键盘",()->input.showInputMethodPicker());
        for(Client app:Client.values())ui.add(actions,"打开 "+app.label,()->chat(app));
        TextView help=ui.text("在系统输入法列表中启用「墨页手写双端版」，回到这里切换键盘。再打开 Claude 或 ChatGPT，点对话输入框即可书写。用完点「换键盘」恢复日常输入法。",16,Ui.INK);
        help.setPadding(0,ui.dp(14),0,ui.dp(10));help.setLineSpacing(ui.dp(4),1);
        content.addView(help);
        TextView hint=ui.text("写好后点「插入图片」，或用「复制图片」在输入框粘贴。定向分享可能打开新对话。要留在当前对话，也可用「文件选图」（部分布局在「更多」里），再从对话添加文件 → 左上角菜单 → 墨页手写双端版。",15,Ui.MUTED);
        hint.setLineSpacing(ui.dp(3),1);content.addView(hint);
        TextView sub=ui.text("试写区 · 选择分享目标",19,Ui.INK);sub.setPadding(0,ui.dp(22),0,ui.dp(8));content.addView(sub);
        LinearLayout choices=ui.row();
        content.addView(choices);
        for(Client app:Client.values())targets.put(app,ui.add(choices,app.label,()->select(app)));
        select(draft.target);
        TextView privacy=ui.text("试写区可单独使用，和键盘的草稿分开。墨页不联网，不读取对话内容。仅在 Claude 和 ChatGPT 普通文本框显示手写区。插图和分享使用临时文件。只有点「存到相册」才会写入相册。确认图片后再发送。",14,Ui.MUTED);
        privacy.setPadding(0,ui.dp(14),0,0);privacy.setLineSpacing(ui.dp(3),1);content.addView(privacy);
        setContentView(scroll);
        Panel.IO.execute(()->PngProvider.expire(getApplicationContext()));
    }
    private void settings(){
        try{startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));}
        catch(ActivityNotFoundException ex){Toast.makeText(this,"请在系统设置中搜索「管理输入法」",Toast.LENGTH_LONG).show();}
    }
    private void select(Client app){
        int index=trial==null?content.getChildCount():content.indexOfChild(trial);
        if(trial!=null)content.removeView(trial);
        draft.target=app;
        targets.forEach((key,button)->{
            button.setSelected(key==app);
            ui.style(button,key==app?Ui.GREEN:Color.WHITE,key==app?Color.WHITE:Ui.GREEN);
        });
        trial=new Panel(this,draft.book,null,app);
        content.addView(trial,index,new LinearLayout.LayoutParams(-1,ui.dp(364)));
    }
    private void chat(Client app){
        Intent intent=getPackageManager().getLaunchIntentForPackage(app.pkg);
        if(intent!=null) startActivity(intent);
        else Toast.makeText(this,"请先安装或手动打开 "+app.label+" 官方应用",Toast.LENGTH_LONG).show();
    }
    @Override protected void onResume(){
        super.onResume();
        boolean active=false;
        for(InputMethodInfo info:input.getEnabledInputMethodList())if(getPackageName().equals(info.getPackageName()))active=true;
        String current=Settings.Secure.getString(getContentResolver(),Settings.Secure.DEFAULT_INPUT_METHOD);
        boolean selected=current!=null&&current.startsWith(getPackageName()+"/");
        status.setText(selected?"已选中墨页，打开 Claude 或 ChatGPT 即可手写":active?"键盘已启用，请切换到墨页":"为 Claude 或 ChatGPT 启用手写键盘，或在下方直接试写");
        ui.style(enable,active?Color.WHITE:Ui.GREEN,active?Ui.GREEN:Color.WHITE);
        ui.style(pick,active&&!selected?Ui.GREEN:Color.WHITE,active&&!selected?Color.WHITE:Ui.GREEN);
        ui.enabled(pick,active);
    }
}
