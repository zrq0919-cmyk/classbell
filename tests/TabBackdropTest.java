package cn.rickystudio.classbell;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;

/** Deterministic UI-thread replay. Milliseconds below are simulated input, not frame metrics. */
public final class TabBackdropTest {
 static void check(boolean yes,String reason){if(!yes)throw new AssertionError(reason);}
 static String read(String p)throws Exception{return new String(Files.readAllBytes(Paths.get(p)),StandardCharsets.UTF_8);}
 public static void main(String[] args)throws Exception{
  TabBackdrop tab=new TabBackdrop();
  check(!tab.canSample(.45f)&&tab.delay(-1)==0,"ordinary partial layout or scroll cadence");
  int[] a={0,5,30,780,0,0,940,2048,940,3200,840,160,0};
  int[] b=a.clone();b[9]=2048;
  check(BackdropRevision.sameViewport(a,b)&&!BackdropRevision.accepts(1,1,a,b),"crossfade vs completion");
  for(int i:new int[]{2,3,4,5,6,7,10,11}){
   int[] changed=a.clone();changed[i]++;
   check(!BackdropRevision.sameViewport(a,changed),"incompatible old material");
  }
  for(int ready=0;ready<=200;ready++){
   tab.begin(true);
   check(tab.delay(212)==212&&tab.delay(-100)==0&&tab.canSample(.45f),"warmup or urgent lane");
   float last=0;
   for(int time=0;time<=200;time++){
    float t=Math.min(time/140f,1);tab.advance(1-(1-t)*(1-t));
    if(time==140)tab.end(false);
    if(time==ready)tab.publish(true);
    if(time>=ready){
     check(tab.weight>=last&&tab.weight<=1,"reversed or overshot");
     if(time==ready&&time<140)check(tab.weight==0,"flash at handoff");
     if(time>=140)check(tab.weight==1,"late result must settle");
     last=tab.weight;
    }
   }
   check(!tab.pending()&&tab.delay(-1)==0&&!tab.canSample(.45f),"frame cadence restored");
  }
  for(int i=1;i<1000;i++){
   tab.begin(true);tab.advance(.1f);check(!tab.publish(true),"first pair must bind outgoing");
   float progress=.1f+.9f*i/1000f;tab.advance(progress);
   float before=tab.weight;
   check(before>=i/1000f-1e-6f&&before<=progress,"lag reduction without overshoot");
   check(tab.publish(true)&&tab.weight==before,"same destination must preserve old input and progress");
   tab.advance(progress);check(tab.weight==before,"no restart");
   check(!tab.publish(false)&&tab.weight==1,"never mix across incompatible geometry");
   tab.end(false);
  }
  for(int i=0;i<10000;i++){
   tab.begin(true);tab.publish(true);tab.advance((i%100)/100f);
   float frozen=tab.weight;tab.end(true);tab.begin(true);
   tab.advance(.7f);
   check(tab.weight==frozen,"interrupted mix jumped");
   check(!BackdropRevision.accepts(i,i+1,a,a)&&!BackdropRevision.accepts(i,i+2,a,a),"A-B-C or A-B-A");
   tab.end(false);
   check(tab.weight==frozen,"late C must not expose B");
   tab.publish(true);check(tab.weight==1,"latest completed pair");
   tab.begin(false);check(tab.delay(0)==0&&!tab.canSample(.45f),"disabled animations");
   tab.publish(true);check(tab.weight==1,"reduced motion");
   tab.begin(true);tab.publish(false);check(tab.weight==1,"incompatible pair");
   tab.reset();check(!tab.pending()&&!tab.canSample(.45f),"pause or detach");
  }
  String dir="src/cn/rickystudio/classbell/",main=read(dir+"Main.java"),glass=read(dir+"SharedGlass.java");
  String path=main.substring(main.indexOf("void switchPage("),main.indexOf("void applyThemeChoice("));
  check(path.contains("dock.selectPage(next)")&&path.indexOf("dock.selectPage(next)")<path.indexOf("commitPage(next)")&&!path.contains("setCapturePaused")&&!path.contains("postOnAnimation")&&!path.contains("whenMaterialReady"),"selection/build or frame barrier");
  check(path.contains("route.accepts(token,next)")&&path.contains("serial==tabFadeSerial&&tabLayer==retained")&&path.contains("dock.optics.beginTab(false)"),"fade ownership");
  check(path.contains("interrupted?tabLayer:retainPage(old)")&&path.contains("dock.optics.endTab(true)")&&path.contains("interrupted?old.getAlpha()"),"do not expose intermediate page");
  check(glass.contains("else refresh(); // Capture the latest geometry in this traversal")&&glass.contains("if(warmup>0)")&&glass.contains("!queued&&!working")&&glass.contains("body!=currentBody")&&glass.contains("volatile int revision")&&glass.contains("if(generation!=revision)return null;"),"capture ownership or obsolete blur");
  check(glass.indexOf("BackdropRevision.accepts")<glass.indexOf("tab.publish(")&&glass.contains("if(submitted!=blurWorker)return"),"worker ownership");
  check(glass.contains("if(visibility==VISIBLE)resumeWindow();else suspendWindow()")
      &&glass.contains("boolean stable(){return !windowSuspended&&isAttachedToWindow()")
      &&glass.contains("isAttachedToWindow()&&!windowSuspended&&!held&&!working")
      &&glass.contains("windowSuspended=true;Diagnostics.event(\"glass suspend\");revision++;requestSerial++;tab.reset()"),"hidden windows invalidate all work even while attached");
  check(glass.contains("blurWorker.shutdownNow();blurWorker=null")&&glass.contains("nativeReady=false;paint.setShader(null);lensPaint.setShader(null)")
      &&glass.contains("shader=null;sharpInput=hazeInput=null;materialGeometry=null;soft=haze=null"),"resume cannot reuse the destroyed surface's shader inputs");
  check(glass.contains("if(!windowSuspended)return;")&&glass.contains("windowSuspended=false;Diagnostics.event(\"glass resume\");revision++;requestSerial++")
      &&glass.contains("if(getWindowVisibility()==VISIBLE)resumeWindow()")&&glass.contains("if(submitted!=blurWorker)return;"),"idempotent foreground restart; late completions rejected by worker identity");
  check(glass.contains("else if(tab.pending())postTabCapture(body)")&&glass.contains("!post(tabCapture)")&&glass.contains("if(tabCapture!=this)return;")&&glass.contains("scene!=revision||target!=currentBody")&&glass.contains("cancelTabCapture();removeCallbacks(capture)"),"first redraw after traversal, cancellation and ownership");
  check(glass.contains("if(!keepPrevious)")&&glass.contains("applyMaterial(keepPrevious)"),"rebind only destination while fading");
  check(main.indexOf("usageSecond=System.currentTimeMillis()/1000;")<main.indexOf("usageChart.bind(")&&main.contains("usageSecond=System.currentTimeMillis()/1000;"),"duplicate first refresh");
  System.out.println("Tab backdrop: 201 completion offsets, 999 repeated refreshes, 10000 interruption sequences, warm-up, reduced motion and source contracts passed");
 }
}
