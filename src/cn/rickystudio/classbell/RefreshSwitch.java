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
 boolean initialized,dragging;float progress,downX,downY,initial;ValueAnimator motion;
 RefreshSwitch(Context context,boolean night,boolean checked){
  super(context);this.night=night;setButtonDrawable((android.graphics.drawable.Drawable)null);setBackground(null);
  setClickable(true);setFocusable(true);setContentDescription("每日刷新");setMinimumWidth(dp(60));setMinimumHeight(dp(48));
  initialized=true;super.setChecked(checked);progress=checked?1:0;
 }
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 @Override public CharSequence getAccessibilityClassName(){return "android.widget.Switch";}
 @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){super.onInitializeAccessibilityNodeInfo(info);info.setClassName(getAccessibilityClassName());info.setCheckable(true);info.setChecked(isChecked());}
 @Override public void setChecked(boolean value){super.setChecked(value);if(initialized)settle();}
 void settle(){
  if(motion!=null){motion.cancel();motion=null;}
  float end=isChecked()?1:0;
  if(!ValueAnimator.areAnimatorsEnabled()||Math.abs(end-progress)<.001f){progress=end;invalidate();return;}
  motion=ValueAnimator.ofFloat(progress,end);motion.setDuration(170);motion.setInterpolator(new DecelerateInterpolator());
  motion.addUpdateListener(a->{progress=(Float)a.getAnimatedValue();invalidate();});motion.start();
 }
 @Override protected void onDraw(Canvas c){
  float w=dp(51),h=dp(31),x=(getWidth()-w)/2f,y=(getHeight()-h)/2f,r=h/2,knob=dp(27)/2f,travel=w-2*(dp(2)+knob);
  int off=night?0xff56565e:0xffceced3,on=DockStyle.ACCENT;
  brush.setShader(null);brush.setColor(Color.rgb(Math.round(Color.red(off)+(Color.red(on)-Color.red(off))*progress),Math.round(Color.green(off)+(Color.green(on)-Color.green(off))*progress),Math.round(Color.blue(off)+(Color.blue(on)-Color.blue(off))*progress)));
  if(!isEnabled())brush.setAlpha(115);c.drawRoundRect(x,y,x+w,y+h,r,r,brush);
  float center=x+dp(2)+knob+travel*progress;
  brush.setColor(0x24000000);c.drawCircle(center,y+r+dp(1),knob,brush);
  brush.setColor(isEnabled()?Color.WHITE:0xffeeeeee);c.drawCircle(center,y+r,knob,brush);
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
    if(dragging){progress=Math.max(0f,Math.min(1f,initial+dx/Math.max(1,dp(20))));invalidate();}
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
