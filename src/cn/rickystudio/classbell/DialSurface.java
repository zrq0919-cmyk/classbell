package cn.rickystudio.classbell;

import android.graphics.*;

/** Shared physical disk material; clock and statistics use the same light, bevel and outline. */
final class DialSurface {
 static final float CENTER_X=200,CENTER_Y=195,RADIUS=174;
 // UI thread only. One immutable-after-draw background per kind and Activity.
 // Never store hands, labels that depend on time, sectors, or the View itself.
 static final class Base {
  private Bitmap bitmap;
  private boolean night;
  private float outline;
  Bitmap get(int size,boolean dark,float edge){
   return bitmap!=null&&bitmap.getWidth()==size&&night==dark&&outline==edge?bitmap:null;
  }
  void put(Bitmap value,boolean dark,float edge){
   bitmap=value.getAllocationByteCount()<=4*1024*1024?value:null;
   night=dark;outline=edge;
  }
  void clear(){bitmap=null;} // A retained fading page may still be drawing the bitmap.
 }
 static float outline(float density,float displayedScale){return .65f*density/Math.max(.001f,displayedScale);}
 static void draw(Canvas c,Paint p,boolean night,float x,float y,float r,float outline){
  p.setColor(Color.WHITE);p.setStyle(Paint.Style.FILL);c.save();c.translate(x,y);float scale=r/RADIUS;c.scale(scale,scale);c.translate(-CENTER_X,-CENTER_Y);
  drawNormalized(c,p,night,outline/scale);c.restore();
 }
 private static void drawNormalized(Canvas c,Paint p,boolean night,float outline){
  float x=CENTER_X,y=CENTER_Y,r=RADIUS;
  // Diffuse bottom shadow, shallow raised bevel and directional surface light.
  float shadowY=y+(night?15:9),shadowRadius=night?195:188;
  p.setShader(new RadialGradient(x,shadowY,shadowRadius,new int[]{night?0xab000000:0x444c556a,night?0x9a000000:0x384c556a,0x00000000},new float[]{0,night?.82f:.86f,1},Shader.TileMode.CLAMP));c.drawCircle(x,shadowY,shadowRadius,p);
  p.setShader(new LinearGradient(52,30,305,368,night?new int[]{0xff52535a,0xff26272c,0xff45464e,0xff18191d}:new int[]{0xffffffff,0xffbfc6d2,0xffdfe3e9,0xffb4bbc8},new float[]{0,.35f,.8f,1},Shader.TileMode.CLAMP));c.drawCircle(x,y,r,p);
  p.setShader(new RadialGradient(178,132,280,night?new int[]{0xff292a30,0xff202126,0xff33343a,0xff17181c}:new int[]{0xfffcfcff,0xfff0f2f7,0xffe4e7ee,0xffbcc3ce},new float[]{0,.5f,.74f,1},Shader.TileMode.CLAMP));c.drawCircle(x,y,r-2.3f,p);
  p.setShader(new RadialGradient(x,y,r-2.3f,night?new int[]{0x00000000,0x00000000,0x38000000,0x72000000}:new int[]{0x00000000,0x00000000,0x140c2340,0x390c2340},new float[]{0,.85f,.97f,1},Shader.TileMode.CLAMP));c.drawCircle(x,y,r-2.3f,p);p.setShader(null);
  // Hairline is measured in physical dp, independent of portrait/landscape dial diameter.
  if(!night){
   p.setColor(0x78000000);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(outline);
   c.drawCircle(x,y,r-outline/2f,p);p.setStyle(Paint.Style.FILL);
  }
 }
 /** Retain the same recessed edge shading above colored sectors. */
 static void shadeSectors(Canvas c,Paint p,boolean night,float x,float y,float r){
  p.setColor(Color.WHITE);
  p.setShader(new RadialGradient(x,y,r,night?new int[]{0x00000000,0x00000000,0x38000000,0x72000000}:new int[]{0x00000000,0x00000000,0x140c2340,0x390c2340},new float[]{0,.85f,.97f,1},Shader.TileMode.CLAMP));c.drawCircle(x,y,r,p);p.setShader(null);
 }
 private DialSurface(){}
}
