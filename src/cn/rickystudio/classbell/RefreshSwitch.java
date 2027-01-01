package cn.rickystudio.classbell;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.animation.DecelerateInterpolator;
import android.widget.CompoundButton;
/** Native accessible checkable control with a custom iOS-like track, a real draggable thumb and no write during drag. */
final class RefreshSwitch extends CompoundButton{
 final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);final boolean night;
 final SheetGlass offGlass,onGlass;final int off,on=DockStyle.ACCENT;boolean exclusive;
 boolean initialized,dragging;float progress,downX,downY,initial;ValueAnimator motion;
 RefreshSwitch(Context context,boolean night,boolean checked){
  super(context);this.night=night;off=night?0xff56565e:0xffceced3;
  offGlass=new SheetGlass(context,night,false,0xfff8fbff,off);onGlass=new SheetGlass(context,night,false,0xfff8fbff,on);
  setButtonDrawable((android.graphics.drawable.Drawable)null);setBackground(null);
  setClickable(true);setFocusable(true);setContentDescription("每日刷新");setMinimumWidth(dp(60));setMinimumHeight(dp(48));
  initialized=true;super.setChecked(checked);progress=checked?1:0;
 }
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 @Override public CharSequence getAccessibilityClassName(){return "android.widget.Switch";}
 @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){super.onInitializeAccessibilityNodeInfo(info);info.setClassName(getAccessibilityClassName());info.setCheckable(true);info.setChecked(isChecked());}
 void requireSelection(){exclusive=true;}
 @Override public void toggle(){if(exclusive&&isChecked()){settle();return;}super.toggle();}
 @Override public void setChecked(boolean value){super.setChecked(value);if(initialized)settle();}
 void settle(){
  if(motion!=null){motion.cancel();motion=null;}
  float end=isChecked()?1:0;
  if(!ValueAnimator.areAnimatorsEnabled()||Math.abs(end-progress)<.001f){progress=end;invalidate();return;}
  motion=ValueAnimator.ofFloat(progress,end);motion.setDuration(170);motion.setInterpolator(new DecelerateInterpolator());
  motion.addUpdateListener(a->{progress=(Float)a.getAnimatedValue();invalidate();});motion.start();
 }
 @Override protected void onDraw(Canvas c){
  float w=dp(SwitchGeometry.TRACK_W),h=dp(SwitchGeometry.TRACK_H),x=(getWidth()-w)/2f,y=(getHeight()-h)/2f,r=h/2;
  int kw=dp(SwitchGeometry.THUMB_W),kh=dp(SwitchGeometry.THUMB_H),travel=Math.max(1,(int)w-2*dp(SwitchGeometry.INSET)-kw);
  brush.setShader(null);brush.setColor(Color.rgb(Math.round(Color.red(off)+(Color.red(on)-Color.red(off))*progress),Math.round(Color.green(off)+(Color.green(on)-Color.green(off))*progress),Math.round(Color.blue(off)+(Color.blue(on)-Color.blue(off))*progress)));
  if(!isEnabled())brush.setAlpha(115);c.drawRoundRect(x,y,x+w,y+h,r,r,brush);
  float left=x+dp(SwitchGeometry.INSET)+travel*progress,top=y+(h-kh)/2f;
  brush.setColor(0x24000000);c.drawRoundRect(left,top+dp(1),left+kw,top+kh+dp(1),kh/2f,kh/2f,brush);
  // Draw the shared optical glass thumb against two fixed track materials.
  // Translation changes only the canvas matrix, not shader size or uniforms.
  int saved=c.save();c.translate(left,top);offGlass.setBounds(0,0,kw,kh);onGlass.setBounds(0,0,kw,kh);
  int alpha=isEnabled()?255:140;
  if(progress<1){offGlass.setAlpha(alpha);offGlass.draw(c);}
  if(progress>0){onGlass.setAlpha(Math.round(alpha*progress));onGlass.draw(c);}
  c.restoreToCount(saved);
 }
 @Override public boolean onTouchEvent(MotionEvent e){
  if(!isEnabled())return false;
  switch(e.getActionMasked()){
   case MotionEvent.ACTION_DOWN:
    if(motion!=null){motion.cancel();motion=null;}
    downX=e.getX();downY=e.getY();initial=progress;dragging=false;setPressed(true);return true;
   case MotionEvent.ACTION_MOVE:
    if(!isPressed())return true;
    float dx=e.getX()-downX,dy=e.getY()-downY;int slop=ViewConfiguration.get(getContext()).getScaledTouchSlop();
    if(!dragging&&Math.abs(dx)>slop&&Math.abs(dx)>Math.abs(dy)){dragging=true;if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(true);}
    if(dragging){progress=Math.max(0f,Math.min(1f,initial+dx/Math.max(1,dp(SwitchGeometry.TRAVEL))));invalidate();}
    return true;
   case MotionEvent.ACTION_UP:
    if(!isPressed())return true;setPressed(false);
    if(dragging){dragging=false;if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);if((progress>=.5f)!=isChecked())performClick();else settle();}
    else if(e.getX()>=0&&e.getX()<=getWidth()&&e.getY()>=0&&e.getY()<=getHeight())performClick();else settle();
    return true;
   case MotionEvent.ACTION_CANCEL:
    setPressed(false);dragging=false;if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);settle();return true;
   default:return true;
  }
 }
 @Override protected void onDetachedFromWindow(){if(motion!=null){motion.cancel();motion=null;}progress=isChecked()?1:0;super.onDetachedFromWindow();}
}
