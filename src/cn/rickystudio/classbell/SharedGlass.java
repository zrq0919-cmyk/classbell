package cn.rickystudio.classbell;
import android.content.Context;
import android.graphics.*;
import android.os.Build;
import android.os.SystemClock;
import android.view.*;
import android.widget.ScrollView;
/** Exactly one native optical pass and backdrop capture for both shapes. Port retains prism_ui bevel,
 * refraction, dual haze, saturation, tint, rim/hairline values; no overlapping shader views.
 */
final class SharedGlass extends View{
 final ScrollView source;final Paint paint=new Paint(3);final RectF rect=new RectF();final Path clip=new Path();
 GlassDock left,right;View currentBody;boolean night,dirty=true,queued=false,nativeDisabled=false,nativeReady=false;long attachedAt;int[] prior;
 Bitmap soft,haze;RuntimeShader shader;float lx=1,ly=1,rx=1,ry=1;boolean materialNight;
 ViewTreeObserver observer;
 final OnLayoutChangeListener changed=(v,l,t,r,b,ol,ot,or,ob)->requestBackdrop();
 final ViewTreeObserver.OnPreDrawListener pre=()->{inspect();return true;};
 final ViewTreeObserver.OnScrollChangedListener scroll=()->requestBackdrop();
 final Runnable capture=()->{queued=false;refresh();};
 SharedGlass(Context c,ScrollView s,boolean dark){super(c);source=s;night=materialNight=dark;setClickable(false);setFocusable(false);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
 void bind(GlassDock a,GlassDock b){left=a;right=b;}
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 void watch(View body){if(currentBody!=null)currentBody.removeOnLayoutChangeListener(changed);currentBody=body;if(body!=null)body.addOnLayoutChangeListener(changed);}
 void pageContentChanged(View body,boolean dark){night=dark;watch(body);requestBackdrop();}
 void requestBackdrop(){dirty=true;if(isAttachedToWindow())postInvalidateOnAnimation();}
 @Override protected void onAttachedToWindow(){super.onAttachedToWindow();attachedAt=SystemClock.uptimeMillis();observer=getViewTreeObserver();observer.addOnPreDrawListener(pre);observer.addOnScrollChangedListener(scroll);source.addOnLayoutChangeListener(changed);if(source.getChildCount()>0)watch(source.getChildAt(0));dirty=true;prior=null;}
 @Override protected void onDetachedFromWindow(){if(observer!=null&&observer.isAlive()){observer.removeOnPreDrawListener(pre);observer.removeOnScrollChangedListener(scroll);}observer=null;source.removeOnLayoutChangeListener(changed);watch(null);removeCallbacks(capture);queued=false;dirty=true;prior=null;super.onDetachedFromWindow();}
 @Override protected void onSizeChanged(int w,int h,int ow,int oh){requestBackdrop();}
 int[] geometry(View body){int[] from=new int[2],to=new int[2],vp=new int[2];body.getLocationInWindow(from);getLocationInWindow(to);source.getLocationInWindow(vp);return new int[]{from[0],from[1],to[0],to[1],vp[0],vp[1],source.getWidth(),source.getHeight(),body.getWidth(),body.getHeight(),getWidth(),getHeight(),source.getScrollY()};}
 boolean stable(){return isAttachedToWindow()&&left!=null&&right!=null&&getWidth()>getHeight()&&getHeight()>0&&left.getWidth()>0&&right.getWidth()>0&&source.getWidth()>0&&source.getChildCount()>0;}
 void inspect(){if(!stable())return;View body=source.getChildAt(0);if(!body.isLaidOut()||body.isLayoutRequested()||body.getAlpha()<.999f)return;int[] g=geometry(body);if(!java.util.Arrays.equals(g,prior)){prior=g;dirty=true;}if(dirty&&!queued){queued=true;postDelayed(capture,Math.max(26,300-(SystemClock.uptimeMillis()-attachedAt)));}}
 void syncTransforms(){if(left==null||right==null)return;float a=left.surface.getScaleX(),b=left.surface.getScaleY(),c=right.surface.getScaleX(),d=right.surface.getScaleY();if(Math.abs(a-lx)+Math.abs(b-ly)+Math.abs(c-rx)+Math.abs(d-ry)<.001f)return;lx=a;ly=b;rx=c;ry=d;if(nativeReady)applyEffect(false);invalidate();}
 String raw(){try(java.io.InputStream in=getResources().openRawResource(cn.rickystudio.classbell.probe.R.raw.prism_split);java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){byte[] b=new byte[4096];for(int n;(n=in.read(b))>=0;)out.write(b,0,n);return out.toString("UTF-8");}catch(java.io.IOException e){throw new IllegalStateException(e);}}
 void applyEffect(boolean textureChanged){
  if(nativeDisabled||Build.VERSION.SDK_INT<33||!isHardwareAccelerated()||haze==null||!stable())return;
  try{
   if(shader==null){shader=new RuntimeShader(raw());textureChanged=true;}
   if(textureChanged){shader.setFloatUniform("size",getWidth(),getHeight());shader.setFloatUniform("density",getResources().getDisplayMetrics().density);shader.setFloatUniform("leftWidth",left.getWidth());
    float shade=materialNight?.218f:244/255f;shader.setFloatUniform("tint",shade,shade,materialNight?.245f:shade,materialNight?.48f:147/255f);
    shader.setFloatUniform("saturation",materialNight?1.925f:2.1f);shader.setFloatUniform("rim",materialNight?.35f:.6f);shader.setFloatUniform("hairline",materialNight?0f:.35f);
    BitmapShader blurred=new BitmapShader(haze,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);Matrix m=new Matrix();m.setScale(getWidth()/(float)haze.getWidth(),getHeight()/(float)haze.getHeight());blurred.setLocalMatrix(m);blurred.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);shader.setInputShader("haze",blurred);
   }
   shader.setFloatUniform("leftScale",lx,ly);shader.setFloatUniform("rightScale",rx,ry);
   setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader,"source"));nativeReady=true;
  }catch(RuntimeException|LinkageError ex){nativeDisabled=true;nativeReady=false;if(Build.VERSION.SDK_INT>=31)setRenderEffect(null);android.util.Log.w("ClassBellStartup","shared glass fallback "+ex.getClass().getSimpleName());}
 }
 void refresh(){if(!dirty||!stable())return;View body=source.getChildAt(0);if(!body.isLaidOut()||body.isLayoutRequested()||body.getAlpha()<.999f)return;
  try{int[] g=geometry(body);boolean dark=night;int w=Math.max(1,getWidth()/2),h=Math.max(1,getHeight()/2);Bitmap fresh=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(fresh);c.drawColor(dark?0xff101013:0xfff2f2f7);c.scale(w/(float)getWidth(),h/(float)getHeight());c.clipRect(g[4]-g[2],g[5]-g[3],g[4]-g[2]+g[6],g[5]-g[3]+g[7]);c.translate(g[0]-g[2],g[1]-g[3]);body.draw(c);
   Bitmap nextSoft=gaussianHaze(fresh,Math.max(1,Math.round(dp(5.5f)*w/(float)getWidth()))),nextHaze=gaussianHaze(fresh,Math.max(1,Math.round(dp(15.6f)*w/(float)getWidth())));
   if(body!=source.getChildAt(0)||dark!=night||!java.util.Arrays.equals(g,geometry(body))){dirty=true;return;}
   // Retain old image until both new immutable textures and the matching shader uniforms are ready.
   soft=nextSoft;haze=nextHaze;materialNight=dark;prior=g;dirty=false;applyEffect(true);invalidate();
  }catch(RuntimeException ex){dirty=false;android.util.Log.w("ClassBellStartup","shared capture fallback "+ex.getClass().getSimpleName());invalidate();}
 }
 @Override protected void onDraw(Canvas c){super.onDraw(c);if(left==null||right==null||getWidth()<=0||getHeight()<=0)return;rect.set(0,0,getWidth(),getHeight());paint.setShader(null);paint.setColor(Color.WHITE);
  if(nativeReady&&soft!=null){c.drawBitmap(soft,null,rect,paint);return;}
  // Only for unsupported/failed native API or before the first stable frame.
  clip.rewind();addShape(clip,0,left.getWidth(),lx,ly);addShape(clip,getWidth()-right.getWidth(),right.getWidth(),rx,ry);int save=c.save();c.clipPath(clip);
  if(haze!=null)c.drawBitmap(haze,null,rect,paint);else c.drawColor(materialNight?0xff30313a:0xfff2f2f4);
  paint.setShader(new LinearGradient(0,0,0,Math.max(1,getHeight()),materialNight?new int[]{0x9c42434a,0x7035363d,0x943d3e46}:new int[]{0xc6ffffff,0x83f4f4f4,0xbfe9ebef},null,Shader.TileMode.CLAMP));c.drawRect(rect,paint);paint.setShader(null);c.restoreToCount(save);
 }
 void addShape(Path p,float x,float width,float sx,float sy){float h=getHeight();if(width<=0||h<=0)return;RectF r=new RectF(x+width*(1-sx)/2,h*(1-sy)/2,x+width*(1+sx)/2,h*(1+sy)/2);p.addRoundRect(r,Math.min(r.width(),r.height())/2,Math.min(r.width(),r.height())/2,Path.Direction.CW);}
 static Bitmap gaussianHaze(Bitmap source,int radius){
  int w=source.getWidth(),h=source.getHeight();int[] a=new int[w*h],b=new int[w*h];source.getPixels(a,0,w,0,0,w,h);
  // Match upstream haze concept (sigma 15.6 dp): 3 separable box passes approximate the preblur.
  int window=2*radius+1;
  for(int pass=0;pass<3;pass++){
   for(int y=0;y<h;y++){int r=0,g=0,bl=0;for(int k=-radius;k<=radius;k++){int c=a[y*w+Math.max(0,Math.min(w-1,k))];r+=(c>>16)&255;g+=(c>>8)&255;bl+=c&255;}for(int x=0;x<w;x++){b[y*w+x]=0xff000000|r/window<<16|g/window<<8|bl/window;int lo=a[y*w+Math.max(0,x-radius)],hi=a[y*w+Math.min(w-1,x+radius+1)];r+=((hi>>16)&255)-((lo>>16)&255);g+=((hi>>8)&255)-((lo>>8)&255);bl+=(hi&255)-(lo&255);}}
   for(int x=0;x<w;x++){int r=0,g=0,bl=0;for(int k=-radius;k<=radius;k++){int c=b[Math.max(0,Math.min(h-1,k))*w+x];r+=(c>>16)&255;g+=(c>>8)&255;bl+=c&255;}for(int y=0;y<h;y++){a[y*w+x]=0xff000000|r/window<<16|g/window<<8|bl/window;int lo=b[Math.max(0,y-radius)*w+x],hi=b[Math.min(h-1,y+radius+1)*w+x];r+=((hi>>16)&255)-((lo>>16)&255);g+=((hi>>8)&255)-((lo>>8)&255);bl+=(hi&255)-(lo&255);}}
  }
  return Bitmap.createBitmap(a,w,h,Bitmap.Config.ARGB_8888);
 }
}
