"""Replay actual Deck.applyMotion/clipShape/finishNow at asynchronous Window sizes.
Only Android View, Canvas geometry and Window bounds are stubbed; no device claim."""
from pathlib import Path
import subprocess as sp

src=Path('src/cn/rickystudio/classbell')
out=Path('out/sheet-height-replay');out.mkdir(parents=True,exist_ok=True)
code=(src/'AppSheet.java').read_text(encoding='utf-8')
def piece(a,b):
    start=code.index(a);return code[start:code.index(b,start)]
methods=piece('  void applyMotion()', '  void freezeForClose()')
methods+=piece('  void finishNow()', '  void dispose()')
methods+=piece('  void clipShape()', '  @Override protected void onDraw(Canvas c)')
harness="""
package cn.rickystudio.classbell;
public final class SheetHeightReplay {
 static final class View {static final int IMPORTANT_FOR_ACCESSIBILITY_AUTO=0;}
 static final class Panel {
  final int height;float x,y;
  Panel(int height){this.height=height;}
  void setTranslationX(float v){x=v;} void setTranslationY(float v){y=v;}
  int getMeasuredHeight(){return height;}
  void setImportantForAccessibility(int ignored){} void requestFocus(){}
 }
 static final class AppSheet {final Panel panel;AppSheet(int h){panel=new Panel(h);}}
 static final class RectF {
  float left,top,right,bottom;
  void set(float l,float t,float r,float b){left=l;top=t;right=r;bottom=b;}
 }
 static final class Path {
  enum Direction{CW} boolean empty=true;
  boolean isEmpty(){return empty;}void rewind(){empty=true;}
  void addRoundRect(RectF r,float[] radii,Direction d){empty=false;}
 }
 static final class Deck {
  AppSheet current,to;int currentDepth,toDepth,fromHeight,toHeight,direction,windowHeight,width=420,layouts;
  float progress;final RectF bounds=new RectF();final Path shape=new Path();final float[] radii=new float[8];
  int getHeight(){return windowHeight;}int getWidth(){return width;}
  void invalidate(){}void requestLayout(){layouts++;}void freezeForClose(){}void removeView(Panel p){}
"""+methods+"""
 }
 static int checks;
 static void ok(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 static float absoluteY(Deck d,Panel p,int bottom,float local){return bottom-d.getHeight()+p.y+local;}
 static void run(int oldH,int newH,int direction,int screenBottom){
  Deck deck=new Deck();deck.current=new AppSheet(oldH);deck.to=new AppSheet(newH);
  deck.fromHeight=oldH;deck.toHeight=newH;deck.direction=direction;deck.toDepth=2;
  Panel old=deck.current.panel, next=deck.to.panel;int span=Math.max(oldH,newH);
  for(int f=0;f<=60;f++){
   deck.progress=f/60f;
   // First rendering before native growth and final rendering before shrink,
   // plus a conservative alternate size mid-transition (e.g. IME changes).
   for(int window:new int[]{f==0?oldH:span,span,newH}){
    deck.windowHeight=window;deck.applyMotion();deck.clipShape();
    ok(absoluteY(deck,old,screenBottom,oldH)==screenBottom,"outgoing actual bottom");
    ok(absoluteY(deck,next,screenBottom,newH)==screenBottom,"incoming actual bottom");
    ok(absoluteY(deck,old,screenBottom,oldH-64)==screenBottom-64&&absoluteY(deck,next,screenBottom,newH-64)==screenBottom-64,"footer doesn't drift/snap");
    ok(Math.abs(next.x-old.x-direction*deck.width)<.001f,"horizontal seam");
    float expectedHeight=Math.min(window,SheetGeometry.transitionHeight(oldH,newH,deck.progress));
    ok(Math.abs(deck.bounds.top-(window-expectedHeight))<.001f&&deck.bounds.bottom==window,"continuous shared height, clipped only if host not yet sized");
    ok(deck.layouts==0,"no per-frame layout");
   }
  }
  deck.windowHeight=span;deck.applyMotion();deck.clipShape();
  float titleY=absoluteY(deck,next,screenBottom,14),actionY=absoluteY(deck,next,screenBottom,newH-64);
  ok(titleY>=screenBottom-span+deck.bounds.top&&next.x==0,"incoming title visible at exact endpoint");
  deck.finishNow();deck.clipShape();
  ok(titleY==absoluteY(deck,next,screenBottom,14)&&actionY==absoluteY(deck,next,screenBottom,newH-64),"finish before native shrink is continuous");
  deck.windowHeight=newH;deck.applyMotion();deck.clipShape();
  ok(titleY==absoluteY(deck,next,screenBottom,14)&&actionY==absoluteY(deck,next,screenBottom,newH-64),"after native shrink title/footer unchanged");
  ok(deck.bounds.top==0&&deck.bounds.bottom==newH&&deck.layouts==1,"one final wrap-layout, exact target contour");
 }
 public static void main(String[] args){
  for(int oldH:new int[]{190,240,420,700})for(int newH:new int[]{190,240,420,700})
   for(int direction:new int[]{-1,1})for(int bottom:new int[]{1080,780})run(oldH,newH,direction,bottom);
  System.out.println("Actual Deck height/slide/settle replay: "+checks+" checks; both directions, async native grow/shrink, keyboard-relative bottoms, no footer/title landing jump");
 }
}
"""
(out/'SheetHeightReplay.java').write_text(harness,encoding='utf-8')
sp.run(['java','-m','jdk.compiler/com.sun.tools.javac.Main','-encoding','UTF-8','-d',out,out/'SheetHeightReplay.java',src/'SheetGeometry.java',src/'CapsuleGeometry.java',src/'DialGeometry.java'],check=True)
sp.run(['java','-cp',out,'cn.rickystudio.classbell.SheetHeightReplay'],check=True)
