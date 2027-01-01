package cn.rickystudio.classbell;

import android.content.Context;
import android.animation.ValueAnimator;
import android.view.animation.DecelerateInterpolator;
import android.graphics.*;
import android.view.View;

/** Original dial renderer, normalized 400×400; cached static face, dynamic needle only. */
final class ClockFace extends View {
 final boolean night; final int fg,muted; final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 final Typeface digitsFont=Typeface.create("sans-serif-medium",0),labelFont=Typeface.create("sans-serif-medium",0);
 final RectF faceRect=new RectF(0,0,400,400); Bitmap face; DialState state; boolean running;
 ValueAnimator transition; boolean transitionPending,animating,hasDrawn; float progress,fromMinute,fromSecond,toMinute,toSecond,lastMinute,lastSecond; long fromSeconds,toSeconds,lastSeconds;
 final Runnable nextTick=()->{if(running&&isShown()&&getWindowVisibility()==VISIBLE)invalidate();}; String shown="",description=""; long formattedSecond=Long.MIN_VALUE; DialState formattedState;
 final int darkAccent=DockStyle.ACCENT;
 final Paint needleMask=new Paint(Paint.ANTI_ALIAS_FLAG);
 final Shader textDepthMask=new RadialGradient(0,0,1,new int[]{0x7affffff,0x7affffff,0x3dffffff,0x00ffffff},new float[]{0,.50f,.76f,1},Shader.TileMode.CLAMP);
 final DialSurface.Base background;
 ClockFace(Context c,boolean night,int fg,int muted,DialSurface.Base background){super(c);this.background=background;this.night=night;this.fg=fg;this.muted=muted;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);needleMask.setShader(textDepthMask);needleMask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));}
 @Override protected void onMeasure(int w,int h){float d=getResources().getDisplayMetrics().density;int width=MeasureSpec.getSize(w);int size=DialGeometry.dial(width,Math.round(DialGeometry.MAX_DIAL*d));setMeasuredDimension(resolveSize(size,w),resolveSize(size,h));}
 void setState(DialState next){
  DialState previous=state;state=next;long now=System.currentTimeMillis();String desc=next.status+"，"+next.digits(now)+(next.detail.isEmpty()?"":"，"+next.detail);
  if(!description.equals(desc)){description=desc;setContentDescription(desc);}
  boolean changed=previous==null||previous.end!=next.end||previous.active!=next.active||!previous.status.equals(next.status)||!previous.idleText.equals(next.idleText)||!previous.detail.equals(next.detail);
  if(transitionPending){transitionPending=false;animateTo(next,now);}else if(changed){if(animating)cancelTransition();invalidate();}
 }
 void prepareTransition(){
  long now=System.currentTimeMillis();fromMinute=hasDrawn?lastMinute:state==null?0:state.minuteAngle(now);fromSecond=hasDrawn?lastSecond:state==null?0:state.angle(now,false);fromSeconds=hasDrawn?lastSeconds:state==null?0:state.remaining(now);cancelTransition();transitionPending=true;
 }
 void cancelTransition(){animating=false;transitionPending=false;if(transition!=null){transition.cancel();transition=null;}}
 void animateTo(DialState target,long now){
  toMinute=target.minuteAngle(now);toSecond=target.angle(now,false);toSeconds=target.remaining(now);
  if(!ReminderMode.shouldAnimateReset(ValueAnimator.areAnimatorsEnabled(),running&&isShown()&&getWindowVisibility()==VISIBLE)||fromSeconds==toSeconds&&fromMinute==toMinute&&fromSecond==toSecond){invalidate();return;}
  animating=true;progress=0;transition=ValueAnimator.ofFloat(0,1);transition.setDuration(430);transition.setInterpolator(new DecelerateInterpolator(1.6f));
  transition.addUpdateListener(a->{progress=(float)a.getAnimatedValue();invalidate();});
  transition.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator a){if(transition==a){animating=false;transition=null;invalidate();}}});transition.start();
 }
 void setRunning(boolean value){running=value;removeCallbacks(nextTick);if(!value)cancelTransition();else invalidate();}
 @Override protected void onDetachedFromWindow(){removeCallbacks(nextTick);cancelTransition();super.onDetachedFromWindow();}
 @Override protected void onSizeChanged(int w,int h,int ow,int oh){super.onSizeChanged(w,h,ow,oh);if(w>0&&h>0)makeFace(Math.min(w,h));}
 void makeFace(int size){
  float edge=DialSurface.outline(getResources().getDisplayMetrics().density,size/400f);
  face=background.get(size,night,edge);
  if(face!=null)return;
  face=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(face);c.scale(size/400f,size/400f);float x=200,y=195,r=174;
  DialSurface.draw(c,p,night,x,y,r,edge);
  p.setStrokeCap(Paint.Cap.ROUND);
  for(int i=0;i<60;i++){
   double a=i*Math.PI/30-Math.PI/2;float sx=(float)Math.cos(a),sy=(float)Math.sin(a);boolean major=i%5==0,quarter=i%15==0;
   p.setColor(major?(night?0xffd4d6df:0xff737c8b):(night?0xff55565d:0xffc2c7d0));p.setStrokeWidth(major?2.5f:1.6f);c.drawLine(x+sx*(quarter?145:major?151:157),y+sy*(quarter?145:major?151:157),x+sx*163,y+sy*163,p);
  }
  p.setTypeface(labelFont);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(16);p.setColor(night?0xffb0b0b0:0xff636363);for(int i=0;i<4;i++){
   double a=i*Math.PI/2-Math.PI/2;float xx=x+(float)Math.cos(a)*130,yy=y+(float)Math.sin(a)*130;p.setTextAlign(Paint.Align.CENTER);c.drawText(i==0?"60":Integer.toString(i*15),xx,yy-(p.ascent()+p.descent())/2,p);
  }
  background.put(face,night,edge);
 }
 // Attenuate only needles behind the original foreground text; the disk itself
 // never changes brightness and no text or pointer positions are moved.
 void fadeNeedleUnderText(Canvas c,String text,float baseline,float size,Typeface font){
  if(text==null||text.isEmpty())return;
  p.setTypeface(font);p.setTextSize(size);float rx=p.measureText(text)/2f+8,ry=Math.max(12,size*.58f+5);
  float center=baseline+(p.ascent()+p.descent())/2f;
  c.save();c.translate(200,center);c.scale(rx,ry);c.drawCircle(0,0,1,needleMask);c.restore();
 }
 @Override protected void onDraw(Canvas c){super.onDraw(c);if(face==null)return;float size=Math.min(getWidth(),getHeight()),scale=size/400f;long now=System.currentTimeMillis();
  c.save();c.translate((getWidth()-size)/2,(getHeight()-size)/2);c.scale(scale,scale);p.setShader(null);p.setColor(Color.WHITE);c.drawBitmap(face,null,faceRect,p);
  if(state!=null){
   int needleLayer=c.saveLayer(30,30,370,360,null);
   // Short neutral minute hand and longer cyan second hand, both from the same actual remaining seconds.
   float minute=animating?ReminderMode.interpolateAngle(fromMinute,toMinute,progress):state.minuteAngle(now);
   c.save();c.rotate(minute,200,195);p.setStrokeCap(Paint.Cap.ROUND);p.setColor(night?0xffbdbdbd:0xff595959);p.setStrokeWidth(6.0f);c.drawLine(200,195,200,112,p);c.restore();
   // Draw the second pointer below digits so the countdown remains readable at 12 o'clock.
   float angle=animating?ReminderMode.interpolateAngle(fromSecond,toSecond,progress):state.angle(now,false);c.save();c.rotate(angle,200,195);int blue=state.active?darkAccent:(night?0xff68727a:0xff9ca8b1);
   p.setStrokeCap(Paint.Cap.ROUND);
   p.setColor(blue);p.setStrokeWidth(3.1f);c.drawLine(200,196,200,49,p);p.setColor(blue);c.drawCircle(200,195,9,p);c.restore();
   // Only format once per wall-clock second (or on a state transition).
   long second=animating?ReminderMode.interpolateSeconds(fromSeconds,toSeconds,progress):state.remaining(now);
   lastSeconds=second;lastMinute=minute;lastSecond=angle;hasDrawn=true;
   if(formattedSecond!=second||formattedState==null||formattedState.end!=state.end||!formattedState.idleText.equals(state.idleText)){shown=DialState.formatSeconds(second);formattedSecond=second;formattedState=state;}
   float digitSize=shown.length()>5?35:47;
   fadeNeedleUnderText(c,state.status,103,16,labelFont);
   fadeNeedleUnderText(c,shown,151,digitSize,digitsFont);
   fadeNeedleUnderText(c,state.detail,256,13,labelFont);
   c.restoreToCount(needleLayer);
   p.setTypeface(labelFont);p.setTextSize(16);p.setTextAlign(Paint.Align.CENTER);p.setColor(state.active?fg:muted);c.drawText(state.status,200,103,p);
   p.setTypeface(digitsFont);p.setTextSize(digitSize);p.setColor(fg);c.drawText(shown,200,151,p);
   p.setTypeface(labelFont);p.setTextSize(13);p.setColor(muted);c.drawText(state.detail,200,256,p);
  }
  c.restore();removeCallbacks(nextTick);if(running&&!animating&&state!=null&&state.moving(now)&&isShown()&&getWindowVisibility()==VISIBLE){postDelayed(nextTick,Math.max(16,1000-now%1000));}
 }
}
