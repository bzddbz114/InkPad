package ink.pad.local;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;

final class Ui {
    static final int INK=0xff122c29,GREEN=0xff006653,MINT=0xffd2f3e8,PAGE=0xffeff5f3,MUTED=0xff486660;
    final Context c;
    Ui(Context context){c=context;}
    int dp(int value){return Math.round(c.getResources().getDisplayMetrics().density*value);}
    LinearLayout row(){
        LinearLayout r=new LinearLayout(c);r.setGravity(Gravity.CENTER_VERTICAL);return r;
    }
    LinearLayout column(){LinearLayout col=new LinearLayout(c);col.setOrientation(LinearLayout.VERTICAL);return col;}
    TextView text(String title,int size,int color){
        TextView t=new TextView(c);
        t.setText(title);t.setTextColor(color);t.setTextSize(size);
        t.setGravity(Gravity.CENTER_VERTICAL);t.setIncludeFontPadding(false);
        return t;
    }
    GradientDrawable rounded(int color,int radius){
        GradientDrawable d=new GradientDrawable();
        d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    void style(TextView b,int bg,int color){
        b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x2507997a),rounded(bg,12),null));
        b.setTextColor(color);
    }
    TextView button(String label,Runnable action){
        TextView b=new TextView(c){
            @Override public CharSequence getAccessibilityClassName(){return Button.class.getName();}
        };
        b.setText(label);b.setTextSize(15);b.setGravity(Gravity.CENTER);
        b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        b.setPadding(dp(13),0,dp(13),0);b.setMinWidth(dp(48));b.setMaxLines(1);
        b.setOnClickListener(v->action.run());b.setFocusable(true);
        style(b,Color.WHITE,INK);
        return b;
    }
    TextView add(LinearLayout row,String label,Runnable action){
        TextView b=button(label,action);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(46));
        lp.setMargins(dp(3),dp(3),dp(3),dp(3));
        row.addView(b,lp);return b;
    }
    void scrollRow(LinearLayout parent,LinearLayout items){
        HorizontalScrollView scroll=new HorizontalScrollView(c);
        scroll.setHorizontalScrollBarEnabled(false);scroll.addView(items);
        if(parent.getOrientation()==LinearLayout.VERTICAL)parent.addView(scroll,-1,dp(52));
        else parent.addView(scroll,new LinearLayout.LayoutParams(0,dp(52),1));
    }
    void enabled(View b,boolean state){b.setEnabled(state);b.setAlpha(state?1f:.40f);}
}
