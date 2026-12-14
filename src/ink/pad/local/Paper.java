package ink.pad.local;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.List;

final class Paper extends View {
    static final int BLACK=0xff192c36, BLUE=0xff2056cb;
    static final class Line {
        final int color;
        final List<PointF> points=new ArrayList<>();
        final Path path=new Path();
        final RectF box=new RectF();
        Line(int color) { this.color=color; }
        void add(float x,float y) {
            if(points.isEmpty()){
                box.set(x,y,x,y);
                path.moveTo(x,y);
            } else {
                PointF p=points.get(points.size()-1);
                if(Math.hypot(p.x-x,p.y-y)<0.28) return;
                box.union(x,y);
                path.lineTo(x,y);
            }
            points.add(new PointF(x,y));
        }
        boolean hit(float x,float y,float radius) {
            if(x<box.left-radius||y<box.top-radius||x>box.right+radius||y>box.bottom+radius)return false;
            PointF p=points.get(0);
            for(PointF q:points){
                float dx=q.x-p.x,dy=q.y-p.y;
                float t=Math.max(0,Math.min(1,((x-p.x)*dx+(y-p.y)*dy)/Math.max(.0001f,dx*dx+dy*dy)));
                if(Math.hypot(x-p.x-t*dx,y-p.y-t*dy)<=radius) return true;
                p=q;
            }
            return false;
        }
        void draw(Canvas c,Paint p) {
            p.setColor(color);
            if(points.size()==1) c.drawPoint(box.left,box.top,p);
            else c.drawPath(path,p);
        }
    }
    static final class Book {
        List<Line> lines=new ArrayList<>();
        final ArrayDeque<List<Line>> past=new ArrayDeque<>(), future=new ArrayDeque<>();
        void edit(List<Line> next){
            if(next.equals(lines))return;
            past.push(lines);
            if(past.size()>80)past.removeLast();
            lines=next;
            future.clear();
        }
        void undo(){if(!past.isEmpty()){future.push(lines);lines=past.pop();}}
        void redo(){if(!future.isEmpty()){past.push(lines);lines=future.pop();}}
        void clear(){edit(new ArrayList<>());}
        RectF bounds(){
            if(lines.isEmpty())return new RectF();
            RectF r=new RectF(lines.get(0).box);
            for(Line line:lines){
                RectF b=line.box;
                r.union(b.left,b.top);
                r.union(b.right,b.bottom);
            }
            return r;
        }
        Bitmap export(){
            if(lines.isEmpty())throw new IllegalStateException("empty");
            RectF b=bounds();
            b.inset(-20,-20);
            float k=Math.min(3f,3200f/Math.max(b.width(),b.height()));
            Bitmap bmp=Bitmap.createBitmap((int)Math.ceil(k*b.width()),(int)Math.ceil(k*b.height()),Bitmap.Config.ARGB_8888);
            Canvas c=new Canvas(bmp);
            c.drawColor(Color.WHITE);
            c.scale(k,k);
            c.translate(-b.left,-b.top);
            Paint brush=pen();
            for(Line line:lines)line.draw(c,brush);
            return bmp;
        }
    }
    private static Paint pen(){
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.45f);
        return p;
    }
    final Book book;
    final Paint brush=pen(), decoration=new Paint(Paint.ANTI_ALIAS_FLAG);
    int color=BLACK;
    boolean erase, stylusOnly;
    Runnable changed=()->{};
    private int pointer=-1;
    private boolean penDown, rubbing;
    private float zoom=1;
    private Line draft;
    private List<Line> pending;
    Paper(Context context,Book book) {
        super(context);
        this.book=book;
        setContentDescription("手写画布，可书写文字、公式或草图");
        setBackgroundColor(Color.WHITE);
        setAutoHandwritingEnabledCompat();
        setImportantForAutofill(IMPORTANT_FOR_AUTOFILL_NO);
    }
    private void setAutoHandwritingEnabledCompat(){
        if(android.os.Build.VERSION.SDK_INT>=33)setAutoHandwritingEnabled(false);
    }
    @Override protected void onSizeChanged(int w,int h,int ow,int oh) {
        cancel();
        RectF b=book.bounds();
        zoom=Math.min(getResources().getDisplayMetrics().density,Math.min(w/(b.right+2),h/(b.bottom+2)));
        if(zoom<=0)zoom=1;
    }
    @Override protected void onDraw(Canvas c) {
        float d=getResources().getDisplayMetrics().density;
        decoration.setColor(0xffdce6e4);
        for(float x=16*d;x<getWidth();x+=24*d)for(float y=16*d;y<getHeight();y+=24*d)c.drawCircle(x,y,d*.92f,decoration);
        if(book.lines.isEmpty() && pointer==-1){
            decoration.setTextAlign(Paint.Align.CENTER);
            decoration.setColor(0xff627a76);
            decoration.setTextSize(16*d);
            c.drawText(stylusOnly?"请用触控笔书写":"在这里写字、列公式或画图",getWidth()/2f,getHeight()/2f+5*d,decoration);
        }
        c.save();c.scale(zoom,zoom);
        for(Line line:(pending==null?book.lines:pending))line.draw(c,brush);
        c.restore();
    }
    private void sample(float px,float py){
        float x=px/zoom,y=py/zoom;
        if(rubbing)pending.removeIf(l->l.hit(x,y,10));
        else draft.add(x,y);
    }
    private void cancel(){
        pointer=-1;draft=null;pending=null;
        invalidate();
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        int a=e.getActionMasked(), i=e.getActionIndex();
        if(a==MotionEvent.ACTION_CANCEL){cancel();return true;}
        if(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_POINTER_DOWN){
            int type=e.getToolType(i);
            boolean isPen=type==MotionEvent.TOOL_TYPE_STYLUS||type==MotionEvent.TOOL_TYPE_ERASER;
            if((stylusOnly&&!isPen)||(pointer!=-1&&(penDown||!isPen)))return true;
            cancel();
            pointer=e.getPointerId(i);penDown=isPen;
            rubbing=erase||type==MotionEvent.TOOL_TYPE_ERASER;
            pending=new ArrayList<>(book.lines);
            if(!rubbing){draft=new Line(color);pending.add(draft);}
            sample(e.getX(i),e.getY(i));
            keepDrawingTouch();
        }else if(pointer!=-1){
            int j=e.findPointerIndex(pointer);
            if(j<0){cancel();return true;}
            if(a==MotionEvent.ACTION_MOVE) {
                for(int n=0;n<e.getHistorySize();n++)sample(e.getHistoricalX(j,n),e.getHistoricalY(j,n));
                sample(e.getX(j),e.getY(j));
            } else if((a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_POINTER_UP)&&i==j){
                if((e.getFlags()&MotionEvent.FLAG_CANCELED)==0){
                    sample(e.getX(i),e.getY(i));
                    book.edit(pending);
                }
                cancel();changed.run();
            }
        }
        invalidate();return true;
    }
    private void keepDrawingTouch(){if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(true);}
}
