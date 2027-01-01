package cn.rickystudio.classbell;
public final class DockMotionTest {
 static void check(boolean v,String what){if(!v)throw new AssertionError(what);}
 public static void main(String[]args)throws Exception{
  check(DockMotion.spring(0)==0&&DockMotion.spring(1)==1&&DockMotion.release(0)==0&&DockMotion.release(1)==1,"endpoints");
  float peak=0,releasePeak=0;for(int i=0;i<=1000;i++){float t=i/1000f;float v=DockMotion.spring(t);check(v>=0&&v<1.06f,"bounded spring");peak=Math.max(peak,v);releasePeak=Math.max(releasePeak,DockMotion.release(t));}check(peak>1&&releasePeak>1,"elastic overshoot");
  for(int w=180;w<900;w++)for(int cell=0;cell<3;cell++)check(DockMotion.hit((cell+.5f)*w/3,w,3)==cell,"equal hit areas");
  check(DockMotion.drag(-100,180,12)>-12&&DockMotion.drag(300,180,12)<192&&DockMotion.drag(90,180,12)==90,"rubber drag");
  float shellPeak=0;for(int i=0;i<=1000;i++){float f=DockMotion.shellRelease(i/1000f);shellPeak=Math.max(shellPeak,f);check(f>=0&&f<=1.4f,"bounded shell bounce");}check(shellPeak>1.10f&&DockMotion.SHELL_PRESS_X<.96f&&DockMotion.SHELL_PRESS_Y<.94f&&DockMotion.shellRelease(1)==1,"whole shell compresses and settles");
  for(int fps:new int[]{30,60,90,120,144}){
   DockMotion.ShellFeedback f=new DockMotion.ShellFeedback();f.press();f.release();
   float mn=1,mx=1;for(int i=0;i<fps;i++){f.step(1.0/fps);mn=Math.min(mn,f.y);mx=Math.max(mx,f.y);}
   check(mn<.912f&&mx>1.010f&&!f.busy()&&f.x==1&&f.y==1,"fast press guarantees bounded full-shell rebound");
   f.press();f.step(.01);float before=f.x;f.press();check(f.x==before,"rapid repress does not jump");f.release();f.step(1);check(!f.busy(),"rapid repress settles");
  }
  // Timer uses this same spring with an immediate 10ms initial step.
  for(int fps:new int[]{30,60,90,120,144}){
   DockMotion.ShellFeedback f=new DockMotion.ShellFeedback();
   f.press();f.step(.010);check(f.x<1&&f.y<1,"instant compress before next frame");
   f.release();float min=1,max=1;for(int i=0;i<fps;i++){f.step(1.0/fps);min=Math.min(min,f.y);max=Math.max(max,f.y);}
   check(min<.912f&&max>1.01f&&f.x==1&&f.y==1&&!f.busy(),"fast timer tap guaranteed full press/rebound");
   f.press();f.step(.080);check(f.held&&f.x==DockMotion.SHELL_PRESS_X&&f.y==DockMotion.SHELL_PRESS_Y&&!f.animating(),"held shell rests without frame churn");
   f.release();f.step(.10);float x=f.x,y=f.y;f.press();check(f.x==x&&f.y==y,"rapid timer re-press preserves displayed pose");
   f.release();f.step(1);check(!f.held&&!f.busy()&&f.x==1&&f.y==1,"cancel/release returns whole body");
   f.press();f.step(.04);f.reset();check(f.x==1&&f.y==1&&!f.busy()&&!f.held,"detach and reduced motion reset exactly");
  }
  String split=new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("src/cn/rickystudio/classbell/SplitDock.java")),java.nio.charset.StandardCharsets.UTF_8);
  check(split.contains("running?bridge.pose():cursorAt(cursorPage,true)")&&split.contains("left.hideForTransfer(true);right.hideForTransfer(true)")&&split.contains("optics.transferCursor(cross.pose,cross.amount(),cross.sx(),cross.sy())")&&split.contains("left.hideForTransfer(false);right.hideForTransfer(false)"),"one real optical bridge, live reversal, restore destination");
  DockMotion.Route r=new DockMotion.Route(0);int a=r.request(1),b=r.request(2);check(!r.accepts(a,1)&&r.accepts(b,2),"latest page only");int c=r.request(0);check(!r.accepts(b,2)&&r.accepts(c,0),"reverse tap cancels stale fade");
  check(!DockMotion.enabled(false,true)&&!DockMotion.enabled(true,false)&&DockMotion.enabled(true,true),"reduced motion");
  String dock=new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("src/cn/rickystudio/classbell/GlassDock.java")),java.nio.charset.StandardCharsets.UTF_8);check(dock.contains("surfaceChanged.run()")&&dock.contains("surface.addView(pill,")&&dock.contains("surface.addView(labels,")&&dock.contains("surface.setPivotX((r-l)/2f)")&&!dock.contains("surface.getLocationInWindow"),"whole stable-coordinate glass layer");
  check(DockMotion.OUT_MS==0&&DockMotion.IN_MS>=120&&DockMotion.IN_MS<=150&&DockMotion.ENTER_ALPHA>=.4f&&DockMotion.ENTER_ALPHA<=.55f,"prebuilt visible fade/no blank frame");System.out.println("Dock press/release, bounded spring, hit geometry, rubber drag and latest-wins cut passed");
 }
}
