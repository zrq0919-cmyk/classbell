package cn.rickystudio.classbell;
import java.util.function.Consumer;

class DragLensPlatform {
 static final int VISIBLE=0,INVISIBLE=4;
 static class MotionEvent {
  static final int ACTION_DOWN=0,ACTION_UP=1,ACTION_MOVE=2,ACTION_CANCEL=3;
  final int kind;final float x,y;
  MotionEvent(int k,float x,float y){kind=k;this.x=x;this.y=y;}
  int getActionMasked(){return kind;}float getX(){return x;}float getY(){return y;}
 }
 static class ViewConfiguration{
  static ViewConfiguration get(Object c){return new ViewConfiguration();}
  int getScaledTouchSlop(){return 6;}
 }
 interface Curve{float at(float t);}
 static class View {
  float sx=1,sy=1,alpha=1,x;int visibility=VISIBLE;
  void setScaleX(float v){sx=v;}void setScaleY(float v){sy=v;}void setAlpha(float a){alpha=a;}
  void setTranslationX(float v){x=v;}void setVisibility(int v){visibility=v;}
  float getScaleX(){return sx;}float getScaleY(){return sy;}float getTranslationX(){return x;}
  Animator animate(){return new Animator(this);}
 }
 static class Animator{
  final View v;Runnable run=()->{};
  Animator(View v){this.v=v;}void cancel(){}
  Animator translationX(float f){v.x=f;return this;}Animator scaleX(float f){v.sx=f;return this;}
  Animator scaleY(float f){v.sy=f;return this;}
  Animator setDuration(int ms){return this;}Animator setInterpolator(Curve c){return this;}
  Animator setUpdateListener(Consumer<ValueAnimator> c){run=()->c.accept(null);return this;}
  void start(){run.run();}
 }
 static class ValueAnimator{
  static boolean enabled=true;static ValueAnimator active;
  final float from,to;float value;Curve curve;Consumer<ValueAnimator> callback;
  static boolean areAnimatorsEnabled(){return enabled;}
  static ValueAnimator ofFloat(float a,float b){return new ValueAnimator(a,b);}
  ValueAnimator(float a,float b){from=a;to=b;}
  void setDuration(int ms){}
  void setInterpolator(Curve c){curve=c;}
  void addUpdateListener(Consumer<ValueAnimator> c){callback=c;}
  Object getAnimatedValue(){return value;}
  void start(){active=this;step(0);}
  void cancel(){if(active==this)active=null;}
  void step(float t){value=from+(to-from)*curve.at(t);callback.accept(this);if(t>=1&&active==this)active=null;}
  static void tick(float t){if(active!=null)active.step(t);}
 }
 Runnable pending;
 void postDelayed(Runnable r,long delay){pending=r;}
 void removeCallbacks(Runnable r){if(pending==r)pending=null;}
 boolean onTouchEvent(MotionEvent e){return false;}
}
public final class DragLensReplay extends DragLensPlatform {
 static int checks=0;static void ok(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static void event(Motion m,int k,float x){ok(m.onTouchEvent(new MotionEvent(k,x,25)),"consumed");}
 static void end(){ValueAnimator.tick(1f);}
 public static void main(String[]args){
  for(int i=0;i<=1000;i++){
   float t=i/1000f,a=DragLensMotion.lift(t);
   ok(a>=0&&a<=1&&DragLensMotion.scaleX(a)>=1&&DragLensMotion.scaleX(a)<=1.24f,"bounded lift");
  }
  Motion m=new Motion();
  event(m,MotionEvent.ACTION_DOWN,36);ValueAnimator.tick(.5f);
  ok(m.lensAmount>0&&m.lensAmount<1&&m.pill.alpha==1-m.lensAmount&&!m.settledForTheme(),"press crossfade");
  end();ok(m.lensAmount==1&&m.pill.alpha==0,"raised clear selection");
  event(m,MotionEvent.ACTION_MOVE,110);ok(m.visual==1&&m.selected==0&&m.commits==0,"preview only");
  event(m,MotionEvent.ACTION_MOVE,184);ok(m.visual==2&&m.commits==0,"continuous drag");
  event(m,MotionEvent.ACTION_UP,184);ok(m.selected==2&&m.commits==1&&m.committed==2,"single commit after release");
  ValueAnimator.tick(.4f);ok(m.lensAmount>0&&m.lensAmount<1,"reverse fade");end();
  ok(m.lensAmount==0&&m.pill.alpha==1&&m.visual==2&&m.settledForTheme(),"restored material");
  event(m,MotionEvent.ACTION_DOWN,184);end();event(m,MotionEvent.ACTION_MOVE,35);
  event(m,MotionEvent.ACTION_CANCEL,35);end();
  ok(m.selected==2&&m.commits==1&&m.visual==2&&m.pill.alpha==1,"cancel restores selection");
  event(m,MotionEvent.ACTION_DOWN,110);ok(m.pending!=null,"hold on inactive target delayed");
  m.pending.run();end();ok(m.lensAmount==1&&m.selected==2&&m.visual==2,"long press retains selection");
  event(m,MotionEvent.ACTION_UP,110);end();ok(m.selected==1&&m.commits==2,"release commits once");
  Motion timer=new Motion();timer.selected=-1;timer.pill.alpha=0;
  event(timer,MotionEvent.ACTION_DOWN,110);event(timer,MotionEvent.ACTION_UP,110);
  ok(timer.selected==1&&timer.pill.alpha==1,"tap from detached timer selector visible");
  timer=new Motion();timer.selected=-1;
  event(timer,MotionEvent.ACTION_DOWN,37);event(timer,MotionEvent.ACTION_MOVE,184);end();
  ok(timer.lensAmount==1&&timer.commits==0,"drag from timer works before commit");
  event(timer,MotionEvent.ACTION_CANCEL,184);end();ok(timer.selected==-1&&timer.pill.alpha==0,"cancel back to timer");
  ValueAnimator.enabled=false;Motion reduced=new Motion();
  event(reduced,MotionEvent.ACTION_DOWN,36);ok(reduced.lensAmount==1,"no delayed animation when disabled");
  event(reduced,MotionEvent.ACTION_MOVE,184);event(reduced,MotionEvent.ACTION_UP,184);
  ok(reduced.commits==1&&reduced.lensAmount==0&&reduced.pill.alpha==1,"reduced-motion settles immediately");
  ValueAnimator.enabled=true;Motion right=new Motion();right.count=1;
  event(right,MotionEvent.ACTION_DOWN,20);event(right,MotionEvent.ACTION_UP,20);ok(right.lensAmount==0,"separate timer unchanged");
  System.out.println("Actual GlassDock gesture entry host replay: "+checks+" checks; press, drag, cancel, release, preview, timer and reduced motion passed");
 }
}
