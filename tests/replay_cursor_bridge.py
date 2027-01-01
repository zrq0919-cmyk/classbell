"""Actual SplitDock selection and bridge lifecycle with frame/animation host stubs."""
from pathlib import Path
import subprocess as sp
s=Path('src/cn/rickystudio/classbell');o=Path('out/cursor-bridge-replay');o.mkdir(parents=True,exist_ok=True)
code=(s/'SplitDock.java').read_text(encoding='utf8')
def piece(a,b):
    start=code.index(a);return code[start:code.index(b,start)]
logic=piece(' DockMotion.Cursor cursorAt(', ' // One travelling chip')
bridge=piece('  boolean running()', '  @Override protected void onDraw(Canvas c)')
bridge=bridge.replace('new android.view.animation.LinearInterpolator()', 'new Object()').replace('new android.animation.AnimatorListenerAdapter()', 'new AnimatorListenerAdapter()').replace('android.animation.Animator a','ValueAnimator a')
# Actual parent route + animation lifecycle; only platform drawing and scheduling are substituted.
fixture="""package cn.rickystudio.classbell;
public final class CursorReplay {
 static final int VISIBLE=0,INVISIBLE=4;
 static class View {
  float x,sx=1,sy=1;int l,t,w,h,visibility=VISIBLE;
  View(int l,int t,int w,int h){this.l=l;this.t=t;this.w=w;this.h=h;}
  int getLeft(){return l;} int getTop(){return t;} int getWidth(){return w;} int getHeight(){return h;}
  float getTranslationX(){return x;}float getScaleX(){return sx;}float getScaleY(){return sy;}
 }
 static class GlassDock extends View {
  final View pill,surface; final float cellPitch;int selected;boolean transferHidden;
  GlassDock(int left,int width,int chosen){super(left,0,width,50);
   selected=chosen;cellPitch=width==50?0:(width-16)/3f;
   pill=new View(4,4,width==50?42:Math.round(cellPitch+8),42);
   surface=new View(0,0,width,50);pill.x=Math.max(0,chosen)*cellPitch;
   pill.visibility=chosen>=0?VISIBLE:INVISIBLE;
  }
  void hideForTransfer(boolean hidden){transferHidden=hidden;pill.visibility=!hidden&&selected>=0?VISIBLE:INVISIBLE;}
  void selectIndex(int index){selected=index;pill.x=Math.max(index,0)*cellPitch;pill.visibility=!transferHidden&&selected>=0?VISIBLE:INVISIBLE;}
 }
 interface Update{void update(ValueAnimator value);}
 static class AnimatorListenerAdapter{public void onAnimationEnd(ValueAnimator a){}}
 static class ValueAnimator {
  static boolean enabled=true; boolean cancelled;float fraction;
  Update update;AnimatorListenerAdapter listener;
  static boolean areAnimatorsEnabled(){return enabled;}
  static ValueAnimator ofFloat(float a,float b){return new ValueAnimator();}
  void setInterpolator(Object i){}void setDuration(int d){}void addUpdateListener(Update u){update=u;}
  void addListener(AnimatorListenerAdapter l){listener=l;}
  void start(){frame(0);}void frame(float f){fraction=f;update.update(this);if(f>=1)listener.onAnimationEnd(this);}
  void cancel(){cancelled=true;listener.onAnimationEnd(this);}
  Object getAnimatedValue(){return fraction;}
 }
 final GlassDock left=new GlassDock(0,219,0),right=new GlassDock(227,50,-1);
 final CursorBridge bridge=new CursorBridge();int cursorPage=0;
 int dp(int n){return n;}
"""
fixture+=logic+'\n final class CursorBridge { DockMotion.Cursor pose; ValueAnimator motion; int visibility=INVISIBLE; void setVisibility(int v){visibility=v;} void invalidate(){}\n'+bridge+'}\n'
fixture+="""
 static int count;
 static void ok(boolean b,String why){count++;if(!b)throw new AssertionError(why);}
 void one(){ok((left.pill.visibility==VISIBLE?1:0)+(right.pill.visibility==VISIBLE?1:0)+(bridge.visibility==VISIBLE?1:0)==1,"exactly one visible selection");}
 public static void main(String[]args){
  CursorReplay d=new CursorReplay();d.one();
  for(int page:new int[]{0,1,3}){
   d.selectPage(page);d.one();d.selectPage(2);d.one();
   ok(d.bridge.running()&&d.left.transferHidden&&d.right.transferHidden,"cross begins from left");
   ValueAnimator old=d.bridge.motion;old.frame(.30f);d.one();
   float x=d.bridge.pose.x,y=d.bridge.pose.y,w=d.bridge.pose.w;ok(x>d.cursorAt(page,false).x&&x<d.cursorAt(2,false).x,"travels across gap");
   d.selectPage(page);d.one();
   ok(d.bridge.pose.x==x&&d.bridge.pose.y==y&&d.bridge.pose.w==w,"reverse starts from live pose");
   old.frame(1f);d.one();ok(d.bridge.running(),"stale completion cannot hide newer cursor");
   d.bridge.motion.frame(1f);d.one();ok(!d.bridge.running()&&d.left.pill.visibility==VISIBLE,"reverse settles");
   d.selectPage(2);d.one();d.bridge.motion.frame(1f);d.one();ok(d.right.pill.visibility==VISIBLE&&!d.bridge.running(),"timer settles");
   d.selectPage(page);d.one();d.bridge.motion.frame(1f);d.one();ok(d.left.pill.visibility==VISIBLE,"return settles");
  }
  d.selectPage(2);d.bridge.motion.frame(.4f);d.one();d.selectPage(1);d.bridge.motion.frame(.2f);d.one();
  d.selectPage(3);d.one();d.bridge.motion.frame(1f);d.one();ok(d.left.selected==2,"most recent destination wins");
  ValueAnimator.enabled=false;d.selectPage(2);d.one();ok(!d.bridge.running()&&d.right.pill.visibility==VISIBLE,"reduce motion");
  ValueAnimator.enabled=true;d.selectPage(0);d.one();d.bridge.stop();d.one();ok(d.left.pill.visibility==VISIBLE,"detach/resize settles destination");
  System.out.println("Actual SplitDock route and CursorBridge lifecycle: "+count+" checks passed");
 }
}
"""
(o/'CursorReplay.java').write_text(fixture,encoding='utf8')
sp.run(['javac','-encoding','UTF-8','-d',o,o/'CursorReplay.java',s/'DockMotion.java',s/'ImmersiveGeometry.java',s/'DialGeometry.java'],check=True)
sp.run(['java','-cp',o,'cn.rickystudio.classbell.CursorReplay'],check=True)
