package com.example.colorstudio;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** 图片编辑画布：显示图片与选区蒙版，支持智能选区/画笔/橡皮/吸管 */
public class ImageEditorView extends View {
    public interface Listener {
        void onSelectionChanged(int avgColor, int selectedCount);
        void onEyedropper(int color);
        void onTip(String tip);
    }
    public static final int TOOL_MAGIC=0, TOOL_BRUSH=1, TOOL_ERASER=2, TOOL_EYEDROP=3;

    private Listener listener;
    private Bitmap bitmap=null, original=null, maskBitmap=null;
    private int W=0, H=0;
    private byte[] mask=null;
    private int tool=TOOL_MAGIC;
    private int tolerance=32;
    private int brushSize=18;
    private boolean drawing=false;
    private int lastX=-1, lastY=-1;
    private final List<Bitmap> undoStack = new ArrayList<>();
    private int[] maskPixels = null;
    private int[] colorPixels = null;

    public ImageEditorView(Context c, AttributeSet a) { super(c,a); setWillNotDraw(false); }

    public void setListener(Listener l){ listener=l; }
    public void setTool(int t){ tool=t; }
    public void setTolerance(int t){ tolerance=t; }
    public void setBrushSize(int b){ brushSize=b; }
    public Bitmap getBitmap(){ return bitmap; }
    public boolean hasImage(){ return bitmap!=null; }
    /** 重新通知一次当前选区信息（主题重建界面后调用） */
    public void refreshSelection(){ notifySelection(); }

    /** 回收不再被引用的位图；recycle 幂等，重复调用安全 */
    private static void recycleSafe(Bitmap b){
        if (b!=null && !b.isRecycled()) b.recycle();
    }

