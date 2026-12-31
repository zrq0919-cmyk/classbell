package cn.rickystudio.classbell;
import android.content.Context;
import android.view.View;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
/** Two touch surfaces over ONE optical renderer, one capture and one RuntimeShader/effect. */
final class SplitDock extends FrameLayout {
 static final int SHADOW_PAD=13;
 final GlassDock left,right;final SharedGlass optics;final LinearLayout controls;final GlassShadow leftShadow=new GlassShadow(),rightShadow=new GlassShadow();int shadowX,shadowY;boolean dark;
 SplitDock(Context context,ScrollView source,boolean dark,int page,int previous,int accent,int fg,int muted,GlassDock.OnTab action){
  super(context);this.dark=dark;setWillNotDraw(false);setClipChildren(false);setClipToPadding(false);setElevation(0);setOutlineProvider(null);
  optics=new SharedGlass(context,source,dark);addView(optics,new FrameLayout.LayoutParams(-1,dp(ImmersiveGeometry.HEIGHT),Gravity.CENTER_VERTICAL));
  controls=new LinearLayout(context);controls.setGravity(Gravity.CENTER_VERTICAL);controls.setClipChildren(false);controls.setClipToPadding(false);addView(controls,new FrameLayout.LayoutParams(-1,dp(ImmersiveGeometry.HEIGHT),Gravity.CENTER_VERTICAL));
  left=new GlassDock(context,source,dark,ImmersiveGeometry.leftIndex(page),ImmersiveGeometry.leftIndex(previous),accent,fg,muted,new String[]{"课表","设置","统计"},new int[]{0,1,3},i->action.select(ImmersiveGeometry.LEFT_PAGES[i]));
  right=new GlassDock(context,source,dark,ImmersiveGeometry.rightIndex(page),ImmersiveGeometry.rightIndex(previous),accent,fg,muted,new String[]{"计时"},new int[]{2},i->action.select(2));
  LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(0,dp(ImmersiveGeometry.HEIGHT),1);l.rightMargin=dp(ImmersiveGeometry.GAP);controls.addView(left,l);controls.addView(right,new LinearLayout.LayoutParams(dp(ImmersiveGeometry.HEIGHT),dp(ImmersiveGeometry.HEIGHT)));
  left.surfaceChanged=right.surfaceChanged=this::syncVisual;optics.bind(left,right);
 }
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 void syncVisual(){optics.syncTransforms();invalidate();}
 void selectPage(int page){
  left.selectIndex(ImmersiveGeometry.leftIndex(page));
  right.selectIndex(ImmersiveGeometry.rightIndex(page));
 }
 void pageContentChanged(View body,boolean dark,int page,int accent,int fg,int muted){this.dark=dark;invalidate();left.pageContentChanged(body,dark,ImmersiveGeometry.leftIndex(page),accent,fg,muted);right.pageContentChanged(body,dark,ImmersiveGeometry.rightIndex(page),accent,fg,muted);optics.pageContentChanged(body,dark);}
 void setShadowPadding(int x,int y){if(x==shadowX&&y==shadowY)return;shadowX=x;shadowY=y;setPadding(x,y,x,y);invalidate();}
 @Override protected void onDraw(android.graphics.Canvas c){super.onDraw(c);float density=getResources().getDisplayMetrics().density;
  int blurPad=Math.max(1,Math.min(shadowY,shadowX));leftShadow.prepare(left.getWidth(),left.getHeight(),blurPad,dark,density);rightShadow.prepare(right.getWidth(),right.getHeight(),blurPad,dark,density);
  leftShadow.draw(c,controls.getLeft()+left.getLeft(),controls.getTop()+left.getTop(),left.surface.getScaleX(),left.surface.getScaleY());rightShadow.draw(c,controls.getLeft()+right.getLeft(),controls.getTop()+right.getTop(),right.surface.getScaleX(),right.surface.getScaleY());
 }
 void requestBackdrop(){optics.requestBackdrop();}
 void setCapturePaused(boolean paused){optics.setCapturePaused(paused);}
 void whenMaterialReady(Runnable listener){optics.whenMaterialReady(listener);}
 void clearMaterialListener(){optics.clearMaterialListener();}
 void showOptics(boolean show){optics.setVisibility(show?View.VISIBLE:View.INVISIBLE);}
}
