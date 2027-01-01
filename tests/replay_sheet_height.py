"""Replay shipping geometry for one stable native sheet surface.

Execute actual AppSheet/Host/Deck methods under a JVM, replacing Android
measure/draw/touch/WindowManager boundaries. This is not a device frame test.
"""
from pathlib import Path
import subprocess as sp

src=Path('src/cn/rickystudio/classbell')
out=Path('out/sheet-height-replay');out.mkdir(parents=True,exist_ok=True)
code=(src/'AppSheet.java').read_text(encoding='utf-8')
def piece(a,b):
    start=code.index(a);return code[start:code.index(b,start)]
morph=piece(' void morphContent(', ' // The single native bounded Window.')
host=piece('  int windowEnvelope(){', '  @Override protected void onStop()')
methods=piece('  void setImeLift(', '  void freezeForClose()')
methods+=piece('  void finishNow()', '  void dispose()')
methods+=piece('  void clipShape()', '  @Override protected void onDraw(Canvas c)')
touch=piece('  boolean inGap(', '\n }\n}')
harness="""
package cn.rickystudio.classbell;
public final class SheetHeightReplay {
 static final class Rect {int bottom; void set(int l,int t,int r,int b){bottom=b;}}
 static class View {
  static final int IMPORTANT_FOR_ACCESSIBILITY_AUTO=0,VISIBLE=0,GONE=8;
  int height,top,width=420,visibility=VISIBLE,clip=-1;float x,y;
  View(int h,int t){height=h;top=t;} int getHeight(){return height;} int getTop(){return top;} int getWidth(){return width;}
  int getVisibility(){return visibility;} void setClipBounds(Rect r){clip=r==null?-1:r.bottom;}
  void setTranslationX(float v){x=v;}void setTranslationY(float v){y=v;}
  int getMeasuredHeight(){return height;}void setImportantForAccessibility(int ignored){}void requestFocus(){}
  boolean onInterceptTouchEvent(MotionEvent e){return false;}boolean onTouchEvent(MotionEvent e){return false;}
 }
 static class MotionEvent{
  static final int ACTION_DOWN=0,ACTION_UP=1,ACTION_CANCEL=3;
  final int action;final float y;MotionEvent(int a,float y){action=a;this.y=y;}
  int getActionMasked(){return action;}float getY(){return y;}
 }
 static final class Panel extends View {Panel(int height){super(height,0);}}
 static final class Main {
  int width=420,height=1000;int dp(int x){return x;}int viewportHeight(){return height;}
  boolean landscape;boolean landscape(){return landscape;}
  final Resources resources=new Resources();
  Resources getResources(){return resources;}
 }
 static final class Resources {final Metrics metrics=new Metrics(); final Configuration config=new Configuration();Metrics getDisplayMetrics(){return metrics;}Configuration getConfiguration(){return config;}}
 static final class Metrics{int heightPixels=1000;}static final class Configuration{float fontScale=1;}
 static final class ViewGroup{static final class LayoutParams{static final int MATCH_PARENT=-1;}}
 static final class WindowManager{static final class LayoutParams{int width=-2,height=-2;}}
 static final class Window {
  final WindowManager.LayoutParams attrs=new WindowManager.LayoutParams();int resizeCount;
  WindowManager.LayoutParams getAttributes(){return attrs;}
  void setLayout(int w,int h){attrs.width=w;attrs.height=h;resizeCount++;}
 }
 static final class AppSheet {
  final Main owner;final Panel panel;final View headingView,bodyView,error,footer;
  final boolean wheelBody;final Rect bodyClip=new Rect();int reflows,scrollY,scrollExtension;
  AppSheet(Main o,int h,boolean wheel){owner=o;wheelBody=wheel;panel=new Panel(h);headingView=new View(30,14);
   footer=new View(50,h-66);error=new View(24,h-96);error.visibility=View.GONE;
   int bodyTop=wheel?60:0;bodyView=new View(h-66-(wheel?10:20)-bodyTop,bodyTop);
  }
  void applyGeometry(Host h){reflows++;}
"""+morph+"""
 }
 static final class Host{
  final Main owner=new Main();final Deck deck=new Deck(this);final SheetGeometry.Stack<AppSheet> stack=new SheetGeometry.Stack<>();
  int lastWidth=-1,lastAvailable=-1,lastIme=-1,imeBottom,available=930,bottom=24;
  boolean accepting=true,deferredReflow,navPosted,modern;int cancels;
  final Window window=new Window(); Window getWindow(){return window;}
  int panelWidth(){return owner.width;}int platformAvailable(){return available;}int maxWindowHeight(){return available+bottom;}int contentBottomInset(){return bottom;}
  boolean manualIme(){return modern;}int safeTop(){return 70;}void cancel(){cancels++;}
"""+host+"""
 }
 static final class RectF {
  float left,top,right,bottom;
  void set(float l,float t,float r,float b){left=l;top=t;right=r;bottom=b;}
 }
 static final class Path {
  enum Direction{CW} boolean empty=true;
  boolean isEmpty(){return empty;}void rewind(){empty=true;}
  void addRoundRect(RectF r,float[] radii,Direction d){empty=false;}
 }
 static final class Deck extends View {
  final Host host;Deck(Host h){super(0,0);host=h;}
  AppSheet current,to;int currentDepth,toDepth,fromHeight,toHeight,direction,windowHeight,width=420,layouts,imeLift;
  float progress;boolean gapTouch;final RectF bounds=new RectF();final Path shape=new Path();final float[] radii=new float[8];
  int getHeight(){return windowHeight;}int getWidth(){return width;}
  void invalidate(){}void requestLayout(){layouts++;}void freezeForClose(){}void removeView(Panel p){}void post(Runnable r){r.run();}
"""+methods+touch+"""
 }
 static int checks;
 static void ok(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 static float absolute(Deck d,AppSheet p,View child,int bottom,float local){
  float y=bottom-d.getHeight()+p.panel.y+child.top+child.y+local;
  // The ordinary heading belongs to the moving sheet viewport, not the scroll child.
  return child==p.headingView&&!p.wheelBody?y+p.bodyView.top+p.bodyView.y:y;
 }
 static void run(int oldH,int newH,int direction,int screenBottom,boolean landscape,boolean oldWheel,boolean newWheel,int scroll){
  Host host=new Host();host.owner.landscape=landscape;
  Deck deck=host.deck;deck.current=new AppSheet(host.owner,oldH,oldWheel);
  host.stack.push(deck.current);host.reflow();int envelope=host.window.attrs.height;
  deck.to=new AppSheet(host.owner,newH,newWheel);host.stack.push(deck.to);
  deck.fromHeight=oldH;deck.toHeight=newH;deck.direction=direction;deck.toDepth=2;deck.windowHeight=envelope;
  AppSheet old=deck.current,next=deck.to;old.scrollY=oldWheel?0:scroll;next.scrollY=newWheel?0:scroll;
  ok(envelope>=Math.max(oldH,newH)&&envelope<host.owner.height,"envelope bounded, accommodates both pages");
  float lastTop=screenBottom-oldH;
  for(int f=0;f<=60;f++){
   deck.progress=f/60f;deck.applyMotion();deck.clipShape();host.reflow();
   float expectedHeight=SheetGeometry.transitionHeight(oldH,newH,deck.progress);
   float contourTop=screenBottom-expectedHeight;
   ok(host.window.resizeCount==1,"no native buffer resize at any transition frame");
   ok(Math.abs(deck.bounds.top-(envelope-expectedHeight))<.001f&&deck.bounds.bottom==envelope,"one moving contour, fixed native bottom");
   ok(Math.abs(contourTop-lastTop)<=Math.abs(newH-oldH)/60f+.001f,"continuous contour, no sudden height snap");lastTop=contourTop;
   ok(Math.abs(next.panel.x-old.panel.x-direction*deck.width)<.001f,"horizontal seam, no duplicate page");
   for(AppSheet p:new AppSheet[]{old,next}){
    ok(Math.abs(absolute(deck,p,p.headingView,screenBottom,0)-(contourTop+14))<.001f,"title follows shared contour but remains fixed while content scrolls");
    ok(absolute(deck,p,p.footer,screenBottom,50)==screenBottom-16,"actual footer anchored");
    float bodyEnd=absolute(deck,p,p.bodyView,screenBottom,p.bodyView.clip<0?p.bodyView.height:p.bodyView.clip);
    ok(bodyEnd<=absolute(deck,p,p.footer,screenBottom,0)+.001f||p.bodyView.clip==0,"body doesn't draw over fixed footer");
   }
   ok(deck.layouts==0,"no per-frame layout");
  }
  float titleY=absolute(deck,next,next.headingView,screenBottom,0),actionY=absolute(deck,next,next.footer,screenBottom,0);
  deck.finishNow();deck.clipShape();host.reflow();
  ok(host.window.resizeCount==1,"settled target does not resize native surface");
  ok(titleY==absolute(deck,next,next.headingView,screenBottom,0)&&actionY==absolute(deck,next,next.footer,screenBottom,0),"no endpoint title or footer jump");
  ok(next.headingView.y==0&&next.bodyView.y==0&&next.bodyView.clip==-1,"final original view geometry restored");
  if(!next.wheelBody){
   float before=absolute(deck,next,next.headingView,screenBottom,0),fixedAction=absolute(deck,next,next.footer,screenBottom,0);
   next.scrollY+=32;deck.applyMotion();
   ok(absolute(deck,next,next.headingView,screenBottom,0)==before&&absolute(deck,next,next.footer,screenBottom,0)==fixedAction,"vertical scroll leaves both title and footer fixed");
  }
  ok(deck.bounds.top==envelope-newH&&deck.bounds.bottom==envelope&&deck.layouts==1,"settled contour exact");
  // Transparent portion and actual native outside taps must retain dismissal semantics.
  boolean intercepted=deck.onInterceptTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN,deck.bounds.top-2));
  ok(intercepted&&deck.onTouchEvent(new MotionEvent(MotionEvent.ACTION_UP,deck.bounds.top-2))&&host.cancels==1,"visible-gap outside tap cancels");
  ok(!deck.onInterceptTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN,deck.bounds.top+20))&&host.cancels==1,"inside actual panel untouched");
  deck.onInterceptTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN,deck.bounds.top-2));deck.onTouchEvent(new MotionEvent(MotionEvent.ACTION_CANCEL,deck.bounds.top-2));
  ok(host.cancels==1,"canceled gap gesture not treated as tap");
 }
 static void inset(){
  Host h=new Host();h.deck.current=new AppSheet(h.owner,400,false);h.stack.push(h.deck.current);h.reflow();
  h.deck.windowHeight=h.window.attrs.height;h.deck.to=new AppSheet(h.owner,240,true);h.stack.push(h.deck.to);
  h.deck.fromHeight=400;h.deck.toHeight=240;h.deck.progress=.37f;
  h.available-=30;h.reflow();
  ok(h.deferredReflow&&h.deck.to!=null&&h.window.resizeCount==1&&h.deck.progress==.37f,"transient insets do not complete animation");
  h.deck.finishNow();ok(!h.deferredReflow&&h.deck.to==null,"deferred geometry reconciles after settle");
  h.imeBottom=300;h.available=650;h.reflow();
  ok(h.window.attrs.height<=h.maxWindowHeight()&&h.window.resizeCount==2,"real keyboard safely resizes one bounded host");
  h.imeBottom=0;h.available=930;h.reflow();ok(h.window.resizeCount==3,"return to original envelope when keyboard hides");
  h.owner.landscape=true;h.owner.width=320;h.reflow();ok(h.window.attrs.width==320&&h.window.attrs.height==h.maxWindowHeight(),"orientation left pane reflow");
 }
 static void imeSlide(){
  for(boolean wheel:new boolean[]{false,true})for(int height:new int[]{190,240,420,620})for(int keyboard:new int[]{100,220,310}){
   Host h=new Host();h.modern=true;Deck d=h.deck;d.current=new AppSheet(h.owner,height,wheel);h.stack.push(d.current);h.reflow();d.windowHeight=h.window.attrs.height;
   d.applyMotion();int envelope=d.getHeight();float priorFooter=absolute(d,d.current,d.current.footer,envelope,50);
   for(int i=0;i<=120;i++){
    float t=i<=60?i/60f:(120-i)/60f;int lift=Math.max(0,Math.round(keyboard*t)-h.bottom);
    d.setImeLift(lift);d.clipShape();int contentBottom=envelope-lift;
    float endpoint=absolute(d,d.current,d.current.footer,envelope,50);
    ok(endpoint==contentBottom-16,"footer follows every true keyboard inset");
    ok(Math.abs(endpoint-priorFooter)<=Math.ceil(keyboard/60f)+1,"footer never jumps");priorFooter=endpoint;
    ok(d.bounds.bottom==envelope&&Math.abs(d.bounds.top-(contentBottom-d.contourHeight()))<.001f,"opaque rounded sheet extends from moving contour through freed bottom area");
    ok(h.window.resizeCount==1&&d.layouts==0,"no WM transaction or per-frame layout");
   }
   h.imeBottom=keyboard;h.available=930-keyboard+h.bottom;h.reflow();
   ok(h.window.resizeCount==1&&h.window.attrs.height==envelope,"final insets do not resize modern host");
   h.imeBottom=0;h.available=930;h.reflow();
   ok(h.window.resizeCount==1&&h.window.attrs.height==envelope,"closing keyboard keeps same native host");
  }
 }
 public static void main(String[] args){
  for(int oldH:new int[]{190,240,420,700})for(int newH:new int[]{190,240,420,700})
   for(int direction:new int[]{-1,1})for(int bottom:new int[]{1080,780})for(boolean landscape:new boolean[]{false,true})for(boolean a:new boolean[]{false,true})for(boolean b:new boolean[]{false,true})for(int scroll:new int[]{0,48})run(oldH,newH,direction,bottom,landscape,a,b,scroll);
  inset();imeSlide();
  System.out.println("Actual AppSheet/Host/Deck frame replay: "+checks+" checks; constant native height, both directions and orientations, continuous title/body/footers, no resize or snap, touch gap and IME reflow");
 }
}
"""
(out/'SheetHeightReplay.java').write_text(harness,encoding='utf-8')
sp.run(['java','-m','jdk.compiler/com.sun.tools.javac.Main','-encoding','UTF-8','-d',out,out/'SheetHeightReplay.java',src/'SheetGeometry.java',src/'CapsuleGeometry.java',src/'DialGeometry.java'],check=True)
sp.run(['java','-cp',out,'cn.rickystudio.classbell.SheetHeightReplay'],check=True)
