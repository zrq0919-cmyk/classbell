package cn.rickystudio.classbell;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.*;
import android.widget.*;
import android.animation.ValueAnimator;

/** Android port of prism_ui NavigationDock/Pill style, GPL-3.0; upstream pinned
 * at c661c8040033daac613f12e8bedae0f4d061e69f. See THIRD_PARTY.md.
 * Flutter-specific capture adapted to Android bitmap + AGSL. */

final class GlassDock extends FrameLayout{
 final ScrollView source;
 final FrameLayout surface,lens;
 final FrameLayout[] planes=new FrameLayout[2];
 final ImageView[] images=new ImageView[2];
 final View[] tints=new View[2];
 final RuntimeShader[] optics=new RuntimeShader[2];
 final FrameSwap swap=new FrameSwap();
 final View pill;
 final LinearLayout[] cells;
 final Glyph[] glyphs;
 final TextView[] texts;
 final int count;final int[] kinds;
 String shaderCode;
 ValueAnimator materialFade;
 View currentBody;
 final OnTab action; int activeTarget,pressedCell=-1,shellEpoch; float cellPitch,lensWidth,downX,downY; boolean touching,dragging;
 boolean night,displayNight,paletteInitialized,lastPaletteDark;
 int selected,previous,accent,fg,muted;
 boolean capturePending=false,effectReady=false,dirty=true;
 int[] priorGeometry=null;
 final View.OnLayoutChangeListener layoutChanged=(v,l,t,r,b,ol,ot,or,ob)->requestBackdrop();
 final ViewTreeObserver.OnPreDrawListener preDraw=()->{inspectBackdrop();return true;};
 ViewTreeObserver observer;
 final String[] titles;
 final ViewTreeObserver.OnScrollChangedListener scrolled=()->requestBackdrop();
 interface OnTab{void select(int i);}
 final Runnable capture=new Runnable(){public void run(){capturePending=false;refresh();}};
 GlassDock(Context c,ScrollView src,boolean dark,int selection,int from,int color,int main,int secondary,String[] titles,int[] kinds,OnTab action){
  super(c);this.action=action;this.titles=titles.clone();this.kinds=kinds.clone();count=titles.length;cells=new LinearLayout[count];glyphs=new Glyph[count];texts=new TextView[count];source=src;night=displayNight=dark;selected=selection;previous=from;accent=color;fg=main;muted=secondary;
  // The stationary dock owns hit testing and backdrop coordinates. Only its entire rendered surface is scaled.
  setElevation(dp(8));setOutlineProvider(null);setClipChildren(false);setClipToPadding(false);
  surface=new FrameLayout(c);surface.setBackground(shape(dark?0xff2e3037:0xfff5f5f6,dp(31),0));surface.setElevation(dp(8));surface.setClipChildren(false);surface.setClipToPadding(false);addView(surface,new LayoutParams(-1,-1));surface.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{surface.setPivotX((r-l)/2f);surface.setPivotY((b-t)/2f);});
  lens=new FrameLayout(c);lens.setBackground(shape(0xff000000,dp(31),0));lens.setClipToOutline(true);surface.addView(lens,new LayoutParams(-1,-1));
  for(int i=0;i<2;i++){
   planes[i]=new FrameLayout(c);planes[i].setVisibility(INVISIBLE);lens.addView(planes[i],new LayoutParams(-1,-1));
   images[i]=new ImageView(c);images[i].setScaleType(ImageView.ScaleType.FIT_XY);planes[i].addView(images[i],new LayoutParams(-1,-1));
   tints[i]=new View(c);planes[i].addView(tints[i],new LayoutParams(-1,-1));
  }
  lens.setBackground(shape(dark?0xff35373f:0xfff0f0f3,dp(31),0));
  pill=new View(c);pill.setBackground(shape(dark?DockStyle.DARK_PLATTER:DockStyle.LIGHT_PLATTER,dp(27),0));surface.addView(pill,new LayoutParams(0,0));
  LinearLayout labels=new LinearLayout(c);labels.setGravity(Gravity.CENTER);labels.setPadding(dp(8),dp(4),dp(8),dp(4));surface.addView(labels,new LayoutParams(-1,-1));
  for(int i=0;i<count;i++){final int idx=i;LinearLayout cell=new LinearLayout(c);cell.setOrientation(1);cell.setGravity(Gravity.CENTER);cell.setFocusable(true);cell.setClickable(true);cell.setSelected(i==selection);
   cells[i]=cell;cell.setContentDescription(titles[i]+(i==selection?"，已选中":""));labels.addView(cell,new LinearLayout.LayoutParams(0,-1,1));cell.setOnClickListener(v->{pressCell(idx);releaseCell();tapShell();selectTab(idx);});
   int textColor=i==selection?(night?DockStyle.DARK_SELECTED_DOCK_TEXT:DockStyle.LIGHT_SELECTED_DOCK_TEXT):fg;Glyph glyph=new Glyph(c,kinds[i],i==selection?DockStyle.ACCENT:fg);glyphs[i]=glyph;cell.addView(glyph,new LinearLayout.LayoutParams(dp(28),dp(28)));
   TextView t=new TextView(c);texts[i]=t;t.setText(titles[i]);t.setTextSize(10);t.setTextColor(textColor);t.setGravity(Gravity.CENTER);t.setTypeface(Typeface.create("sans-serif-medium",0));t.setIncludeFontPadding(false);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(1);cell.addView(t,lp);
  }
  pill.setVisibility(selection>=0?VISIBLE:INVISIBLE);setClickable(true);setFocusable(false);
  addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r-l!=or-ol||b-t!=ob-ot){positionPill();prepareEffect();requestBackdrop();}});
  source.addOnLayoutChangeListener(layoutChanged);if(source.getChildCount()>0)watchBody(source.getChildAt(0));
 }
 void watchBody(View body){
  if(currentBody!=null)currentBody.removeOnLayoutChangeListener(layoutChanged);
  currentBody=body;if(body!=null)body.addOnLayoutChangeListener(layoutChanged);
 }
 void pageContentChanged(View body,boolean dark,int selection,int color,int main,int secondary){
  boolean themeChanged=night!=dark;night=dark;accent=color;fg=main;muted=secondary;
  if(selected!=selection){if(selected>=0)previous=selected;selected=selection;travel(selected);}
  watchBody(body);swap.contentChanged();priorGeometry=null;dirty=true;
  // Keep the old optical plane and palette until a new theme's correct frame is ready.
  if(swap.front<0)displayNight=night;
  syncLabels();requestBackdrop();
 }
 void syncLabels(){
  int normal=displayNight?DockStyle.DARK_TEXT:DockStyle.LIGHT_TEXT;
  int chosen=displayNight?DockStyle.DARK_SELECTED_DOCK_TEXT:DockStyle.LIGHT_SELECTED_DOCK_TEXT;
  for(int i=0;i<count;i++){int color=i==selected?chosen:normal;cells[i].setSelected(i==selected);cells[i].setContentDescription(titles[i]+(i==selected?"，已选中":""));texts[i].setTextColor(color);glyphs[i].brush.setColor(i==selected?DockStyle.ACCENT:normal);glyphs[i].invalidate();}
  if(!paletteInitialized||lastPaletteDark!=displayNight){
   paletteInitialized=true;lastPaletteDark=displayNight;
   pill.setBackground(shape(displayNight?DockStyle.DARK_PLATTER:DockStyle.LIGHT_PLATTER,dp(27),0));
   surface.setBackground(shape(displayNight?0xff2e3037:0xfff5f5f6,dp(31),0));
   lens.setBackground(shape(displayNight?0xff35373f:0xfff0f0f3,dp(31),0));
  }
 }
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 static GradientDrawable shape(int fill,float radius,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(radius);if(stroke!=0)d.setStroke(1,stroke);return d;}
 void positionPill(){
  // _dockLayout for <=3: span W-2*4; lens (span + 2*4*(n-1))/n.
  float span=getWidth()-dp(8);lensWidth=(span+dp(8)*(count-1))/count;cellPitch=count==1?0:lensWidth-dp(8);
  LayoutParams pp=new LayoutParams(Math.max(0,Math.round(lensWidth)),Math.max(0,getHeight()-dp(8)));pp.leftMargin=dp(4);pp.topMargin=dp(4);pill.setLayoutParams(pp);
  pill.setTranslationX((previous>=0&&previous<count?previous:Math.max(0,selected))*cellPitch);
  travel(selected);
 }
 void travel(int index){
  pill.animate().cancel();if(index<0){pill.setVisibility(INVISIBLE);pill.setScaleX(1);pill.setScaleY(1);return;}pill.setVisibility(VISIBLE);
  if(ValueAnimator.areAnimatorsEnabled())pill.animate().translationX(index*cellPitch).scaleX(1f).scaleY(1f).alpha(1f).setDuration(DockMotion.TRAVEL_MS).setInterpolator(DockMotion::spring).start();
  else{pill.setTranslationX(index*cellPitch);pill.setScaleX(1);pill.setScaleY(1);pill.setAlpha(1);}
 }
 void pressCell(int index){
  if(index==pressedCell)return;releaseCell();pressedCell=index;View cell=cells[index];cell.animate().cancel();
  if(ValueAnimator.areAnimatorsEnabled())cell.animate().scaleX(DockMotion.PRESS_SCALE).scaleY(DockMotion.PRESS_SCALE).setDuration(DockMotion.PRESS_MS).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
 }
 void releaseCell(){
  if(pressedCell<0)return;View cell=cells[pressedCell];pressedCell=-1;cell.animate().cancel();
  if(ValueAnimator.areAnimatorsEnabled())cell.animate().scaleX(1).scaleY(1).setDuration(DockMotion.RELEASE_MS).setInterpolator(DockMotion::release).start();
  else{cell.setScaleX(1);cell.setScaleY(1);}
 }
 void pressShell(){
  ++shellEpoch;surface.animate().cancel();if(ValueAnimator.areAnimatorsEnabled())surface.animate().scaleX(DockMotion.SHELL_PRESS_X).scaleY(DockMotion.SHELL_PRESS_Y).setDuration(DockMotion.PRESS_MS).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();else{surface.setScaleX(1);surface.setScaleY(1);}
 }
 void reboundShell(int token){if(token!=shellEpoch)return;surface.animate().scaleX(1).scaleY(1).setDuration(DockMotion.SHELL_RELEASE_MS).setInterpolator(DockMotion::shellRelease).start();}
 void releaseShell(){
  final int token=++shellEpoch;surface.animate().cancel();if(!ValueAnimator.areAnimatorsEnabled()){surface.setScaleX(1);surface.setScaleY(1);return;}
  // A very quick tap is still guaranteed a visible whole-shell compression before rebound.
  if(surface.getScaleX()>.96f)surface.animate().scaleX(DockMotion.SHELL_PRESS_X).scaleY(DockMotion.SHELL_PRESS_Y).setDuration(45).setInterpolator(new android.view.animation.DecelerateInterpolator()).withEndAction(()->reboundShell(token)).start();else reboundShell(token);
 }
 void tapShell(){if(!ValueAnimator.areAnimatorsEnabled())return;final int token=++shellEpoch;surface.animate().cancel();surface.animate().scaleX(DockMotion.SHELL_PRESS_X).scaleY(DockMotion.SHELL_PRESS_Y).setDuration(DockMotion.PRESS_MS).setInterpolator(new android.view.animation.DecelerateInterpolator()).withEndAction(()->reboundShell(token)).start();}
 void selectTab(int next){
  boolean changed=next!=selected;if(changed){if(selected>=0)previous=selected;selected=next;syncLabels();}travel(next);if(changed)action.select(next);
 }
 @Override public boolean onInterceptTouchEvent(android.view.MotionEvent e){return true;}
 @Override public boolean onTouchEvent(android.view.MotionEvent e){
  if(getWidth()<=0||count>1&&cellPitch<=0)return super.onTouchEvent(e);int kind=e.getActionMasked();
  if(kind==MotionEvent.ACTION_DOWN){
   touching=true;dragging=false;downX=e.getX();downY=e.getY();activeTarget=DockMotion.hit(downX,getWidth(),count);pressShell();pressCell(activeTarget);
   // Tap doesn't teleport the platter under the finger. It springs from its actual previous position on release.
   if(ValueAnimator.areAnimatorsEnabled()&&selected>=0){pill.animate().cancel();pill.animate().scaleX(1.045f).scaleY(1.075f).alpha(1f).setDuration(DockMotion.PRESS_MS).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();}
   return true;
  }
  if(kind==MotionEvent.ACTION_MOVE&&touching){
   float slop=ViewConfiguration.get(getContext()).getScaledTouchSlop();if(count>1&&!dragging&&Math.abs(e.getX()-downX)>slop){dragging=true;pill.animate().cancel();}
   if(dragging){float requested=e.getX()-dp(4)-lensWidth/2f;float max=cellPitch*(count-1);float clamped=Math.max(0,Math.min(requested,max));pill.setTranslationX(DockMotion.drag(requested,max,dp(12)));activeTarget=Math.max(0,Math.min(count-1,Math.round(clamped/cellPitch)));pressCell(activeTarget);}
   return true;
  }
  if(kind==MotionEvent.ACTION_CANCEL){touching=false;dragging=false;releaseShell();releaseCell();travel(selected);return true;}
  if(kind==MotionEvent.ACTION_UP&&touching){
   touching=false;int next=dragging?activeTarget:DockMotion.hit(e.getX(),getWidth(),count);boolean inside=e.getY()>=-dp(16)&&e.getY()<=getHeight()+dp(16)&&e.getX()>=-dp(12)&&e.getX()<=getWidth()+dp(12);dragging=false;releaseShell();releaseCell();performClick();if(inside)selectTab(next);else travel(selected);return true;
  }return true;
 }
 @Override public boolean performClick(){super.performClick();return true;}
 void fallback(){if(swap.front>=0)return;displayNight=night;syncLabels();}
 String raw(int id){try(java.io.InputStream in=getResources().openRawResource(id);java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){byte[] b=new byte[4096];for(int n;(n=in.read(b))>=0;)out.write(b,0,n);return out.toString("UTF-8");}catch(java.io.IOException e){throw new IllegalStateException(e);}}
 void prepareEffect(){
  dirty=true;priorGeometry=null;swap.contentChanged();
  // Resize and theme changes never clear a previously valid optical frame.
  effectReady=Build.VERSION.SDK_INT>=31&&getWidth()>0&&isHardwareAccelerated();
  if(!effectReady)fallback();
  else if(Build.VERSION.SDK_INT>=33&&shaderCode==null)shaderCode=raw(cn.rickystudio.classbell.probe.R.raw.prism_pill);
 }
 RenderEffect makeEffect(int slot,Bitmap hazed,int w,int h,boolean dark){
  if(Build.VERSION.SDK_INT>=33&&shaderCode!=null){
   try{
    RuntimeShader optical=optics[slot];if(optical==null){optical=new RuntimeShader(shaderCode);optics[slot]=optical;}
    optical.setFloatUniform("size",getWidth(),getHeight());optical.setFloatUniform("density",getResources().getDisplayMetrics().density);
    float shade=dark?0.218f:244/255f;
    optical.setFloatUniform("tint",shade,shade,dark?.245f:shade,dark?.48f:147/255f);
    optical.setFloatUniform("saturation",dark?1.925f:2.1f);optical.setFloatUniform("rim",dark?.35f:.6f);optical.setFloatUniform("hairline",dark?0f:.35f);
    BitmapShader blurred=new BitmapShader(hazed,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
    Matrix scale=new Matrix();scale.setScale(getWidth()/(float)w,getHeight()/(float)h);blurred.setLocalMatrix(scale);
    blurred.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);optical.setInputShader("haze",blurred);
    RenderEffect effect=RenderEffect.createRuntimeShaderEffect(optical,"source");tints[slot].setBackgroundColor(0x00000000);return effect;
   }catch(RuntimeException ex){optics[slot]=null;}
  }
  tints[slot].setBackground(shape(dark?0x7a38383f:0x93f4f4f4,dp(31),0));
  return RenderEffect.createBlurEffect(dp(15.6f),dp(15.6f),Shader.TileMode.CLAMP);
 }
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
 @Override protected void onAttachedToWindow(){
  super.onAttachedToWindow();observer=getViewTreeObserver();observer.addOnPreDrawListener(preDraw);observer.addOnScrollChangedListener(scrolled);dirty=true;priorGeometry=null;
  if(source.getChildCount()>0)watchBody(source.getChildAt(0));source.removeOnLayoutChangeListener(layoutChanged);source.addOnLayoutChangeListener(layoutChanged);
 }
 int[] geometry(View body){
  int[] from=new int[2],to=new int[2],viewport=new int[2];body.getLocationInWindow(from);getLocationInWindow(to);source.getLocationInWindow(viewport);
  return new int[]{from[0],from[1],to[0],to[1],viewport[0],viewport[1],source.getWidth(),source.getHeight(),body.getWidth(),body.getHeight(),getWidth(),getHeight(),source.getScrollY()};
 }
 void inspectBackdrop(){
  if(!effectReady||!isAttachedToWindow()||source.getChildCount()==0)return;
  View body=source.getChildAt(0);
  if(body.getAlpha()<.999f||!body.isLaidOut()||body.isLayoutRequested())return;
  int[] now=geometry(body);
  if(!java.util.Arrays.equals(priorGeometry,now)){priorGeometry=now;dirty=true;}
  if(dirty&&!capturePending&&swap.writable()>=0&&getWidth()>0&&getHeight()>0){capturePending=true;postDelayed(capture,26);}
 }
 void requestBackdrop(){dirty=true;if(isAttachedToWindow()){postInvalidateOnAnimation();}}
 void refresh(){
  if(!dirty||!effectReady||!isAttachedToWindow()||getWidth()<1||source.getWidth()<1||source.getChildCount()==0||swap.writable()<0)return;
  View body=source.getChildAt(0);if(body.getAlpha()<.999f||!body.isLaidOut()||body.isLayoutRequested())return;
  try{
   int revision=swap.generation,slot=swap.writable();boolean dark=night;int[] g=geometry(body);int w=Math.max(1,getWidth()/2),h=Math.max(1,getHeight()/2);
   // A new immutable texture per delivered frame. Never draw onto the bitmap
   // still held by an ImageView or the render thread. Only sample the current
   // page's child, not the parent scroll view / dock / cached previous page.
   Bitmap fresh=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
   Canvas canvas=new Canvas(fresh);canvas.drawColor(dark?0xff101013:0xfff2f2f7);
   canvas.scale(w/(float)getWidth(),h/(float)getHeight());
   canvas.clipRect(g[4]-g[2],g[5]-g[3],g[4]-g[2]+g[6],g[5]-g[3]+g[7]);
   canvas.translate(g[0]-g[2],g[1]-g[3]);body.draw(canvas);
   // Both optical channels are filtered; refraction still sees differences
   // in surrounding surfaces without preserving sharp glyphs at the rim.
   Bitmap soft=gaussianHaze(fresh,Math.max(1,Math.round(dp(5.5f)*w/(float)getWidth())));
   if(body!=currentBody||!swap.accepts(revision,slot)||!java.util.Arrays.equals(g,geometry(body))){dirty=true;return;}
   Bitmap hazed=gaussianHaze(fresh,Math.max(1,Math.round(dp(15.6f)*w/(float)getWidth())));
   // Only write the inactive layer. The front texture and its shader uniforms
   // remain untouched until the fully prepared next layer is visible.
   RenderEffect nextEffect=makeEffect(slot,hazed,w,h,dark);
   images[slot].setImageBitmap(soft);images[slot].setRenderEffect(nextEffect);
   priorGeometry=g;dirty=false;publish(slot,dark);
  }catch(RuntimeException ex){dirty=false;if(swap.front<0)fallback();}
 }
 void publish(int slot,boolean dark){
  int old=swap.front;boolean fade=swap.shouldFade(ValueAnimator.areAnimatorsEnabled());
  swap.publish(slot,fade);planes[slot].bringToFront();planes[slot].setAlpha(fade?0f:1f);planes[slot].setVisibility(VISIBLE);
  if(!fade){if(old>=0){planes[old].setVisibility(INVISIBLE);planes[old].setAlpha(1);}if(displayNight!=dark){displayNight=dark;syncLabels();}return;}
  // Retain previous valid material at full alpha; crossfade from a fully
  // configured next plane. Rapid changes dirty the latest generation and
  // never retarget a shader that is participating in the active transition.
  materialFade=ValueAnimator.ofFloat(0f,1f);materialFade.setDuration(155);
  materialFade.setInterpolator(new android.view.animation.DecelerateInterpolator());
  materialFade.addUpdateListener(a->{float v=(float)a.getAnimatedValue();planes[slot].setAlpha(v);if(v>=.5f&&displayNight!=dark){displayNight=dark;syncLabels();}});
  materialFade.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator a){
   int previous=swap.finish();planes[slot].setAlpha(1);if(previous>=0&&previous!=slot){planes[previous].setVisibility(INVISIBLE);planes[previous].setAlpha(1);}
   displayNight=dark;syncLabels();materialFade=null;if(dirty)requestBackdrop();
  }});materialFade.start();
 }
 @Override protected void onDetachedFromWindow(){
  if(materialFade!=null){materialFade.cancel();materialFade=null;}
  if(observer!=null&&observer.isAlive()){observer.removeOnPreDrawListener(preDraw);observer.removeOnScrollChangedListener(scrolled);}
  observer=null;removeCallbacks(capture);capturePending=false;dirty=true;priorGeometry=null;
  source.removeOnLayoutChangeListener(layoutChanged);watchBody(null);
  ++shellEpoch;surface.animate().cancel();surface.setScaleX(1);surface.setScaleY(1);pill.animate().cancel();for(View cell:cells)if(cell!=null){cell.animate().cancel();cell.setScaleX(1);cell.setScaleY(1);}pressedCell=-1;touching=dragging=false;
  super.onDetachedFromWindow();
 }
 final class Glyph extends View{
  final Paint brush=new Paint(3);final int kind;
  Glyph(Context ctx,int k,int clr){super(ctx);kind=k;brush.setColor(clr);brush.setStyle(Paint.Style.STROKE);brush.setStrokeCap(Paint.Cap.ROUND);brush.setStrokeJoin(Paint.Join.ROUND);}
  @Override protected void onDraw(Canvas c){super.onDraw(c);c.save();c.scale(getWidth()/28f,getHeight()/28f);brush.setStrokeWidth(2.05f);
   drawGlyph(c);c.restore();
  }
  void drawGlyph(Canvas c){
   if(kind==0){c.drawRoundRect(4,6,24,25,5,5,brush);c.drawLine(9,3,9,8,brush);c.drawLine(19,3,19,8,brush);c.drawLine(4,11,24,11,brush);for(int i=0;i<3;i++)for(int j=0;j<2;j++)c.drawPoint(9+i*5,16+j*4,brush);}
   else if(kind==1){for(int i=0;i<3;i++){float x=9+(i%2)*10,y=7+7*i;c.drawLine(4,y,x-2.6f,y,brush);c.drawLine(x+2.6f,y,24,y,brush);c.drawCircle(x,y,2.5f,brush);}}
   else if(kind==2){c.drawCircle(14,16,9.7f,brush);c.drawLine(11,2,17,2,brush);c.drawLine(14,2,14,6.3f,brush);c.drawLine(21,5.3f,23,7.3f,brush);c.drawLine(20.8f,7.8f,22.1f,6.5f,brush);c.drawLine(14,16,14,9.7f,brush);}
   else{c.drawCircle(14,14,10,brush);c.drawLine(14,4,14,14,brush);c.drawLine(14,14,24,14,brush);}
  }
 }
}
