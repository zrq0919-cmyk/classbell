"""Actual SplitDock route and optical bridge lifecycle; platform frame/renderer stubs only."""
from pathlib import Path
import subprocess as sp
import sys
s=Path('src/cn/rickystudio/classbell');o=Path('out/cursor-bridge-replay');o.mkdir(parents=True,exist_ok=True)
code=(s/'SplitDock.java').read_text(encoding='utf8')
def piece(a,b):
    start=code.index(a);return code[start:code.index(b,start)]
logic=piece(' DockMotion.Cursor cursorAt(', ' // The moving selector')
bridge=piece(' final class CursorBridge {', ' @Override protected void onDetachedFromWindow()')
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
  final DragLensMotion lensMotion=new DragLensMotion();final DockMotion.ShellFeedback bodyFeedback=new DockMotion.ShellFeedback();float lensAmount;
  void tapShell(){if(ValueAnimator.areAnimatorsEnabled()){bodyFeedback.press();bodyFeedback.release();}}
  GlassDock(int left,int width,int chosen){super(left,0,width,50);
   selected=chosen;cellPitch=width==50?0:(width-16)/3f;
   pill=new View(4,4,width==50?42:Math.round(cellPitch+8),42);
   surface=new View(0,0,width,50);pill.x=Math.max(0,chosen)*cellPitch;
   pill.visibility=chosen>=0?VISIBLE:INVISIBLE;
  }
  void hideForTransfer(boolean hidden){transferHidden=hidden;pill.visibility=!hidden&&selected>=0?VISIBLE:INVISIBLE;}
  void selectIndex(int index){selected=index;pill.x=Math.max(index,0)*cellPitch;pill.visibility=!transferHidden&&selected>=0?VISIBLE:INVISIBLE;}
 }
 static class ValueAnimator {
  static boolean enabled=true;
  static boolean areAnimatorsEnabled(){return enabled;}
 }
 static class Metrics{float density=1;}
 static class Resources{Metrics getDisplayMetrics(){return new Metrics();}}
 Resources getResources(){return new Resources();}
 void removeCallbacks(Runnable r){}void postOnAnimation(Runnable r){}
 static class Optical {
  DockMotion.Cursor pose;float mix,sx,sy;int draws;
  void transferCursor(DockMotion.Cursor p,float amount,float sx,float sy){pose=p;mix=amount;this.sx=sx;this.sy=sy;draws++;}
 }
 final Optical optics=new Optical();
 final GlassDock left=new GlassDock(0,219,0),right=new GlassDock(227,50,-1);
 final CursorBridge bridge=new CursorBridge();int cursorPage=0;
 int dp(int n){return n;}
