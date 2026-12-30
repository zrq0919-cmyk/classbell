package cn.rickystudio.classbell;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.*;
/** Actual subject proportion sectors over a gently beveled clock-like disk. Nothing is invented at zero. */
final class UsageChart extends View {
 final boolean night;final int fg,muted;final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG); final RectF face=new RectF(30,24,370,364);final Typeface regular=Typeface.create("sans-serif-medium",0);long elapsed=-1;Bitmap base;final Map<String,Long> subjects=new TreeMap<>();
 UsageChart(Context c,boolean dark,int fg,int muted){super(c);night=dark;this.fg=fg;this.muted=muted;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);}

 void setSubjects(Map<String,Long> data){if(subjects.equals(data)&&elapsed>=0)return;subjects.clear();subjects.putAll(data);elapsed=0;for(long ms:subjects.values())elapsed+=Math.max(0,ms);setContentDescription("今日学习时长 "+(elapsed/3600000)+"小时"+(elapsed/60000%60)+"分钟");invalidate();}
 @Override protected void onMeasure(int w,int h){float d=getResources().getDisplayMetrics().density;int width=MeasureSpec.getSize(w),size=Math.min(width,Math.round(420*d));setMeasuredDimension(resolveSize(width,w),resolveSize(Math.round(size*1.20f),h));}
 @Override protected void onSizeChanged(int w,int h,int ow,int oh){int size=Math.max(1,Math.min(w,Math.round(h/1.2f)));base=Bitmap.createBitmap(size,Math.round(size*1.2f),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(base);c.scale(size/400f,size/400f);
  brush.setShader(new RadialGradient(200,206,195,new int[]{night?0x9b000000:0x34434f65,night?0x70000000:0x20434f65,0x00000000},new float[]{0,.80f,1},Shader.TileMode.CLAMP));c.drawCircle(200,206,195,brush);
  brush.setShader(new LinearGradient(57,24,320,370,night?new int[]{0xff505158,0xff222328,0xff42434a}:new int[]{0xfffdfdff,0xffb7becb,0xffe4e7ec},new float[]{0,.5f,1},Shader.TileMode.CLAMP));c.drawCircle(200,194,170,brush);
  brush.setShader(new RadialGradient(175,130,280,night?new int[]{0xff2e3035,0xff222329,0xff15161b}:new int[]{0xfffcfcff,0xffeef0f4,0xffc5ccd5},new float[]{0,.56f,1},Shader.TileMode.CLAMP));c.drawCircle(200,194,168,brush);brush.setShader(null);

 }
 static int mix(int a,int b,float t){return Color.rgb(Math.round(Color.red(a)*(1-t)+Color.red(b)*t),Math.round(Color.green(a)*(1-t)+Color.green(b)*t),Math.round(Color.blue(a)*(1-t)+Color.blue(b)*t));}
 @Override protected void onDraw(Canvas c){if(base==null)return;int size=Math.min(getWidth(),Math.round(getHeight()/1.2f));float scale=size/400f;c.save();c.translate((getWidth()-size)/2f,0);c.scale(scale,scale);brush.setShader(null);brush.setColor(Color.WHITE);c.drawBitmap(base,null,new RectF(0,0,400,480),brush);
  if(elapsed>0){Map<String,Integer> palette=SubjectPalette.assign(subjects.keySet());float start=-90;for(Map.Entry<String,Long> entry:subjects.entrySet()){float sweep=360f*entry.getValue()/elapsed;int col=palette.get(entry.getKey());brush.setShader(new LinearGradient(78,54,330,360,new int[]{mix(col,Color.WHITE,.14f),col,mix(col,Color.BLACK,.16f)},new float[]{0,.4f,1},Shader.TileMode.CLAMP));c.drawArc(new RectF(32,26,368,362),start,sweep,true,brush);start+=sweep;}brush.setShader(null);brush.setShader(new RadialGradient(133,65,280,new int[]{0x38ffffff,0x0affffff,0x00ffffff},null,Shader.TileMode.CLAMP));c.drawCircle(200,194,168,brush);brush.setShader(null);}
  brush.setTypeface(regular);brush.setTextAlign(Paint.Align.CENTER);brush.setTextSize(18);brush.setColor(muted);c.drawText("今日学习时长",200,403,brush);
  brush.setTextSize(36);brush.setColor(fg);long ms=Math.max(0,elapsed);c.drawText((ms/3600000)+" 小时 "+(ms/60000%60)+" 分钟",200,449,brush);c.restore();
 }
}
