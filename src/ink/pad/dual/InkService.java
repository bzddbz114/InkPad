package ink.pad.dual;

import android.content.*;
import android.inputmethodservice.InputMethodService;
import android.net.Uri;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;

public final class InkService extends InputMethodService {
    private final java.util.EnumMap<Client,Paper.Book> drafts=new java.util.EnumMap<>(Client.class);
    private Client current;
    private void showPanel(Client client){
        if(panel!=null && current==client)return;
        if(panel!=null)root.removeView(panel);
        current=client;
        panel=new Panel(this,drafts.computeIfAbsent(client,key->new Paper.Book()),this,client);
        root.addView(panel,0,new FrameLayout.LayoutParams(-1,-2));
    }
    private FrameLayout root;
    private Panel panel;
    private LinearLayout other;
    int session;
    @Override public boolean onEvaluateFullscreenMode(){return false;}
    @Override public boolean onEvaluateInputViewShown(){return true;}
    @Override public View onCreateInputView(){
        root=new FrameLayout(this);
        panel=null;
        Client initial=Client.from(getCurrentInputEditorInfo());
        showPanel(initial==null?Client.CHATGPT:initial);
        Ui ui=new Ui(this);
        other=ui.column();other.setGravity(Gravity.CENTER_HORIZONTAL);
        other.setBackgroundColor(Ui.PAGE);other.setPadding(0,ui.dp(18),0,ui.dp(18));
        other.addView(ui.text("墨页仅用于 ChatGPT 和 Claude 的普通文本框",15,Ui.MUTED));
        LinearLayout buttons=ui.row();other.addView(buttons);
        ui.style(ui.add(buttons,"切回上一键盘",()->{
            try{if(!switchToPreviousInputMethod())pick();}catch(RuntimeException e){pick();}
        }),Ui.GREEN,0xffffffff);
        ui.add(buttons,"选择键盘",this::pick);
        root.addView(other,new FrameLayout.LayoutParams(-1,-2));
        display(getCurrentInputEditorInfo());
        return root;
    }
    static boolean eligible(EditorInfo e){
        if(e==null||Client.from(e)==null||(e.inputType&InputType.TYPE_MASK_CLASS)!=InputType.TYPE_CLASS_TEXT)return false;
        int v=e.inputType&InputType.TYPE_MASK_VARIATION;
        return v!=InputType.TYPE_TEXT_VARIATION_PASSWORD&&v!=InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            &&v!=InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD;
    }
    static boolean supports(EditorInfo e){
        if(!eligible(e)||e.contentMimeTypes==null)return false;
        for(String type:e.contentMimeTypes)if(type!=null&&ClipDescription.compareMimeTypes("image/png",type))return true;
        return false;
    }
    boolean acceptsPng(){return supports(getCurrentInputEditorInfo());}
    private void display(EditorInfo e){
        if(root==null)return;
        boolean show=eligible(e);
        if(show)showPanel(Client.from(e));
        panel.setVisibility(show?View.VISIBLE:View.GONE);
        other.setVisibility(show?View.GONE:View.VISIBLE);
        if(show)panel.updateTarget();
    }
    @Override public void onStartInput(EditorInfo e,boolean restarting){
        super.onStartInput(e,restarting);session++;display(e);
    }
    @Override public void onStartInputView(EditorInfo e,boolean restarting){
        super.onStartInputView(e,restarting);display(e);
    }
    @Override public void onFinishInputView(boolean finishing){
        session++;super.onFinishInputView(finishing);
    }
    @Override public void onFinishInput(){session++;super.onFinishInput();}
    void pick(){getSystemService(InputMethodManager.class).showInputMethodPicker();}
    boolean insert(String s){
        InputConnection ic=getCurrentInputConnection();
        return eligible(getCurrentInputEditorInfo())&&ic!=null&&ic.commitText(s,1);
    }
    void backspace(){
        if(eligible(getCurrentInputEditorInfo())&&getCurrentInputConnection()!=null)sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
    }
    boolean attach(Uri uri){
        InputConnection ic=getCurrentInputConnection();
        if(!acceptsPng()||ic==null)return false;
        try{
            ClipDescription desc=new ClipDescription("手写笔迹",new String[]{"image/png"});
            return ic.commitContent(new InputContentInfo(uri,desc,null),
                InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,null);
        }catch(RuntimeException ignored){return false;}
    }
}
