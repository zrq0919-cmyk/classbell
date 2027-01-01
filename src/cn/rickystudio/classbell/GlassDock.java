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
 * Touch and labels only. SharedGlass exclusively owns the common native AGSL material. */

final class GlassDock extends FrameLayout{
 final ScrollView source;
 Runnable surfaceChanged=()->{},lensStarted=()->{};boolean nativeGlyphs,transferHidden;
 final FrameLayout surface;
 final View pill;
 final LinearLayout[] cells;
 final Glyph[] glyphs;
 final TextView[] texts;
 final int count;final int[] kinds;


 final OnTab action; int activeTarget,pressedCell=-1,shellEpoch; float cellPitch,lensWidth,downX,downY; boolean touching,dragging;
 float lensAmount;int previewIndex=-1;
 final DragLensMotion lensMotion=new DragLensMotion();boolean lensFramePosted;long lensFrameAt;VelocityTracker lensVelocity;
 final Runnable lensFrame=this::advanceLens;
 LensLabels lensLabels;
 boolean night,displayNight,paletteInitialized,lastPaletteDark;
 int selected,previous,accent,fg,muted;
 final String[] titles;
 interface OnTab{void select(int i);}
 GlassDock(Context c,ScrollView src,boolean dark,int selection,int from,int color,int main,int secondary,String[] titles,int[] kinds,OnTab action){
  super(c);this.action=action;this.titles=titles.clone();this.kinds=kinds.clone();count=titles.length;cells=new LinearLayout[count];glyphs=new Glyph[count];texts=new TextView[count];source=src;night=displayNight=dark;selected=selection;previous=from;accent=color;fg=main;muted=secondary;
  // The stationary dock owns hit testing and backdrop coordinates. Only its entire rendered surface is scaled.
  setElevation(0);setOutlineProvider(null);setClipChildren(false);setClipToPadding(false);
  surface=new FrameLayout(c);surface.setElevation(0);surface.setClipChildren(false);surface.setClipToPadding(false);addView(surface,new LayoutParams(-1,-1));surface.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{surface.setPivotX((r-l)/2f);surface.setPivotY((b-t)/2f);});
  pill=new View(c);pill.setBackground(new DockSilhouette.Chip(dark?DockStyle.DARK_PLATTER:DockStyle.LIGHT_PLATTER,count==1));surface.addView(pill,new LayoutParams(0,0));
  LinearLayout labels=lensLabels=new LensLabels(c);labels.setGravity(Gravity.CENTER);labels.setPadding(0,dp(ImmersiveGeometry.INSET),0,dp(ImmersiveGeometry.INSET));surface.addView(labels,new LayoutParams(-1,-1));
  for(int i=0;i<count;i++){final int idx=i;LinearLayout cell=new LinearLayout(c);cell.setOrientation(1);cell.setGravity(Gravity.CENTER);cell.setFocusable(true);cell.setClickable(true);cell.setSelected(i==selection);
   int bias=ImmersiveGeometry.contentBias(dp(ImmersiveGeometry.INSET),count,i);cell.setPadding(Math.max(0,bias),0,Math.max(0,-bias),0);
   cells[i]=cell;cell.setContentDescription(titles[i]+(i==selection?"，已选中":""));labels.addView(cell,new LinearLayout.LayoutParams(0,-1,1));cell.setOnClickListener(v->{if(selected>=0&&!transferHidden){liftAt(idx);finishLens(idx);}selectTab(idx);});
   int textColor=i==selection?(night?DockStyle.DARK_SELECTED_DOCK_TEXT:DockStyle.LIGHT_SELECTED_DOCK_TEXT):fg;Glyph glyph=new Glyph(c,kinds[i],i==selection?DockStyle.ACCENT:fg);glyphs[i]=glyph;cell.addView(glyph,new LinearLayout.LayoutParams(dp(ImmersiveGeometry.ICON),dp(ImmersiveGeometry.ICON)));
   TextView t=new TextView(c);texts[i]=t;t.setText(titles[i]);t.setTextSize(ImmersiveGeometry.LABEL_SP);t.setTextColor(textColor);t.setGravity(Gravity.CENTER);t.setTypeface(Typeface.create("sans-serif-medium",0));t.setIncludeFontPadding(false);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(ImmersiveGeometry.SCALE);cell.addView(t,lp);
  }
  pill.setVisibility(selection>=0?VISIBLE:INVISIBLE);setClickable(true);setFocusable(false);
  addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r-l!=or-ol||b-t!=ob-ot){positionPill();surfaceChanged.run();}});
 }
 void pageContentChanged(View body,boolean dark,int selection,int color,int main,int secondary){
  night=displayNight=dark;accent=color;fg=main;muted=secondary;
  if(selected!=selection)selectIndex(selection);else syncLabels();
 }
 void selectIndex(int index){
  if(selected==index)return;
  if(selected>=0)previous=selected;
  selected=index;syncLabels();travel(index);surfaceChanged.run();
 }
 void syncLabels(){
  int normal=displayNight?DockStyle.DARK_TEXT:DockStyle.LIGHT_TEXT;
  int chosen=displayNight?DockStyle.DARK_SELECTED_DOCK_TEXT:DockStyle.LIGHT_SELECTED_DOCK_TEXT;
  for(int i=0;i<count;i++){int visual=selected;int color=i==visual?chosen:normal;cells[i].setSelected(i==selected);cells[i].setContentDescription(titles[i]+(i==selected?"，已选中":""));texts[i].setTextColor(color);glyphs[i].brush.setColor(i==visual?DockStyle.ACCENT:normal);glyphs[i].invalidate();}
  if(!paletteInitialized||lastPaletteDark!=displayNight){
   paletteInitialized=true;lastPaletteDark=displayNight;
   pill.setBackground(new DockSilhouette.Chip(displayNight?DockStyle.DARK_PLATTER:DockStyle.LIGHT_PLATTER,count==1));

  }
 }
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 static GradientDrawable shape(int fill,float radius,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(radius);if(stroke!=0)d.setStroke(1,stroke);return d;}
 void positionPill(){
  // Use one rounded inset on all sides, including the drag origin.
  int inset=dp(ImmersiveGeometry.INSET);
  float span=getWidth()-2*inset;lensWidth=(span+2*inset*(count-1))/count;cellPitch=count==1?0:lensWidth-2*inset;
  LayoutParams pp=new LayoutParams(Math.max(0,Math.round(lensWidth)),Math.max(0,getHeight()-2*inset));pp.leftMargin=inset;pp.topMargin=inset;pill.setLayoutParams(pp);
  int start=previous>=0&&previous<count?previous:Math.max(0,selected);
  lensMotion.jump(start);applyLensPose();
  pill.setTranslationX(start*cellPitch);
  travel(selected);surfaceChanged.run();
 }
 void travel(int index){
  pill.animate().cancel();
  if(index<0){if(!touching&&!lensMotion.dropping){lensMotion.jump(Math.max(0,previous));applyLensPose();}pill.setVisibility(INVISIBLE);surfaceChanged.run();return;}
  pill.setVisibility(transferHidden?INVISIBLE:VISIBLE);lensMotion.travel(index);
  if(!ValueAnimator.areAnimatorsEnabled()){lensMotion.jump(index);applyLensPose();}else scheduleLens();
 }
 void showDragPreview(int i){if(previewIndex==i)return;previewIndex=i;}
 void scheduleLens(){if(!lensFramePosted){lensFramePosted=true;postOnAnimation(lensFrame);}}
 void advanceLens(){
  lensFramePosted=false;long now=System.nanoTime();double dt=lensFrameAt==0?1.0/60:Math.min(.05,Math.max(.001,(now-lensFrameAt)/1e9));lensFrameAt=now;
  lensMotion.step(dt);applyLensPose();
  if(lensMotion.moving())scheduleLens();else lensFrameAt=0;
 }
 void applyLensPose(){
  float old=lensAmount;lensAmount=lensMotion.amount();
  boolean raised=lensAmount>DragLensMotion.ACTIVE;
  if(!transferHidden&&(raised||selected>=0))pill.setVisibility(VISIBLE);else pill.setVisibility(INVISIBLE);
  pill.setTranslationX((float)lensMotion.position.value*cellPitch);
  float density=getResources().getDisplayMetrics().density;
  float shell=lensMotion.shellScale(getWidth(),density);surface.setScaleX(shell);surface.setScaleY(shell);
  // The shader composes the fading platter under the raised lens exactly
  // as _Lens + _GlassLens. At rest the original Android chip is unchanged.
  float sx=raised?lensMotion.sx(Math.max(1,pill.getWidth()),density):1f;
  float sy=raised?lensMotion.sy(Math.max(1,pill.getHeight()),density):1f;
  if(count==1){float radiusScale=Math.min(sx,sy);sx=sy=radiusScale;}
  pill.setScaleX(sx);pill.setScaleY(sy);
  pill.setAlpha(raised?0f:1f);
  if((old>DragLensMotion.ACTIVE)!=raised)syncLabels();
  if(lensLabels!=null)lensLabels.invalidate();surfaceChanged.run();
 }
 void liftAt(int index){
  lensStarted.run();
  lensMotion.press(index);
  if(!ValueAnimator.areAnimatorsEnabled()){lensMotion.position.jump(index);lensMotion.lift.jump(1);lensMotion.swell.jump(0);applyLensPose();}else scheduleLens();
 }
 void finishLens(int rest){
  showDragPreview(-1);
  lensMotion.release(Math.max(0,rest));
  if(!ValueAnimator.areAnimatorsEnabled()){lensMotion.jump(Math.max(0,rest));applyLensPose();}else scheduleLens();
 }
 void hideForTransfer(boolean hidden){
  if(transferHidden==hidden)return;
  transferHidden=hidden;
  if(hidden)cancelSiblingLens();
  pill.setVisibility(!hidden&&selected>=0?VISIBLE:INVISIBLE);
  if(lensLabels!=null)lensLabels.invalidate();surfaceChanged.run();
 }
 void setNativeGlyphs(boolean value){if(nativeGlyphs==value)return;nativeGlyphs=value;if(lensLabels!=null)lensLabels.invalidate();}
 void cancelSiblingLens(){
  if(lensAmount<=DragLensMotion.ACTIVE&&!touching&&!lensMotion.moving())return;
  touching=dragging=false;if(lensVelocity!=null){lensVelocity.recycle();lensVelocity=null;}
  removeCallbacks(lensFrame);lensFramePosted=false;lensFrameAt=0;
  lensMotion.jump(Math.max(0,selected));showDragPreview(-1);applyLensPose();
 }
 // Only actual Android glyph/text coverage is cached. Red channel is icon,
 // green channel is text; the shader tints, magnifies, refracts and clips
 // the same content once. Nothing captures the page or recompiles a shader.
 final class LensLabels extends LinearLayout{
  final Path lensClip=new Path();
  final Paint iconMask=new Paint(Paint.ANTI_ALIAS_FLAG),textMask=new Paint(Paint.ANTI_ALIAS_FLAG),iconTint=new Paint(Paint.ANTI_ALIAS_FLAG);
  LensLabels(Context c){super(c);
   iconMask.setColorFilter(new PorterDuffColorFilter(Color.RED,PorterDuff.Mode.SRC_IN));
   textMask.setColorFilter(new PorterDuffColorFilter(Color.GREEN,PorterDuff.Mode.SRC_IN));
   iconTint.setColorFilter(new PorterDuffColorFilter(DockStyle.ACCENT,PorterDuff.Mode.SRC_IN));
  }
  int geometryKey(){
   int key=getWidth()*31+getHeight();
   for(int i=0;i<count;i++){
    View cell=cells[i],glyph=glyphs[i],text=texts[i];
    if(cell==null||glyph==null||text==null)return 0;
    key=boundsKey(boundsKey(boundsKey(key,cell),glyph),text);
    key=key*31+Float.floatToIntBits(texts[i].getTextSize());key=key*31+texts[i].getText().hashCode();
   }
   return key;
  }
  int boundsKey(int key,View v){key=key*31+v.getLeft();key=key*31+v.getTop();key=key*31+v.getWidth();return key*31+v.getHeight();}
  void drawMask(Canvas c,View child,View cell,Paint filter,float offset){
   int saved=c.save();c.translate(offset+getLeft()+cell.getLeft()+child.getLeft(),getTop()+cell.getTop()+child.getTop());
   int layer=c.saveLayer(0,0,child.getWidth(),child.getHeight(),filter);child.draw(c);c.restoreToCount(layer);c.restoreToCount(saved);
  }
  void drawGlyphAtlas(Canvas c,float offset){
   for(int i=0;i<count;i++){drawMask(c,glyphs[i],cells[i],iconMask,offset);drawMask(c,texts[i],cells[i],textMask,offset);}
  }
  @Override protected void dispatchDraw(Canvas canvas){
   // Native optical pass draws ALL glyph pixels while active; never repeat
   // them here. The original accessible views remain measured/interactive.
   if(nativeGlyphs)return;
   if(transferHidden||lensAmount<=DragLensMotion.ACTIVE||pill.getWidth()<=0){super.dispatchDraw(canvas);return;}
   lensClip.rewind();float w=pill.getWidth()*pill.getScaleX(),h=pill.getHeight()*pill.getScaleY();
   float cx=pill.getLeft()+pill.getTranslationX()+pill.getWidth()*.5f-getLeft(),cy=pill.getTop()+pill.getHeight()*.5f-getTop();
   DockSilhouette.add(lensClip,cx-w*.5f,cy-h*.5f,w,h,1,1,count==1);
   // Canvas fallback: exactly one outside/inside cut, blue icons only;
   // retain text's black/white colour. Hardware adds true refraction.
   int outer=canvas.save();canvas.clipOutPath(lensClip);super.dispatchDraw(canvas);canvas.restoreToCount(outer);
   int inner=canvas.save();canvas.clipPath(lensClip);float zoom=1+.16f*lensAmount;
   for(int i=0;i<count;i++){
    View child=cells[i];int mark=canvas.save();canvas.scale(zoom,zoom,(child.getLeft()+child.getRight()+child.getPaddingLeft()-child.getPaddingRight())*.5f,(child.getTop()+child.getBottom())*.5f);
    drawMask(canvas,glyphs[i],child,iconTint,0);drawMask(canvas,texts[i],child,null,0);canvas.restoreToCount(mark);
   }
   canvas.restoreToCount(inner);
  }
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
 // A completed theme snapshot will be reused for 1380ms and possibly as the reverse source.
 boolean settledForTheme(){
  if(transferHidden||touching||pressedCell>=0||lensAmount>.001f||!atRest(surface))return false;
  if(selected>=0&&(!atRest(pill)||Math.abs(pill.getTranslationX()-selected*cellPitch)>.25f))return false;
  for(View cell:cells)if(!atRest(cell))return false;
  return true;
 }
 static boolean atRest(View v){
  return Math.abs(v.getScaleX()-1f)+Math.abs(v.getScaleY()-1f)<.001f;
 }
 void invalidateShadow(){surfaceChanged.run();}
 void pressShell(){
  ++shellEpoch;surface.animate().cancel();if(ValueAnimator.areAnimatorsEnabled())surface.animate().setUpdateListener(a->invalidateShadow()).scaleX(DockMotion.SHELL_PRESS_X).scaleY(DockMotion.SHELL_PRESS_Y).setDuration(DockMotion.PRESS_MS).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();else{surface.setScaleX(1);surface.setScaleY(1);}
 }
 void reboundShell(int token){if(token!=shellEpoch)return;surface.animate().setUpdateListener(a->invalidateShadow()).scaleX(1).scaleY(1).setDuration(DockMotion.SHELL_RELEASE_MS).setInterpolator(DockMotion::shellRelease).start();}
 void releaseShell(){
  final int token=++shellEpoch;surface.animate().cancel();if(!ValueAnimator.areAnimatorsEnabled()){surface.setScaleX(1);surface.setScaleY(1);return;}
  // A very quick tap is still guaranteed a visible whole-shell compression before rebound.
  if(surface.getScaleX()>.96f)surface.animate().setUpdateListener(a->invalidateShadow()).scaleX(DockMotion.SHELL_PRESS_X).scaleY(DockMotion.SHELL_PRESS_Y).setDuration(45).setInterpolator(new android.view.animation.DecelerateInterpolator()).withEndAction(()->reboundShell(token)).start();else reboundShell(token);
 }
 void tapShell(){if(!ValueAnimator.areAnimatorsEnabled())return;final int token=++shellEpoch;surface.animate().cancel();surface.animate().setUpdateListener(a->invalidateShadow()).scaleX(DockMotion.SHELL_PRESS_X).scaleY(DockMotion.SHELL_PRESS_Y).setDuration(DockMotion.PRESS_MS).setInterpolator(new android.view.animation.DecelerateInterpolator()).withEndAction(()->reboundShell(token)).start();}
 void selectTab(int next){
  if(next==selected){travel(next);return;}
  selectIndex(next);action.select(next);
 }
 @Override public boolean onInterceptTouchEvent(android.view.MotionEvent e){return true;}
 @Override public boolean onTouchEvent(android.view.MotionEvent e){
  if(getWidth()<=0||count>1&&cellPitch<=0)return super.onTouchEvent(e);int kind=e.getActionMasked();
  if(kind==MotionEvent.ACTION_DOWN){
   touching=true;dragging=false;downX=e.getX();downY=e.getY();activeTarget=count>1?DragLensMotion.nearest((downX-dp(ImmersiveGeometry.INSET)-lensWidth/2f)/cellPitch,count-1):DockMotion.hit(downX,getWidth(),count);if(count>1){if(lensVelocity!=null)lensVelocity.recycle();lensVelocity=VelocityTracker.obtain();lensVelocity.addMovement(e);}
   if(selected>=0&&!transferHidden)liftAt(activeTarget);
   return true;
  }
  if(kind==MotionEvent.ACTION_MOVE&&touching){
   if(lensVelocity!=null)lensVelocity.addMovement(e);
   float slop=ViewConfiguration.get(getContext()).getScaledTouchSlop();if(count>1&&!dragging&&Math.abs(e.getX()-downX)>slop)dragging=true;
   if(dragging){if(!lensMotion.held&&!transferHidden)liftAt(activeTarget);double requested=(e.getX()-dp(ImmersiveGeometry.INSET)-lensWidth/2f)/cellPitch;
    double target=DragLensMotion.position(requested,count-1);lensMotion.slide(target);
    int crossed=DragLensMotion.nearest(target,count-1);
    // Each discrete crossed cell, including multiple cells in a sampled MOVE.
    // The previous target is the touch-down cell, not the committed page.
    int step=Integer.compare(crossed,activeTarget);
    for(int i=activeTarget;i!=crossed;i+=step)TabTouchFeedback.pulse(this,i,i+step,true);
    activeTarget=crossed;showDragPreview(activeTarget);
    if(!ValueAnimator.areAnimatorsEnabled()){lensMotion.position.jump(target);applyLensPose();}else scheduleLens();
   }
   return true;
  }
  if(kind==MotionEvent.ACTION_CANCEL){touching=false;dragging=false;if(lensVelocity!=null){lensVelocity.recycle();lensVelocity=null;}releaseCell();if(lensMotion.held)finishLens(selected>=0?selected:previous);travel(selected);return true;}
  if(kind==MotionEvent.ACTION_UP&&touching){
   touching=false;int next=count>1?activeTarget:DockMotion.hit(e.getX(),getWidth(),count);
   if(lensVelocity!=null){lensVelocity.addMovement(e);lensVelocity.computeCurrentVelocity(1000);
    if(dragging)next=DragLensMotion.fling(lensMotion.position.target,lensVelocity.getXVelocity()/Math.max(1,cellPitch),activeTarget,count-1);
    lensVelocity.recycle();lensVelocity=null;
   }
   boolean inside=e.getY()>=-dp(16)&&e.getY()<=getHeight()+dp(16)&&e.getX()>=-dp(12)&&e.getX()<=getWidth()+dp(12);dragging=false;releaseCell();performClick();
   if(lensMotion.held)finishLens(inside?next:selected>=0?selected:previous);if(inside)selectTab(next);else travel(selected);return true;
  }return true;
 }
 @Override public boolean performClick(){super.performClick();return true;}
 @Override protected void onDetachedFromWindow(){
  removeCallbacks(lensFrame);lensFramePosted=false;lensFrameAt=0;if(lensVelocity!=null){lensVelocity.recycle();lensVelocity=null;}lensMotion.jump(Math.max(0,selected));lensAmount=0;showDragPreview(-1);pill.setAlpha(1f);syncLabels();++shellEpoch;surface.animate().cancel();surface.setScaleX(1);surface.setScaleY(1);pill.animate().cancel();for(View cell:cells)if(cell!=null){cell.animate().cancel();cell.setScaleX(1);cell.setScaleY(1);}pressedCell=-1;touching=dragging=false;surfaceChanged.run();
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
