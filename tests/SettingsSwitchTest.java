package cn.rickystudio.classbell;
import java.nio.file.*;
public final class SettingsSwitchTest{
 static int n;static void check(boolean ok,String why){n++;if(!ok)throw new AssertionError(why);}
 static String read(String name)throws Exception{return new String(Files.readAllBytes(Paths.get("src/cn/rickystudio/classbell/"+name+".java")),java.nio.charset.StandardCharsets.UTF_8);}
 public static void main(String[]args)throws Exception{
  check(SwitchGeometry.TRACK_H==32&&SwitchGeometry.TRACK_W==52&&SwitchGeometry.THUMB_H==24&&SwitchGeometry.THUMB_W==24&&SwitchGeometry.TRAVEL==20,"flatter shared iOS dimensions");
  check(SwitchGeometry.THUMB_H+2*SwitchGeometry.INSET==SwitchGeometry.TRACK_H,"thumb fits inside track");
  check(SwitchGeometry.thumbWidth(0,0)==24&&SwitchGeometry.thumbHeight(1,0)==24&&SwitchGeometry.thumbWidth(.5f,0)==34&&SwitchGeometry.thumbHeight(.5f,0)==22,"round resting thumb and native intermediate compression");
  check(SwitchGeometry.thumbWidth(0,1)==40&&SwitchGeometry.thumbWidth(.5f,1)==50&&SwitchGeometry.thumbHeight(.5f,1)==38,"exact lifted lens dimensions");
  check(!SwitchGeometry.optical(true,0)&&!SwitchGeometry.optical(false,1)&&SwitchGeometry.optical(true,.1f),"zero resting / reduced-motion shader");
  check(SwitchGeometry.TOGGLE_MS==300&&SwitchGeometry.PRESS_MS==150&&SwitchGeometry.TAP_LIFT_MS==200&&SwitchGeometry.travel(0)==0&&SwitchGeometry.travel(1)==1,"source motion duration and endpoints");
  for(int i=0;i<=300;i++)for(int j=0;j<=150;j++){
   float p=i/300f,l=j/150f,w=SwitchGeometry.thumbWidth(p,l),h=SwitchGeometry.thumbHeight(p,l);
   float x=30+(SwitchGeometry.travel(p)-.5f)*SwitchGeometry.TRAVEL;
   float clamped=Math.max(w/2+1,Math.min(60-w/2-1,x));
   check(w>=24&&w<=50.001f&&h>=21.99f&&h<=40.001f&&clamped-w/2>=.999f&&clamped+w/2<=59.001f,"local transient lens never extends beyond safe touch bounds");
  }
  check(SwitchGeometry.travel(.6f)>1f&&SwitchGeometry.press(0)==0&&SwitchGeometry.press(1)==1,"spring overshoot, independent smooth lift");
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
  check(s.contains("if(exclusive&&isChecked()){settle();return;}")&&!s.contains("new SheetGlass")&&s.contains("lens.owns()&&SwitchGeometry.optical")&&s.contains("lens.draw(c,")&&s.contains("lens.release()")&&!s.contains("performHapticFeedback"),"transient-only optics and no extra gesture pulse");
  String optics=read("SwitchLens");
  check(optics.contains("if(shader==null)")&&optics.contains("new RuntimeShader(PROGRAM)")&&optics.contains("active.get()==this")&&optics.contains("density*4.3")&&optics.contains("density*5.5")&&optics.contains("density*3.25")&&!optics.contains("PixelCopy"),"bounded local optical refraction from pinned lens parameters");
  check(m.contains("new SheetGlass(this,night,false,night?DockStyle.DARK_SEGMENT_SELECTED")&&m.contains("token!=themeMotion[0]")&&m.contains("if(!canceled)impact.run()")&&m.contains("SwitchLens.clearActive()")&&m.contains("indicator.setBackground(GlassDock.shape(")&&m.contains("themeTouchX=SwitchGeometry.impact")&&m.contains("pick.value(index)"),"theme indicator travels before initiating existing wave");
  check(m.contains("requested.equals(themeTransition.pending)||requested.equals(current)")&&m.split("themeLabels.performHapticFeedback",-1).length==2&&m.contains("themeLabels.isHapticFeedbackEnabled()"),"one OS preference haptic and repeated choices ignored");
  System.out.println("Settings switch exclusivity, geometry and collision feedback: "+n+" checks passed");
 }
}
