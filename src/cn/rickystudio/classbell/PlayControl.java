package cn.rickystudio.classbell;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
/** Two equal circular controls share original raised material. Color is state, not typography. */
final class PlayControl extends View {
 static final int SHADOW_PAD=8;
 final boolean night,stop; int mode=ReminderMode.STOPPED; boolean flash; float intensity; ValueAnimator colorFade;
 final Runnable endFlash=()->{flash=false;updateColor();}; final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); Shader grayHalo,grayBody,activeHalo,activeBody;
 PlayControl(Context context,boolean night,boolean stop){super(context);this.night=night;this.stop=stop;setClickable(true);setFocusable(true);setMode(ReminderMode.STOPPED);}
 void setMode(int next){if(next!=mode||getContentDescription()==null){mode=next;setContentDescription(stop?"停止并归零":mode==ReminderMode.ACTIVE?"暂停每日提醒":mode==ReminderMode.PAUSED?"继续每日提醒":"开启每日提醒");setSelected(!stop&&mode==ReminderMode.ACTIVE);updateColor();}}
 void flashStop(){if(!stop)return;flash=true;removeCallbacks(endFlash);updateColor();postDelayed(endFlash,250);}
 void updateColor(){float target=stop?(isPressed()||flash?1:0):(mode==ReminderMode.ACTIVE?1:0);if(colorFade!=null){colorFade.cancel();colorFade=null;}if(!ValueAnimator.areAnimatorsEnabled()||Math.abs(target-intensity)<.002f){intensity=target;invalidate();return;}colorFade=ValueAnimator.ofFloat(intensity,target);colorFade.setDuration(130);colorFade.addUpdateListener(a->{intensity=(float)a.getAnimatedValue();invalidate();});colorFade.start();}
 @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo i){super.onInitializeAccessibilityNodeInfo(i);i.setClassName("android.widget.Button");}
 float pad(){return SHADOW_PAD*getResources().getDisplayMetrics().density;}
 float logicalSize(int w,int h){return Math.max(1,Math.min(w,h)-2*pad());}
 @Override protected void onSizeChanged(int w,int h,int ow,int oh){float size=logicalSize(w,h),s=size/100f;if(s<=0)return;
  grayHalo=new RadialGradient(w/2f,h/2f+7*s,49*s,new int[]{night?0x66000000:0x42000000,0x18000000,0x00000000},new float[]{0,.75f,1},Shader.TileMode.CLAMP);
  grayBody=new LinearGradient(w/2f-size*.24f,h/2f-size*.38f,w/2f+size*.24f,h/2f+size*.4f,night?new int[]{0xff555555,0xff3b3b3b,0xff5c5c5c}:new int[]{0xff818181,0xff666666,0xff888888},new float[]{0,.6f,1},Shader.TileMode.CLAMP);
  activeHalo=new RadialGradient(w/2f,h/2f+7*s,49*s,stop?new int[]{0x66ef4242,0x22ef4242,0x00ef4242}:new int[]{night?0x6600a6f0:0x4200a6f0,0x2200a6f0,0x0000a6f0},new float[]{0,.75f,1},Shader.TileMode.CLAMP);
  activeBody=new LinearGradient(w/2f-size*.24f,h/2f-size*.38f,w/2f+size*.24f,h/2f+size*.4f,stop?new int[]{0xffef4242,0xffdf3030,0xfff66c6c}:new int[]{DockStyle.ACCENT,0xff0099df,0xff39bff5},new float[]{0,.6f,1},Shader.TileMode.CLAMP);
 }
 @Override protected void drawableStateChanged(){super.drawableStateChanged();if(p!=null){if(stop)updateColor();invalidate();}}
 @Override protected void onDetachedFromWindow(){removeCallbacks(endFlash);if(colorFade!=null)colorFade.cancel();super.onDetachedFromWindow();}
 @Override protected void onDraw(Canvas c){super.onDraw(c);float x=getWidth()/2f,y=getHeight()/2f,s=logicalSize(getWidth(),getHeight())/100f,pad=isPressed()?41:43;
  p.setColor(Color.WHITE);p.setAlpha(255);p.setShader(grayHalo);c.drawCircle(x,y+7*s,49*s,p);p.setShader(grayBody);c.drawCircle(x,y,pad*s,p);
  if(intensity>0){p.setAlpha(Math.round(255*intensity));p.setShader(activeHalo);c.drawCircle(x,y+7*s,49*s,p);p.setShader(activeBody);c.drawCircle(x,y,pad*s,p);}
  p.setShader(null);p.setColor(0x44ffffff);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(s);c.drawCircle(x,y,(pad-.6f)*s,p);p.setStyle(Paint.Style.FILL);p.setColor(0xfff5f5f5);
  if(stop){c.drawRoundRect(x-13*s,y-13*s,x+13*s,y+13*s,3*s,3*s,p);}else if(mode==ReminderMode.ACTIVE){c.drawRoundRect(x-12*s,y-16*s,x-4*s,y+16*s,2*s,2*s,p);c.drawRoundRect(x+4*s,y-16*s,x+12*s,y+16*s,2*s,2*s,p);}else{Path path=new Path();path.moveTo(x-10*s,y-16*s);path.lineTo(x+17*s,y);path.lineTo(x-10*s,y+16*s);path.close();p.setPathEffect(new CornerPathEffect(2*s));c.drawPath(path,p);p.setPathEffect(null);}
 }
}
