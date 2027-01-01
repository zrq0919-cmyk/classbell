package cn.rickystudio.classbell;
import android.content.Context;
import android.graphics.*;
import android.os.Build;
import android.os.Trace;
import android.os.SystemClock;
import android.view.*;
import android.widget.ScrollView;
/** Exactly one native optical pass and backdrop capture for both shapes. Port retains prism_ui bevel,
 * refraction, dual haze, saturation, tint, rim/hairline values. One direct native RuntimeShader paint pass.
 * Immutable blur textures prepared off the main thread; no RenderEffect allocation during shell motion.
 */
final class SharedGlass extends View{
 final Paint fallbackRim=new Paint(Paint.ANTI_ALIAS_FLAG),fallbackOuter=new Paint(Paint.ANTI_ALIAS_FLAG),fallbackGlint=new Paint(Paint.ANTI_ALIAS_FLAG),fallbackEdgeBase=new Paint(Paint.ANTI_ALIAS_FLAG);
 Bitmap fallbackEdgeTexture;int fallbackEdgeW=-1,fallbackEdgeH=-1,fallbackEdgePad=-1;
 int fallbackH=-1;boolean fallbackDark;
 final ScrollView source;final Paint paint=new Paint(3),lensPaint=new Paint(3);final RectF rect=new RectF();final Path clip=new Path(),lensPath=new Path();
 float lensMix,lensX,lensY,lensW,lensH,lensSX=1,lensSY=1;
 boolean lensRight,lensGlobal,nativeGlyphs;
 DockMotion.Cursor transferPose;float transferMix,transferSX=1,transferSY=1;int glyphKey,glyphFailedKey=Integer.MIN_VALUE,glyphLeft=-2,glyphRight=-2;
 Bitmap glyphAtlas;BitmapShader glyphShader;Shader transparentGlyph;
 GlassDock left,right;View currentBody;boolean night,dirty=true,queued=false,nativeDisabled=false,nativeReady=false,held=false,working=false;long attachedAt;int[] prior;volatile int revision;int requestSerial;Runnable materialListener;java.util.concurrent.ExecutorService blurWorker;
 Bitmap soft,haze;int materialPad;boolean expandedCapture=true;RuntimeShader shader;float lx=1,ly=1,rx=1,ry=1;boolean materialNight;
 final TabBackdrop tab=new TabBackdrop();
 BitmapShader sharpInput,hazeInput;
 int[] materialGeometry;
 ViewTreeObserver observer;
 final OnLayoutChangeListener changed=(v,l,t,r,b,ol,ot,or,ob)->requestBackdrop();
 final ViewTreeObserver.OnPreDrawListener pre=()->{
  inspect();
  if(materialListener!=null&&!held&&!dirty&&!working&&!queued&&this.tabCapture==null)notifyMaterial();
  return true;
 };
 final ViewTreeObserver.OnScrollChangedListener scroll=()->requestBackdrop();
 // A tab's first local redraw must not run ahead of the fade-start pre-draw listener.
 // Ordinary scroll still captures inside pre-draw. A posted job never captures a stale body.
 private Runnable tabCapture;
 void cancelTabCapture(){
  if(tabCapture!=null){removeCallbacks(tabCapture);tabCapture=null;}
 }
 void postTabCapture(View target){
  final int scene=revision;
  tabCapture=new Runnable(){
   @Override public void run(){
    if(tabCapture!=this)return;
    tabCapture=null;
    if(scene!=revision||target!=currentBody||!stable()||target!=source.getChildAt(0)
       ||target.isLayoutRequested()||!target.isLaidOut()){
     retryLatest();return;
    }
    refresh();
   }
  };
  if(!post(tabCapture)){tabCapture=null;postInvalidateOnAnimation();}
 }
 final Runnable capture=()->{queued=false;postInvalidateOnAnimation();};
 SharedGlass(Context c,ScrollView s,boolean dark){super(c);source=s;night=materialNight=dark;setClickable(false);setFocusable(false);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
 void bind(GlassDock a,GlassDock b){left=a;right=b;}
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 void watch(View body){if(currentBody!=null)currentBody.removeOnLayoutChangeListener(changed);currentBody=body;if(body!=null)body.addOnLayoutChangeListener(changed);}
 void pageContentChanged(View body,boolean dark){if(night!=dark||currentBody!=body){cancelTabCapture();revision++;}if(night!=dark)tab.reset();night=dark;watch(body);requestBackdrop();}
 // Called after commitPage has installed and watched the new body, before traversal.
 void beginTab(boolean animate){
  cancelTabCapture();removeCallbacks(capture);queued=false;
  tab.begin(animate);requestBackdrop();
 }
 void tabProgress(float value){
  float old=tab.weight;tab.advance(value);
  if(tab.weight!=old)updateWeight();
 }
 void endTab(boolean replacing){
  float old=tab.weight;tab.end(replacing);
  if(tab.weight!=old)updateWeight();
 }
 void updateWeight(){
  if(!nativeReady||shader==null)return;
  try{
   shader.setFloatUniform("tabWeight",tab.weight);
   if(tab.weight==1){shader.setInputShader("previousSource",sharpInput);shader.setInputShader("previousHaze",hazeInput);}
  }catch(RuntimeException|LinkageError ex){nativeDisabled=true;nativeReady=false;}
  invalidate();
 }
 void requestBackdrop(){dirty=true;requestSerial++;if(isAttachedToWindow()&&!windowSuspended&&!held&&!working)postInvalidateOnAnimation();}
 void setCapturePaused(boolean value){if(held==value)return;held=value;if(value){
   dirty|=working||queued||tabCapture!=null||tab.pending()||tab.weight!=1f;
   tab.reset();revision++;requestSerial++;cancelTabCapture();removeCallbacks(capture);queued=false;
  }else{
   // A completed theme target is already the live backdrop. Reuse only if no
   // content, geometry or scroll invalidation arrived under the cover.
   if(dirty||!nativeReady||materialNight!=night||!stable()||currentBody!=source.getChildAt(0)
       ||currentBody.isLayoutRequested()||!java.util.Arrays.equals(materialGeometry,geometry(currentBody)))requestBackdrop();
  }
 }
 void whenMaterialReady(Runnable listener){materialListener=listener;requestBackdrop();}
 void clearMaterialListener(){materialListener=null;}
 void notifyMaterial(){
  if(materialListener==null||held||!stable()||currentBody!=source.getChildAt(0))return;
  // Let the existing animations finish naturally. Do not submit another blur per rebound frame.
  if(currentBody.isLayoutRequested()||!left.settledForTheme()||!right.settledForTheme()){
   postInvalidateOnAnimation();return;
  }
  Runnable listener=materialListener;materialListener=null;listener.run();
 }
 void captureFailed(){
  // After both capture paths fail never label an opposite-theme bitmap as ready.
  if(materialNight!=night){
   nativeReady=false;soft=haze=null;sharpInput=hazeInput=null;materialGeometry=null;
   materialNight=night;materialPad=0;
  }
  dirty=false;invalidate();notifyMaterial();
 }

 // A stopped Activity can retain attached Views. Do not keep a capture executor,
 // stale native shader inputs, or delayed capture jobs alive against its old surface.
 boolean windowSuspended=true;
 void resumeWindow(){
  if(!windowSuspended)return;
  windowSuspended=false;Diagnostics.event("glass resume");revision++;requestSerial++;
  blurWorker=java.util.concurrent.Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"ClassBellGlassBlur");t.setDaemon(true);return t;});
  dirty=true;prior=null;postInvalidateOnAnimation();
 }
 void suspendWindow(){
  if(windowSuspended)return;
  windowSuspended=true;Diagnostics.event("glass suspend");revision++;requestSerial++;tab.reset();
  cancelTabCapture();removeCallbacks(capture);queued=false;dirty=true;prior=null;
  if(blurWorker!=null){blurWorker.shutdownNow();blurWorker=null;}working=false;
  // Cancelled workers are checked by executor identity before publication.
  // Drop shader ownership; never recycle a bitmap still referenced by HWUI.
  nativeReady=false;paint.setShader(null);lensPaint.setShader(null);
  shader=null;sharpInput=hazeInput=null;materialGeometry=null;soft=haze=null;
  materialNight=night;materialPad=0;setNativeGlyphs(false);
  glyphAtlas=null;glyphShader=null;glyphKey=0;glyphFailedKey=Integer.MIN_VALUE;transparentGlyph=null;
  fallbackEdgeTexture=null;fallbackEdgeW=-1;fallbackEdgeBase.setShader(null);
 }
 @Override protected void onAttachedToWindow(){
  super.onAttachedToWindow();attachedAt=SystemClock.uptimeMillis();observer=getViewTreeObserver();observer.addOnPreDrawListener(pre);observer.addOnScrollChangedListener(scroll);
  source.addOnLayoutChangeListener(changed);if(source.getChildCount()>0)watch(source.getChildAt(0));dirty=true;prior=null;
  if(getWindowVisibility()==VISIBLE)resumeWindow();
 }
 @Override protected void onWindowVisibilityChanged(int visibility){
  super.onWindowVisibilityChanged(visibility);
  if(!isAttachedToWindow())return;
  if(visibility==VISIBLE)resumeWindow();else suspendWindow();
 }
 @Override protected void onDetachedFromWindow(){
  if(observer!=null&&observer.isAlive()){observer.removeOnPreDrawListener(pre);observer.removeOnScrollChangedListener(scroll);}observer=null;
  suspendWindow();held=false;materialListener=null;source.removeOnLayoutChangeListener(changed);watch(null);
  super.onDetachedFromWindow();
 }
 @Override protected void onSizeChanged(int w,int h,int ow,int oh){if(w!=ow||h!=oh)revision++;requestBackdrop();}
 // UI-only scratch. Never publish these arrays to the blur worker or retain them as prior.
 final int[] location=new int[2],probe=new int[13];
 int[] geometry(View body){
  body.getLocationInWindow(location);probe[0]=location[0];probe[1]=location[1];
  getLocationInWindow(location);probe[2]=location[0];probe[3]=location[1];
  source.getLocationInWindow(location);probe[4]=location[0];probe[5]=location[1];
  probe[6]=source.getWidth();probe[7]=source.getHeight();probe[8]=body.getWidth();probe[9]=body.getHeight();
  probe[10]=getWidth();probe[11]=getHeight();probe[12]=source.getScrollY();return probe;
 }
 boolean stable(){return !windowSuspended&&isAttachedToWindow()&&left!=null&&right!=null&&getWidth()>getHeight()&&getHeight()>0&&left.getWidth()>0&&right.getWidth()>0&&source.getWidth()>0&&source.getChildCount()>0;}
 void inspect(){
  if(held||!stable())return;
  View body=source.getChildAt(0);if(!body.isLaidOut()||body.isLayoutRequested()||body!=currentBody||!tab.canSample(body.getAlpha()))return;
  int[] g=geometry(body);if(!java.util.Arrays.equals(g,prior)){prior=g.clone();dirty=true;requestSerial++;}
  if(dirty&&!queued&&!working&&tabCapture==null){
   long warmup=tab.delay(300-(SystemClock.uptimeMillis()-attachedAt));
   if(warmup>0){queued=true;postDelayed(capture,warmup);}
   else if(tab.pending())postTabCapture(body);
   else refresh(); // Capture the latest geometry in this traversal, not 26ms after it.
  }
 }
 void transferCursor(DockMotion.Cursor pose,float amount,float sx,float sy){
  transferPose=pose;transferMix=amount;transferSX=sx;transferSY=sy;syncTransforms();
 }
 boolean lensActive(){return lensGlobal||lensMix>DragLensMotion.ACTIVE;}
 void syncTransforms(){
  if(left==null||right==null)return;
  float a=left.surface.getScaleX(),b=left.surface.getScaleY(),c=right.surface.getScaleX(),d=right.surface.getScaleY();
  boolean useRight=right.lensAmount>DragLensMotion.ACTIVE&&(right.touching||left.lensAmount<=DragLensMotion.ACTIVE);
  GlassDock owner=useRight?right:left;
  View p=owner.pill;float mix=owner.lensAmount,w=p.getWidth(),h=p.getHeight(),x=p.getLeft()+p.getTranslationX()+w*.5f,y=p.getTop()+p.getTranslationY()+h*.5f,sx=p.getScaleX(),sy=p.getScaleY();
  boolean global=transferPose!=null;
  if(global){useRight=false;mix=transferMix;w=transferPose.w;h=transferPose.h;x=transferPose.x;y=transferPose.y;sx=transferSX;sy=transferSY;}
  // Always publish the exact unit transform on settlement; the frame
  // tolerance must not strand a fractional scale in the static material.
  boolean shellChanged=Math.abs(a-lx)+Math.abs(b-ly)+Math.abs(c-rx)+Math.abs(d-ry)>=.001f
   ||a==1f&&b==1f&&(lx!=1f||ly!=1f)||c==1f&&d==1f&&(rx!=1f||ry!=1f);
  boolean lensChanged=global!=lensGlobal||useRight!=lensRight||Math.abs(mix-lensMix)>=.0001f||(global||mix>0f)&&(Math.abs(x-lensX)+Math.abs(y-lensY)+Math.abs(w-lensW)+Math.abs(h-lensH)+Math.abs(sx-lensSX)+Math.abs(sy-lensSY)>=.001f);
  boolean selectionChanged=glyphLeft!=left.selected||glyphRight!=right.selected;
  if(!shellChanged&&!lensChanged&&!selectionChanged)return;
  if((global||mix>DragLensMotion.ACTIVE)&&(!lensActive()||glyphShader==null))ensureGlyphAtlas();
  lx=a;ly=b;rx=c;ry=d;lensMix=mix;lensRight=useRight;lensGlobal=global;lensX=x;lensY=y;lensW=w;lensH=h;lensSX=sx;lensSY=sy;glyphLeft=left.selected;glyphRight=right.selected;
  if(nativeReady&&shader!=null){try{
   if(shellChanged){shader.setFloatUniform("leftScale",lx,ly);shader.setFloatUniform("rightScale",rx,ry);}
   if(lensChanged||selectionChanged)setLensUniforms(false);
   setNativeGlyphs(lensActive()&&glyphShader!=null);
  }catch(RuntimeException ex){nativeDisabled=true;nativeReady=false;setNativeGlyphs(false);}}
  invalidate();
 }
 void setNativeGlyphs(boolean value){
  if(nativeGlyphs==value)return;nativeGlyphs=value;
  if(left!=null)left.setNativeGlyphs(value);if(right!=null)right.setNativeGlyphs(value);
 }
 // Prewarm a tiny transparent atlas of the actual dock children once per
 // measured geometry. No background capture, PixelCopy or per-frame bitmap.
 void ensureGlyphAtlas(){
  if(Build.VERSION.SDK_INT<33||left==null||right==null||left.lensLabels==null||right.lensLabels==null)return;
  int w=getWidth(),h=getHeight();if(w<=0||h<=0||left.lensLabels.getWidth()<=0||right.lensLabels.getWidth()<=0)return;
  int key=((w*31+h)*31+left.lensLabels.geometryKey())*31+right.lensLabels.geometryKey();
  if(glyphAtlas!=null&&key==glyphKey&&glyphAtlas.getWidth()==w&&glyphAtlas.getHeight()==h||key==glyphFailedKey)return;
  try{
   Bitmap atlas=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(atlas);
   left.lensLabels.drawGlyphAtlas(c,0);right.lensLabels.drawGlyphAtlas(c,w-right.getWidth());
   // Reject an empty/stale software draw rather than hide valid View content.
   int[] pixels=new int[w*h];atlas.getPixels(pixels,0,w,0,0,w,h);
   int li=0,lt=0,ri=0,rt=0;int boundary=w-right.getWidth();
   for(int j=0;j<pixels.length;j++){int v=pixels[j];if((v>>>24)==0)continue;
    if(j%w<boundary){if(Color.red(v)>32)li++;if(Color.green(v)>32)lt++;}
    else{if(Color.red(v)>32)ri++;if(Color.green(v)>32)rt++;}
   }
   if(Math.min(Math.min(li,lt),Math.min(ri,rt))<8)throw new IllegalStateException("missing glyph coverage");
   BitmapShader input=new BitmapShader(atlas,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);input.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);
   glyphAtlas=atlas;glyphShader=input;glyphKey=key;glyphFailedKey=Integer.MIN_VALUE;
   if(shader!=null)shader.setInputShader("dragGlyphs",glyphShader);
  }catch(RuntimeException|OutOfMemoryError ex){glyphAtlas=null;glyphShader=null;glyphKey=0;glyphFailedKey=key;setNativeGlyphs(false);android.util.Log.w("ClassBellStartup","glyph atlas fallback "+ex.getClass().getSimpleName());}
 }
 void setLensUniforms(){setLensUniforms(true);}
 private int boundSide=-1,boundLeft,boundRight,boundPlatter;
 private boolean boundReady;
 void setLensUniforms(boolean force){
  shader.setFloatUniform("dragLensMix",lensMix);
  int side=lensGlobal?2:lensRight?1:0;
  if(force||boundSide!=side){shader.setFloatUniform("dragLensRight",(float)side);boundSide=side;}
  shader.setFloatUniform("dragLensRect",lensX,lensY,lensW,lensH);
  shader.setFloatUniform("dragLensScale",lensSX,lensSY);
  if(force||boundLeft!=glyphLeft||boundRight!=glyphRight){
   shader.setFloatUniform("dragGlyphSelected",glyphLeft,glyphRight);boundLeft=glyphLeft;boundRight=glyphRight;
  }
  boolean ready=glyphShader!=null;
  if(force||boundReady!=ready){shader.setFloatUniform("dragGlyphReady",ready?1f:0f);boundReady=ready;}
  int platter=materialNight?DockStyle.DARK_PLATTER:DockStyle.LIGHT_PLATTER;
  if(force||boundPlatter!=platter){
   shader.setFloatUniform("dragPlatter",Color.red(platter)/255f,Color.green(platter)/255f,Color.blue(platter)/255f,Color.alpha(platter)/255f);boundPlatter=platter;
  }
 }
 String raw(){try(java.io.InputStream in=getResources().openRawResource(cn.rickystudio.classbell.probe.R.raw.prism_split);java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){byte[] b=new byte[4096];for(int n;(n=in.read(b))>=0;)out.write(b,0,n);return out.toString("UTF-8");}catch(java.io.IOException e){throw new IllegalStateException(e);}}
 BitmapShader texture(Bitmap bitmap){
  BitmapShader sample=new BitmapShader(bitmap,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);Matrix m=new Matrix();m.setScale((getWidth()+2*materialPad)/(float)bitmap.getWidth(),(getHeight()+2*materialPad)/(float)bitmap.getHeight());m.postTranslate(-materialPad,-materialPad);sample.setLocalMatrix(m);sample.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);return sample;
 }
 void applyMaterial(boolean keepPrevious){
  if(nativeDisabled||Build.VERSION.SDK_INT<33||!isHardwareAccelerated()||haze==null||soft==null||!stable())return;
  try{
   if(shader==null){
    shader=new RuntimeShader(raw());

   }
   if(transparentGlyph==null)transparentGlyph=new LinearGradient(0,0,1,1,Color.TRANSPARENT,Color.TRANSPARENT,Shader.TileMode.CLAMP);
   ensureGlyphAtlas();shader.setInputShader("dragGlyphs",glyphShader!=null?glyphShader:transparentGlyph);
   glyphLeft=left.selected;glyphRight=right.selected;
   shader.setFloatUniform("single",0f);shader.setFloatUniform("size",getWidth(),getHeight());shader.setFloatUniform("density",getResources().getDisplayMetrics().density);shader.setFloatUniform("leftWidth",left.getWidth());
   float shade=materialNight?.218f:244/255f;shader.setFloatUniform("tint",shade,shade,materialNight?.245f:shade,materialNight?.48f:147/255f);
   shader.setFloatUniform("fidelity",materialPad>0?1f:0f);shader.setFloatUniform("contrast",materialPad>0?(materialNight?-.4f:.4f):0f);shader.setFloatUniform("saturation",materialNight?1.925f:2.1f);shader.setFloatUniform("rim",materialNight?.35f:.6f);shader.setFloatUniform("hairline",materialNight?0f:.35f);
   BitmapShader nextSharp=texture(soft),nextHaze=haze==soft?nextSharp:texture(haze);
   if(!keepPrevious){
    shader.setInputShader("previousSource",tab.weight<1?sharpInput:nextSharp);
    shader.setInputShader("previousHaze",tab.weight<1?hazeInput:nextHaze);
   }
   shader.setInputShader("source",nextSharp);shader.setInputShader("haze",nextHaze);
   sharpInput=nextSharp;hazeInput=nextHaze;shader.setFloatUniform("tabWeight",tab.weight);
   shader.setFloatUniform("leftScale",lx,ly);shader.setFloatUniform("rightScale",rx,ry);setLensUniforms();nativeReady=true;setNativeGlyphs(lensActive()&&glyphShader!=null);
  }catch(RuntimeException|LinkageError ex){nativeDisabled=true;nativeReady=false;setNativeGlyphs(false);android.util.Log.w("ClassBellStartup","shared glass fallback "+ex.getClass().getSimpleName());Diagnostics.fallback("shared glass fallback",ex);}
 }
 void refresh(){
  if(held||working||!dirty||!stable()||blurWorker==null)return;
  View body=source.getChildAt(0);if(!body.isLaidOut()||body.isLayoutRequested()||body!=currentBody||!tab.canSample(body.getAlpha()))return;
  try{int[] g=geometry(body).clone();boolean dark=night;
   // 3 sigma of the original 15.6dp haze. Capture surrounding scroll material
   // once; clipping to the viewport still prevents sampling another window.
   final int pad=expandedCapture?dp(48f):0,fullW=getWidth()+2*pad,fullH=getHeight()+2*pad;
   int w=Math.max(1,fullW/2),h=Math.max(1,fullH/2);Bitmap fresh=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(fresh);c.drawColor(dark?0xff101013:0xfff2f2f7);c.scale(w/(float)fullW,h/(float)fullH);c.translate(pad,pad);c.clipRect(g[4]-g[2],g[5]-g[3],g[4]-g[2]+g[6],g[5]-g[3]+g[7]);c.translate(g[0]-g[2],g[1]-g[3]);
   // Capture the child itself. Its parent applies the transition alpha and retained cover.
   Trace.beginSection("CB.glass.capture");try{body.draw(c);}finally{Trace.endSection();}
   final int softRadius=Math.max(1,Math.round(dp(5.5f)*w/(float)fullW)),hazeRadius=Math.max(1,Math.round(dp(15.6f)*w/(float)fullW)),generation=revision,serial=requestSerial;
   final java.util.concurrent.ExecutorService submitted=blurWorker;working=true;dirty=false;
   submitted.execute(()->{
    Bitmap nextSoft=null,nextHaze=null;
    Trace.beginSection("CB.glass.blur");
    try{
     nextSoft=pad>0?fresh:gaussianHaze(fresh,softRadius,generation);
     if(generation==revision)nextHaze=gaussianHaze(fresh,hazeRadius,generation);
    }catch(RuntimeException|OutOfMemoryError ignored){scratch.remove();}finally{Trace.endSection();}
    final Bitmap s=nextSoft,z=nextHaze;
    post(()->{if(submitted!=blurWorker)return;working=false;if(!isAttachedToWindow())return;
     if(held||dark!=night||!stable()||body!=source.getChildAt(0)||body!=currentBody){retryLatest();return;}
     int[] latest=geometry(body);
     if(!BackdropRevision.accepts(generation,revision,g,latest)){retryLatest();return;}
     if(s==null||z==null){if(pad>0){expandedCapture=false;dirty=true;postInvalidateOnAnimation();}else captureFailed();return;}
     // Scroll may advance faster than blur; publish the most recent completed same-scene texture
     // immediately, then coalesce the pending latest request. No indefinite starvation.
     Trace.beginSection("CB.glass.publish");
     try{
      boolean keepPrevious=tab.publish(nativeReady&&materialNight==dark&&materialPad==pad&&BackdropRevision.sameViewport(materialGeometry,g));
      soft=s;haze=z;materialPad=pad;materialNight=dark;materialGeometry=g;prior=latest.clone();
      dirty=BackdropRevision.needsNext(serial,requestSerial,g,latest);applyMaterial(keepPrevious);invalidate();
     }finally{Trace.endSection();}
     if(dirty)postInvalidateOnAnimation();else notifyMaterial();
    });
   });
  }catch(RuntimeException|OutOfMemoryError ex){working=false;android.util.Log.w("ClassBellStartup","shared capture fallback "+ex.getClass().getSimpleName());Diagnostics.fallback("shared capture fallback",ex);if(expandedCapture){expandedCapture=false;dirty=true;postInvalidateOnAnimation();}else captureFailed();}
 }
 void retryLatest(){
  dirty=true;if(held)return;
  if(!queued)postInvalidateOnAnimation();
 }
 @Override protected void onDraw(Canvas c){super.onDraw(c);if(left==null||right==null||getWidth()<=0||getHeight()<=0)return;rect.set(0,0,getWidth(),getHeight());paint.setShader(null);paint.setColor(Color.WHITE);
  if(nativeReady&&soft!=null&&shader!=null&&c.isHardwareAccelerated()){
   try{
    if(lensActive()&&glyphShader==null){ensureGlyphAtlas();shader.setInputShader("dragGlyphs",glyphShader!=null?glyphShader:transparentGlyph);setLensUniforms();}
    setNativeGlyphs(lensActive()&&glyphShader!=null);
    paint.setShader(shader);
    // Existing inactive shadow padding is sufficient for a transient lifted
    // selection. Static size/capture remain fixed; parent never clips children.
    if(lensActive())c.drawRect(-dp(36f),-dp(16f),getWidth()+dp(36f),getHeight()+dp(16f),paint);
    else c.drawRect(rect,paint);
    paint.setShader(null);return;
   }
   catch(RuntimeException|LinkageError e){paint.setShader(null);nativeReady=false;nativeDisabled=true;setNativeGlyphs(false);}
  }
  setNativeGlyphs(false);
  // Only for unsupported/failed native API or before the first stable frame.
  clip.rewind();DockSilhouette.add(clip,0,0,left.getWidth(),getHeight(),lx,ly,false);DockSilhouette.add(clip,getWidth()-right.getWidth(),0,right.getWidth(),getHeight(),rx,ry,true);int save=c.save();c.clipPath(clip);
  if(haze!=null)c.drawBitmap(haze,null,new RectF(-materialPad,-materialPad,getWidth()+materialPad,getHeight()+materialPad),paint);else c.drawColor(materialNight?0xff30313a:0xfff2f2f4);
  paint.setShader(new LinearGradient(0,0,0,Math.max(1,getHeight()),materialNight?new int[]{0x9c42434a,0x7035363d,0x943d3e46}:new int[]{0xc6ffffff,0x83f4f4f4,0xbfe9ebef},null,Shader.TileMode.CLAMP));c.drawRect(rect,paint);paint.setShader(null);
  // Clip is still active: only the inner half of this hairline can be painted.
  if(fallbackH!=getHeight()||fallbackDark!=materialNight){
   fallbackH=getHeight();fallbackDark=materialNight;fallbackRim.setStyle(Paint.Style.STROKE);
   fallbackRim.setStrokeWidth((materialNight?1.6f:6.0f)*getResources().getDisplayMetrics().density);
   int glint=materialNight?0x42ffffff:0x47ffffff,join=materialNight?0x2cffffff:0x20ffffff,end=materialNight?0x24000000:0x00ffffff;
   fallbackRim.setShader(new LinearGradient(0,0,0,Math.max(1,fallbackH),new int[]{glint,join,end,join,glint},new float[]{0,.15f,.5f,.85f,1},Shader.TileMode.CLAMP));
   if(!materialNight){
    fallbackGlint.setStyle(Paint.Style.STROKE);fallbackGlint.setStrokeWidth(4.3f*getResources().getDisplayMetrics().density);
    fallbackGlint.setShader(new LinearGradient(0,0,0,Math.max(1,fallbackH),new int[]{0x99ffffff,0x20ffffff,0x00ffffff,0x20ffffff,0x99ffffff},new float[]{0,.15f,.5f,.85f,1},Shader.TileMode.CLAMP));
    fallbackOuter.setStyle(Paint.Style.STROKE);fallbackOuter.setStrokeWidth(1.34f*getResources().getDisplayMetrics().density);fallbackEdgeBase.setStyle(Paint.Style.STROKE);fallbackEdgeBase.setStrokeWidth(fallbackOuter.getStrokeWidth());
    fallbackOuter.setShader(new LinearGradient(0,0,0,Math.max(1,fallbackH),new int[]{0x20000000,0x08000000,0x55000000,0x08000000,0x20000000},new float[]{0,.15f,.5f,.85f,1},Shader.TileMode.CLAMP));
   }
  }
  c.drawPath(clip,fallbackRim);if(!materialNight){
   c.drawPath(clip,fallbackGlint);
   // Restore the actual captured card in the fine outer strip before its
   // angular ink, so a bright fallback glint cannot wash the outline away.
   if(fallbackEdgeTexture!=haze||fallbackEdgeW!=getWidth()||fallbackEdgeH!=getHeight()||fallbackEdgePad!=materialPad){
    fallbackEdgeTexture=haze;fallbackEdgeW=getWidth();fallbackEdgeH=getHeight();fallbackEdgePad=materialPad;
    if(haze==null){fallbackEdgeBase.setShader(null);fallbackEdgeBase.setColor(0xfff2f2f4);}
    else{BitmapShader edge=new BitmapShader(haze,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);Matrix m=new Matrix();m.setScale((getWidth()+2*materialPad)/(float)haze.getWidth(),(getHeight()+2*materialPad)/(float)haze.getHeight());m.postTranslate(-materialPad,-materialPad);edge.setLocalMatrix(m);fallbackEdgeBase.setColor(Color.WHITE);fallbackEdgeBase.setShader(edge);fallbackEdgeBase.setFilterBitmap(true);}
   }
   c.drawPath(clip,fallbackEdgeBase);c.drawPath(clip,fallbackOuter);
  }c.restoreToCount(save);
  if(lensActive()&&lensW>0&&lensH>0){
   // Low API fallback: same expansion, fade and reuse of existing haze.
   // It is a translucent optical approximation, not native edge refraction.
   lensPath.rewind();float width=lensRight?right.getWidth():left.getWidth(),ox=lensRight?getWidth()-right.getWidth():0;
   float sx=lensGlobal?1f:lensRight?rx:lx,sy=lensGlobal?1f:lensRight?ry:ly;
   float x=lensGlobal?lensX:ox+(lensX-width*.5f)*sx+width*.5f,y=lensGlobal?lensY:(lensY-getHeight()*.5f)*sy+getHeight()*.5f;
   float w=lensW*lensSX,h=lensH*lensSY;
   DockSilhouette.add(lensPath,x-w*.5f,y-h*.5f,w,h,sx,sy,lensRight||lensGlobal&&Math.abs(w-h)<.5f);
   int ls=c.save();c.clipPath(lensPath);lensPaint.setStyle(Paint.Style.FILL);
   int platter=materialNight?DockStyle.DARK_PLATTER:DockStyle.LIGHT_PLATTER;
   lensPaint.setColor(platter);lensPaint.setAlpha(Math.round(Color.alpha(platter)*(1f-lensMix)));c.drawPath(lensPath,lensPaint);
   if(haze!=null){
    lensPaint.setColor(Color.WHITE);lensPaint.setAlpha(Math.round(60*lensMix));
    c.drawBitmap(haze,null,new RectF(-materialPad,-materialPad,getWidth()+materialPad,getHeight()+materialPad),lensPaint);
   }
   lensPaint.setColor(materialNight?0xff606269:0xfff6f6f6);lensPaint.setAlpha(Math.round((haze==null?75:30)*lensMix));c.drawPath(lensPath,lensPaint);
   c.restoreToCount(ls);int edgeClip=c.save();c.clipPath(lensPath);lensPaint.setStyle(Paint.Style.STROKE);
   lensPaint.setStrokeWidth(dp(1.34f));lensPaint.setColor(materialNight?0xff050507:0xff18181a);lensPaint.setAlpha(Math.round(107*lensMix));c.drawPath(lensPath,lensPaint);c.restoreToCount(edgeClip);
  }
 }
 // The executor is replaced at reattach. Its predecessor must never share writable arrays.
 private final ThreadLocal<HazeKernel> scratch=ThreadLocal.withInitial(HazeKernel::new);
 Bitmap gaussianHaze(Bitmap source,int radius,int generation){
  if(generation!=revision)return null;
  int w=source.getWidth(),h=source.getHeight();
  HazeKernel kernel=scratch.get();
  int[] pixels=kernel.prepare(w,h,radius);
  source.getPixels(pixels,0,w,0,0,w,h);
  // The fresh capture is never mutated once submitted. For a constant opaque
  // patch both filtered and sharp textures have exactly these pixels.
  if(HazeKernel.opaqueConstant(pixels))return generation==revision?source:null;
  if(!kernel.filter(()->generation==revision))return null;
  // createBitmap(int[], ...) copies the output. No worker writes to submitted textures.
  return Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888);
 }
}
