package cn.rickystudio.classbell;
public final class DockMotionTest {
 static void check(boolean v,String what){if(!v)throw new AssertionError(what);}
 public static void main(String[]args)throws Exception{
  check(DockMotion.spring(0)==0&&DockMotion.spring(1)==1&&DockMotion.release(0)==0&&DockMotion.release(1)==1,"endpoints");
  float peak=0,releasePeak=0;for(int i=0;i<=1000;i++){float t=i/1000f;float v=DockMotion.spring(t);check(v>=0&&v<1.06f,"bounded spring");peak=Math.max(peak,v);releasePeak=Math.max(releasePeak,DockMotion.release(t));}check(peak>1&&releasePeak>1,"elastic overshoot");
  for(int w=180;w<900;w++)for(int cell=0;cell<3;cell++)check(DockMotion.hit((cell+.5f)*w/3,w,3)==cell,"equal hit areas");
  check(DockMotion.drag(-100,180,12)>-12&&DockMotion.drag(300,180,12)<192&&DockMotion.drag(90,180,12)==90,"rubber drag");
  float shellPeak=0;for(int i=0;i<=1000;i++){float f=DockMotion.shellRelease(i/1000f);shellPeak=Math.max(shellPeak,f);check(f>=0&&f<=1.4f,"bounded shell bounce");}check(shellPeak>1.10f&&DockMotion.SHELL_PRESS_X<.96f&&DockMotion.SHELL_PRESS_Y<.94f&&DockMotion.shellRelease(1)==1,"whole shell compresses and settles");
  DockMotion.Cursor left=new DockMotion.Cursor(42,25,76,42),right=new DockMotion.Cursor(252,25,42,42);
  for(int i=0;i<=100;i++){
   float t=i/100f;
   DockMotion.Cursor p=left.toward(right,t,2);
   check(p.x>=left.x&&p.x<=right.x+13&&p.w>=42&&p.w<=76&&p.y>=23&&p.y<=25,"bounded animated crossing");
   DockMotion.Cursor reversal=p.toward(left,0,2);
   check(reversal.x==p.x&&reversal.y==p.y&&reversal.w==p.w&&reversal.h==p.h,"rapid reversal starts from actual cursor");
   reversal=p.toward(left,1,2);
   check(reversal.x==left.x&&reversal.y==left.y&&reversal.w==left.w&&reversal.h==left.h,"exact reverse endpoint");
  }
  DockMotion.Cursor arrival=left.toward(right,1,2);
  check(arrival.x==right.x&&arrival.y==right.y&&arrival.w==arrival.h,"true circular destination");
  String split=new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("src/cn/rickystudio/classbell/SplitDock.java")),java.nio.charset.StandardCharsets.UTF_8);
  check(split.contains("running?bridge.pose:cursorAt(cursorPage,true)")&&split.contains("left.hideForTransfer(true);right.hideForTransfer(true)")&&split.contains("if(motion==next)stop()")&&split.contains("left.hideForTransfer(false);right.hideForTransfer(false)"),"one travelling selection and latest reversal; restore destination");
  DockMotion.Route r=new DockMotion.Route(0);int a=r.request(1),b=r.request(2);check(!r.accepts(a,1)&&r.accepts(b,2),"latest page only");int c=r.request(0);check(!r.accepts(b,2)&&r.accepts(c,0),"reverse tap cancels stale fade");
  check(!DockMotion.enabled(false,true)&&!DockMotion.enabled(true,false)&&DockMotion.enabled(true,true),"reduced motion");
  String dock=new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("src/cn/rickystudio/classbell/GlassDock.java")),java.nio.charset.StandardCharsets.UTF_8);check(dock.contains("surfaceChanged.run()")&&dock.contains("surface.addView(pill,")&&dock.contains("surface.addView(labels,")&&dock.contains("surface.setPivotX((r-l)/2f)")&&!dock.contains("surface.getLocationInWindow"),"whole stable-coordinate glass layer");
  check(DockMotion.OUT_MS==0&&DockMotion.IN_MS>=120&&DockMotion.IN_MS<=150&&DockMotion.ENTER_ALPHA>=.4f&&DockMotion.ENTER_ALPHA<=.55f,"prebuilt visible fade/no blank frame");System.out.println("Dock press/release, bounded spring, hit geometry, rubber drag and latest-wins cut passed");
 }
}
