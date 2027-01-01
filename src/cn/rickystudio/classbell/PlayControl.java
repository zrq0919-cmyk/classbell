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
 final TimerGlass material;final ControlGlyph glyph;
 int mode;ValueAnimator motion;
 PlayControl(Context context,boolean night,int panel,int initial){
  super(context);setClickable(true);setFocusable(true);
  material=new TimerGlass(context,night,panel);glyph=new ControlGlyph(context,night);
  material.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);glyph.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  addView(material,new LayoutParams(-1,-1));addView(glyph,new LayoutParams(-1,-1));
  mode=initial;settle();describe();
 }
 void describe(){boolean active=ReminderMode.canNotify(mode);setContentDescription(active?"\u5173\u95ed\u6bcf\u65e5\u63d0\u9192":"\u5f00\u59cb\u6bcf\u65e5\u63d0\u9192");setSelected(active);}
 void setMode(int next){
  if(mode==next)return;
  boolean before=ReminderMode.canNotify(mode),active=ReminderMode.canNotify(next);
  mode=next;describe();
  if(before==active)return;
  material.setActive(active);
  animateGlyph(active);
 }
 void cancel(){ValueAnimator old=motion;motion=null;if(old!=null)old.cancel();}
 void settle(){cancel();boolean active=ReminderMode.canNotify(mode);material.setActive(active);glyph.setActive(active);glyph.setScaleX(1);glyph.setScaleY(1);glyph.setAlpha(1);}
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
 @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo i){super.onInitializeAccessibilityNodeInfo(i);i.setClassName("android.widget.Button");i.setCheckable(true);i.setChecked(ReminderMode.canNotify(mode));}
 @Override protected void onDetachedFromWindow(){settle();super.onDetachedFromWindow();}
 static float logicalSize(View v){float pad=SHADOW_PAD*v.getResources().getDisplayMetrics().density;return Math.max(1,Math.min(v.getWidth(),v.getHeight())-2*pad);}
 static final class ControlGlyph extends View {
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final Path triangle=new Path();final boolean night;boolean active;
  ControlGlyph(Context c,boolean dark){super(c);night=dark;p.setColor(DockStyle.actionText(false,night));triangle.moveTo(-10,-16);triangle.lineTo(17,0);triangle.lineTo(-10,16);triangle.close();}
  void setActive(boolean value){if(active!=value){active=value;p.setColor(DockStyle.actionText(active,night));invalidate();}}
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
