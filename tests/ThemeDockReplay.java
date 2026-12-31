package cn.rickystudio.classbell;
import java.util.*;
import java.util.function.Consumer;

/** Android boundaries for replay_theme_dock.py. No Android View/PixelCopy/GPU runs on the host. */
class Platform {
 static class Bitmap {}
 static class View {
  float scale=1,x;
  float getScaleX(){return scale;} float getScaleY(){return scale;}
  float getTranslationX(){return x;}
  int getHeight(){return 800;} int getWidth(){return 390;}
  boolean isLayoutRequested(){return false;}
 }
 static class Dialog {void dismiss(){}}
 static class Looper {static Looper getMainLooper(){return null;}}
 static class Handler {
  List<Runnable> timers=new ArrayList<>(),posted=new ArrayList<>();
  Handler(Looper l){}
  void postDelayed(Runnable r,long t){timers.add(r);}
  void post(Runnable r){posted.add(r);}
  void drain(){while(!posted.isEmpty())posted.remove(0).run();}
 }
 static class Build {static class VERSION {static int SDK_INT=36;}}
 static class ThemeRevealView {
  Bitmap before,after;float progress;
  void setTarget(Bitmap b){after=b;}
  void setProgress(float p){progress=p;}
 }
 static class AnimatorListenerAdapter {public void onAnimationEnd(ValueAnimator a){}}
 static class ValueAnimator {
  static boolean enabled=true;float progress;
  static boolean areAnimatorsEnabled(){return enabled;}
  static float getDurationScale(){return 1;}
  static ValueAnimator ofFloat(float a,float b){return new ValueAnimator();}
  Consumer<ValueAnimator> update;AnimatorListenerAdapter listener;
  void setDuration(int ms){if(ms!=1380)throw new AssertionError("duration");}
  void setInterpolator(Object obj){}
  void addUpdateListener(Consumer<ValueAnimator> r){update=r;}
  void addListener(AnimatorListenerAdapter l){listener=l;}
  Object getAnimatedValue(){return progress;}
  void start(){update.accept(this);}
  void cancel(){listener.onAnimationEnd(this);}
  void end(){progress=1;update.accept(this);listener.onAnimationEnd(this);}
 }
 static class Main {
  boolean foreground=true,night;
  final View frame=new View();final Optics dock=new Optics();
  final ThemeTransition theme=new ThemeTransition(this);
  final List<Runnable> frames=new ArrayList<>();
  final List<Consumer<Bitmap>> copies=new ArrayList<>();
  int changes;
  boolean isFinishing(){return false;} boolean isDestroyed(){return false;}
  boolean themeNight(String key){return key.equals("dark");}
  void applyThemeChoice(String key){changes++;night=themeNight(key);}
  void edgeBars(){} void queueLaunchThemeSync(){}
  void requestTheme(int index){
   String key=new String[]{"system","light","dark"}[index];
   if(key.equals(theme.pending))return;
   Bitmap previous=theme.takeTarget();theme.request(key,100,120,previous);
  }
  void frame(){frames.remove(0).run();}
  void copy(Bitmap b){copies.remove(0).accept(b);}
 }
}
class MaterialFixture extends Platform {
 final TabBackdrop tab=new TabBackdrop();
 final Motion left=new Motion(),right=new Motion();
 final MaterialFixture source=this;
 View currentBody=new View();
 View getChildAt(int i){return currentBody;}
 int revision,requestSerial,requests; boolean held,queued,visible=true;
 Runnable capture,materialListener;
 boolean stable(){return true;}
 void cancelTabCapture(){} void removeCallbacks(Runnable r){}
 void requestBackdrop(){requests++;} void postInvalidateOnAnimation(){}
 void showOptics(boolean show){visible=show;}
}
public class ThemeDockReplay extends Platform {
 static int checks;
 static void check(boolean v){checks++;if(!v)throw new AssertionError("check "+checks);}
 static Main at(int stage,boolean night){
  Main m=new Main();m.night=night;m.requestTheme(night?1:2);
  ThemeTransition t=m.theme;Optics g=m.dock;
  check(t.stage==1&&g.held&&t.active);
  if(stage>=2){m.copy(new Bitmap());check(t.stage==2&&g.held);}
  if(stage>=3){m.frame();check(t.stage==3&&!g.held&&g.materialListener!=null);}
  if(stage>=4){g.notifyMaterial();check(t.stage==4&&g.held&&g.materialListener==null);}
  if(stage>=5){m.frame();m.copy(new Bitmap());check(t.stage==5&&!g.visible&&g.held);}
  if(stage>=6){t.animator.end();check(t.stage==6&&g.visible&&g.held);}
  return m;
 }
 static void clean(Main m){
  ThemeTransition t=m.theme;
  check(!t.active&&t.stage==0&&t.cover==null&&t.view==null&&t.animator==null);
  check(!m.dock.held&&m.dock.visible&&m.dock.materialListener==null&&t.queuedSegment==-1);
 }
 public static void main(String[] args){
  for(boolean night:new boolean[]{false,true}){
   int reverse=night?2:1;
   for(int stage=1;stage<=6;stage++){
    Main m=at(stage,night);ThemeTransition t=m.theme;
    Runnable old=m.dock.materialListener;
    t.finishNow(true);clean(m);int changes=m.changes;
    if(old!=null)old.run();
    for(Runnable r:m.frames)r.run();
    for(Consumer<Bitmap> r:m.copies)r.accept(new Bitmap());
    for(Runnable r:t.handler.timers)r.run();
    t.handler.drain();clean(m);check(m.changes==changes);
   }
   for(int stage=3;stage<=5;stage++){
    Main m=at(stage,night);ThemeTransition t=m.theme;
    int token=t.epoch;
    if(stage<5){
     t.selectSegment(reverse);t.selectSegment(night?1:2);t.selectSegment(reverse);
     check(t.epoch==token&&t.stage==stage);
     if(stage==3)m.dock.notifyMaterial();
     m.frame();m.copy(new Bitmap());
    }
    Bitmap dest=t.view.after;ValueAnimator old=t.animator;
    if(stage==5)t.selectSegment(reverse);else t.handler.drain();
    check(t.epoch>token&&t.stage==2&&t.view.before==dest&&m.copies.isEmpty());
    old.end();check(t.stage==2);
    m.frame();m.dock.notifyMaterial();m.frame();m.copy(new Bitmap());
    t.animator.end();m.frame();clean(m);check(m.night==night);
   }
   for(int stage=3;stage<=4;stage++){
    Main m=at(stage,night);m.theme.selectSegment(reverse);
    for(Runnable r:m.theme.handler.timers)r.run();
    clean(m);check(m.night==night);
   }
   for(int hz:new int[]{60,90,120,144})for(int start=0;start<240;start+=3){
    Main m=at(3,night);Optics g=m.dock;int requests=g.requests;
    Motion shell=(start%2==0?g.left:g.right);
    for(int f=0;f<100;f++){
     float x=Math.min(1,(start+f*1000f/hz)/DockMotion.SHELL_RELEASE_MS);
     shell.surface.scale=DockMotion.SHELL_PRESS_Y+(1-DockMotion.SHELL_PRESS_Y)*DockMotion.shellRelease(x);
     if(x<1)shell.pill.x=shell.cellPitch-1;
     else shell.pill.x=shell.cellPitch;
     g.notifyMaterial();
     if(x==1)break;
     check(m.theme.stage==3&&g.requests==requests);
    }
    check(m.theme.stage==4&&m.frames.size()==1);
    g.notifyMaterial();check(m.frames.size()==1);
    m.frame();m.copy(new Bitmap());m.theme.animator.end();m.frame();clean(m);
   }
   Main fail=at(4,night);fail.frame();fail.copy(null);clean(fail);
   Main early=at(1,night);early.copy(null);clean(early);
   Main disabled=new Main();ValueAnimator.enabled=false;disabled.requestTheme(2);clean(disabled);
   check(disabled.night&&disabled.copies.isEmpty());ValueAnimator.enabled=true;
  }
  System.out.println("Controller replay: "+checks+" assertions, 640 rebound timelines, early/repeated reverse, cancellation at 6 stages, stale callbacks, timeout, copy failure and disabled motion passed");
 }
}
