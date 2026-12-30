package cn.rickystudio.classbell;
import android.content.Context;
import android.graphics.*;
import android.view.View;
/** Single real sector over a gently beveled clock-like disk. Nothing is invented at zero. */
final class UsageChart extends View {
 final boolean night;final int fg,muted;final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG); final RectF face=new RectF(30,24,370,364);final Typeface regular=Typeface.create("sans-serif-medium",0);long elapsed=-1;Bitmap base;Shader fill;
 UsageChart(Context c,boolean dark,int fg,int muted){super(c);night=dark;this.fg=fg;this.muted=muted;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);}
 void setElapsed(long value){long sec=Math.max(0,value)/1000;if(elapsed/1000==sec&&elapsed>=0)return;elapsed=value;setContentDescription("今日使用时长 "+(value/3600000)+"小时"+(value/60000%60)+"分钟");invalidate();}
 @Override protected void onMeasure(int w,int h){float d=getResources().getDisplayMetrics().density;int width=MeasureSpec.getSize(w),size=Math.min(width,Math.round(420*d));setMeasuredDimension(resolveSize(width,w),resolveSize(Math.round(size*1.20f),h));}
 @Override protected void onSizeChanged(int w,int h,int ow,int oh){int size=Math.max(1,Math.min(w,Math.round(h/1.2f)));base=Bitmap.createBitmap(size,Math.round(size*1.2f),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(base);c.scale(size/400f,size/400f);
  brush.setShader(new RadialGradient(200,206,195,new int[]{night?0x9b000000:0x34434f65,night?0x70000000:0x20434f65,0x00000000},new float[]{0,.80f,1},Shader.TileMode.CLAMP));c.drawCircle(200,206,195,brush);
  brush.setShader(new LinearGradient(57,24,320,370,night?new int[]{0xff505158,0xff222328,0xff42434a}:new int[]{0xfffdfdff,0xffb7becb,0xffe4e7ec},new float[]{0,.5f,1},Shader.TileMode.CLAMP));c.drawCircle(200,194,170,brush);
  brush.setShader(new RadialGradient(175,130,280,night?new int[]{0xff2e3035,0xff222329,0xff15161b}:new int[]{0xfffcfcff,0xffeef0f4,0xffc5ccd5},new float[]{0,.56f,1},Shader.TileMode.CLAMP));c.drawCircle(200,194,168,brush);brush.setShader(null);
  fill=new LinearGradient(78,54,330,360,new int[]{0xff31b9ef,DockStyle.ACCENT,0xff0087c9},new float[]{0,.4f,1},Shader.TileMode.CLAMP);
 }
 @Override protected void onDraw(Canvas c){if(base==null)return;int size=Math.min(getWidth(),Math.round(getHeight()/1.2f));float scale=size/400f;c.save();c.translate((getWidth()-size)/2f,0);c.scale(scale,scale);brush.setShader(null);brush.setColor(Color.WHITE);c.drawBitmap(base,null,new RectF(0,0,400,480),brush);
  if(elapsed>0){brush.setShader(fill);c.drawArc(new RectF(32,26,368,362),-90,UsageLedger.sweep(elapsed),true,brush);brush.setShader(null);}
  brush.setTypeface(regular);brush.setTextAlign(Paint.Align.CENTER);brush.setTextSize(18);brush.setColor(muted);c.drawText("今日使用时长",200,403,brush);
  brush.setTextSize(36);brush.setColor(fg);long ms=Math.max(0,elapsed);c.drawText((ms/3600000)+" 小时 "+(ms/60000%60)+" 分钟",200,449,brush);c.restore();
 }
}
