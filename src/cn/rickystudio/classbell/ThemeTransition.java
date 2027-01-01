package cn.rickystudio.classbell;
import android.app.Dialog;
import android.animation.ValueAnimator;
import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.os.*;
import android.view.*;
/** Translucent, app-owned window covers the old frame while PixelCopy captures the new main window.
 * No SYSTEM_ALERT_WINDOW, no screen recording, no added permission, no snapshot written to disk.
 */
final class ThemeTransition {
 final Main owner;final Handler handler=new Handler(Looper.getMainLooper());
 int epoch,stage;boolean active,applied,oldNight,switchedBars;
 int queuedSegment=-1;
 String pending;Dialog cover;ThemeRevealView view;ValueAnimator animator,prelude;
 ThemeTransition(Main owner){this.owner=owner;}
 boolean barNight(boolean current){return active&&!switchedBars?oldNight:current;}
 interface Result{void value(Bitmap bitmap);}
 boolean current(int token){return active&&epoch==token&&!owner.isFinishing()&&!owner.isDestroyed();}
 Bitmap takeTarget(){
  if(!active)return null;
  Bitmap target=view!=null?view.after:null;
  finishNow(false);
  return target;
 }
 void request(String choice,float x,float y,Bitmap previousTarget){request(choice,x,y,previousTarget,false);}
 void requestFollowSystem(String choice,float x,float y,Bitmap previousTarget){request(choice,x,y,previousTarget,true);}
 private void request(String choice,float x,float y,Bitmap previousTarget,boolean resolveSystem){
  if(!ValueAnimator.areAnimatorsEnabled()||!owner.foreground||owner.frame==null||owner.frame.getWidth()<2||owner.frame.getHeight()<2){
   if(resolveSystem)owner.awaitSystemTheme(()->owner.applyThemeChoice(choice));else owner.applyThemeChoice(choice);return;
  }
  if(!resolveSystem&&owner.themeNight(choice)==owner.night){owner.applyThemeChoice(choice);return;}
  active=true;queuedSegment=-1;applied=false;oldNight=owner.night;switchedBars=false;pending=choice;stage=1;final int token=++epoch;
  owner.dock.setCapturePaused(true);
  timeout(token,1,450);
  Result begin=source->{if(!current(token)||stage!=1)return;if(source==null){finishNow(true);return;}
   stage=2;
   try{showCover(source,x,y);startPrelude(token);timeout(token,2,450);
    afterFrame(view,()->{if(!current(token)||stage!=2)return;stage=3;apply();owner.dock.setCapturePaused(false);
     Runnable ready=()->{if(!current(token)||stage!=3)return;stage=4;owner.dock.clearMaterialListener();owner.dock.setCapturePaused(true);timeout(token,4,500);
      afterFrame(owner.frame,()->{if(!current(token)||stage!=4)return;copyFrame(token,target->{if(!current(token)||stage!=4)return;if(target==null){finishNow(true);return;}stage=5;view.setTarget(target);owner.dock.showOptics(false);animate(token);
       // If a tap arrived while the target glass was pending, reuse only the completed snapshot.
       if(queuedSegment>=0)handler.post(()->{
        if(current(token)&&stage==5&&queuedSegment>=0)selectSegment(queuedSegment);
       });});});
     };
     owner.dock.whenMaterialReady(ready);
     // If capture is permanently blocked/unsupported, show the actual new UI instead of leaving a frozen screen.
     timeout(token,3,650);
    });
   }catch(RuntimeException|LinkageError e){finishNow(true);}
  };
  Result captured=source->{
   if(!current(token)||stage!=1)return;
   if(!resolveSystem){begin.value(source);return;}
   owner.awaitSystemTheme(()->{
    if(!current(token)||stage!=1)return;
    // Same palette: no cover and no rebuilding of any selector in motion.
    if(owner.themeNight(choice)==owner.night||source==null){finishNow(true);return;}
    // The live thumb has traveled while Android resolved AUTO. PixelCopy its
    // current real frame before covering it; reusing the tap frame would visibly
    // jump the thumb backwards. The old manual palette is still painted.
    copyFrame(token,latest->{if(!current(token)||stage!=1)return;if(latest==null){finishNow(true);return;}begin.value(latest);});
   });
  };
  if(previousTarget!=null)captured.value(previousTarget);
  else copyFrame(token,captured);
 }
 void timeout(int token,int step,long ms){handler.postDelayed(()->{if(current(token)&&stage==step)finishNow(true);},ms);}
 void apply(){if(!applied&&pending!=null){applied=true;owner.applyThemeChoice(pending);}}
 void copyFrame(int token,Result result){
  try{
   View frame=owner.frame;int w=frame.getWidth(),h=frame.getHeight();if(w<=0||h<=0){result.value(null);return;}
   float scale=(float)Math.min(1,Math.sqrt(4_000_000d/((double)w*h)));
   Bitmap bitmap=Bitmap.createBitmap(Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)),Bitmap.Config.ARGB_8888);
   int[] location=new int[2];frame.getLocationInWindow(location);Rect bounds=new Rect(location[0],location[1],location[0]+w,location[1]+h);
   PixelCopy.request(owner.getWindow(),bounds,bitmap,code->{if(!current(token))return;result.value(code==PixelCopy.SUCCESS?bitmap:null);},handler);
  }catch(RuntimeException|LinkageError|OutOfMemoryError e){result.value(null);}
 }
 void afterFrame(View v,Runnable action){
  final boolean[] done={false};Runnable once=()->{if(done[0])return;done[0]=true;action.run();};
  if(Build.VERSION.SDK_INT>=29&&v.isHardwareAccelerated()&&v.getViewTreeObserver().isAlive())try{v.getViewTreeObserver().registerFrameCommitCallback(()->handler.post(once));v.invalidate();handler.postDelayed(once,100);return;}catch(RuntimeException ignored){}
  v.postOnAnimation(()->v.postOnAnimation(once));handler.postDelayed(once,100);
 }
 // The cover consumes all other input. Only a tap starting and ending on the
 // same visible appearance segment may interrupt the wave.
 int segmentAt(MotionEvent e){
  ViewGroup labels=owner.themeLabels;
  if(labels==null||!labels.isShown())return -1;
  int[] pos=new int[2];Rect visible=new Rect();
  for(int i=0;i<labels.getChildCount();i++){
   View child=labels.getChildAt(i);
   if(!child.getLocalVisibleRect(visible))continue;
   child.getLocationOnScreen(pos);
   if(visible.contains((int)Math.floor(e.getRawX()-pos[0]),(int)Math.floor(e.getRawY()-pos[1])))return i;
  }
  return -1;
 }
 void selectSegment(int index){
  if(stage==3||stage==4){queuedSegment=index;return;}
  queuedSegment=-1;
  owner.requestTheme(index);
 }
 void showCover(Bitmap source,float x,float y){
  view=new ThemeRevealView(owner,source,x,y,owner.frame.getWidth(),owner.frame.getHeight());
  final int token=epoch;
  GestureDetector taps=new GestureDetector(owner,new GestureDetector.SimpleOnGestureListener(){
   int down;
   @Override public boolean onDown(MotionEvent e){down=segmentAt(e);return true;}
   @Override public boolean onSingleTapUp(MotionEvent e){
    if(current(token)&&down>=0&&down==segmentAt(e)){
     int[] pos=new int[2];owner.frame.getLocationOnScreen(pos);
     owner.themeTouchX=e.getRawX()-pos[0];owner.themeTouchY=e.getRawY()-pos[1];
     selectSegment(down);
    }
    return true;
   }
  });
  taps.setOnDoubleTapListener(null);
  view.setOnTouchListener((v,e)->{taps.onTouchEvent(e);return true;});
  cover=new Dialog(owner,cn.rickystudio.classbell.probe.R.style.ClassBellThemeRevealWindow);cover.requestWindowFeature(Window.FEATURE_NO_TITLE);cover.setContentView(view);cover.setCancelable(false);cover.setCanceledOnTouchOutside(false);
  Window w=cover.getWindow();if(w==null)throw new IllegalStateException("no cover window");
  w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);w.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);w.setDimAmount(0);w.setWindowAnimations(0);w.setStatusBarColor(Color.TRANSPARENT);w.setNavigationBarColor(Color.TRANSPARENT);
  if(Build.VERSION.SDK_INT>=29){w.setStatusBarContrastEnforced(false);w.setNavigationBarContrastEnforced(false);}
  if(Build.VERSION.SDK_INT>=30)w.setDecorFitsSystemWindows(false);else w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
  cover.show();w.setLayout(-1,-1);w.setGravity(Gravity.TOP|Gravity.LEFT);
 }
 // While the real target is being captured, move only the first 10% of the
 // original wave with the immutable old frame in both samplers. No predicted colors.
 void startPrelude(int token){
  if(!ValueAnimator.areAnimatorsEnabled())return;
  prelude=ValueAnimator.ofFloat(0,ThemeWave.PRELUDE_MAX);prelude.setDuration(Math.round(ThemeWave.DURATION_MS*ThemeWave.PRELUDE_MAX));
  prelude.setInterpolator(new android.view.animation.LinearInterpolator());
  prelude.addUpdateListener(a->{if(current(token)&&stage<5)view.setProgress((float)a.getAnimatedValue());});prelude.start();
 }
 void stopPrelude(){if(prelude!=null){prelude.cancel();prelude=null;}}
 void animate(int token){
  if(!ValueAnimator.areAnimatorsEnabled()){finishNow(true);return;}
  stopPrelude();float start=Math.max(0,Math.min(ThemeWave.PRELUDE_MAX,view.progress));int remaining=ThemeWave.remaining(start);
  animator=ValueAnimator.ofFloat(start,1);animator.setDuration(remaining);animator.setInterpolator(new android.view.animation.LinearInterpolator());animator.addUpdateListener(a->{if(!current(token))return;float progress=(float)a.getAnimatedValue();view.setProgress(progress);
   if(!switchedBars&&progress>=.46f){switchedBars=true;owner.edgeBars();}
  });
  animator.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator a){if(!current(token))return;stage=6;timeout(token,6,400);view.setProgress(1);owner.dock.showOptics(true);owner.edgeBars();afterFrame(owner.frame,()->{if(current(token)&&stage==6)finishNow(true);});}});
  float scale=Build.VERSION.SDK_INT>=33?ValueAnimator.getDurationScale():1f;
  animator.start();
  timeout(token,5,Math.round(remaining*Math.max(1f,scale))+450L);
 }
 void finishNow(boolean applyPending){
  if(!active)return;epoch++;active=false;stage=0;stopPrelude();owner.cancelFollowPending();
  if(applyPending&&queuedSegment>=0){
   // On timeout/rotation the last accepted choice still wins, without starting another reveal.
   String last=new String[]{"system","light","dark"}[queuedSegment];
   if(!last.equals(pending)){pending=last;applied=false;}
  }
  queuedSegment=-1;
  if(animator!=null){animator.cancel();animator=null;}
  if(applyPending)try{apply();}catch(RuntimeException ignored){}
  if(owner.dock!=null){owner.dock.clearMaterialListener();owner.dock.showOptics(true);owner.dock.setCapturePaused(false);}
  if(cover!=null)try{cover.dismiss();}catch(RuntimeException ignored){}
  cover=null;view=null;pending=null;owner.edgeBars();owner.queueLaunchThemeSync();
 }
}
