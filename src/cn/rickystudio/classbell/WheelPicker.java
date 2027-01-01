package cn.rickystudio.classbell;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Build;
import android.os.SystemClock;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.animation.DecelerateInterpolator;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

/**
 * Native bounded wheel picker. The centered item is a live draft; this class never saves it.
 * Programmatic updates never emit haptics or user callbacks. Caller persists only on confirmation.
 */
final class WheelPicker extends View {
 interface OnChange { void changed(int index); }
 private final ArrayList<String> items=new ArrayList<>();
 private final TextPaint text=new TextPaint(Paint.ANTI_ALIAS_FLAG);
 private final Paint selection=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Paint gear=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final IntPredicate hapticDriver=this::performHapticFeedback;
 private WheelDetentSound detent;
 private boolean scrollSettle;
 private long scrollFinished=-1;
 private final RectF band=new RectF();
 private final Paint.FontMetrics metrics=new Paint.FontMetrics();
 private final float density;
 private final ViewConfiguration config;
 private boolean dark,reducedMotion,dragging,touching;
 private int fg,muted,chosen=-1,pendingTarget=-1,dataEpoch;
 private double position;
 private float rowHeight=1,downY,lastY,rulerWidth;
 private VelocityTracker velocity;
 private ValueAnimator settle;
 private OnChange listener;
 private CharSequence label="";
 WheelPicker(Context context,boolean dark,int fg,int muted,List<String> values,int selected,OnChange changed){
  super(context);density=getResources().getDisplayMetrics().density;config=ViewConfiguration.get(context);
  this.dark=dark;this.fg=fg;this.muted=muted;listener=changed;
  gear.setStrokeCap(Paint.Cap.ROUND);
  text.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));text.setTextAlign(Paint.Align.CENTER);
  setFocusable(true);setClickable(true);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
  setItems(values,selected);
 }
 private float dp(float value){return value*density;}
 private float requestedText(){return Math.min(30*density,20*getResources().getDisplayMetrics().scaledDensity);}
 void setAccessibilityLabel(CharSequence value){label=value==null?"":value;}
 void setOnChange(OnChange value){listener=value;}
 void setTheme(boolean dark,int fg,int muted){this.dark=dark;this.fg=fg;this.muted=muted;invalidate();}
 void setReducedMotion(boolean value){reducedMotion=value;if(value&&settle!=null){cancelSettle();move(chosen,false);}}
 // The outgoing sheet still draws during the lateral slide, but must
 // not keep ticking or change its draft while another page owns input.
 void freezeForPageTransition(){cancelSettle();releaseVelocity();releaseDetent();scrollFinished=-1;touching=dragging=false;if(chosen>=0)move(chosen,false);}
 int getSelectedIndex(){return chosen;}
 /** Confirming a sheet stops pending inertia and returns its intended settled draft. */
 int finishSelection(){int target=pendingTarget>=0?pendingTarget:chosen;cancelSettle();if(target>=0)move(target,false);return chosen;}
 String getSelectedItem(){return chosen<0?"":items.get(chosen);}
 void setItems(List<String> values,int selected){
  cancelSettle();scrollFinished=-1;dataEpoch++;items.clear();if(values!=null)for(String name:values)items.add(name==null?"":name);
  chosen=WheelMath.index(selected,items.size());position=Math.max(0,chosen);
  invalidate();requestLayout();
 }
 /** Silent assignment used when the caller recreates a sheet or changes the available options. */
 void setSelectedIndex(int index,boolean animate){int target=WheelMath.index(index,items.size());if(target<0)return;settleTo(target,false,animate);}
 @Override public void setEnabled(boolean enabled){
  super.setEnabled(enabled);
  if(!enabled){cancelSettle();scrollFinished=-1;touching=dragging=false;releaseVelocity();releaseDetent();if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);}
  else if(isAttachedToWindow())post(()->{if(isAttachedToWindow())prepareDetent();});
  invalidate();
 }
 @Override protected void onMeasure(int widthMeasureSpec,int heightMeasureSpec){
  float desiredRow=Math.max(dp(44),requestedText()*1.65f);
  int desiredWidth=Math.round(dp(160)),desiredHeight=Math.round(desiredRow*5);
  int width=resolveSize(desiredWidth,widthMeasureSpec),height=resolveSize(desiredHeight,heightMeasureSpec);
  setMeasuredDimension(width,height);
  rowHeight=WheelMath.rowHeight(requestedText(),density,Math.max(1,height-getPaddingTop()-getPaddingBottom()));
  // Measure once during layout, not during a drag. Long directory/ringtone labels
  // keep their original full width; short time labels leave room for a longer ruler.
  float available=Math.max(0,width-getPaddingLeft()-getPaddingRight()),widest=0;
  text.setTextSize(WheelMath.textHeight(requestedText(),rowHeight));
  for(String item:items){
   widest=Math.max(widest,text.measureText(item));
   if(widest>=available-dp(16))break;
  }
  rulerWidth=WheelMath.rulerWidth(available,widest,density);
 }
 private float centerY(){return getPaddingTop()+(getHeight()-getPaddingTop()-getPaddingBottom())/2f;}
 private float centerX(){return getPaddingLeft()+(getWidth()-getPaddingLeft()-getPaddingRight())/2f;}
 @Override protected void onDraw(Canvas canvas){
  super.onDraw(canvas);if(items.isEmpty()||getWidth()<=0||getHeight()<=0)return;
  float cx=centerX(),cy=centerY(),enabledAlpha=isEnabled()?1:.52f;
  float horizontal=Math.max(0,Math.min(dp(4),(getWidth()-getPaddingLeft()-getPaddingRight())*.1f));
  band.set(getPaddingLeft()+horizontal,cy-rowHeight*.48f,getWidth()-getPaddingRight()-horizontal,cy+rowHeight*.48f);
  selection.setColor(dark?0xff35353b:0xffe9e9ef);selection.setAlpha(Math.round(255*enabledAlpha));
  canvas.drawRoundRect(band,dp(13),dp(13),selection);
  int save=canvas.save();canvas.clipRect(getPaddingLeft(),getPaddingTop(),getWidth()-getPaddingRight(),getHeight()-getPaddingBottom());
  float font=WheelMath.textHeight(requestedText(),rowHeight);
  float width=Math.max(0,getWidth()-getPaddingLeft()-getPaddingRight()-dp(16));
  int first=Math.max(0,(int)Math.floor(position-WheelMath.MAX_VISIBLE));
  int last=Math.min(items.size()-1,(int)Math.ceil(position+WheelMath.MAX_VISIBLE));
  for(int i=first;i<=last;i++){
   double d=i-position;if(Math.abs(d)>WheelMath.MAX_VISIBLE)continue;
   float y=cy+(float)WheelMath.projection(d,rowHeight),size=font*(float)WheelMath.scale(d);
   text.setTextSize(size);text.setColor(Math.abs(d)<.55?fg:muted);text.setAlpha(Math.round(255*enabledAlpha*(float)WheelMath.alpha(d)));
   String full=items.get(i);
   // Measure at the exact projected size. Long names still use Android's shaping and truncation.
   String display=text.measureText(full)<=width?full:TextUtils.ellipsize(full,text,width,TextUtils.TruncateAt.END).toString();
   text.getFontMetrics(metrics);canvas.drawText(display,cx,y-(metrics.ascent+metrics.descent)/2,text);
  }
  drawGear(canvas,cy,enabledAlpha);
  canvas.restoreToCount(save);
 }
 private void drawGear(Canvas canvas,float cy,float enabledAlpha){
  if(rulerWidth<dp(3))return;
  boolean moving=dragging||scrollSettle;
  float flash=WheelFeedback.indicatorAlpha(moving,scrollFinished,SystemClock.uptimeMillis(),animateAllowed());
  // Static scale remains clearly visible at rest; only a small brightness accent
  // fades after scrolling. Spatial fade is the same cylindrical one as the text.
  float emphasis=(.86f+.14f*flash)*enabledAlpha;
  float x=getWidth()-getPaddingRight()-dp(1.5f);
  float top=getPaddingTop(),bottom=getHeight()-getPaddingBottom();
  gear.setColor(dark?0xffd2d3d7:0xff47484d);
  gear.setStrokeWidth(dp(1.2f));
  if(items.size()>1){
   double halfHeight=Math.min(cy-top,bottom-cy);
   int first=WheelMath.rulerFirst(position,items.size(),rowHeight,halfHeight);
   int last=WheelMath.rulerLast(position,items.size(),rowHeight,halfHeight);
   // Quarter rows follow the actual visible numbers, not the surrounding
   // viewport or nonexistent choices above 00/below the final option.
   for(int i=first*4;first>=0&&i<=last*4;i++){
    if(rowHeight<dp(24)&&Math.floorMod(i,2)!=0)continue;
    double d=i*.25-position;
    float y=cy+(float)WheelMath.projection(d,rowHeight);
    if(y<top||y>bottom||Math.abs(y-cy)<dp(2.3f))continue;
    boolean major=i%4==0;
    float length=Math.min(rulerWidth,Math.max(dp(2.5f),rulerWidth*(major?.56f:.34f)));
    gear.setAlpha(Math.round(255*emphasis*(float)WheelMath.rulerAlpha(d,major)));
    canvas.drawLine(x-length,y,x,y,gear);
   }
  }
  // Selection is a single horizontal longer graduation, never an arrow.
  gear.setAlpha(Math.round(255*enabledAlpha*(.92f+.08f*flash)));
  gear.setStrokeWidth(dp(1.7f));
  canvas.drawLine(x-rulerWidth,cy,x,cy,gear);
  if(!moving&&flash>0&&animateAllowed())postInvalidateOnAnimation();
 }
 private boolean animateAllowed(){return !reducedMotion&&ValueAnimator.areAnimatorsEnabled();}
 private void move(double to,boolean human){move(to,human,false);}
 private void move(double to,boolean human,boolean scrolling){
  position=WheelMath.position(to,items.size());int target=WheelMath.index(position,items.size());
  if(target!=chosen){
   if(!human){chosen=target;}
   else {
    // Events only at actual midpoint crossings, including intermediate rows in a fast gesture.
    int step=target>chosen?1:-1,epoch=dataEpoch;
    while(chosen!=target&&epoch==dataEpoch){
     chosen+=step;
     WheelFeedback.hapticTick(Build.VERSION.SDK_INT,isHapticFeedbackEnabled()&&isEnabled()&&isShown(),true,
       HapticFeedbackConstants.CLOCK_TICK,HapticFeedbackConstants.SEGMENT_TICK,hapticDriver);
     if(scrolling&&detent!=null)detent.notch(isSoundEffectsEnabled()&&isEnabled()&&isShown()&&hasWindowFocus());
     if(listener!=null)listener.changed(chosen);
    }
    sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SELECTED);
   }
  }
  invalidate();
 }
 private void endScroll(){if(scrollSettle||dragging)scrollFinished=SystemClock.uptimeMillis();scrollSettle=false;}
 private void cancelSettle(){ValueAnimator a=settle;settle=null;pendingTarget=-1;endScroll();if(a!=null)a.cancel();}
 private void settleTo(int target,boolean human,boolean animated){settleTo(target,human,animated,false);}
 private void settleTo(int target,boolean human,boolean animated,boolean scrolling){
  cancelSettle();if(target<0)return;
  if(!animated||!animateAllowed()||Math.abs(target-position)<.001){move(target,human,scrolling);return;}
  ValueAnimator a=ValueAnimator.ofFloat((float)position,target);
  settle=a;pendingTarget=target;scrollSettle=scrolling;a.setDuration(WheelMath.duration(position,target));a.setInterpolator(new DecelerateInterpolator(1.5f));
  a.addUpdateListener(anim->{if(settle==a)move((Float)anim.getAnimatedValue(),human,scrolling);});
  a.addListener(new AnimatorListenerAdapter(){@Override public void onAnimationEnd(Animator animation){if(settle==a){settle=null;pendingTarget=-1;endScroll();move(target,human,scrolling);}}});
  a.start();
 }
 private void releaseVelocity(){if(velocity!=null){velocity.recycle();velocity=null;}}
 @Override public boolean onTouchEvent(MotionEvent event){
  if(!isEnabled()||items.isEmpty())return false;
  final int action=event.getActionMasked();float y=event.getY();
  if(action==MotionEvent.ACTION_DOWN){
   cancelSettle();releaseVelocity();velocity=VelocityTracker.obtain();velocity.addMovement(event);
   downY=lastY=y;dragging=false;touching=true;
   if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(true);return true;
  }
  if(!touching)return false;
  if(velocity!=null)velocity.addMovement(event);
  if(action==MotionEvent.ACTION_MOVE){
   if(!dragging&&Math.abs(y-downY)>config.getScaledTouchSlop()){dragging=true;scrollFinished=-1;lastY=downY;}
   if(dragging){move(WheelMath.drag(position,y-lastY,rowHeight,items.size()),true,true);lastY=y;}
   return true;
  }
  if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
   touching=false;boolean wasDragging=dragging;if(wasDragging)scrollFinished=SystemClock.uptimeMillis();dragging=false;
   int target=chosen;
   if(action==MotionEvent.ACTION_UP){
    if(wasDragging&&velocity!=null&&animateAllowed()){velocity.computeCurrentVelocity(1000);target=WheelMath.fling(position,velocity.getYVelocity(),rowHeight,items.size());}
    else if(!wasDragging){target=WheelMath.tap(position,y-centerY(),rowHeight,items.size());performClick();}
   }
   releaseVelocity();if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);
   settleTo(target,true,true,wasDragging&&action==MotionEvent.ACTION_UP);return true;
  }
  return true;
 }
 @Override public boolean performClick(){super.performClick();return true;}
 private boolean step(int delta){if(!isEnabled()||chosen<0)return false;int target=WheelMath.index(chosen+delta,items.size());if(target==chosen)return false;settleTo(target,true,true);return true;}
 @Override public boolean onKeyDown(int code,KeyEvent event){
  if(code==KeyEvent.KEYCODE_DPAD_UP||code==KeyEvent.KEYCODE_PAGE_UP)return step(-1)||super.onKeyDown(code,event);
  if(code==KeyEvent.KEYCODE_DPAD_DOWN||code==KeyEvent.KEYCODE_PAGE_DOWN)return step(1)||super.onKeyDown(code,event);
  return super.onKeyDown(code,event);
 }
 @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
  super.onInitializeAccessibilityNodeInfo(info);info.setClassName("android.widget.NumberPicker");
  if(!TextUtils.isEmpty(label))info.setContentDescription(label+"，"+getSelectedItem());
  info.setText(chosen<0?"":getSelectedItem());info.setScrollable(items.size()>1);info.setEnabled(isEnabled());
  if(isEnabled()&&chosen>=0){info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT,0,items.size()-1,chosen));
   if(chosen<items.size()-1)info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
   if(chosen>0)info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
  }
 }
 @Override public void onInitializeAccessibilityEvent(AccessibilityEvent e){
  super.onInitializeAccessibilityEvent(e);e.setClassName("android.widget.NumberPicker");e.setItemCount(items.size());
  if(chosen>=0){e.setFromIndex(chosen);e.setToIndex(chosen);e.setCurrentItemIndex(chosen);}
 }
 @Override public boolean performAccessibilityAction(int action,Bundle args){
  if(action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)return step(1);
  if(action==AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)return step(-1);
  return super.performAccessibilityAction(action,args);
 }
 private void prepareDetent(){
  if(detent!=null||!isEnabled()||!isAttachedToWindow()||getWindowVisibility()!=VISIBLE)return;
  detent=new WheelDetentSound(getContext());detent.prepare();
 }
 private void releaseDetent(){WheelDetentSound old=detent;detent=null;if(old!=null)old.release();}
 @Override protected void onAttachedToWindow(){super.onAttachedToWindow();post(()->{if(isAttachedToWindow())prepareDetent();});}
 @Override protected void onWindowVisibilityChanged(int visibility){
  super.onWindowVisibilityChanged(visibility);
  if(visibility==VISIBLE&&isAttachedToWindow())post(()->{if(isAttachedToWindow())prepareDetent();});
  else{releaseDetent();cancelSettle();scrollFinished=-1;touching=dragging=false;releaseVelocity();}
 }
 @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused)post(()->{if(isAttachedToWindow())prepareDetent();});else releaseDetent();}
 @Override protected void onDetachedFromWindow(){cancelSettle();releaseVelocity();releaseDetent();scrollFinished=-1;touching=dragging=false;super.onDetachedFromWindow();}
}
