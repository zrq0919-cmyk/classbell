package cn.rickystudio.classbell;
import android.content.Context;
import android.graphics.*;
import android.os.Build;
import android.view.View;

/** Reuses the genuine split-dock circular material against the known page
 * background. No scene capture and no second live image: the circle is a
 * small retained layer; only its tint changes when reminder state changes. */
final class TimerGlass extends View {
 final boolean night;final int panel,gray,blue=DockStyle.ACCENT;final float density;
 final Paint base=new Paint(Paint.ANTI_ALIAS_FLAG),rim=new Paint(Paint.ANTI_ALIAS_FLAG);
 Shader grayFill,blueFill,edge;float diameter,x,y;boolean active;
 TimerGlass(Context c,boolean dark){super(c);night=dark;panel=LaunchTheme.color(night);gray=night?0xff45454b:0xff777780;density=getResources().getDisplayMetrics().density;
  // Separate material layer is untouched by the icon's property animation.
  setLayerType(View.LAYER_TYPE_HARDWARE,null);
 }
 void setActive(boolean value){if(active!=value){active=value;invalidate();}}
 @Override protected void onAttachedToWindow(){super.onAttachedToWindow();if(Build.VERSION.SDK_INT>=33)Optics.prepare(this);}
 @Override protected void onSizeChanged(int w,int h,int ow,int oh){
  diameter=Math.max(1,Math.round(PlayControl.logicalSize(this)*.86f));x=(w-diameter)/2;y=(h-diameter)/2;
  grayFill=new LinearGradient(0,y,0,y+diameter,SheetGlass.blend(gray,Color.WHITE,.04f),gray,Shader.TileMode.CLAMP);
  blueFill=new LinearGradient(0,y,0,y+diameter,SheetGlass.blend(blue,Color.WHITE,.04f),blue,Shader.TileMode.CLAMP);
  int pole=night?0x54ffffff:0x9affffff,side=night?0x58000000:0x65000000;
  edge=new SweepGradient(x+diameter/2,y+diameter/2,new int[]{side,pole,side,pole,side},new float[]{0,.25f,.5f,.75f,1});
 }
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);if(diameter<=0)return;int fill=active?blue:gray;
  if(Build.VERSION.SDK_INT>=33&&c.isHardwareAccelerated()&&Optics.draw(this,c,fill))return;
  float r=diameter/2,cx=x+r,cy=y+r;
  base.setShader(active?blueFill:grayFill);c.drawCircle(cx,cy,r,base);base.setShader(null);
  rim.setStyle(Paint.Style.STROKE);rim.setStrokeWidth(Math.min(r,1.3f*density));rim.setShader(edge);c.drawCircle(cx,cy,r-rim.getStrokeWidth()/2,rim);rim.setShader(null);
 }
 static final class Optics {
  private static volatile RuntimeShader prepared;private static volatile boolean unavailable;private static boolean preparing;
  private static java.lang.ref.WeakReference<TimerGlass> waiting=new java.lang.ref.WeakReference<>(null);
  private static Paint paint;private static float lastSize=Float.NaN,lastDensity;private static boolean lastNight;private static int lastFill,lastPanel;
  // Source/compilation may be prepared off-thread. All mutable uniform
  // updates and Canvas draws occur on the single UI thread.
  static synchronized void prepare(TimerGlass view){
   waiting=new java.lang.ref.WeakReference<>(view);
   if(prepared!=null||unavailable||preparing)return;
   preparing=true;Context context=view.getContext().getApplicationContext();
   try{Thread worker=new Thread(()->{
    try{try{android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);}catch(RuntimeException ignored){}
     try(java.io.InputStream in=context.getResources().openRawResource(cn.rickystudio.classbell.probe.R.raw.prism_split);java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){
      byte[] buf=new byte[4096];for(int n;(n=in.read(buf))>=0;)out.write(buf,0,n);prepared=new RuntimeShader(out.toString("UTF-8"));
     }
    }catch(RuntimeException|LinkageError|java.io.IOException|OutOfMemoryError e){unavailable=true;}
    TimerGlass v; synchronized(Optics.class){v=waiting.get();waiting.clear();}if(v!=null)v.postInvalidate();
   },"ClassBell-timer-material");worker.start();}catch(RuntimeException|OutOfMemoryError e){unavailable=true;}
  }
  static boolean draw(TimerGlass d,Canvas c,int fill){
   RuntimeShader s=prepared;if(s==null||unavailable)return false;
   try{
    if(paint==null){paint=new Paint(Paint.ANTI_ALIAS_FLAG);paint.setShader(s);lastSize=Float.NaN;lastFill=lastPanel=0;
     s.setFloatUniform("single",0f);s.setFloatUniform("leftScale",1f,1f);s.setFloatUniform("rightScale",1f,1f);s.setFloatUniform("contrast",0f);s.setFloatUniform("fidelity",1f);s.setFloatUniform("saturation",1f);s.setFloatUniform("tabWeight",1f);s.setFloatUniform("dragLensMix",0f);s.setFloatUniform("dragGlyphReady",0f);s.setFloatUniform("dragLensRight",0f);
     s.setInputShader("dragGlyphs",new LinearGradient(0,0,1,1,Color.TRANSPARENT,Color.TRANSPARENT,Shader.TileMode.CLAMP));
    }
    if(lastSize!=d.diameter||lastDensity!=d.density||lastNight!=d.night){
     // Draw only the right circle, never the fictitious left shell.
     s.setFloatUniform("size",2*d.diameter,d.diameter);s.setFloatUniform("leftWidth",d.diameter);s.setFloatUniform("density",d.density);s.setFloatUniform("hairline",d.night?0f:.35f);s.setFloatUniform("rim",d.night?.35f:.60f);
     lastSize=d.diameter;lastDensity=d.density;lastNight=d.night;
    }
    if(lastPanel!=d.panel){
     Shader background=new LinearGradient(0,0,0,1,d.panel,d.panel,Shader.TileMode.CLAMP);
     for(String key:new String[]{"source","haze","previousSource","previousHaze"})s.setInputShader(key,background);
     lastPanel=d.panel;
    }
    if(lastFill!=fill){s.setFloatUniform("tint",Color.red(fill)/255f,Color.green(fill)/255f,Color.blue(fill)/255f,1f);lastFill=fill;}
    int save=c.save();try{c.translate(d.x-d.diameter,d.y);c.drawRect(d.diameter,0,2*d.diameter,d.diameter,paint);}finally{c.restoreToCount(save);}return true;
   }catch(RuntimeException|LinkageError|OutOfMemoryError e){unavailable=true;prepared=null;paint=null;return false;}
  }
 }
}
