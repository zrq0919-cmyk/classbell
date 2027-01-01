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
  boolean sameLabels(Data next){
   if(cumulative!=next.cumulative||total/60000!=next.total/60000||elapsed/60000!=next.elapsed/60000
       ||!names.equals(next.names)||!palette.equals(next.palette)||!subjects.keySet().equals(next.subjects.keySet()))return false;
   for(Map.Entry<String,Long> e:subjects.entrySet())if(e.getValue()/60000!=next.subjects.get(e.getKey())/60000)return false;
   return true;
  }
  String title(){return cumulative?"累计上课时长":"今日上课时长";}
 }
 interface Delegate {Data load(boolean cumulative);void changed(Data data);default void selected(boolean cumulative){}}
 static Typeface weight(int value){if(android.os.Build.VERSION.SDK_INT>=28)return Typeface.create(Typeface.DEFAULT,value,false);return Typeface.create(value>=700?"sans-serif":value>=450?"sans-serif-medium":"sans-serif",value>=700?Typeface.BOLD:Typeface.NORMAL);}
 final boolean night;final int fg,muted;final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG); final RectF face=new RectF(32,26,368,362);final Typeface headingFont=weight(600),totalFont=weight(750);
 final RectF diskBounds=new RectF(0,0,400,480);
 String durationText="0 小时 0 分钟";
 final Camera camera=new Camera();final Matrix matrix=new Matrix();Bitmap base,diskBitmap,preparedBitmap;Data shown,prepared,rasterData;Delegate delegate;boolean requested,displayed,swapped;ValueAnimator flip;ChartFlip.Frame motion;
 final DialSurface.Base background;
 UsageChart(Context c,boolean dark,int fg,int muted,DialSurface.Base background){super(c);this.background=background;night=dark;this.fg=fg;this.muted=muted;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);setFocusable(true);setOnClickListener(v->toggle());}
 void bind(boolean cumulative,Delegate d){delegate=d;requested=displayed=cumulative;refresh();}
 void refresh(){if(delegate==null||flip!=null)return;publish(delegate.load(displayed));}
 void publish(Data next){publish(next,null);}
 void publish(Data next,Bitmap ready){if(next==null)return;boolean changed=needsRaster(rasterData,next);
  // Always compare sector drift against the last actual raster, never last second.
  boolean labels=shown==null||!shown.sameLabels(next);
  boolean redraw=ready!=null||changed||diskBitmap==null;
  if(redraw){diskBitmap=ready!=null?ready:renderDisk(next);rasterData=next;}
  shown=next;displayed=next.cumulative;
  if(labels){
   durationText=(next.elapsed/3600000)+" 小时 "+(next.elapsed/60000%60)+" 分钟";
   setContentDescription(next.title()+" "+(next.elapsed/3600000)+"小时"+(next.elapsed/60000%60)+"分钟，点击切换"+(displayed?"今日":"累计")+"统计");
   delegate.changed(next);
  }
  if(redraw||labels)invalidate();
 }
 static boolean needsRaster(Data old,Data next){if(old==null||!old.palette.equals(next.palette)||!old.subjects.keySet().equals(next.subjects.keySet())||((old.elapsed==0)!=(next.elapsed==0)))return true;if(old.elapsed==0)return false;for(String id:next.subjects.keySet()){double delta=next.subjects.get(id)/(double)next.elapsed-old.subjects.get(id)/(double)old.elapsed;if(Math.abs(delta)>.00025)return true;}return false;}
 void toggle(){if(delegate==null)return;requested=!requested;delegate.selected(requested);if(flip==null)begin();}
 void begin(){
  if(requested==displayed||delegate==null)return;
  prepared=delegate.load(requested);if(prepared==null){requested=displayed;delegate.selected(displayed);return;}
  if(!ValueAnimator.areAnimatorsEnabled()){publish(prepared);prepared=null;return;}
  preparedBitmap=renderDisk(prepared);
  if(preparedBitmap!=null)preparedBitmap.prepareToDraw();
  swapped=false;ValueAnimator a=ValueAnimator.ofInt(0,(int)ChartFlip.DURATION);flip=a;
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
 @Override protected void onSizeChanged(int w,int h,int ow,int oh){int size=Math.max(1,Math.min(840,Math.min(w,Math.round(h/1.2f))));
  float drawnSize=Math.max(1,Math.min(w,Math.round(h/1.2f)));
  float edge=DialSurface.outline(getResources().getDisplayMetrics().density,drawnSize/400f);
  base=background.get(size,night,edge);
  if(base==null){base=makeBase(size,night,edge);background.put(base,night,edge);}
  diskBitmap=renderDisk(shown);rasterData=shown;if(prepared!=null)preparedBitmap=renderDisk(prepared);
 }
 // No View, live statistics or shared Paint on the worker.
 static Bitmap makeBase(int size,boolean night,float edge){
  Bitmap result=Bitmap.createBitmap(size,Math.round(size*1.2f),Bitmap.Config.ARGB_8888);
  Canvas c=new Canvas(result);c.scale(size/400f,size/400f);
  Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
  DialSurface.draw(c,brush,night,200,194,170,edge);
  return result;
 }
 static int mix(int a,int b,float t){return Color.rgb(Math.round(Color.red(a)*(1-t)+Color.red(b)*t),Math.round(Color.green(a)*(1-t)+Color.green(b)*t),Math.round(Color.blue(a)*(1-t)+Color.blue(b)*t));}
 private Bitmap renderDisk(Data data){
  if(base==null)return null;if(data==null||data.elapsed<=0)return base;
  Bitmap raster=Bitmap.createBitmap(base.getWidth(),base.getHeight(),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(raster);c.scale(base.getWidth()/400f,base.getWidth()/400f);
  brush.setShader(null);brush.setColor(Color.WHITE);c.drawBitmap(base,null,diskBounds,brush);
  float start=-90;List<Float> boundaries=new ArrayList<>();
  for(Map.Entry<String,Long> entry:data.subjects.entrySet()){if(entry.getValue()<=0)continue;float sweep=360f*entry.getValue()/data.elapsed;int col=data.palette.getOrDefault(entry.getKey(),SubjectPalette.UNASSIGNED);boundaries.add(start);
   brush.setShader(new RadialGradient(178,132,280,new int[]{mix(col,Color.WHITE,.10f),col,mix(col,Color.BLACK,.13f)},new float[]{0,.5f,1},Shader.TileMode.CLAMP));c.drawArc(face,start,sweep,true,brush);start+=sweep;}
  brush.setShader(null);
  // Fine radial separators clarify adjacent similar hues while maintaining the solid disk.
  if(boundaries.size()>1){brush.setColor(night?0x80302e34:0x9cffffff);brush.setStrokeWidth(1.3f);for(float a:boundaries){double r=Math.toRadians(a);c.drawLine(200,194,200+168*(float)Math.cos(r),194+168*(float)Math.sin(r),brush);}}
  DialSurface.shadeSectors(c,brush,night,200,194,168);return raster;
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
  brush.setShader(null);brush.setColor(Color.WHITE);if(f==null||Math.abs(f.yaw)<88.5f)c.drawBitmap(diskBitmap==null?base:diskBitmap,null,diskBounds,brush);
  if(f!=null&&Math.abs(f.yaw)<88.5f&&f.shine>.005){brush.setShader(new LinearGradient(42,10,350,388,new int[]{0x00ffffff,((int)(255*f.shine))<<24|0xffffff,0x00ffffff},new float[]{0,.38f,1},Shader.TileMode.CLAMP));c.drawCircle(200,194,168,brush);brush.setShader(null);}
  c.restore();
  brush.setTypeface(headingFont);brush.setTextAlign(Paint.Align.CENTER);brush.setTextSize(DialGeometry.HEADING_SIZE);brush.setColor(muted);c.drawText(shown==null?"今日上课时长":shown.title(),200,DialGeometry.CHART_HEADING_Y,brush);
  brush.setTypeface(totalFont);brush.setTextSize(DialGeometry.VALUE_SIZE);brush.setColor(fg);String text=durationText;float span=brush.measureText(text);if(span>366)brush.setTextSize(DialGeometry.VALUE_SIZE*366/span);c.drawText(text,200,DialGeometry.CHART_VALUE_Y,brush);c.restore();
 }
}
