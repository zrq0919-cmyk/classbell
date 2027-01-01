package cn.rickystudio.classbell;
import java.nio.file.*;
public final class LandscapeGeometryTest {
 static void check(boolean v,String msg){if(!v)throw new AssertionError(msg);}
 static String read(String p)throws Exception{return new String(Files.readAllBytes(Paths.get(p)),java.nio.charset.StandardCharsets.UTF_8);}
 public static void main(String[] args)throws Exception{
  int cases=0;
  for(int w=560;w<=1600;w+=20)for(int h=280;h<=Math.min(w-20,1000);h+=20)for(int side=0;side<=32;side+=8)for(int top=0;top<=48;top+=8)for(int bottom=0;bottom<=32;bottom+=8){
   LandscapeGeometry.Layout g=LandscapeGeometry.compute(w,h,side,top,side,bottom);int avail=w-2*side,vertical=h-top-bottom;
   check(g.pane<=avail/2&&g.pane>0,"left half");
   check(g.dock==ImmersiveGeometry.dockWidth(w,side,side)&&g.dockLeft+g.dock<=avail,"preserve dock exterior");
   check(g.dial>=1&&g.dial<=Math.max(1,g.pane-2*DialGeometry.PADDING_HORIZONTAL),"square diameter remains in left column");
   if(g.rightControls){check(g.button>=48&&g.button+2*LandscapeGeometry.SHADOW_PAD+2*LandscapeGeometry.SIDE_MARGIN<=avail-g.pane,"right control fit");check(DialGeometry.faceHeight(g.dial)+2*LandscapeGeometry.VERTICAL_PAD+g.extraBottom<=vertical,"full enlarged dial safe");}else check(g.button>=1&&g.button+2*LandscapeGeometry.SHADOW_PAD<=Math.max(2*LandscapeGeometry.SHADOW_PAD+1,g.pane-2*DialGeometry.PADDING_HORIZONTAL),"button widths");
   if(!g.rightControls&&g.extraBottom==0&&vertical>=220)check(DialGeometry.faceHeight(g.dial)+g.button+2*LandscapeGeometry.SHADOW_PAD+g.gap+LandscapeGeometry.DIAL_TOP+2*LandscapeGeometry.VERTICAL_PAD<=vertical,"all controls inside safe height");
   check(g.chart<=g.pane&&g.chart*1.2f<=Math.max(1,vertical-2*LandscapeGeometry.VERTICAL_PAD-g.extraBottom-48)+1.2f,"scaled chart");
   if(g.extraBottom==0)check(g.pane<=g.dockLeft-8,"no collision at bottom");
   cases++;
  }
  String main=read("src/cn/rickystudio/classbell/Main.java"),sheet=read("src/cn/rickystudio/classbell/AppSheet.java"),manifest=read("AndroidManifest.xml"),enter=read("res/anim/sheet_enter.xml"),exit=read("res/anim/sheet_exit.xml");
  check(main.contains("viewportWidth()-safeLeft-safeRight-dp(g.pane)")&&main.contains("ctl.rightMargin=safeRight;")&&main.contains("controls.setGravity(Gravity.CENTER)")&&!main.contains("stopControl"),"single circle centered in right landcape pane and portrait");
  check(main.contains("d.bottomMargin=dockGapPx()-shadowY")&&main.contains("ImmersiveGeometry.dockBottom(safeBottom,dp(DialGeometry.DOCK_BOTTOM))")&&main.contains("WindowInsets.Type.mandatorySystemGestures()")&&main.contains("ctl.bottomMargin=dockGapPx()+dp(")&&main.contains("landscape()?Math.max(safeLeft")&&main.contains("updateResponsiveContent()"),"dock vertical inset/charts responsive");
  check(main.contains("showSubjectDirectory()")&&main.contains("new AppSheet(this,\"选课\",list,\"返回课表\",\"编辑\",false,true)")&&main.contains("new AppSheet(this,\"选课\",picker,\"取消\",\"确定\",false,true)"),"cancel stale nested fade; no full blank");
  check(sheet.contains("setWindowAnimations")&&sheet.contains("areAnimatorsEnabled()")&&sheet.contains("w.setLayout(targetWidth,targetHeight)")&&!sheet.contains("panel.animate()")&&enter.contains("<translate")&&enter.contains("fromYDelta=\"100%\"")&&enter.contains("duration=\"220\"")&&exit.contains("<translate")&&exit.contains("duration=\"160\""),"one non-spring panel slide; no duplicate entry window animation");
  check(manifest.contains("orientation|screenSize|screenLayout|smallestScreenSize")&&main.contains("onConfigurationChanged")&&main.contains("out.putInt(\"scroll\""),"retain state on orientation");
  check(main.contains("r.setOnClickListener(v->selectLesson(slot))")&&!main.contains("v->editPlan(selectedLesson)")&&main.contains("pickSubject(model,slot,()->{SubjectStore.save(this,model);layout();})"),"lesson opens only subject picker");
  String cfg=main.substring(main.indexOf("@Override public void onConfigurationChanged"),main.indexOf(" void setFrameParams"));
  check(!cfg.contains("Daily.")&&!cfg.contains("UsageStats.")&&!cfg.contains(".edit()"),"rotation never changes reminder/data");
  System.out.println("Landscape "+cases+" safe geometry cases; nested route, window animations and no-write rotation checked");
 }
}
