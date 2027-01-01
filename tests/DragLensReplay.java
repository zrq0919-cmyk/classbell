package cn.rickystudio.classbell;
import java.util.function.Consumer;
class DragLensPlatform {
 static final int VISIBLE=0,INVISIBLE=4;
 static class Resources{Metrics getDisplayMetrics(){return new Metrics();}} static class Metrics{float density=1;}
 static class MotionEvent {
  static final int ACTION_DOWN=0,ACTION_UP=1,ACTION_MOVE=2,ACTION_CANCEL=3;
  final int kind;final float x,y;MotionEvent(int k,float x,float y){kind=k;this.x=x;this.y=y;}
  int getActionMasked(){return kind;}float getX(){return x;}float getY(){return y;}
 }
 static class VelocityTracker{
  static VelocityTracker obtain(){return new VelocityTracker();}void addMovement(MotionEvent e){}void computeCurrentVelocity(int n){}float getXVelocity(){return 0;}void recycle(){}
 }
 static class ViewConfiguration{static ViewConfiguration get(Object c){return new ViewConfiguration();}int getScaledTouchSlop(){return 6;}}
 interface Curve{float at(float t);}
 static class View {
  float sx=1,sy=1,alpha=1,x;int visibility=VISIBLE;
  void setScaleX(float v){sx=v;}void setScaleY(float v){sy=v;}void setAlpha(float a){alpha=a;}
  void setTranslationX(float v){x=v;}void setVisibility(int v){visibility=v;}
  float getScaleX(){return sx;}float getScaleY(){return sy;}float getTranslationX(){return x;}
  int getWidth(){return 76;}int getHeight(){return 43;}void invalidate(){}
  Animator animate(){return new Animator(this);}
 }
 static class Animator{
  final View v;Animator(View v){this.v=v;}void cancel(){}
  Animator translationX(float f){v.x=f;return this;}Animator scaleX(float f){v.sx=f;return this;}
  Animator scaleY(float f){v.sy=f;return this;}Animator setDuration(int ms){return this;}
  Animator setInterpolator(Curve c){return this;}void start(){}
 }
 static class ValueAnimator{static boolean enabled=true;static boolean areAnimatorsEnabled(){return enabled;}}
 void postOnAnimation(Runnable r){}void removeCallbacks(Runnable r){}
 boolean onTouchEvent(MotionEvent e){return false;}
}
final class TabTouchFeedback{
 static void pulse(Motion owner,int before,int requested,boolean drag){if(TabFeedback.accepted(before,requested,drag,true,true)){owner.pulses++;owner.crossings.add(requested);}}
}
public final class DragLensReplay extends DragLensPlatform {
 static int checks=0;static void ok(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static void event(Motion m,int k,float x){ok(m.onTouchEvent(new MotionEvent(k,x,25)),"consumed");}
 static void run(Motion m,int ms){for(int i=0;i<ms;i+=5){m.lensMotion.step(.005);m.bodyFeedback.step(.005);m.applyLensPose();}}
 static void settled(Motion m){run(m,2800);}
 public static void main(String[]args){
  for(int fps:new int[]{30,60,90,120,144}){
   DragLensMotion m=new DragLensMotion();m.press(2);
   double dt=1.0/fps;for(int i=0;i<fps;i++){m.step(dt);ok(m.amount()>=0&&m.amount()<=1&&m.sx(76,1)>.6&&m.sy(43,1)>.5,"bounded source spring");}
   ok(m.amount()>.999&&Math.abs(m.position.value-2)<.001,"physical spring reaches target");
   m.slide(-.2);for(int i=0;i<fps/4;i++)m.step(dt);
   m.release(1);ok(m.dropping&&m.lift.target==1,"lift remains while traveling");
   for(int i=0;i<fps*3;i++)m.step(dt);
   ok(!m.moving()&&m.amount()==0&&m.position.value==1,"complete source release");
  }
  Motion m=new Motion();event(m,MotionEvent.ACTION_DOWN,36);run(m,100);
  ok(m.lensAmount>.65&&m.lensAmount<.8&&m.pill.alpha==0&&!m.settledForTheme(),"source critical lift and composed platter");
  run(m,250);ok(m.lensAmount>.99&&m.commits==0&&m.surface.sx==DockMotion.SHELL_PRESS_X&&m.surface.sy==DockMotion.SHELL_PRESS_Y,"held optical selection, whole shell compression");
  event(m,MotionEvent.ACTION_MOVE,110);run(m,90);
  ok(m.activeTarget==1&&m.selected==0&&m.commits==0&&m.pulses==1,"one crossing with preview only");
  event(m,MotionEvent.ACTION_MOVE,110);ok(m.pulses==1,"repeated same index stays silent");
  event(m,MotionEvent.ACTION_MOVE,184);run(m,70);
  ok(m.activeTarget==2&&m.commits==0&&m.pulses==2,"second drag crossing");
  event(m,MotionEvent.ACTION_UP,184);ok(m.selected==2&&m.commits==1&&m.committed==2&&m.pulses==2,"single commit, no added pulse after release");
  ok(m.lensAmount>.9,"lift stays at release");settled(m);
  ok(m.lensAmount==0&&m.pill.alpha==1&&m.settledForTheme(),"restored material");
  event(m,MotionEvent.ACTION_DOWN,184);run(m,200);event(m,MotionEvent.ACTION_MOVE,35);
  ok(m.pulses==4&&m.crossings.equals(java.util.Arrays.asList(1,2,1,0)),"fast reverse swipe crosses both discrete tabs in order");
  event(m,MotionEvent.ACTION_CANCEL,35);settled(m);
  ok(m.selected==2&&m.commits==1&&m.pulses==4&&m.pill.alpha==1,"cancel restores selection, no additional feedback");
  event(m,MotionEvent.ACTION_DOWN,110);run(m,300);
  ok(m.lensAmount>.99&&Math.abs(m.lensMotion.position.value-1)<.03&&m.selected==2,"source press travels immediately to touched target");
  event(m,MotionEvent.ACTION_UP,110);settled(m);ok(m.selected==1&&m.commits==2&&m.pulses==4,"direct tap commits once, silent");
  event(m,MotionEvent.ACTION_DOWN,110);event(m,MotionEvent.ACTION_UP,110);settled(m);ok(m.commits==2&&m.pulses==4,"direct current tab silent, no extra commit");
  // A true quick DOWN/UP can occur before the first VSYNC. Both visible
  // shell compression and rebound must still happen; selector travels and overshoots.
  for(int fps:new int[]{30,60,90,120,144}){
   Motion tap=new Motion();event(tap,MotionEvent.ACTION_DOWN,110);event(tap,MotionEvent.ACTION_UP,110);
   float minX=1,minY=1,maxX=1,maxY=1;double peak=0;
   for(int i=0;i<fps*2;i++){
    tap.lensMotion.step(1.0/fps);tap.bodyFeedback.step(1.0/fps);tap.applyLensPose();
    minX=Math.min(minX,tap.surface.sx);minY=Math.min(minY,tap.surface.sy);
    maxX=Math.max(maxX,tap.surface.sx);maxY=Math.max(maxY,tap.surface.sy);
    peak=Math.max(peak,tap.lensMotion.position.value);
   }
   ok(minX<.943f&&minY<.912f&&maxX>1.007f&&maxY>1.010f,"fast tap physically presses and rebounds entire capsule");
   ok(peak>1.012&&peak<1.026&&tap.lensMotion.position.value==1,"approved subtle horizontal overshoot, not jump");
   ok(tap.settledForTheme()&&tap.selected==1&&tap.commits==1&&tap.pulses==0,"no haptic for real click and exact rest");
  }
  Motion timer=new Motion();timer.selected=-1;timer.pill.alpha=0;
  event(timer,MotionEvent.ACTION_DOWN,110);event(timer,MotionEvent.ACTION_UP,110);settled(timer);
  ok(timer.selected==1&&timer.pill.alpha==1,"tap from timer remains visible");
  timer=new Motion();timer.selected=-1;event(timer,MotionEvent.ACTION_DOWN,37);event(timer,MotionEvent.ACTION_MOVE,184);run(timer,200);
  ok(timer.lensAmount>.9&&timer.commits==0,"drag from timer works");
  event(timer,MotionEvent.ACTION_CANCEL,184);settled(timer);ok(timer.selected==-1&&timer.pill.visibility==INVISIBLE,"cancel back to timer");
  ValueAnimator.enabled=false;Motion reduced=new Motion();event(reduced,MotionEvent.ACTION_DOWN,36);
  ok(reduced.lensAmount==1,"no animation when disabled");
  event(reduced,MotionEvent.ACTION_MOVE,184);event(reduced,MotionEvent.ACTION_UP,184);
  ok(reduced.commits==1&&reduced.lensAmount==0&&reduced.pill.alpha==1,"reduced motion settles immediately");
  ValueAnimator.enabled=true;Motion right=new Motion();right.count=1;
  event(right,MotionEvent.ACTION_DOWN,20);run(right,140);ok(right.lensAmount>.7&&right.pill.sx==right.pill.sy&&right.lensMotion.position.value==0,"separate timer round lift, no movement");event(right,MotionEvent.ACTION_UP,20);settled(right);ok(right.lensAmount==0&&right.pulses==0,"timer rests and direct tap is silent");
  event(right,MotionEvent.ACTION_DOWN,20);event(right,MotionEvent.ACTION_MOVE,120);event(right,MotionEvent.ACTION_UP,120);ok(right.pulses==0,"standalone timer has no crossing ticks");
  ok(DragLensMotion.fling(1,12,1,2)==2&&DragLensMotion.fling(1,-12,1,2)==0,"source projected fling limited one cell");
  System.out.println("Actual GlassDock gesture entry + analytic source springs: "+checks+" checks; lift, follow, settle, fling, cancellation, preview, timer, reduced motion passed");
 }
}