    public void loadBitmap(Bitmap src){
        // 换图前先把旧的一整套位图交还系统，避免连续导入大图时内存峰值偏高
        Bitmap oldBitmap=bitmap, oldOriginal=original, oldMaskBitmap=maskBitmap;
        List<Bitmap> oldUndo=new ArrayList<>(undoStack);
        final int MAX=1600;
        float scale=Math.min(1f, MAX/(float)Math.max(src.getWidth(),src.getHeight()));
        W=Math.max(1,Math.round(src.getWidth()*scale));
        H=Math.max(1,Math.round(src.getHeight()*scale));
        Bitmap scaled=Bitmap.createScaledBitmap(src,W,H,true);
        bitmap=scaled.copy(Bitmap.Config.ARGB_8888,true);
        if (scaled!=src && scaled!=bitmap) recycleSafe(scaled);
        original=bitmap.copy(Bitmap.Config.ARGB_8888,true);
        mask=new byte[W*H];
        maskBitmap=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);
        maskPixels=new int[W*H];
        colorPixels=new int[W*H];
        undoStack.clear();
        recycleSafe(oldBitmap);
        recycleSafe(oldOriginal);
        recycleSafe(oldMaskBitmap);
        for (Bitmap b: oldUndo) recycleSafe(b);
        renderMask();
        requestLayout();
        invalidate();
        notifySelection();
    }

    public void reset(){
        if (original==null) return;
        Bitmap old=bitmap;
        bitmap=original.copy(Bitmap.Config.ARGB_8888,true);
        mask=new byte[W*H];
        List<Bitmap> oldUndo=new ArrayList<>(undoStack);
        undoStack.clear();
        for (Bitmap b: oldUndo) recycleSafe(b);
        recycleSafe(old);
        renderMask();
        invalidate();
        notifySelection();
    }

    private void pushUndo(){
        if (bitmap!=null){
            undoStack.add(bitmap.copy(Bitmap.Config.ARGB_8888,true));
            if (undoStack.size()>8) recycleSafe(undoStack.remove(0));
        }
    }
    public void undo(){
        if (undoStack.isEmpty()) return;
        Bitmap old=bitmap;
        bitmap=undoStack.remove(undoStack.size()-1);
        recycleSafe(old);
        invalidate();
        notifySelection();
    }

    @Override protected void onMeasure(int wm,int hm){
        super.onMeasure(wm,hm);
        if (bitmap==null){ setMeasuredDimension(getSuggestedMinimumWidth(), getSuggestedMinimumHeight()); return; }
        int availW=MeasureSpec.getSize(wm);
        if (availW<=0) availW=bitmap.getWidth();
        int h=Math.round(availW*(float)H/W);
        setMeasuredDimension(availW,h);
    }

    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        if (bitmap==null) return;
        float sx=(float)getWidth()/W, sy=(float)getHeight()/H;
        canvas.save();
        canvas.scale(sx,sy);
        canvas.drawBitmap(bitmap,0,0,null);
        canvas.drawBitmap(maskBitmap,0,0,null);
        canvas.restore();
    }

    private void renderMask(){
        if (maskBitmap==null || mask==null || maskPixels==null) return;
        boolean any=false;
        for (byte b : mask) { if (b != 0) { any=true; break; } }
        if (!any) { maskBitmap.eraseColor(Color.TRANSPARENT); return; }
        int[] px=maskPixels;
        for (int y=0;y<H;y++){
            for (int x=0;x<W;x++){
                int i=y*W+x;
                if (mask[i]!=0){ px[i]=Color.TRANSPARENT; }
                else {
                    boolean edge=false;
                    if (x>0&&mask[i-1]!=0) edge=true;
                    else if (x<W-1&&mask[i+1]!=0) edge=true;
                    else if (y>0&&mask[i-W]!=0) edge=true;
                    else if (y<H-1&&mask[i+W]!=0) edge=true;
                    px[i]=edge ? Color.argb(205,255,255,255) : Color.argb(118,0,0,0);
                }
            }
        }
        maskBitmap.setPixels(px,0,W,0,0,W,H);
    }

    private void toBitmapPoint(MotionEvent e){
        int bw=W, bh=H;
        int vw=getWidth(), vh=getHeight();
        int cx=Math.round(e.getX()/vw*bw);
        int cy=Math.round(e.getY()/vh*bh);
        ptX=Math.max(0,Math.min(bw-1,cx));
        ptY=Math.max(0,Math.min(bh-1,cy));
    }
    private int ptX, ptY;

    private boolean tapCandidate = false;
    private float downX = 0, downY = 0;
    private int touchSlop = 0;

    private boolean isDragTool(){ return tool==TOOL_BRUSH || tool==TOOL_ERASER; }

    private void tapAction(){
        if (tool==TOOL_MAGIC){ floodFill(ptX,ptY); }
        else if (tool==TOOL_EYEDROP){
            int c=bitmap.getPixel(ptX,ptY);
            if (listener!=null) listener.onEyedropper(c);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e){
        if (bitmap==null) return false;
        if (touchSlop==0) touchSlop=android.view.ViewConfiguration.get(getContext()).getScaledTouchSlop();
        int action=e.getActionMasked();
        if (action==MotionEvent.ACTION_DOWN){
            toBitmapPoint(e);
            downX=e.getX(); downY=e.getY();
            if (isDragTool()){
                // 画笔/橡皮是拖拽工具：独占手势，避免页面跟着滚动
                if (getParent()!=null) getParent().requestDisallowInterceptTouchEvent(true);
                drawing=true; lastX=ptX; lastY=ptY;
                paintCircle(ptX,ptY,brushPx(),tool==TOOL_BRUSH?(byte)1:(byte)0);
                renderMask(); notifySelection(); invalidate();
            } else {
                // 点选类工具：抬手且未滑动才生效，滑动交给 ScrollView
                tapCandidate=true;
            }
            return true;
        } else if (action==MotionEvent.ACTION_MOVE){
            if (drawing && isDragTool()){
                toBitmapPoint(e);
                paintLine(lastX,lastY,ptX,ptY,brushPx(),tool==TOOL_BRUSH?(byte)1:(byte)0);
                lastX=ptX; lastY=ptY;
                renderMask(); notifySelection(); invalidate();
            } else if (tapCandidate
                    && Math.hypot(e.getX()-downX, e.getY()-downY) > touchSlop){
                tapCandidate=false;
            }
            return true;
        } else if (action==MotionEvent.ACTION_UP){
            if (drawing){
                drawing=false;
            } else if (tapCandidate){
                toBitmapPoint(e);
                tapAction();
            }
            tapCandidate=false;
            if (getParent()!=null) getParent().requestDisallowInterceptTouchEvent(false);
            return true;
        } else if (action==MotionEvent.ACTION_CANCEL){
            drawing=false; tapCandidate=false;
            if (getParent()!=null) getParent().requestDisallowInterceptTouchEvent(false);
            return true;
        }
        return true;
    }

    private void floodFill(int sx,int sy){
        int[] pixels=new int[W*H];
        bitmap.getPixels(pixels,0,W,0,0,W,H);
        int seed=pixels[sy*W+sx];
        int sr=Color.red(seed), sg=Color.green(seed), sb=Color.blue(seed);
        int thr=tolerance*tolerance*3;
        boolean[] visited=new boolean[W*H];
        byte[] next=new byte[W*H];
        Deque<Integer> stack=new ArrayDeque<>();
        stack.push(sy*W+sx);
        int count=0;
        while(!stack.isEmpty()){
            int idx=stack.pop();
            if (visited[idx]) continue;
            visited[idx]=true;
            int c=pixels[idx];
            int dr=Color.red(c)-sr, dg=Color.green(c)-sg, db=Color.blue(c)-sb;
            if (dr*dr+dg*dg+db*db>thr) continue;
            next[idx]=1; count++;
            int x=idx%W, y=idx/W;
            if (x>0) stack.push(idx-1);
            if (x<W-1) stack.push(idx+1);
            if (y>0) stack.push(idx-W);
            if (y<H-1) stack.push(idx+W);
        }
        mask=next;
        renderMask();
        if (listener!=null) listener.onTip(count>1 ? "已选中约 "+count+" 个像素，可微调选区" : "未识别到相似区域，请调大容差或换点点击");
        notifySelection(); invalidate();
    }

    private int brushPx(){
        return Math.max(2, Math.round(brushSize * (W / 420f)));
    }

    private void paintCircle(int cx,int cy,int r,byte value){
        int r2=r*r;
        for (int y=Math.max(0,cy-r);y<=Math.min(H-1,cy+r);y++){
            for (int x=Math.max(0,cx-r);x<=Math.min(W-1,cx+r);x++){
                int dx=x-cx, dy=y-cy;
                if (dx*dx+dy*dy<=r2) mask[y*W+x]=value;
            }
        }
    }
    private void paintLine(int x0,int y0,int x1,int y1,int r,byte value){
        int dist=(int)Math.hypot(x1-x0,y1-y0);
        int steps=Math.max(1,(int)Math.ceil(dist/Math.max(1,r*0.4f)));
        for (int i=0;i<=steps;i++){
            float t=(float)i/steps;
            paintCircle(Math.round(x0+(x1-x0)*t),Math.round(y0+(y1-y0)*t),r,value);
        }
    }

    public void invert(){
        if (mask==null) return;
        for (int i=0;i<mask.length;i++) mask[i]=(byte)(mask[i]!=0?0:1);
        renderMask(); notifySelection(); invalidate();
    }
    public void clearMask(){
        if (mask==null) return;
        java.util.Arrays.fill(mask,(byte)0);
        renderMask(); notifySelection(); invalidate();
    }
    public void selectAll(){
        if (mask==null) return;
        java.util.Arrays.fill(mask,(byte)1);
        renderMask(); notifySelection(); invalidate();
    }
    public void feather(){
        if (mask==null) return;
        byte[] src=mask;
        byte[] out=new byte[W*H];
        for (int y=0;y<H;y++) for(int x=0;x<W;x++){
            int sum=0,cnt=0;
            for(int dy=-1;dy<=1;dy++) for(int dx=-1;dx<=1;dx++){
                int nx=x+dx,ny=y+dy;
                if(nx>=0&&nx<W&&ny>=0&&ny<H){sum+=src[ny*W+nx]!=0?1:0;cnt++;}
            }
            out[y*W+x]=(byte)(sum/(float)cnt>=0.45f?1:0);
        }
        mask=out; renderMask(); notifySelection(); invalidate();
    }

    /** 换色：mode 0=保留明暗(HSL) 1=纯色填充；strength 0..1 */
    public void applyRecolor(int targetR,int targetG,int targetB,int mode,float strength){
        if (bitmap==null||mask==null) return;
        boolean any=false;
        for (byte m:mask) if(m!=0){any=true;break;}
        if (!any) return;
        int[] pixels=colorPixels!=null?colorPixels:new int[W*H];
        bitmap.getPixels(pixels,0,W,0,0,W,H);
        ColorUtils.HSL tHsl=ColorUtils.rgbToHsl(targetR,targetG,targetB);
        pushUndo();
        float[] weights=new float[W*H];
        for(int y=0;y<H;y++) for(int x=0;x<W;x++){
            int sum=0,cnt=0;
            for(int dy=-1;dy<=1;dy++) for(int dx=-1;dx<=1;dx++){
                int nx=x+dx,ny=y+dy;
                if(nx>=0&&nx<W&&ny>=0&&ny<H){sum+=mask[ny*W+nx]!=0?1:0;cnt++;}
            }
            weights[y*W+x]=sum/(float)cnt;
        }
        for (int i=0;i<W*H;i++){
            float a=weights[i];
            if (a<=0) continue;
            int c=pixels[i];
            int r=Color.red(c), g=Color.green(c), b=Color.blue(c);
            int nr,nrG,nrB;
            if (mode==1){ nr=targetR; nrG=targetG; nrB=targetB; }
            else {
                ColorUtils.HSL src=ColorUtils.rgbToHsl(r,g,b);
                float satKeep=Math.max(0,Math.min(1,src.s/45f));
                ColorUtils.RGB cc=ColorUtils.hslToRgb(tHsl.h, tHsl.s*(0.25f+0.75f*satKeep), src.l);
                nr=cc.r; nrG=cc.g; nrB=cc.b;
            }
            float mix=strength*a;
            pixels[i]=Color.rgb(
                    ColorUtils.clamp255(r+(nr-r)*mix),
                    ColorUtils.clamp255(g+(nrG-g)*mix),
                    ColorUtils.clamp255(b+(nrB-b)*mix));
        }
        bitmap.setPixels(pixels,0,W,0,0,W,H);
        invalidate();
        notifySelection();
    }

    private void notifySelection(){
        if (listener==null||mask==null||bitmap==null){ return; }
        int[] pixels=colorPixels!=null?colorPixels:new int[W*H];
        bitmap.getPixels(pixels,0,W,0,0,W,H);
        long r=0,g=0,b=0; int n=0;
        for(int i=0;i<mask.length;i++) if(mask[i]!=0){
            int c=pixels[i]; r+=Color.red(c); g+=Color.green(c); b+=Color.blue(c); n++;
        }
        if(n==0){ listener.onSelectionChanged(Color.TRANSPARENT,0); return; }
        listener.onSelectionChanged(Color.rgb((int)(r/n),(int)(g/n),(int)(b/n)),n);
    }
}
