package cn.rickystudio.classbell;
import android.content.Context;
import android.graphics.*;
import android.os.Build;
import android.view.View;
/** One temporary shader plane over two actual, immutable main-window snapshots. */
final class ThemeRevealView extends View {
 final Bitmap before;Bitmap after;
 final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 final RectF bounds=new RectF();
 final float touchX,touchY;final int originalW,originalH;
 float progress;RuntimeShader shader;boolean tried;int shaderW,shaderH;
 ThemeRevealView(Context c,Bitmap source,float x,float y,int w,int h){super(c);before=source;touchX=x;touchY=y;originalW=w;originalH=h;setClickable(true);setFocusable(false);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
 @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
  super.onSizeChanged(w,h,oldW,oldH);
  // A resized window needs new pixel-to-texture matrices and a rescaled origin.
  shader=null;tried=false;
 }
 void setTarget(Bitmap target){
  after=target;
  // The source-only prelude already has a compiled wave. Swap just the verified
  // target texture so the refractive front continues instead of restarting.
  if(shader!=null&&shaderW==getWidth()&&shaderH==getHeight())try{shader.setInputShader("targetScene",texture(after));}catch(RuntimeException|LinkageError e){useFallback(e);}
  else tried=false;invalidate();
 }
 void setProgress(float value){progress=value;invalidate();}
 String shaderSource(){try(java.io.InputStream in=getResources().openRawResource(cn.rickystudio.classbell.probe.R.raw.theme_wave);java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){byte[] b=new byte[4096];for(int n;(n=in.read(b))>=0;)out.write(b,0,n);return out.toString("UTF-8");}catch(java.io.IOException e){throw new IllegalStateException(e);}}
 BitmapShader texture(Bitmap image){BitmapShader b=new BitmapShader(image,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);Matrix m=new Matrix();m.setScale(getWidth()/(float)image.getWidth(),getHeight()/(float)image.getHeight());b.setLocalMatrix(m);if(Build.VERSION.SDK_INT>=33)b.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);return b;}
 float x(){return Math.max(0,Math.min(getWidth(),touchX*getWidth()/Math.max(1,originalW)));}
 float y(){return Math.max(0,Math.min(getHeight(),touchY*getHeight()/Math.max(1,originalH)));}
 void prepareShader(Canvas canvas){if(tried||getWidth()<=0||getHeight()<=0)return;tried=true;
  if(Build.VERSION.SDK_INT<33||!canvas.isHardwareAccelerated())return;
  try{shader=new RuntimeShader(shaderSource());shader.setFloatUniform("size",getWidth(),getHeight());shader.setFloatUniform("origin",x(),y());shader.setInputShader("sourceScene",texture(before));shader.setInputShader("targetScene",texture(after!=null?after:before));shaderW=getWidth();shaderH=getHeight();}
  catch(RuntimeException|LinkageError e){useFallback(e);}
 }
 void useFallback(Throwable error){
  shader=null;paint.setShader(null);
  android.util.Log.w("ClassBellStartup","theme wave fallback "+error.getClass().getSimpleName());
 }
 @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);bounds.set(0,0,getWidth(),getHeight());paint.setShader(null);paint.setColor(Color.WHITE);paint.setXfermode(null);paint.setAlpha(255);
  if(progress<=0){canvas.drawBitmap(before,null,bounds,paint);return;}
  if(after!=null&&progress>=1){canvas.drawBitmap(after,null,bounds,paint);return;}
  prepareShader(canvas);
  if(shader!=null&&shaderW==getWidth()&&shaderH==getHeight()){
   try{shader.setFloatUniform("progress",progress);paint.setShader(shader);canvas.drawRect(bounds,paint);paint.setShader(null);return;}catch(RuntimeException|LinkageError e){useFallback(e);}
  }
  if(after==null){canvas.drawBitmap(before,null,bounds,paint);return;}
  // Official old-device fallback: a soft circular mask over the actual snapshots, never a fake theme.
  canvas.drawBitmap(before,null,bounds,paint);float radius=(float)ThemeWave.fallbackRadius(getWidth(),getHeight(),x(),y(),progress);if(radius<=0)return;
  float feather=Math.max(2,Math.min(getWidth(),getHeight())*.012f);int layer=canvas.saveLayer(bounds,null);
  canvas.drawBitmap(after,null,bounds,paint);
  float outer=radius+feather,inner=Math.max(0,(radius-feather)/outer);
  paint.setShader(new RadialGradient(x(),y(),outer,new int[]{Color.WHITE,Color.WHITE,0x00ffffff},new float[]{0,inner,1},Shader.TileMode.CLAMP));paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));canvas.drawRect(bounds,paint);paint.setXfermode(null);paint.setShader(null);canvas.restoreToCount(layer);
 }
}
