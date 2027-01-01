package cn.rickystudio.classbell;
import java.nio.file.*;
public final class SettingsSwitchTest{
 static int n;static void check(boolean ok,String why){n++;if(!ok)throw new AssertionError(why);}
 static String read(String name)throws Exception{return new String(Files.readAllBytes(Paths.get("src/cn/rickystudio/classbell/"+name+".java")),java.nio.charset.StandardCharsets.UTF_8);}
 public static void main(String[]args)throws Exception{
  check(SwitchGeometry.TRACK_H<31&&SwitchGeometry.TRACK_W>=48&&SwitchGeometry.THUMB_H<SwitchGeometry.THUMB_W&&SwitchGeometry.TRAVEL>0,"flatter shared iOS dimensions");
  check(SwitchGeometry.THUMB_H+2*SwitchGeometry.INSET==SwitchGeometry.TRACK_H,"thumb fits inside track");
  boolean state=false;int pulses=0;boolean[] actions={true,true,false,false,true,false};
  for(boolean candidate:actions){boolean next=SwitchGeometry.nextPriority(state,candidate,true);if(next!=state)pulses++;state=next;check(state==candidate,"selected priority persists");check(SwitchGeometry.nextPriority(state,state,false)==state,"the selected preference cannot toggle both off");}
  check(pulses==4,"no duplicates on already-selected switch");
  for(int width=48;width<=200;width++)for(int left=0;left<=300;left+=10){
   float right=SwitchGeometry.impact(0,1,left,width),back=SwitchGeometry.impact(1,0,left,width);
   check(right>back&&right<left+width&&back>left,"impact wave originates from direction-specific inside edge");
  }
  String m=read("Main"),s=read("RefreshSwitch");
  check(m.contains("RefreshSwitch countdown=switchRow")&&m.contains("RefreshSwitch status=switchRow")&&m.contains("countdown.requireSelection();status.requireSelection()")&&m.contains("countdown.setChecked(!actual);status.setChecked(actual)"),"shared two rows always opposite");
  check(m.contains("if(syncing[0]||!checked)return")&&m.contains("putBoolean(\"textFirst\",wanted).commit()")&&m.contains("if(!saved||actual!=wanted)return;")&&m.contains("button.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)"),"one haptic after persistent mode change");
  check(s.contains("if(exclusive&&isChecked()){settle();return;}")&&s.contains("new SheetGlass(context,night,false,0xfff8fbff,off)")&&s.contains("onGlass.draw(c)")&&s.contains("c.translate(left,top)")&&!s.contains("performHapticFeedback"),"same real optical thumb, never extra gesture pulse");
  check(m.contains("new SheetGlass(this,night,false,night?DockStyle.DARK_SEGMENT_SELECTED")&&m.contains("token!=themeMotion[0]")&&m.contains("withEndAction(impact).start()")&&m.contains("themeTouchX=SwitchGeometry.impact")&&m.contains("pick.value(index)"),"theme indicator travels before initiating existing wave");
  check(m.contains("requested.equals(themeTransition.pending)||requested.equals(current)")&&m.split("themeLabels.performHapticFeedback",-1).length==2&&m.contains("themeLabels.isHapticFeedbackEnabled()"),"one OS preference haptic and repeated choices ignored");
  System.out.println("Settings switch exclusivity, geometry and collision feedback: "+n+" checks passed");
 }
}
