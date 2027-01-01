package cn.rickystudio.classbell;
import android.content.Context;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
/** Two touch surfaces over ONE optical renderer, one capture and one RuntimeShader/effect. */
final class SplitDock extends FrameLayout {
 static final int SHADOW_PAD=13;
 final GlassDock left,right;final SharedGlass optics;final LinearLayout controls;int shadowX,shadowY;boolean dark;
 final CursorBridge bridge;int cursorPage;
 SplitDock(Context context,ScrollView source,boolean dark,int page,int previous,int accent,int fg,int muted,GlassDock.OnTab action){
  super(context);this.dark=dark;cursorPage=page;setWillNotDraw(true);setClipChildren(false);setClipToPadding(false);setElevation(0);setOutlineProvider(null);
  optics=new SharedGlass(context,source,dark);addView(optics,new FrameLayout.LayoutParams(-1,dp(ImmersiveGeometry.HEIGHT),Gravity.CENTER_VERTICAL));
  bridge=new CursorBridge();
  controls=new LinearLayout(context);controls.setGravity(Gravity.CENTER_VERTICAL);controls.setClipChildren(false);controls.setClipToPadding(false);addView(controls,new FrameLayout.LayoutParams(-1,dp(ImmersiveGeometry.HEIGHT),Gravity.CENTER_VERTICAL));
  left=new GlassDock(context,source,dark,ImmersiveGeometry.leftIndex(page),ImmersiveGeometry.leftIndex(previous),accent,fg,muted,new String[]{"课表","设置","统计"},new int[]{0,1,3},i->action.select(ImmersiveGeometry.LEFT_PAGES[i]));
  right=new GlassDock(context,source,dark,ImmersiveGeometry.rightIndex(page),ImmersiveGeometry.rightIndex(previous),accent,fg,muted,new String[]{"计时"},new int[]{2},i->action.select(2));
  LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(0,dp(ImmersiveGeometry.HEIGHT),1);l.rightMargin=dp(ImmersiveGeometry.GAP);controls.addView(left,l);controls.addView(right,new LinearLayout.LayoutParams(dp(ImmersiveGeometry.HEIGHT),dp(ImmersiveGeometry.HEIGHT)));
  left.surfaceChanged=right.surfaceChanged=this::syncVisual;left.lensStarted=right::cancelSiblingLens;right.lensStarted=left::cancelSiblingLens;optics.bind(left,right);
 }
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 void syncVisual(){optics.syncTransforms();invalidate();}
 DockMotion.Cursor cursorAt(int page,boolean current){
  GlassDock d=page==2?right:left;
  int index=page==2?0:ImmersiveGeometry.leftIndex(page);
  int w=d.pill.getWidth(),h=d.pill.getHeight();
  float x=d.pill.getLeft()+w*.5f+(current?d.pill.getTranslationX():index*d.cellPitch),y=d.pill.getTop()+h*.5f;
  if(current){float sx=d.surface.getScaleX(),sy=d.surface.getScaleY();
   return new DockMotion.Cursor(d.getLeft()+d.getWidth()*.5f+(x-d.getWidth()*.5f)*sx,d.getHeight()*.5f+(y-d.getHeight()*.5f)*sy,w*sx,h*sy);}
  return new DockMotion.Cursor(d.getLeft()+x,y,w,h);
 }
 void selectPage(int page){
  boolean running=bridge.running(),cross=(page==2)!=(cursorPage==2);
  boolean move=page!=cursorPage&&(cross||running)&&ValueAnimator.areAnimatorsEnabled()
   &&left.pill.getWidth()>0&&right.pill.getWidth()>0;
  DockMotion.Cursor start=move?(running?bridge.pose():cursorAt(cursorPage,true)):null;
  GlassDock departing=cursorPage==2?right:left;
  float lift=running?bridge.cross.amount():departing.lensAmount;
  double jelly=running?bridge.cross.jelly():departing.lensMotion.jelly.value;
  float velocity=running?bridge.cross.velocity():(float)(departing.lensMotion.position.velocity*departing.cellPitch);
  GlassDock arriving=page==2?right:left;
  if(page!=cursorPage&&!arriving.bodyFeedback.busy())arriving.tapShell();
  if(move){left.hideForTransfer(true);right.hideForTransfer(true);}
  cursorPage=page;
  left.selectIndex(ImmersiveGeometry.leftIndex(page));
  right.selectIndex(ImmersiveGeometry.rightIndex(page));
  if(move)bridge.start(start,cursorAt(page,false),lift,jelly,velocity);
  else if(running&&!ValueAnimator.areAnimatorsEnabled())bridge.stop();
 }
 // The moving selector is the existing optical pass in global coordinates.
 // No overlay View, extra backdrop, or independent shader.
 final class CursorBridge {
  DragLensMotion.Cross cross;long frameAt;
  final Runnable frame=this::advance;
  boolean running(){return cross!=null;}
  DockMotion.Cursor pose(){return cross.pose;}
  void start(DockMotion.Cursor from,DockMotion.Cursor to,float lift,double jelly,float velocity){
   removeCallbacks(frame);frameAt=0;
   cross=new DragLensMotion.Cross(from,to,left.cellPitch,getResources().getDisplayMetrics().density,lift,jelly,velocity);
   publish();postOnAnimation(frame);
  }
  void publish(){
   optics.transferCursor(cross.pose,cross.amount(),cross.sx(),cross.sy());
  }
  void advance(){
   if(cross==null)return;
   long now=System.nanoTime();double dt=frameAt==0?1.0/60:Math.min(.05,Math.max(.001,(now-frameAt)/1e9));frameAt=now;
   cross.step(dt);
   if(cross.active()){publish();postOnAnimation(frame);}else stop();
  }
  void stop(){
   removeCallbacks(frame);cross=null;frameAt=0;optics.transferCursor(null,0,1,1);
   left.hideForTransfer(false);right.hideForTransfer(false);
  }
 }
 @Override protected void onDetachedFromWindow(){bridge.stop();super.onDetachedFromWindow();}
 @Override protected void onSizeChanged(int w,int h,int ow,int oh){if(bridge!=null&&bridge.running())bridge.stop();super.onSizeChanged(w,h,ow,oh);}
 void pageContentChanged(View body,boolean dark,int page,int accent,int fg,int muted){this.dark=dark;invalidate();left.pageContentChanged(body,dark,ImmersiveGeometry.leftIndex(page),accent,fg,muted);right.pageContentChanged(body,dark,ImmersiveGeometry.rightIndex(page),accent,fg,muted);optics.pageContentChanged(body,dark);}
 void setShadowPadding(int x,int y){if(x==shadowX&&y==shadowY)return;shadowX=x;shadowY=y;setPadding(x,y,x,y);invalidate();}
 void requestBackdrop(){optics.requestBackdrop();}
 void setCapturePaused(boolean paused){optics.setCapturePaused(paused);}
 void whenMaterialReady(Runnable listener){optics.whenMaterialReady(listener);}
 void clearMaterialListener(){optics.clearMaterialListener();}
 void showOptics(boolean show){optics.setVisibility(show?View.VISIBLE:View.INVISIBLE);}
}
