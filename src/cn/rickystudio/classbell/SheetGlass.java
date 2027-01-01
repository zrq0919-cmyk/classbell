package cn.rickystudio.classbell;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.util.LruCache;

/** Same optical capsule as the dock, sampled against the actual solid sheet
 * card. All visible actions of equal geometry/theme reuse immutable uniforms.
 * No view-tree capture, extra live backdrop, timer or RenderEffect. */
final class SheetGlass extends Drawable {
 final Context context;final boolean night,primary,circle;final int fill,panel;
 final float density;
 final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG),rim=new Paint(Paint.ANTI_ALIAS_FLAG),primaryGlint=new Paint(Paint.ANTI_ALIAS_FLAG),circleSide=new Paint(Paint.ANTI_ALIAS_FLAG);
 final Path silhouette=new Path(),primaryRidge=new Path();final RectF rect=new RectF();
 boolean enabled=true,keepMaterialWhenDisabled;int alpha=255;String materialKey;
 SheetGlass(Context c,boolean night,boolean primary,int fill,int panel){this(c,night,primary,fill,panel,false);}
 SheetGlass(Context c,boolean night,boolean primary,int fill,int panel,boolean circle){
  context=c.getApplicationContext();this.night=night;this.primary=primary;this.fill=fill;this.panel=panel;this.circle=circle;
  density=c.getResources().getDisplayMetrics().density;
  rim.setStyle(Paint.Style.STROKE);rim.setStrokeWidth(1.5f*density);
  primaryGlint.setStyle(Paint.Style.STROKE);primaryGlint.setStrokeWidth(1.6f*density);
 }
 @Override protected void onBoundsChange(Rect b){
  rect.set(0,0,b.width(),b.height());materialKey=b.width()+":"+b.height()+":"+density+":"+night+":"+primary+":"+fill+":"+panel+":"+circle;silhouette.rewind();DockSilhouette.add(silhouette,0,0,b.width(),b.height(),1,1,circle);
  float h=Math.max(1,b.height());
  int center=primary?fill:DockStyle.layer((fill&0xffffff)|0xe0000000,panel);
  paint.setShader(new LinearGradient(0,0,0,h,new int[]{blend(center,Color.WHITE,night?.05f:.11f),center,blend(center,Color.BLACK,.055f)},null,Shader.TileMode.CLAMP));
  int glint=night?0x32ffffff:0xa0ffffff,end=night?0x20000000:0x40000000;
  if(primary)glint=night?0x20ffffff:0x48ffffff;
  rim.setShader(new LinearGradient(0,0,0,h,new int[]{glint,end,glint},null,Shader.TileMode.CLAMP));
  if(circle&&!primary){
   circleSide.setStyle(Paint.Style.STROKE);circleSide.setStrokeWidth(.65f*density);
   int side=night?0x30ffffff:0x26000000;
   circleSide.setShader(new LinearGradient(0,0,Math.max(1,b.width()),0,new int[]{side,Color.TRANSPARENT,Color.TRANSPARENT,side},new float[]{0,.34f,.66f,1},Shader.TileMode.CLAMP));
  }
  primaryRidge.rewind();
  if(primary){
   float inset=1.68f*density;
   if(b.width()>inset*2&&h>inset*2){
    DockSilhouette.add(primaryRidge,inset,inset,b.width()-2*inset,h-2*inset,1,1,circle);
    int bright=night?0x6bffffff:0x6effffff;
    float reach=Math.min(.45f,6*density/h);
    primaryGlint.setShader(new LinearGradient(0,0,0,h,new int[]{bright,0x00ffffff,0x00ffffff,bright},new float[]{0,reach,1-reach,1},Shader.TileMode.CLAMP));
   }
  }
 }
 static int blend(int a,int b,float k){return Color.rgb(Math.round(Color.red(a)*(1-k)+Color.red(b)*k),Math.round(Color.green(a)*(1-k)+Color.green(b)*k),Math.round(Color.blue(a)*(1-k)+Color.blue(b)*k));}
 @Override public void draw(Canvas canvas){
  if(rect.isEmpty())return;
  int a=(primary||enabled||keepMaterialWhenDisabled)?alpha:Math.round(alpha*.55f);
  int save=canvas.save();canvas.translate(getBounds().left,getBounds().top);
  boolean drawn=Build.VERSION.SDK_INT>=33&&canvas.isHardwareAccelerated()&&Optics.draw(this,canvas,a);
  if(!drawn){
   paint.setAlpha(a);canvas.drawPath(silhouette,paint);
   int clip=canvas.save();canvas.clipPath(silhouette);
   rim.setAlpha(a);canvas.drawPath(silhouette,rim);
   if(primary&&!primaryRidge.isEmpty()){primaryGlint.setAlpha(a);canvas.drawPath(primaryRidge,primaryGlint);}
   canvas.restoreToCount(clip);
  }
  if(circle&&!primary){circleSide.setAlpha(a);float radius=Math.max(0,Math.min(rect.width(),rect.height())*.5f-.65f*density);canvas.drawCircle(rect.centerX(),rect.centerY(),radius,circleSide);}
  canvas.restoreToCount(save);
 }
 @Override public boolean isStateful(){return true;}
 @Override protected boolean onStateChange(int[] state){
  boolean next=false;for(int attr:state)if(attr==android.R.attr.state_enabled){next=true;break;}
  if(next==enabled)return false;enabled=next;invalidateSelf();return true;
 }
 @Override public void setAlpha(int a){alpha=a;invalidateSelf();}
 @Override public void setColorFilter(ColorFilter f){paint.setColorFilter(f);rim.setColorFilter(f);primaryGlint.setColorFilter(f);circleSide.setColorFilter(f);invalidateSelf();}
 @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}

 // Timer warms its two immutable variants through exactly the same cache
 // and shader constructor as the ordinary sheet action. The pressed icon
 // never needs to compile a new material.
 void prepareAsync(Runnable ready){if(Build.VERSION.SDK_INT>=33&&!rect.isEmpty())Optics.prepareAsync(this,ready);}
 // API isolation: the fallback never resolves or creates a RuntimeShader.
 static final class Optics {
  // Small bounded process cache. Each cached Paint/Shader has immutable
  // material and geometry and only its Paint alpha varies (Canvas snapshots it).
  private static final LruCache<String,Paint> materials=new LruCache<>(12);
  private static final LruCache<String,Boolean> asyncFailures=new LruCache<>(12);
  private static volatile String program;
  private static volatile boolean unavailable;
  private static final java.util.concurrent.ConcurrentHashMap<String,java.util.List<Runnable>> pending=new java.util.concurrent.ConcurrentHashMap<>();
  private static final java.util.concurrent.ExecutorService worker=new java.util.concurrent.ThreadPoolExecutor(0,1,10,java.util.concurrent.TimeUnit.SECONDS,new java.util.concurrent.LinkedBlockingQueue<>());
  static synchronized String source(Context c)throws java.io.IOException{
   if(program==null)try(java.io.InputStream in=c.getResources().openRawResource(cn.rickystudio.classbell.probe.R.raw.prism_split);java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){
    byte[] buf=new byte[4096];for(int n;(n=in.read(buf))>=0;)out.write(buf,0,n);String full=out.toString("UTF-8");
    // single is always 1 or 2 here. The full entry returns dockMaterial(p)
    // immediately for both. Do not link the unreachable moving dock lens
    // into every rounded clip / sheet transition on the render thread.
    int lens=full.indexOf("bool globalLens()");
    program=actionSource(full,lens);
   }return program;
  }
  // A single shell has no tab crossfade, second shell or contrast adjustment.
  // Keep the original uniforms and bindings for compatibility with the full entry.
  static String actionSource(String full,int lens){
   if(lens<=0)return full;
   String material=full.substring(0,lens)
      .replace("single<0.5","false").replace("single>0.5","true")
      .replace("tabWeight<1.0","false").replace("abs(contrast)>0.0","false");
   return material+"half4 main(float2 p){return dockMaterial(p);}";
  }
  static synchronized java.util.List<Runnable> finishPending(String key){return pending.remove(key);}
  static synchronized void prepareAsync(SheetGlass d,Runnable ready){
   if(unavailable)return;String key=d.materialKey;int w=(int)d.rect.width(),h=(int)d.rect.height();
   if(materials.get(key)!=null||asyncFailures.get(key)!=null)return;
   java.util.List<Runnable> listeners=pending.get(key);
   if(listeners!=null){listeners.add(ready);return;}
   listeners=new java.util.ArrayList<>();listeners.add(ready);pending.put(key,listeners);
   try{worker.execute(()->{
    try{if(!unavailable&&materials.get(key)==null){try{android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);}catch(RuntimeException ignored){}materials.put(key,build(d,w,h));}}
    catch(RuntimeException|LinkageError|java.io.IOException|OutOfMemoryError e){asyncFailures.put(key,Boolean.TRUE);}
    finally{java.util.List<Runnable> done=finishPending(key);if(done!=null)for(Runnable callback:done)callback.run();}
   });}catch(RuntimeException|OutOfMemoryError e){pending.remove(key);}
  }
  static Paint build(SheetGlass d,int w,int h)throws java.io.IOException{
     RuntimeShader s=new RuntimeShader(source(d.context));
     s.setFloatUniform("single",d.circle?2f:1f);s.setFloatUniform("size",w,h);s.setFloatUniform("leftWidth",w);
     s.setFloatUniform("leftScale",1f,1f);s.setFloatUniform("rightScale",1f,1f);s.setFloatUniform("density",d.density);
     s.setFloatUniform("tint",Color.red(d.fill)/255f,Color.green(d.fill)/255f,Color.blue(d.fill)/255f,d.primary?1f:.84f);
     s.setFloatUniform("hairline",d.night?0f:.35f);s.setFloatUniform("rim",d.primary?(d.night?.16f:.25f):(d.night?.35f:.60f));
     s.setFloatUniform("contrast",0f);s.setFloatUniform("saturation",1f);s.setFloatUniform("fidelity",1f);s.setFloatUniform("tabWeight",1f);
     Shader card=new LinearGradient(0,0,0,Math.max(1,h),d.panel,d.panel,Shader.TileMode.CLAMP);
     for(String input:new String[]{"source","haze","previousSource","previousHaze"})s.setInputShader(input,card);
     s.setInputShader("dragGlyphs",new LinearGradient(0,0,1,1,Color.TRANSPARENT,Color.TRANSPARENT,Shader.TileMode.CLAMP));
     s.setFloatUniform("dragGlyphReady",0f);s.setFloatUniform("dragLensMix",0f);s.setFloatUniform("dragLensRight",0f);
     Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setShader(s);return p;
  }
  static boolean draw(SheetGlass d,Canvas c,int alpha){
   if(unavailable)return false;
   try{
    int w=(int)d.rect.width(),h=(int)d.rect.height();String key=d.materialKey;
    Paint p=materials.get(key);
    if(p==null){
     if(pending.containsKey(key)||asyncFailures.get(key)!=null)return false;
     p=build(d,w,h);materials.put(key,p);
    }
    p.setAlpha(alpha);c.drawRect(d.rect,p);return true;
   }catch(RuntimeException|LinkageError|java.io.IOException|OutOfMemoryError e){
    unavailable=true;materials.evictAll();android.util.Log.w("ClassBellStartup","sheet optical material fallback "+e.getClass().getSimpleName());Diagnostics.fallback("sheet optical material fallback",e);return false;
   }
  }
 }
}
