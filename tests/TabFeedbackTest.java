package cn.rickystudio.classbell;
import java.nio.file.*;
public final class TabFeedbackTest {
 static int checks;
 static void ok(boolean yes,String why){checks++;if(!yes)throw new AssertionError(why);}
 static String read(String name)throws Exception{return new String(Files.readAllBytes(Paths.get("src/cn/rickystudio/classbell/"+name+".java")),java.nio.charset.StandardCharsets.UTF_8);}
 public static void main(String[] args)throws Exception{
  for(int before=-1;before<4;before++)for(int requested=-1;requested<4;requested++)
   for(boolean drag:new boolean[]{false,true})for(boolean view:new boolean[]{false,true})for(boolean system:new boolean[]{false,true})
    ok(TabFeedback.accepted(before,requested,drag,view,system)==(drag&&before>=0&&requested>=0&&before!=requested&&view&&system),"only actual drag crossings and enabled system settings");
  String main=read("Main"),dock=read("GlassDock"),split=read("SplitDock"),touch=read("TabTouchFeedback");
  ok(!main.contains("tabPageFeedback(")&&!main.contains("TabTouchFeedback.pulse")&&!split.contains("TabTouchFeedback.pulse"),"no second pulse during page commit/rebuild or sibling route");
  ok(dock.split("TabTouchFeedback.pulse",-1).length==2&&dock.contains("TabTouchFeedback.pulse(this,i,i+step,true)")&&dock.contains("if(inside)selectTab(next)")&&dock.contains("finishLens(idx);}selectTab(idx)"),"actual drag cross only, release and accessibility remain silent");
  ok(dock.substring(dock.indexOf("if(dragging){if(!lensMotion.held"),dock.indexOf("if(kind==MotionEvent.ACTION_CANCEL")).contains("TabTouchFeedback.pulse")&&!dock.substring(dock.indexOf("if(kind==MotionEvent.ACTION_CANCEL"),dock.indexOf("@Override public boolean performClick()")).contains("TabTouchFeedback.pulse"),"drag-only pulse; cancel and release never pulse");
  ok(touch.contains("isAttachedToWindow()")&&touch.contains("isShown()")&&touch.contains("Settings.System.HAPTIC_FEEDBACK_ENABLED")&&touch.contains("owner.isHapticFeedbackEnabled()")&&!touch.contains("FLAG_IGNORE_GLOBAL_SETTING"),"OS/view preference honoured");
  ok(touch.contains("if(owner.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY))return;")&&touch.contains("VibrationAttributes.USAGE_TOUCH")&&touch.contains("VibrationEffect.EFFECT_TICK")&&touch.contains("hasVibrator()"),"standard UI pulse then optional supported fallback only on false");
  System.out.println("Tab haptics: "+checks+" checks passed (motor/ColorOS pending actual device)");
 }
}
