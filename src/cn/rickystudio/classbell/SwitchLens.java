package cn.rickystudio.classbell;
import android.graphics.*;
import android.os.Build;

/** Transient local refraction of the known card and solid track. No screen capture.
 * Lens shape/negative refraction/dispersion adapted from chen08209/prism_ui (GPL-3.0),
 * c661c8040033daac613f12e8bedae0f4d061e69f: lib/lens_content.dart:31-58,
 * lib/liquid_glass.dart:280-294 and shaders/liquid_glass.frag:438-486.
 * The tiny shader compiles only on the first animated interaction, not page entry. */
final class SwitchLens {
 private boolean readyForGesture;
 private static java.lang.ref.WeakReference<SwitchLens> active=new java.lang.ref.WeakReference<>(null);
 void acquire(){if(owns())return;active=new java.lang.ref.WeakReference<>(this);readyForGesture=Build.VERSION.SDK_INT>=33&&Optics.ready();prepareAsync();}
 static void prepareAsync(){if(Build.VERSION.SDK_INT>=33)Optics.prepareAsync();}
 boolean owns(){return active.get()==this;}
 void release(){if(owns())active.clear();}
 static void clearActive(){active.clear();}
 private final Paint fallback=new Paint(Paint.ANTI_ALIAS_FLAG);
 void draw(Canvas canvas,float cx,float cy,float w,float h,float tx,float ty,float tw,float th,int card,int track,float density,float amount){
  if(amount<=.001f||w<=0||h<=0||!owns())return;
  if(readyForGesture&&Build.VERSION.SDK_INT>=33&&canvas.isHardwareAccelerated()&&Optics.draw(canvas,cx,cy,w,h,tx,ty,tw,th,card,track,density,amount))return;
  float r=Math.min(w,h)/2f;
  fallback.setStyle(Paint.Style.FILL);fallback.setColor((Math.round(255-170*amount)<<24)|0x00ffffff);canvas.drawRoundRect(cx-w/2,cy-h/2,cx+w/2,cy+h/2,r,r,fallback);
  fallback.setStyle(Paint.Style.STROKE);fallback.setStrokeWidth(Math.max(1,density));fallback.setColor((Math.round(170*amount)<<24)|0x00ffffff);canvas.drawRoundRect(cx-w/2,cy-h/2,cx+w/2,cy+h/2,r,r,fallback);fallback.setStyle(Paint.Style.FILL);
 }
 static final class Optics {
  private static volatile RuntimeShader prepared;private static Paint paint;private static final float[] pair=new float[2],rgba=new float[4];private static int lastCard,lastTrack;private static float lastTX=Float.NaN,lastTY,lastTW,lastTH,lastDensity=Float.NaN;private static volatile boolean unavailable;private static boolean preparing;
  private static float lastCX,lastCY,lastW,lastH,lastAmount;
  static boolean ready(){return prepared!=null&&!unavailable;}
  // Compilation has no View/Canvas dependency. A single worker creates the object,
  // then volatile publication transfers exclusive ownership to the UI draw path.
  static synchronized void prepareAsync(){
   if(prepared!=null||preparing||unavailable)return;preparing=true;
   try{Thread worker=new Thread(()->{try{try{android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);}catch(RuntimeException ignored){}prepared=new RuntimeShader(PROGRAM);}catch(RuntimeException|LinkageError|OutOfMemoryError ignored){unavailable=true;}},"ClassBell-switch-material");worker.start();}catch(RuntimeException|OutOfMemoryError ignored){unavailable=true;}
  }
  private static final String PROGRAM=
   "uniform float2 lc; uniform float2 ls; uniform float2 tc; uniform float2 ts;"+
   "uniform float4 card; uniform float4 track; uniform float density; uniform float lift;"+
   "float2 radial(float2 p,float2 s){float x=max(0.,s.x-s.y);p.x-=clamp(p.x,-x,x);return p;}"+
   "float scene(float2 p,float blur){float edge=.65+blur;float d=length(radial(p-tc,ts))-ts.y;return 1.-smoothstep(-edge,edge,d);}"+

