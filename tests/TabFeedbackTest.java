package cn.rickystudio.classbell;
import java.nio.file.*;
public final class TabFeedbackTest {
 static int checks;
 static void ok(boolean yes,String why){checks++;if(!yes)throw new AssertionError(why);}
 static String read(String name)throws Exception{return new String(Files.readAllBytes(Paths.get("src/cn/rickystudio/classbell/"+name+".java")),java.nio.charset.StandardCharsets.UTF_8);}
 public static void main(String[] args)throws Exception{
  for(int before=0;before<4;before++)for(int requested=0;requested<4;requested++)for(int actual=0;actual<4;actual++)
   for(boolean visible:new boolean[]{false,true})for(boolean enabled:new boolean[]{false,true})
    ok(TabFeedback.shouldPulse(before,requested,actual,visible,enabled)==(before!=requested&&actual==requested&&visible&&enabled),"only real visible page changes");
  int[] tapAndDrag={1,1,3,0,0,2,2,1};int page=0,pulses=0;
  for(int next:tapAndDrag){if(TabFeedback.shouldPulse(page,next,next,true,true))pulses++;page=next;}
  ok(pulses==5,"same page, repeated drag target and interrupted routes do not duplicate pulses");
  String main=read("Main"),split=read("SplitDock"),dock=read("GlassDock");
  String route=main.substring(main.indexOf(" void switchPage("),main.indexOf(" void tabPageFeedback("));
  ok(route.contains("if(next==page){dock.requestBackdrop();return;}")&&route.contains("commitPage(next);tabPageFeedback(before,next)")&&route.contains("finally{committingTab=false;}\n  tabPageFeedback(before,next);"),"both animation modes invoke feedback exclusively after commit");
  ok(main.split("dock.performHapticFeedback",-1).length==2&&main.contains("dock.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)")&&main.contains("dock.isHapticFeedbackEnabled()")&&!dock.contains("performHapticFeedback")&&!split.contains("performHapticFeedback"),"one OS-controlled feedback path with no force flags");
  ok(main.contains("this::switchPage")&&split.contains("action.select(")&&dock.contains("action.select(next)")&&dock.contains("selectTab(next)")&&dock.contains("ACTION_UP")&&dock.contains("ACTION_CANCEL"),"tap and release routes share callback, canceled gestures restore without feedback");
  String pause=main.substring(main.indexOf(" protected void onPause()"));
  ok(!pause.contains("tabPageFeedback(")&&!main.substring(main.indexOf(" void commitPage("),main.indexOf(" void edgeBars(")).contains("tabPageFeedback("),"restoration and lifecycle rebuild do not pulse");
  System.out.println("Tab haptics: "+checks+" checks passed");
 }
}
