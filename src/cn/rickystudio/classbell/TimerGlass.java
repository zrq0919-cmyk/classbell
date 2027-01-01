package cn.rickystudio.classbell;
import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

/** The exact sheet-action material, with only its shared circle shape selected.
 * A small retained layer keeps optical rendering separate from the elastic icon. */
final class TimerGlass extends View {
 final SheetGlass primary,secondary;boolean active;
 TimerGlass(Context c,boolean night,int panel){
  super(c);
  primary=new SheetGlass(c,night,true,DockStyle.actionFill(true,night),panel,true);
  secondary=new SheetGlass(c,night,false,DockStyle.actionFill(false,night),panel,true);
  setLayerType(View.LAYER_TYPE_HARDWARE,null);
 }
 void setActive(boolean value){if(active!=value){active=value;invalidate();}}
 @Override protected void onSizeChanged(int w,int h,int ow,int oh){
  int d=Math.max(1,Math.round(PlayControl.logicalSize(this)*.86f)),left=(w-d)/2,top=(h-d)/2;
  primary.setBounds(left,top,left+d,top+d);secondary.setBounds(left,top,left+d,top+d);
  warm();
 }
 @Override protected void onAttachedToWindow(){super.onAttachedToWindow();if(getWidth()>0&&getHeight()>0)warm();}
 void warm(){java.lang.ref.WeakReference<TimerGlass> ref=new java.lang.ref.WeakReference<>(this);Runnable ready=()->{TimerGlass view=ref.get();if(view!=null)view.postInvalidate();};primary.prepareAsync(ready);secondary.prepareAsync(ready);}
 @Override protected void onDraw(Canvas c){super.onDraw(c);(active?primary:secondary).draw(c);}
}