"""
fixture+=logic+bridge
fixture+="""
 static int count;
 static void ok(boolean b,String why){count++;if(!b)throw new AssertionError(why);}
 void one(){ok((left.pill.visibility==VISIBLE?1:0)+(right.pill.visibility==VISIBLE?1:0)+(optics.pose!=null?1:0)==1,"exactly one visible selection");}
 void step(double dt){left.bodyFeedback.step(dt);right.bodyFeedback.step(dt);if(!bridge.running())return;bridge.cross.step(dt);if(bridge.cross.active())bridge.publish();else bridge.stop();one();}
 void run(int frames,int fps){for(int j=0;j<frames;j++)step(1.0/fps);}
 public static void main(String[]args){
  if(args.length>0){
   System.out.println("direction,frame,x,y,w,h,lift,sx,sy,bodyX,bodyY");
   DockMotion.Cursor left=new DockMotion.Cursor(42,25,76,42),right=new DockMotion.Cursor(252,25,42,42);
   for(int dir=0;dir<2;dir++){
    DragLensMotion.Cross m=new DragLensMotion.Cross(dir==0?left:right,dir==0?right:left,68,1,0,0,0);
    DockMotion.ShellFeedback body=new DockMotion.ShellFeedback();body.press();body.release();
    for(int f=0;f<120;f++){
     System.out.println(dir+","+f+","+m.pose.x+","+m.pose.y+","+m.pose.w+","+m.pose.h+","+m.amount()+","+m.sx()+","+m.sy()+","+body.x+","+body.y);
     if(!m.active()&&!body.animating())break;m.step(1.0/60);body.step(1.0/60);
    }
   }
   return;
  }
  CursorReplay d=new CursorReplay();d.one();
  for(int fps:new int[]{30,60,90,120,144})for(int page:new int[]{0,1,3}){
   d.selectPage(page);d.one();d.selectPage(2);d.one();
   ok(d.bridge.running()&&d.left.transferHidden&&d.right.transferHidden&&d.optics.mix==0,"cross begins from actual left and flat");
   float minX=1,maxX=1;float peak=d.cursorAt(page,false).x;
   for(int i=0;i<fps/6;i++){d.step(1.0/fps);minX=Math.min(minX,d.right.bodyFeedback.x);maxX=Math.max(maxX,d.right.bodyFeedback.x);}
   ok(minX<.943f&&maxX>1.004f,"target whole timer shell presses and rebounds on cross");
   d.one();
   float x=d.bridge.pose().x,y=d.bridge.pose().y,w=d.bridge.pose().w,mix=d.optics.mix,v=d.bridge.cross.velocity();
   ok(x>d.cursorAt(page,false).x&&x<d.cursorAt(2,false).x+5&&mix>.4f&&d.optics.sx>1&&d.optics.sy>0,"physical lifted crossing with distortion geometry");
   d.selectPage(page);d.one();
   ok(d.bridge.pose().x==x&&d.bridge.pose().y==y&&d.bridge.pose().w==w&&d.optics.mix==mix&&Math.abs(d.bridge.cross.velocity()-v)<.01,"reverse starts from live pose, lift and velocity");
   d.run(2*fps,fps);d.one();ok(!d.bridge.running()&&d.left.pill.visibility==VISIBLE,"reverse settles");
   d.selectPage(2);d.one();
   float dest=d.cursorAt(2,false).x,src=d.bridge.pose().x,max=d.bridge.pose().x;
   for(int i=0;i<2*fps;i++){d.step(1.0/fps);if(d.bridge.running())max=Math.max(max,d.bridge.pose().x);}
   ok(max>dest+(dest-src)*.011f&&max<dest+(dest-src)*.028f,"cross optical cursor has subtle physical horizontal overshoot");
   d.one();ok(d.right.pill.visibility==VISIBLE&&!d.bridge.running(),"timer settles");
   d.selectPage(page);d.one();d.run(2*fps,fps);d.one();ok(d.left.pill.visibility==VISIBLE,"return settles");
  }
  d.selectPage(2);d.run(15,60);d.one();d.selectPage(1);d.run(8,60);d.one();
  d.selectPage(3);d.one();d.run(120,60);d.one();ok(d.left.selected==2,"latest destination wins");
  ValueAnimator.enabled=false;d.selectPage(2);d.one();ok(!d.bridge.running()&&d.right.pill.visibility==VISIBLE,"reduce motion");
  ValueAnimator.enabled=true;d.selectPage(0);d.one();d.bridge.stop();d.one();ok(d.left.pill.visibility==VISIBLE,"detach/resize settles destination");
  System.out.println("Actual SplitDock route and global optical bridge lifecycle: "+count+" checks passed");
 }
}
"""
(o/'CursorReplay.java').write_text(fixture,encoding='utf8')
sp.run(['javac','-encoding','UTF-8','-d',o,o/'CursorReplay.java',s/'DockMotion.java',s/'DragLensMotion.java',s/'ImmersiveGeometry.java',s/'DialGeometry.java'],check=True)
sp.run(['java','-cp',o,'cn.rickystudio.classbell.CursorReplay'],check=True)

if len(sys.argv)>1:
    Path(sys.argv[1]).write_bytes(sp.check_output(['java','-cp',o,'cn.rickystudio.classbell.CursorReplay','frames']))