   "half4 main(float2 p){float2 q=radial(p-lc,ls);float radius=ls.y;float len=length(q);float d=len-radius;"+
   "float a=1.-smoothstep(-.65,.65,d);if(a<=.001)return half4(0.);"+
   "float2 n=q/max(.001,len);float edge=clamp(1.+d/max(1.,radius*.69),0.,1.);"+
   "float inset=max(-d,0.);float bevel=max(.001,min(density*5.5,radius*.5));float shift=density*4.3*smoothstep(0.,bevel,inset)*(1.-smoothstep(bevel,radius,inset))*lift;float2 pos=p+n*shift;"+
   "float dispersion=density*3.25*(.6+.4*abs(n.y)*max(0.,1.-inset/(density*7.)))*(1.-smoothstep(density*7.,density*10.,inset))*lift;float blur=density*1.5*edge*edge*lift;float centre=scene(pos,blur);"+
   "float3 mixA=float3(mix(centre,scene(pos+n.yx*dispersion,blur),.70),centre,mix(centre,scene(pos-n.yx*dispersion,blur),.70));float3 c=mix(card.rgb,track.rgb,mixA);"+
   "float rim=edge*edge;rim*=rim;float ny=abs(n.y);float hi=ny*ny*ny*rim;"+
   "float dark=1.-step(.4,card.r);c=min(float3(1.),c*(1.+dark*.33*lift)+hi*mix(.60,.30,dark)*lift);"+
   "c*=1.-.045*abs(n.x)*exp(-inset/(density*3.))*lift;c=mix(c,float3(1.),1.-lift);"+
   "return half4(c*a,a);}";
  static void color(RuntimeShader shader,String name,int c){rgba[0]=Color.red(c)/255f;rgba[1]=Color.green(c)/255f;rgba[2]=Color.blue(c)/255f;rgba[3]=1f;shader.setFloatUniform(name,rgba);}
  static void vector(RuntimeShader shader,String name,float x,float y){pair[0]=x;pair[1]=y;shader.setFloatUniform(name,pair);}
  static boolean draw(Canvas c,float cx,float cy,float w,float h,float tx,float ty,float tw,float th,int card,int track,float density,float amount){
   RuntimeShader shader=prepared;if(shader==null||unavailable)return false;
   try{
    if(paint==null){paint=new Paint(Paint.ANTI_ALIAS_FLAG);paint.setShader(shader);lastTX=lastCX=lastW=lastAmount=Float.NaN;lastDensity=Float.NaN;lastCard=lastTrack=0;}
    if(cx!=lastCX||cy!=lastCY){vector(shader,"lc",cx,cy);lastCX=cx;lastCY=cy;}
    if(w!=lastW||h!=lastH){vector(shader,"ls",w/2,h/2);lastW=w;lastH=h;}
    if(tx!=lastTX||ty!=lastTY||tw!=lastTW||th!=lastTH){vector(shader,"tc",tx,ty);vector(shader,"ts",tw/2,th/2);lastTX=tx;lastTY=ty;lastTW=tw;lastTH=th;}
    if(card!=lastCard){color(shader,"card",card);lastCard=card;}
    if(track!=lastTrack){color(shader,"track",track);lastTrack=track;}
    if(density!=lastDensity){shader.setFloatUniform("density",density);lastDensity=density;}
    if(amount!=lastAmount){shader.setFloatUniform("lift",amount);lastAmount=amount;}
    c.drawRect(cx-w/2-1,cy-h/2-1,cx+w/2+1,cy+h/2+1,paint);return true;
   }catch(RuntimeException|LinkageError|OutOfMemoryError e){unavailable=true;prepared=null;paint=null;return false;}
  }
 }
}
