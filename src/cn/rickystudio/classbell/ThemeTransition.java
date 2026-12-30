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
 String pending;Dialog cover;ThemeRevealView view;ValueAnimator animator;
 ThemeTransition(Main owner){this.owner=owner;}
 boolean barNight(boolean current){return active&&!switchedBars?oldNight:current;}
 interface Result{void value(Bitmap bitmap);}
 boolean current(int token){return active&&epoch==token&&!owner.isFinishing()&&!owner.isDestroyed();}
 void request(String choice,float x,float y){
  if(active)finishNow(true);
  if(!ValueAnimator.areAnimatorsEnabled()||!owner.foreground||owner.frame==null||owner.frame.getWidth()<2||owner.frame.getHeight()<2||owner.themeNight(choice)==owner.night){owner.applyThemeChoice(choice);return;}
  active=true;applied=false;oldNight=owner.night;switchedBars=false;pending=choice;stage=1;final int token=++epoch;
  owner.dock.setCapturePaused(true);
  timeout(token,1,450);
  copyFrame(token,source->{if(!current(token)||stage!=1)return;if(source==null){finishNow(true);return;}
   stage=2;
   try{showCover(source,x,y);timeout(token,2,450);
    afterFrame(view,()->{if(!current(token)||stage!=2)return;stage=3;apply();owner.dock.setCapturePaused(false);
     Runnable ready=()->{if(!current(token)||stage!=3)return;stage=4;owner.dock.clearMaterialListener();owner.dock.setCapturePaused(true);timeout(token,4,500);
      afterFrame(owner.frame,()->{if(!current(token)||stage!=4)return;copyFrame(token,target->{if(!current(token)||stage!=4)return;if(target==null){finishNow(true);return;}stage=5;view.setTarget(target);owner.dock.showOptics(false);animate(token);});});
     };
     owner.dock.whenMaterialReady(ready);
     // If capture is permanently blocked/unsupported, show the actual new UI instead of leaving a frozen screen.
     timeout(token,3,650);
    });
   }catch(RuntimeException|LinkageError e){finishNow(true);}
  });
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
 void showCover(Bitmap source,float x,float y){
  view=new ThemeRevealView(owner,source,x,y,owner.frame.getWidth(),owner.frame.getHeight());
  cover=new Dialog(owner,cn.rickystudio.classbell.probe.R.style.ClassBellThemeRevealWindow);cover.requestWindowFeature(Window.FEATURE_NO_TITLE);cover.setContentView(view);cover.setCancelable(false);cover.setCanceledOnTouchOutside(false);
  Window w=cover.getWindow();if(w==null)throw new IllegalStateException("no cover window");
  w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);w.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);w.setDimAmount(0);w.setWindowAnimations(0);w.setStatusBarColor(Color.TRANSPARENT);w.setNavigationBarColor(Color.TRANSPARENT);
  if(Build.VERSION.SDK_INT>=29){w.setStatusBarContrastEnforced(false);w.setNavigationBarContrastEnforced(false);}
  if(Build.VERSION.SDK_INT>=30)w.setDecorFitsSystemWindows(false);else w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
  cover.show();w.setLayout(-1,-1);w.setGravity(Gravity.TOP|Gravity.LEFT);
 }
 void animate(int token){
  if(!ValueAnimator.areAnimatorsEnabled()){finishNow(true);return;}
  animator=ValueAnimator.ofFloat(0,1);animator.setDuration(ThemeWave.DURATION_MS);animator.setInterpolator(new android.view.animation.LinearInterpolator());animator.addUpdateListener(a->{if(!current(token))return;float progress=(float)a.getAnimatedValue();view.setProgress(progress);
   if(!switchedBars&&progress>=.55f){switchedBars=true;owner.edgeBars();}
  });
  animator.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator a){if(!current(token))return;stage=6;view.setProgress(1);owner.dock.showOptics(true);owner.edgeBars();afterFrame(owner.frame,()->{if(current(token)&&stage==6)finishNow(true);});}});
  animator.start();timeout(token,5,ThemeWave.DURATION_MS+450);timeout(token,6,400);
 }
 void finishNow(boolean applyPending){
  if(!active)return;epoch++;active=false;stage=0;
  if(animator!=null){animator.cancel();animator=null;}
  if(applyPending)try{apply();}catch(RuntimeException ignored){}
  if(owner.dock!=null){owner.dock.clearMaterialListener();owner.dock.showOptics(true);owner.dock.setCapturePaused(false);}
  if(cover!=null)try{cover.dismiss();}catch(RuntimeException ignored){}
  cover=null;view=null;pending=null;owner.edgeBars();owner.queueLaunchThemeSync();
 }
}
