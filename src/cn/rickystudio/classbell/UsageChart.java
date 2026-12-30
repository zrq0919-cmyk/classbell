package cn.rickystudio.classbell;
import android.animation.*;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.view.animation.LinearInterpolator;
import java.util.*;
/** One physical chart face; the other dataset is prepared before a single perspective turn. */
final class UsageChart extends View {
 static final class Data {
  final boolean cumulative;final Map<String,Long> subjects;final Map<String,Integer> palette;final Map<String,String> names;final long total,elapsed;
  Data(boolean cumulative,Map<String,Long> subjects,Map<String,Integer> palette,Map<String,String> names,long total){
   this.cumulative=cumulative;this.subjects=new TreeMap<>(subjects);this.palette=new HashMap<>(palette);this.names=new HashMap<>(names);this.total=total;
   long sum=0;for(long ms:subjects.values())if(ms>0)sum=sum>Long.MAX_VALUE-ms?Long.MAX_VALUE:sum+ms;elapsed=sum;
  }
  String title(){return cumulative?"累计学习时长":"今日学习时长";}
 }
 interface Delegate {Data load(boolean cumulative);void changed(Data data);}
 final boolean night;final int fg,muted;final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG); final RectF face=new RectF(32,26,368,362);final Typeface regular=Typeface.create("sans-serif-medium",0);
 final Camera camera=new Camera();final Matrix matrix=new Matrix();Bitmap base,diskBitmap,preparedBitmap;Data shown,prepared,rasterData;Delegate delegate;boolean requested,displayed,swapped;ValueAnimator flip;ChartFlip.Frame motion;
 UsageChart(Context c,boolean dark,int fg,int muted){super(c);night=dark;this.fg=fg;this.muted=muted;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);setFocusable(true);setOnClickListener(v->toggle());}
 void bind(boolean cumulative,Delegate d){delegate=d;requested=displayed=cumulative;refresh();}
 void refresh(){if(delegate==null||flip!=null)return;publish(delegate.load(displayed));}
 void publish(Data next){publish(next,null);}
 void publish(Data next,Bitmap ready){if(next==null)return;boolean changed=needsRaster(rasterData,next);
  if(ready!=null){diskBitmap=ready;rasterData=next;}else if(changed||diskBitmap==null){diskBitmap=renderDisk(next);rasterData=next;}shown=next;displayed=next.cumulative;setContentDescription(next.title()+" "+(next.elapsed/3600000)+"小时"+(next.elapsed/60000%60)+"分钟，点击切换"+(displayed?"今日":"累计")+"统计");delegate.changed(next);invalidate();}
 static boolean needsRaster(Data old,Data next){if(old==null||!old.palette.equals(next.palette)||!old.subjects.keySet().equals(next.subjects.keySet())||((old.elapsed==0)!=(next.elapsed==0)))return true;if(old.elapsed==0)return false;for(String id:next.subjects.keySet()){double delta=next.subjects.get(id)/(double)next.elapsed-old.subjects.get(id)/(double)old.elapsed;if(Math.abs(delta)>.00025)return true;}return false;}
 void toggle(){if(delegate==null)return;requested=!requested;if(flip==null)begin();}
 void begin(){
  if(requested==displayed||delegate==null)return;
  prepared=delegate.load(requested);if(prepared==null){requested=displayed;return;}
  if(!ValueAnimator.areAnimatorsEnabled()){publish(prepared);prepared=null;return;}
  preparedBitmap=renderDisk(prepared);swapped=false;ValueAnimator a=ValueAnimator.ofInt(0,(int)ChartFlip.DURATION);flip=a;
  a.setDuration(ChartFlip.DURATION);a.setInterpolator(new LinearInterpolator());
  a.addUpdateListener(v->{if(flip!=a)return;motion=ChartFlip.at((Integer)v.getAnimatedValue());if(motion.back&&!swapped){swapped=true;publish(prepared,preparedBitmap);}invalidate();});
  a.addListener(new AnimatorListenerAdapter(){@Override public void onAnimationEnd(Animator done){
   if(flip!=a)return;if(!swapped)publish(prepared,preparedBitmap);
   flip=null;motion=null;prepared=null;preparedBitmap=null;invalidate();
   if(requested!=displayed)post(()->{if(flip==null&&isAttachedToWindow())begin();});
  }});a.start();
 }
 /** Commit the last requested face on host rotation/pause, without leaving an edge-on view. */
 void finishFlip(){ValueAnimator a=flip;flip=null;if(a!=null)a.cancel();motion=null;prepared=null;preparedBitmap=null;if(delegate!=null&&requested!=displayed)publish(delegate.load(requested));invalidate();}
 @Override protected void onDetachedFromWindow(){ValueAnimator a=flip;flip=null;if(a!=null)a.cancel();prepared=null;preparedBitmap=null;motion=null;requested=displayed;super.onDetachedFromWindow();}
 @Override protected void onMeasure(int w,int h){float d=getResources().getDisplayMetrics().density;int width=MeasureSpec.getSize(w),size=Math.min(width,Math.round(420*d));setMeasuredDimension(resolveSize(width,w),resolveSize(Math.round(size*1.20f),h));}
 @Override protected void onSizeChanged(int w,int h,int ow,int oh){int size=Math.max(1,Math.min(840,Math.min(w,Math.round(h/1.2f))));base=Bitmap.createBitmap(size,Math.round(size*1.2f),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(base);c.scale(size/400f,size/400f);
  brush.setShader(new RadialGradient(200,206,195,new int[]{night?0x9b000000:0x34434f65,night?0x70000000:0x20434f65,0x00000000},new float[]{0,.80f,1},Shader.TileMode.CLAMP));c.drawCircle(200,206,195,brush);
  brush.setShader(new LinearGradient(57,24,320,370,night?new int[]{0xff505158,0xff222328,0xff42434a}:new int[]{0xfffdfdff,0xffb7becb,0xffe4e7ec},new float[]{0,.5f,1},Shader.TileMode.CLAMP));c.drawCircle(200,194,170,brush);
  brush.setShader(new RadialGradient(175,130,280,night?new int[]{0xff2e3035,0xff222329,0xff15161b}:new int[]{0xfffcfcff,0xffeef0f4,0xffc5ccd5},new float[]{0,.56f,1},Shader.TileMode.CLAMP));c.drawCircle(200,194,168,brush);brush.setShader(null);diskBitmap=renderDisk(shown);rasterData=shown;if(prepared!=null)preparedBitmap=renderDisk(prepared);
 }
 static int mix(int a,int b,float t){return Color.rgb(Math.round(Color.red(a)*(1-t)+Color.red(b)*t),Math.round(Color.green(a)*(1-t)+Color.green(b)*t),Math.round(Color.blue(a)*(1-t)+Color.blue(b)*t));}
 private Bitmap renderDisk(Data data){
  if(base==null)return null;if(data==null||data.elapsed<=0)return base;
  Bitmap raster=Bitmap.createBitmap(base.getWidth(),base.getHeight(),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(raster);c.scale(base.getWidth()/400f,base.getWidth()/400f);
  brush.setShader(null);brush.setColor(Color.WHITE);c.drawBitmap(base,null,new RectF(0,0,400,480),brush);
  float start=-90;List<Float> boundaries=new ArrayList<>();
  for(Map.Entry<String,Long> entry:data.subjects.entrySet()){if(entry.getValue()<=0)continue;float sweep=360f*entry.getValue()/data.elapsed;int col=data.palette.getOrDefault(entry.getKey(),SubjectPalette.UNASSIGNED);boundaries.add(start);
   brush.setShader(new LinearGradient(78,54,330,360,new int[]{mix(col,Color.WHITE,.08f),col,mix(col,Color.BLACK,.11f)},new float[]{0,.4f,1},Shader.TileMode.CLAMP));c.drawArc(face,start,sweep,true,brush);start+=sweep;}
  brush.setShader(null);
  // Fine radial separators clarify adjacent similar hues while maintaining the solid disk.
  if(boundaries.size()>1){brush.setColor(night?0x80302e34:0x9cffffff);brush.setStrokeWidth(1.3f);for(float a:boundaries){double r=Math.toRadians(a);c.drawLine(200,194,200+168*(float)Math.cos(r),194+168*(float)Math.sin(r),brush);}}
  brush.setShader(new RadialGradient(133,65,280,new int[]{0x30ffffff,0x08ffffff,0x00ffffff},null,Shader.TileMode.CLAMP));c.drawCircle(200,194,168,brush);brush.setShader(null);return raster;
 }
 @Override protected void onDraw(Canvas c){
  if(base==null)return;int size=Math.min(getWidth(),Math.round(getHeight()/1.2f));float scale=size/400f;c.save();c.translate((getWidth()-size)/2f,0);c.scale(scale,scale);
  c.save();
  ChartFlip.Frame f=motion;
  if(f!=null){
   // Thick silver rim at the exact edge, physically centred; face remains single and legible after half turn.
   float rim=8*f.edge;
   if(rim>.1f){
    brush.setShader(new LinearGradient(200-rim/2,0,200+rim/2,0,night?new int[]{0xff24262d,0xff868991,0xff393b44}:new int[]{0xffa4aab5,0xfff0f3f8,0xffa8afb9},null,Shader.TileMode.CLAMP));
    c.drawRoundRect(200-rim/2,194-170*f.scale,200+rim/2,194+170*f.scale,Math.max(1,rim/2),Math.max(1,rim/2),brush);brush.setShader(null);
   }
   camera.save();camera.setLocation(0,0,-16);camera.rotateY(f.yaw);camera.getMatrix(matrix);camera.restore();matrix.preTranslate(-200,-194);matrix.postTranslate(200,194);
   c.concat(matrix);c.scale(f.scale,f.scale,200,194);
  }
  brush.setShader(null);brush.setColor(Color.WHITE);if(f==null||Math.abs(f.yaw)<88.5f)c.drawBitmap(diskBitmap==null?base:diskBitmap,null,new RectF(0,0,400,480),brush);
  if(f!=null&&Math.abs(f.yaw)<88.5f&&f.shine>.005){brush.setShader(new LinearGradient(42,10,350,388,new int[]{0x00ffffff,((int)(255*f.shine))<<24|0xffffff,0x00ffffff},new float[]{0,.38f,1},Shader.TileMode.CLAMP));c.drawCircle(200,194,168,brush);brush.setShader(null);}
  c.restore();
  brush.setTypeface(regular);brush.setTextAlign(Paint.Align.CENTER);brush.setTextSize(18);brush.setColor(muted);c.drawText(shown==null?"今日学习时长":shown.title(),200,403,brush);
  brush.setTextSize(36);brush.setColor(fg);long ms=shown==null?0:shown.elapsed;String text=(ms/3600000)+" 小时 "+(ms/60000%60)+" 分钟";float span=brush.measureText(text);if(span>366)brush.setTextSize(36*366/span);c.drawText(text,200,449,brush);c.restore();
 }
}
