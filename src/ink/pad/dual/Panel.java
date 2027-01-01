package ink.pad.dual;

import android.content.*;
import ink.pad.dual.Transfer.Way;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.concurrent.*;

final class Panel extends LinearLayout {
    static final ExecutorService IO=Executors.newSingleThreadExecutor();
    final Ui ui;
    final Paper paper;
    final Paper.Book book;
    final InkService ime;
    final Client client;
    private final TextView black,blue,rubber,undo,redo,clear,penOnly,hint;
    private final TextView album,attach,share,copy,picker,altShare,altPicker;
    private final LinearLayout actions,alternatives;
    private boolean busy,large;
    private String help;
    Panel(Context c,Paper.Book book,InkService ime,Client client){
        super(c);this.client=client;setOrientation(VERTICAL);this.ime=ime;this.book=book;
        ui=new Ui(c);setBackgroundColor(Ui.PAGE);setPadding(ui.dp(6),ui.dp(3),ui.dp(6),ui.dp(5));
        paper=new Paper(c,book);
        LinearLayout tools=ui.row(),strip=ui.row();addView(tools,-1,-2);
        if(ime!=null){
            TextView back=ui.add(tools,"换键盘",ime::pick);
            ui.style(back,0xffdce8e5,Ui.GREEN);
        }
        ui.scrollRow(tools,strip);
        black=ui.add(strip,"黑笔",()->choose(Paper.BLACK));
        blue=ui.add(strip,"蓝笔",()->choose(Paper.BLUE));
        rubber=ui.add(strip,"橡皮",()->choose(0));
        undo=ui.add(strip,"撤销",()->{book.undo();refresh();});
        redo=ui.add(strip,"重做",()->{book.redo();refresh();});
        clear=ui.add(strip,"清空",()->{book.clear();refresh();});
        penOnly=ui.add(strip,"仅用笔",()->{paper.stylusOnly=!paper.stylusOnly;refresh();});
        if(ime!=null){
            TextView grow=ui.add(tools,"展开",()->{});
            grow.setOnClickListener(v->{large=!large;grow.setText(large?"收起":"展开");requestLayout();});
        }
        paper.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        paper.setBackground(ui.rounded(Color.WHITE,14));
        paper.setClipToOutline(true);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,0,1);
        lp.setMargins(ui.dp(3),ui.dp(3),ui.dp(3),ui.dp(3));addView(paper,lp);
        hint=ui.text("",13,Ui.MUTED);
        hint.setPadding(ui.dp(8),ui.dp(3),ui.dp(5),ui.dp(3));
        hint.setMaxLines(2);hint.setMinHeight(ui.dp(27));addView(hint,-1,-2);
        actions=ui.row();LinearLayout prompts=ui.row();addView(actions,-1,-2);
        ui.scrollRow(actions,prompts);
        if(ime!=null){
            prompt(prompts,"转成文字","请逐行转写图片中的手写内容，保留换行，公式用 LaTeX，看不清的地方标注「不确定」。");
            prompt(prompts,"解题","请先识别图片中的题目，再分步讲解解法。");
            prompt(prompts,"检查步骤","请检查图中的解题步骤，指出第一处错误并解释原因。");
            ui.add(prompts,"退格",ime::backspace);
        }else prompts.addView(ui.text("  试写区",15,Ui.GREEN));
        ui.add(actions,"更多",()->showOptions(true));
        picker=ui.add(actions,"文件选图",()->output(Way.PICKER));
        copy=ui.add(actions,"复制图片",()->output(Way.COPY));
        share=ui.add(actions,"分享给 "+client.label,()->output(Way.SHARE));
        attach=ui.add(actions,"插入图片",()->output(Way.INSERT));
        alternatives=ui.row();addView(alternatives,-1,-2);
        ui.style(ui.add(alternatives,"返回",()->showOptions(false)),Ui.MINT,Ui.GREEN);
        LinearLayout extras=ui.row();ui.scrollRow(alternatives,extras);
        altPicker=ui.add(extras,"文件选图",()->output(Way.PICKER));
        altShare=ui.add(extras,"分享给 "+client.label,()->output(Way.SHARE));
        album=ui.add(extras,"存到相册",()->output(Way.ALBUM));
        paper.changed=this::refresh;
        updateTarget();
    }
    private void showOptions(boolean on){
        actions.setVisibility(on?GONE:VISIBLE);
        alternatives.setVisibility(on?VISIBLE:GONE);
        refresh();
    }
    void updateTarget(){
        boolean direct=ime!=null&&ime.acceptsPng();
        boolean preferShare=!direct&&Transfer.canShare(getContext(),client);
        attach.setVisibility(direct?VISIBLE:GONE);
        share.setVisibility(preferShare?VISIBLE:GONE);
        picker.setVisibility(direct||preferShare?GONE:VISIBLE);
        altPicker.setVisibility(picker.getVisibility()==VISIBLE?GONE:VISIBLE);
        altShare.setVisibility(preferShare?GONE:VISIBLE);
        ui.style(copy,Color.WHITE,Ui.GREEN);
        ui.style(direct?attach:preferShare?share:copy,Ui.GREEN,Color.WHITE);
        help=client.label+"  ·  "+(direct?"点「插入图片」添加到当前对话。没有预览时，可复制图片后粘贴。":
            preferShare?"分享可能打开新对话。想留在当前对话，可复制图片后长按输入框粘贴。":
            "复制图片后，长按输入框粘贴。无法粘贴时，请点「文件选图」。");
        showOptions(false);
    }
    @Override protected void onMeasure(int w,int h){
        if(ime!=null){
            int screen=getResources().getDisplayMetrics().heightPixels;
            int target=Math.max(ui.dp(280),Math.round(screen*(large?.72f:.48f)));
            target=Math.min(target,Math.round(screen*.81f));
            if(MeasureSpec.getMode(h)!=MeasureSpec.UNSPECIFIED)target=Math.min(target,MeasureSpec.getSize(h));
            h=MeasureSpec.makeMeasureSpec(target,MeasureSpec.EXACTLY);
        }
        super.onMeasure(w,h);
    }
    private void prompt(LinearLayout row,String label,String text){
        ui.add(row,label,()->message(ime.insert(text)?"已填入提示词，图片需另行添加。":"请先点一下对话输入框。"));
    }
    private void choose(int color){
        paper.erase=color==0;if(color!=0)paper.color=color;
        refresh();
    }
    private void toggle(TextView b,boolean on,int color){
        b.setSelected(on);ui.style(b,on?Ui.MINT:Color.WHITE,color);
    }
    void refresh(){
        toggle(black,!paper.erase&&paper.color==Paper.BLACK,Paper.BLACK);
        toggle(blue,!paper.erase&&paper.color==Paper.BLUE,Paper.BLUE);
        toggle(rubber,paper.erase,Ui.GREEN);toggle(penOnly,paper.stylusOnly,Ui.GREEN);
        ui.enabled(undo,!book.past.isEmpty());ui.enabled(redo,!book.future.isEmpty());
        ui.enabled(clear,!book.lines.isEmpty());
        boolean ready=!busy&&!book.lines.isEmpty();
        for(TextView b:new TextView[]{album,attach,share,copy,picker,altShare,altPicker})ui.enabled(b,ready);
        String tip=alternatives.getVisibility()==VISIBLE?"「文件选图」可在当前对话中添加图片。分享可能打开新对话。":help;
        if(!busy)message(paper.erase?"橡皮会擦除整条笔画。点黑笔或蓝笔继续写。":tip);
        paper.invalidate();
    }
    void message(String s){hint.setText(s);hint.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);}
    void output(Way way){
        if(busy||book.lines.isEmpty())return;
        final int session=ime==null?0:ime.session;
        final Paper.Book snap=new Paper.Book();
        snap.lines=book.lines;
        busy=true;refresh();message("正在生成图片…");
        Context app=getContext().getApplicationContext();
        Handler main=new Handler(Looper.getMainLooper());
        IO.execute(()->{
            Bitmap b=null;
            try{
                b=snap.export();
                Uri uri=way==Way.ALBUM?PngProvider.save(app,b):PngProvider.stage(app,b);
                if(way==Way.PICKER)InkFiles.prepare(app,uri);
                main.post(()->complete(way,uri,session));
            }catch(Exception|OutOfMemoryError ex){
                main.post(()->{busy=false;refresh();message("生成失败，请检查可用存储空间后重试。笔迹已保留。");});
            }finally{if(b!=null)b.recycle();}
        });
    }
    private void complete(Way way,Uri uri,int session){
        busy=false;showOptions(false);
        if(way==Way.ALBUM){
            message("已保存至相册 · InkPad");
            Toast.makeText(getContext(),"已保存至相册 · InkPad",Toast.LENGTH_SHORT).show();
            return;
        }
        if(way==Way.PICKER){
            message("在 "+client.label+" 添加文件 → 左上角菜单 → 墨页手写双端版 → 本次手写.png");
            return;
        }
        if(!isAttachedToWindow() || (ime==null ? !hasWindowFocus() :
             session!=ime.session || Client.from(ime.getCurrentInputEditorInfo())!=client || !InkService.eligible(ime.getCurrentInputEditorInfo()))){
            message("输入位置已改变，图片未传出。请回到原对话重试。");
            return;
        }
        try{
            switch(way){
                case INSERT:
                    message(ime.attach(uri)?"请检查图片预览。未显示时，可复制图片后粘贴。":"未插入。请复制图片后粘贴，或点「更多」选择其他方式。");
                    break;
                case SHARE:
                    Transfer.share(getContext(),uri,client);
                    message("请在 "+client.label+" 检查图片和对话。没有预览时，可使用「文件选图」。");
                    break;
                case COPY:
                    Transfer.copy(getContext(),uri);
                    message("图片已复制。请长按 "+client.label+" 输入框粘贴，检查图片预览再发送。");
                    break;
                default:throw new IllegalArgumentException();
            }
        }catch(RuntimeException ex){
            message(way==Way.SHARE?"未能打开 "+client.label+" 分享。请复制图片后粘贴，或使用「文件选图」。":
                "未能添加图片。请使用「文件选图」，再从对话的「＋」添加。");
        }
    }
}
