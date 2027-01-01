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
 final SwitchLens lens=new SwitchLens();final int off,on=SwitchGeometry.ON_COLOR,card;boolean exclusive;float position,glassLift,pressTarget;ValueAnimator pressMotion;final Runnable lower=()->liftTo(0),warmLens=SwitchLens::prepareAsync;
 boolean initialized,dragging;float progress,downX,downY,initial;ValueAnimator motion;
 RefreshSwitch(Context context,boolean night,boolean checked){
  super(context);this.night=night;off=night?0xff56565e:0xffceced3;card=night?0xff242428:0xffffffff;
  setButtonDrawable((android.graphics.drawable.Drawable)null);setBackground(null);
  setClickable(true);setFocusable(true);setContentDescription("每日刷新");setMinimumWidth(dp(60));setMinimumHeight(dp(48));
  initialized=true;super.setChecked(checked);progress=position=checked?1:0;
 }
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 @Override public CharSequence getAccessibilityClassName(){return "android.widget.Switch";}
 @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){super.onInitializeAccessibilityNodeInfo(info);info.setClassName(getAccessibilityClassName());info.setCheckable(true);info.setChecked(isChecked());}
 void requireSelection(){exclusive=true;}
 @Override public void toggle(){if(exclusive&&isChecked()){settle();return;}super.toggle();}
 @Override public boolean performClick(){
  boolean before=isChecked();
  try{return super.performClick();}
  finally{if(before!=isChecked())liftAcross();else releaseLift();}
 }
 @Override public void setChecked(boolean value){boolean changed=value!=isChecked();super.setChecked(value);if(initialized&&changed)settle();}
 void cancelMotion(){
  ValueAnimator old=motion;motion=null;if(old!=null)old.cancel();
 }
 void cancelPress(){
  removeCallbacks(lower);ValueAnimator old=pressMotion;pressMotion=null;if(old!=null)old.cancel();
 }
 void liftTo(float end){
  // ACTION_UP must not cancel and restart a lift already moving toward the
  // same target. Preserve its original frame clock and derivative.
  if(pressMotion!=null&&pressTarget==end&&ValueAnimator.areAnimatorsEnabled())return;
  cancelPress();pressTarget=end;if(end>0&&ValueAnimator.areAnimatorsEnabled())lens.acquire();
  if(!ValueAnimator.areAnimatorsEnabled()||Math.abs(end-glassLift)<.001f){glassLift=ValueAnimator.areAnimatorsEnabled()?end:0;if(glassLift==0)lens.release();invalidate();return;}
  if(end>0&&glassLift<.10f)glassLift=.10f;invalidate();float from=glassLift;ValueAnimator anim=ValueAnimator.ofFloat(0,1);pressMotion=anim;anim.setDuration(SwitchGeometry.PRESS_MS);anim.setInterpolator(new android.view.animation.LinearInterpolator());
  anim.addUpdateListener(a->{if(pressMotion==a){glassLift=SwitchGeometry.lerp(from,end,SwitchGeometry.press((float)a.getAnimatedValue()));invalidate();}});
  anim.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator a){if(pressMotion==a){pressMotion=null;glassLift=end;if(end==0)lens.release();invalidate();}}});anim.start();
 }
 void liftAcross(){liftTo(1);removeCallbacks(lower);postDelayed(lower,SwitchGeometry.TAP_LIFT_MS);}
 void releaseLift(){removeCallbacks(lower);liftTo(0);}
 void settle(){
  cancelMotion();float end=isChecked()?1:0,from=progress,fromPosition=position;
  if(!ValueAnimator.areAnimatorsEnabled()||(Math.abs(end-progress)<.001f&&Math.abs(end-position)<.001f)){progress=position=end;glassLift=ValueAnimator.areAnimatorsEnabled()?glassLift:0;invalidate();return;}
  ValueAnimator anim=ValueAnimator.ofFloat(0,1);motion=anim;anim.setDuration(SwitchGeometry.TOGGLE_MS);anim.setInterpolator(new android.view.animation.LinearInterpolator());
  anim.addUpdateListener(a->{if(motion!=a)return;float t=(Float)a.getAnimatedValue();progress=SwitchGeometry.lerp(from,end,t);position=SwitchGeometry.lerp(fromPosition,end,SwitchGeometry.travel(t));invalidate();});
  anim.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator a){if(motion==a){motion=null;progress=position=end;invalidate();}}});
  anim.start();
 }
 @Override protected void onDraw(Canvas c){
  float density=getResources().getDisplayMetrics().density;
  float w=SwitchGeometry.TRACK_W*density,h=SwitchGeometry.TRACK_H*density,x=(getWidth()-w)/2f,y=(getHeight()-h)/2f,r=h/2;
  float travel=SwitchGeometry.TRAVEL*density;
  int track=Color.rgb(Math.round(Color.red(off)+(Color.red(on)-Color.red(off))*progress),Math.round(Color.green(off)+(Color.green(on)-Color.green(off))*progress),Math.round(Color.blue(off)+(Color.blue(on)-Color.blue(off))*progress));
  brush.setColor(track);
  if(!isEnabled())brush.setAlpha(115);c.drawRoundRect(x,y,x+w,y+h,r,r,brush);
  float desired=x+w/2f+(getLayoutDirection()==View.LAYOUT_DIRECTION_RTL?.5f-position:position-.5f)*travel,cy=y+h/2f;
  boolean animate=ValueAnimator.areAnimatorsEnabled(),active=lens.owns()&&SwitchGeometry.optical(animate,glassLift);
  float lift=active?glassLift:0,stretch=SwitchGeometry.stretch(progress);
  float center=SwitchGeometry.whiteCenter(desired,x,w,SwitchGeometry.THUMB_W*density);
  float lw=SwitchGeometry.lerp(SwitchGeometry.whiteWidth(stretch,center,x,w,density),(40+10*stretch)*density,lift);
  float lh=SwitchGeometry.lerp(SwitchGeometry.THUMB_H,40,lift)*density-2*stretch*density;
  if(active){
   // The raised thumb retains its original spring and real local optics.
   float cx=SwitchGeometry.lensCenter(desired,center,lw,getWidth(),lift);
   lens.draw(c,cx,cy,lw,lh,x+w/2,cy,w,h,card,track,density,lift);return;
  }
  // At idle the exact 32x20dp white capsule and 2dp inset return. During
  // travel only the stretch adjusts near the ends, never a moving center clamp.
  brush.setColor(0x18000000);c.drawRoundRect(center-lw/2,cy-lh/2+dp(.6f),center+lw/2,cy+lh/2+dp(.6f),lh/2,lh/2,brush);
  brush.setColor(isEnabled()?Color.WHITE:0xffeeeeee);c.drawRoundRect(center-lw/2,cy-lh/2,center+lw/2,cy+lh/2,lh/2,lh/2,brush);
 }
 @Override public boolean onTouchEvent(MotionEvent e){
  if(!isEnabled())return false;
  switch(e.getActionMasked()){
   case MotionEvent.ACTION_DOWN:
    cancelMotion();liftTo(1);
    downX=e.getX();downY=e.getY();initial=progress;dragging=false;setPressed(true);return true;
   case MotionEvent.ACTION_MOVE:
    if(!isPressed())return true;
    float dx=e.getX()-downX,dy=e.getY()-downY;int slop=ViewConfiguration.get(getContext()).getScaledTouchSlop();
    if(!dragging&&Math.abs(dx)>slop&&Math.abs(dx)>Math.abs(dy)){dragging=true;if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(true);}
    if(dragging){progress=Math.max(0f,Math.min(1f,initial+(getLayoutDirection()==View.LAYOUT_DIRECTION_RTL?-dx:dx)/Math.max(1,SwitchGeometry.TRAVEL*getResources().getDisplayMetrics().density)));position=progress;invalidate();}
    return true;
   case MotionEvent.ACTION_UP:
    if(!isPressed())return true;setPressed(false);
    if(dragging){dragging=false;if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);if((progress>=.5f)!=isChecked()){performClick();}else settle();releaseLift();}
    else if(e.getX()>=0&&e.getX()<=getWidth()&&e.getY()>=0&&e.getY()<=getHeight())performClick();else{settle();releaseLift();}
    return true;
   case MotionEvent.ACTION_CANCEL:
    setPressed(false);dragging=false;if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);settle();releaseLift();return true;
   default:return true;
  }
 }
 @Override protected void onAttachedToWindow(){super.onAttachedToWindow();if(ValueAnimator.areAnimatorsEnabled())postDelayed(warmLens,120);}
 @Override protected void onDetachedFromWindow(){removeCallbacks(warmLens);cancelMotion();cancelPress();lens.release();dragging=false;glassLift=0;progress=position=isChecked()?1:0;super.onDetachedFromWindow();}
}
