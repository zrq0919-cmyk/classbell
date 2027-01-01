package cn.rickystudio.classbell;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.Button;

/** Exact Tabbar shell-feedback timing, but only transforms this already-rendered
 * action. No backdrop sampling, new optical material, or changed hit bounds. */
class ElasticButton extends Button {
 final DockMotion.ShellFeedback feedback=new DockMotion.ShellFeedback();
 boolean touchGesture,framePosted,revealPending;long lastFrame;
 void setAvailable(boolean available){
  if(!available){revealPending=false;animate().cancel();setEnabled(false);setVisibility(GONE);setAlpha(1);setScaleX(1);setScaleY(1);return;}
  if(getVisibility()!=VISIBLE){setVisibility(VISIBLE);setEnabled(true);revealOnAttach();}else setEnabled(true);
 }
 void revealOnAttach(){
  if(!ValueAnimator.areAnimatorsEnabled()){revealPending=false;setAlpha(1);setScaleX(1);setScaleY(1);return;}
  revealPending=true;setAlpha(0);setScaleX(.88f);setScaleY(.88f);if(isAttachedToWindow())reveal();
 }
 void reveal(){if(!revealPending||getVisibility()!=VISIBLE)return;revealPending=false;animate().cancel();animate().alpha(1).scaleX(1).scaleY(1).setDuration(220).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();}
 @Override protected void onAttachedToWindow(){super.onAttachedToWindow();if(revealPending)reveal();}
 final Runnable frame=this::tick;
 ElasticButton(Context c){super(c);}
 void schedule(){
  if(!ValueAnimator.areAnimatorsEnabled()||!isAttachedToWindow()||!isEnabled()){resetFeedback();return;}
  invalidate();if(feedback.animating()&&!framePosted){framePosted=true;lastFrame=System.nanoTime();postOnAnimation(frame);}
 }
 void tick(){
  framePosted=false;
  if(!isAttachedToWindow()||!isEnabled()||!ValueAnimator.areAnimatorsEnabled()){resetFeedback();return;}
  long now=System.nanoTime();feedback.step(Math.max(.001,Math.min(.05,(now-lastFrame)/1e9)));lastFrame=now;invalidate();
  if(feedback.animating()){framePosted=true;postOnAnimation(frame);}
 }
 void begin(){if(!feedback.held&&isEnabled()){feedback.press();schedule();}}
 void end(){if(feedback.held){feedback.release();schedule();}}
 void resetFeedback(){removeCallbacks(frame);framePosted=false;lastFrame=0;feedback.reset();invalidate();}
 @Override public boolean onTouchEvent(MotionEvent e){
  int action=e.getActionMasked();
  if(action==MotionEvent.ACTION_DOWN){touchGesture=true;begin();}
  if(action==MotionEvent.ACTION_MOVE){int slop=ViewConfiguration.get(getContext()).getScaledTouchSlop();if(e.getX()<-slop||e.getX()>getWidth()+slop||e.getY()<-slop||e.getY()>getHeight()+slop)end();}
  if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL)end();
  boolean handled=super.onTouchEvent(e);
  if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL||!handled){touchGesture=false;end();}
  return handled;
 }
 @Override public void setPressed(boolean pressed){
  super.setPressed(pressed);
  // Keyboard and accessibility state changes stay coherent, while touch DOWN
  // starts immediately even when an enclosing ScrollView delays pressed state.
  if(feedback!=null&&!touchGesture){if(pressed)begin();else end();}
 }
 @Override public void setEnabled(boolean enabled){super.setEnabled(enabled);if(!enabled&&feedback!=null)resetFeedback();}
 @Override public void draw(Canvas c){
  if(feedback==null||!feedback.busy()){super.draw(c);return;}
  int save=c.save();c.scale(feedback.x,feedback.y,getWidth()*.5f,getHeight()*.5f);super.draw(c);c.restoreToCount(save);
 }
 @Override protected void onDetachedFromWindow(){touchGesture=false;resetFeedback();animate().cancel();if(!revealPending){setAlpha(1);setScaleX(1);setScaleY(1);}super.onDetachedFromWindow();}
}
