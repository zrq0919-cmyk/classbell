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
 final Context context;final boolean night,primary;final int fill,panel;
 final float density;
 final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG),rim=new Paint(Paint.ANTI_ALIAS_FLAG),primaryGlint=new Paint(Paint.ANTI_ALIAS_FLAG);
 final Path silhouette=new Path(),primaryRidge=new Path();final RectF rect=new RectF();
 boolean enabled=true;int alpha=255;String materialKey;
 SheetGlass(Context c,boolean night,boolean primary,int fill,int panel){
  context=c.getApplicationContext();this.night=night;this.primary=primary;this.fill=fill;this.panel=panel;
  density=c.getResources().getDisplayMetrics().density;
  rim.setStyle(Paint.Style.STROKE);rim.setStrokeWidth(1.5f*density);
  primaryGlint.setStyle(Paint.Style.STROKE);primaryGlint.setStrokeWidth(1.6f*density);
 }
 @Override protected void onBoundsChange(Rect b){
  rect.set(0,0,b.width(),b.height());materialKey=b.width()+":"+b.height()+":"+density+":"+night+":"+primary+":"+fill+":"+panel;silhouette.rewind();DockSilhouette.add(silhouette,0,0,b.width(),b.height(),1,1,false);
  float h=Math.max(1,b.height());
  int center=primary?fill:DockStyle.layer((fill&0xffffff)|0xe0000000,panel);
  paint.setShader(new LinearGradient(0,0,0,h,new int[]{blend(center,Color.WHITE,night?.05f:.11f),center,blend(center,Color.BLACK,.055f)},null,Shader.TileMode.CLAMP));
  int glint=night?0x32ffffff:0xa0ffffff,end=night?0x20000000:0x40000000;
  if(primary)glint=night?0x20ffffff:0x48ffffff;
  rim.setShader(new LinearGradient(0,0,0,h,new int[]{glint,end,glint},null,Shader.TileMode.CLAMP));
  primaryRidge.rewind();
  if(primary){
   float inset=1.68f*density;
   if(b.width()>inset*2&&h>inset*2){
    DockSilhouette.add(primaryRidge,inset,inset,b.width()-2*inset,h-2*inset,1,1,false);
    int bright=night?0x6bffffff:0x6effffff;
    float reach=Math.min(.45f,6*density/h);
    primaryGlint.setShader(new LinearGradient(0,0,0,h,new int[]{bright,0x00ffffff,0x00ffffff,bright},new float[]{0,reach,1-reach,1},Shader.TileMode.CLAMP));
   }
  }
 }
 static int blend(int a,int b,float k){return Color.rgb(Math.round(Color.red(a)*(1-k)+Color.red(b)*k),Math.round(Color.green(a)*(1-k)+Color.green(b)*k),Math.round(Color.blue(a)*(1-k)+Color.blue(b)*k));}
 @Override public void draw(Canvas canvas){
  if(rect.isEmpty())return;
  int a=(primary||enabled)?alpha:Math.round(alpha*.55f);
  int save=canvas.save();canvas.translate(getBounds().left,getBounds().top);
  boolean drawn=Build.VERSION.SDK_INT>=33&&canvas.isHardwareAccelerated()&&Optics.draw(this,canvas,a);
  if(!drawn){
   paint.setAlpha(a);canvas.drawPath(silhouette,paint);
   int clip=canvas.save();canvas.clipPath(silhouette);
   rim.setAlpha(a);canvas.drawPath(silhouette,rim);
   if(primary&&!primaryRidge.isEmpty()){primaryGlint.setAlpha(a);canvas.drawPath(primaryRidge,primaryGlint);}
   canvas.restoreToCount(clip);
  }
  canvas.restoreToCount(save);
 }
 @Override public boolean isStateful(){return true;}
 @Override protected boolean onStateChange(int[] state){
  boolean next=false;for(int attr:state)if(attr==android.R.attr.state_enabled){next=true;break;}
  if(next==enabled)return false;enabled=next;invalidateSelf();return true;
 }
 @Override public void setAlpha(int a){alpha=a;invalidateSelf();}
 @Override public void setColorFilter(ColorFilter f){paint.setColorFilter(f);rim.setColorFilter(f);primaryGlint.setColorFilter(f);invalidateSelf();}
 @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}

 // API isolation: the fallback never resolves or creates a RuntimeShader.
 static final class Optics {
  // Small bounded process cache. Each cached Paint/Shader has immutable
  // material and geometry and only its Paint alpha varies (Canvas snapshots it).
  private static final LruCache<String,Paint> materials=new LruCache<>(12);
  private static String program;
  private static boolean unavailable;
  static boolean draw(SheetGlass d,Canvas c,int alpha){
   if(unavailable)return false;
   try{
    int w=(int)d.rect.width(),h=(int)d.rect.height();
    String key=d.materialKey;
    Paint p=materials.get(key);
    if(p==null){
     if(program==null)try(java.io.InputStream in=d.context.getResources().openRawResource(cn.rickystudio.classbell.probe.R.raw.prism_split);java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){
      byte[] buf=new byte[4096];for(int n;(n=in.read(buf))>=0;)out.write(buf,0,n);program=out.toString("UTF-8");
     }
     RuntimeShader s=new RuntimeShader(program);
     s.setFloatUniform("single",1f);s.setFloatUniform("size",w,h);s.setFloatUniform("leftWidth",w);
     s.setFloatUniform("leftScale",1f,1f);s.setFloatUniform("rightScale",1f,1f);s.setFloatUniform("density",d.density);
     s.setFloatUniform("tint",Color.red(d.fill)/255f,Color.green(d.fill)/255f,Color.blue(d.fill)/255f,d.primary?1f:.84f);
     s.setFloatUniform("hairline",d.night?0f:.35f);s.setFloatUniform("rim",d.primary?(d.night?.16f:.25f):(d.night?.35f:.60f));
     s.setFloatUniform("contrast",0f);s.setFloatUniform("saturation",1f);s.setFloatUniform("fidelity",1f);s.setFloatUniform("tabWeight",1f);
     Shader card=new LinearGradient(0,0,0,Math.max(1,h),d.panel,d.panel,Shader.TileMode.CLAMP);
     for(String input:new String[]{"source","haze","previousSource","previousHaze"})s.setInputShader(input,card);
     s.setInputShader("dragGlyphs",new LinearGradient(0,0,1,1,Color.TRANSPARENT,Color.TRANSPARENT,Shader.TileMode.CLAMP));
     s.setFloatUniform("dragGlyphReady",0f);s.setFloatUniform("dragLensMix",0f);s.setFloatUniform("dragLensRight",0f);
     p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setShader(s);materials.put(key,p);
    }
    p.setAlpha(alpha);c.drawRect(d.rect,p);return true;
   }catch(RuntimeException|LinkageError|java.io.IOException|OutOfMemoryError e){
    unavailable=true;materials.evictAll();android.util.Log.w("ClassBellStartup","sheet optical material fallback "+e.getClass().getSimpleName());return false;
   }
  }
 }
}
