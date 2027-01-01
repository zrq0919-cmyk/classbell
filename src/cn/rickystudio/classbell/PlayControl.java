package cn.rickystudio.classbell;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.FrameLayout;

/** One reminder toggle; a cached glass surface and an independent elastic glyph. */
final class PlayControl extends FrameLayout {
 static final int SHADOW_PAD=8;
 final TimerGlass material;final ControlGlyph glyph;final FrameLayout body;
 final DockMotion.ShellFeedback bodyFeedback=new DockMotion.ShellFeedback();
 boolean bodyPosted,pointerArmed,skipTouchClick;long bodyAt;
 final Runnable bodyFrame=this::advanceBody,clearTouchClick=()->skipTouchClick=false;
 int mode;ValueAnimator motion;
 PlayControl(Context context,boolean night,int panel,int initial){
  super(context);setClickable(true);setFocusable(true);
  body=new FrameLayout(context);body.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  material=new TimerGlass(context,night,panel);glyph=new ControlGlyph(context);
  material.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);glyph.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  body.addView(material,new LayoutParams(-1,-1));body.addView(glyph,new LayoutParams(-1,-1));addView(body,new LayoutParams(-1,-1));
  mode=initial;settle();describe();
 }
 void describe(){boolean active=ReminderMode.canNotify(mode);setContentDescription(active?"\u5173\u95ed\u6bcf\u65e5\u63d0\u9192":"\u5f00\u59cb\u6bcf\u65e5\u63d0\u9192");setSelected(active);}
 void setMode(int next){
  if(mode==next)return;
  boolean before=ReminderMode.canNotify(mode),active=ReminderMode.canNotify(next);
  mode=next;describe();
  if(before==active)return;
  animateGlyph(active);
 }
 void cancel(){ValueAnimator old=motion;motion=null;if(old!=null)old.cancel();}
 void settle(){cancel();boolean active=ReminderMode.canNotify(mode);glyph.setActive(active);glyph.setScaleX(1);glyph.setScaleY(1);glyph.setAlpha(1);}
 void animateGlyph(boolean active){
  cancel();
  if(!isShown()||!ValueAnimator.areAnimatorsEnabled()){settle();return;}
  // Rapid reversal begins with the currently presented glyph/pose; no stale callback can replace it.
  float scale=glyph.getScaleX(),alpha=glyph.getAlpha();
  ValueAnimator anim=ValueAnimator.ofFloat(0,1);motion=anim;anim.setDuration(DialGeometry.ICON_MOTION_MS);anim.setInterpolator(new android.view.animation.LinearInterpolator());
  anim.addUpdateListener(a->{if(motion!=a)return;float t=(float)a.getAnimatedValue();
   if(t>=DialGeometry.ICON_SWAP)glyph.setActive(active);
   float v=DialGeometry.iconScale(scale,t);glyph.setScaleX(v);glyph.setScaleY(v);glyph.setAlpha(DialGeometry.iconAlpha(alpha,t));
  });
  anim.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator a){if(motion==a){motion=null;glyph.setActive(active);glyph.setScaleX(1);glyph.setScaleY(1);glyph.setAlpha(1);}}});anim.start();
 }
 // The same accepted dock shell spring drives a fixed-hit-area inner body.
 // The cached material and glyph travel together; only the glyph has its
 // independent state-change morph. No material or layout work per frame.
 void applyBody(){body.setScaleX(bodyFeedback.x);body.setScaleY(bodyFeedback.y);}
 void scheduleBody(){if(!bodyPosted){bodyPosted=true;postOnAnimation(bodyFrame);}}
 void resetBody(){removeCallbacks(bodyFrame);bodyPosted=false;bodyAt=0;bodyFeedback.reset();applyBody();}
 boolean bodyAnimated(){return DockMotion.enabled(ValueAnimator.areAnimatorsEnabled(),isShown());}
 void pressBody(){
  if(!bodyAnimated()){resetBody();return;}
  if(bodyFeedback.held)return;
  bodyFeedback.press();bodyFeedback.step(.010);applyBody();bodyAt=System.nanoTime();scheduleBody();
 }
 void releaseBody(){
  if(!bodyAnimated()){resetBody();return;}
  bodyFeedback.release();if(bodyFeedback.animating()){if(bodyAt==0)bodyAt=System.nanoTime();scheduleBody();}
 }
 void advanceBody(){
  bodyPosted=false;if(!bodyAnimated()){resetBody();return;}
  long now=System.nanoTime();double dt=bodyAt==0?1.0/60:Math.max(.001,Math.min(.10,(now-bodyAt)/1e9));bodyAt=now;
  bodyFeedback.step(dt);applyBody();
  if(bodyFeedback.animating())scheduleBody();else bodyAt=0;
 }
 @Override public boolean onTouchEvent(MotionEvent event){
  if(!isEnabled())return super.onTouchEvent(event);
  int action=event.getActionMasked();
  if(action==MotionEvent.ACTION_DOWN){
   removeCallbacks(clearTouchClick);skipTouchClick=false;pointerArmed=true;pressBody();
  }else if(action==MotionEvent.ACTION_MOVE&&pointerArmed){
   int slop=ViewConfiguration.get(getContext()).getScaledTouchSlop();
   if(event.getX()<-slop||event.getX()>getWidth()+slop||event.getY()<-slop||event.getY()>getHeight()+slop){pointerArmed=false;releaseBody();}
  }else if(action==MotionEvent.ACTION_UP){
   skipTouchClick=pointerArmed;pointerArmed=false;releaseBody();
  }else if(action==MotionEvent.ACTION_CANCEL){
   pointerArmed=false;skipTouchClick=false;removeCallbacks(clearTouchClick);releaseBody();
  }
  // Preserve platform click/scroll/accessibility behavior. View may post its
  // performClick callback on the next traversal, so clear only after super.
  boolean handled=super.onTouchEvent(event);
  if(action==MotionEvent.ACTION_UP&&skipTouchClick&&!post(clearTouchClick))skipTouchClick=false;
  return handled;
 }
 @Override public boolean performClick(){
  boolean fromTouch=skipTouchClick;skipTouchClick=false;removeCallbacks(clearTouchClick);
  // Keyboard and accessibility clicks have no MotionEvent DOWN. Give them
  // exactly one complete physical press/rebound without changing the action.
  if(!fromTouch&&isEnabled()){pressBody();releaseBody();}
  return super.performClick();
 }
 @Override public void setEnabled(boolean enabled){super.setEnabled(enabled);if(!enabled&&body!=null){pointerArmed=skipTouchClick=false;removeCallbacks(clearTouchClick);resetBody();}}
 @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(body!=null&&visibility!=VISIBLE){pointerArmed=skipTouchClick=false;removeCallbacks(clearTouchClick);resetBody();}}
 @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo i){super.onInitializeAccessibilityNodeInfo(i);i.setClassName("android.widget.Button");i.setCheckable(true);i.setChecked(ReminderMode.canNotify(mode));}
 @Override protected void onDetachedFromWindow(){pointerArmed=skipTouchClick=false;removeCallbacks(clearTouchClick);resetBody();settle();super.onDetachedFromWindow();}
 static float logicalSize(View v){float pad=SHADOW_PAD*v.getResources().getDisplayMetrics().density;return Math.max(1,Math.min(v.getWidth(),v.getHeight())-2*pad);}
 static final class ControlGlyph extends View {
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final Path triangle=new Path();boolean active;
  ControlGlyph(Context c){super(c);p.setColor(DockStyle.ON_ACCENT);triangle.moveTo(-10,-16);triangle.lineTo(17,0);triangle.lineTo(-10,16);triangle.close();}
  void setActive(boolean value){if(active!=value){active=value;invalidate();}}
  @Override protected void onDraw(Canvas c){
   super.onDraw(c);float s=logicalSize(this)/100f;
   int save=c.save();c.translate(getWidth()/2f,getHeight()/2f);c.scale(s,s);
   if(active){c.drawRoundRect(-13,-13,13,13,3,3,p);}
   else{p.setPathEffect(ROUND);c.drawPath(triangle,p);p.setPathEffect(null);}
   c.restoreToCount(save);
  }
  private static final PathEffect ROUND=new CornerPathEffect(2);
 }
}
