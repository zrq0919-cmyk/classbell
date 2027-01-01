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
  check(SwitchGeometry.TOGGLE_MS==220&&SwitchGeometry.PRESS_MS==100&&SwitchGeometry.TAP_LIFT_MS==120&&SwitchGeometry.MOTION_MS==220&&SwitchGeometry.travel(0)==0&&SwitchGeometry.travel(1)==1,"source motion duration and endpoints");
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
  for(int cell=48;cell<=500;cell+=4)for(int from=0;from<=2;from++)for(int target=0;target<=2;target++){
   float start=from*cell,end=target*cell,max=2*cell;
   check(SwitchGeometry.selectorPosition(start,end,0,max,0)==start&&SwitchGeometry.selectorPosition(start,end,0,max,1)==end,"exact selector endpoints");
   for(int j=0;j<=20;j++){
    float t=j/20f,current=SwitchGeometry.selectorPosition(start,end,0,max,t),scale=SwitchGeometry.selectorScale(1f,.055f,t);
    check(current>=0&&current<=max&&SwitchGeometry.selectorPosition(current,start,0,max,0)==current,"reverse starts at current displayed position without jump");
    check(Math.abs(SwitchGeometry.selectorScale(scale,.055f,0)-scale)<.0001f&&SwitchGeometry.selectorScale(scale,.055f,1)==1f,"continuous elastic scale and exact rest");
   }
  }
  String m=read("Main"),s=read("RefreshSwitch");
  check(m.contains("RefreshSwitch countdown=switchRow")&&m.contains("RefreshSwitch status=switchRow")&&m.contains("countdown.requireSelection();status.requireSelection()")&&m.contains("countdown.setChecked(!actual);status.setChecked(actual)"),"shared two rows always opposite");
  check(m.contains("if(syncing[0]||!checked)return")&&m.contains("putBoolean(\"textFirst\",wanted).commit()")&&m.contains("if(!saved||actual!=wanted)return;")&&m.contains("button.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)"),"one haptic after persistent mode change");
  check(s.contains("if(exclusive&&isChecked()){settle();return;}")&&!s.contains("new SheetGlass")&&s.contains("lens.owns()&&SwitchGeometry.optical")&&s.contains("lens.draw(c,")&&s.contains("lens.release()")&&!s.contains("performHapticFeedback"),"transient-only optics and no extra gesture pulse");
  String optics=read("SwitchLens");
  check(optics.contains("volatile RuntimeShader prepared")&&optics.contains("prepared=new RuntimeShader(PROGRAM)")&&optics.contains("new Thread(")&&optics.contains("if(owns())return")&&optics.contains("readyForGesture")&&s.contains("postDelayed(warmLens,120)")&&optics.contains("active.get()==this")&&optics.contains("density*4.3")&&optics.contains("density*5.5")&&optics.contains("density*3.25")&&!optics.contains("PixelCopy"),"bounded local optical refraction from pinned lens parameters");
  String selector=m.substring(m.indexOf("    if(themeControl){",m.indexOf("t.setOnClickListener")),m.indexOf("    if(!android.animation.ValueAnimator.areAnimatorsEnabled()",m.indexOf("t.setOnClickListener")));
  check(selector.contains("themeTouchX=SwitchGeometry.impact")&&selector.contains("moveTheme.accept(index)")&&selector.contains("if(themeBody==content&&foreground)pick.value(index)")&&!selector.contains("withEndAction")&&!selector.contains("new SheetGlass"),"theme selection initiates wave in the input callback, never waits for travel");
  check(m.contains("SwitchGeometry.selectorPosition(from,target,min,max,t)")&&m.contains("SwitchGeometry.selectorScale(sx,.032f,t)")&&m.contains("themeBase[0]=index;indicator.setTranslationX(0)")&&m.contains("themeBase[0]=themeTarget[0]")&&m.contains("themeTravel[0].cancel()"),"reversible continuous spring and resolved anchor survive same-palette changes / rotation");
  String draw=optics.substring(optics.indexOf("static boolean draw(Canvas c,float cx"));
  check(!draw.contains("new RuntimeShader")&&draw.contains("RuntimeShader shader=prepared")&&draw.contains("shader==null||unavailable"),"cold draws never compile on UI");
  String daily=read("Daily"),refresh=daily.substring(daily.indexOf(" static void presentCard("),daily.indexOf(" static boolean sync("));
  check(refresh.contains("CardScope.showDaily")&&refresh.contains("setOnlyAlertOnce(true)")&&refresh.contains("PAUSE_ACTION")&&refresh.contains("STOP_ACTION")&&refresh.contains("android.shortCriticalText")&&refresh.contains("if(!enabled(c)")&&!refresh.contains("setAlarmClock")&&!refresh.contains("UsageStats")&&!refresh.contains("lastRing")&&!refresh.contains("Sound.play")&&!refresh.contains("notify(ALERT"),"priority redraw uses identical live card but cannot reschedule, checkpoint or ring");
  check(daily.contains("presentCard(c,st);")&&m.contains("else Daily.refreshCard(this)")&&m.contains("handler.removeCallbacks(priorityCardRefresh)"),"shared/coalesced priority card refresh");
  check(m.contains("if(redrawNeeded[0])")&&m.contains("DailyRefresh.setEnabled(this,checked)||redrawNeeded[0]"),"daily refresh avoids rebuilding unchanged timetable");
  check(m.contains("requested.equals(themeTransition.pending)||requested.equals(current)")&&m.split("themeLabels.performHapticFeedback",-1).length==2&&m.contains("themeLabels.isHapticFeedbackEnabled()"),"one OS preference haptic and repeated choices ignored");
  System.out.println("Settings switch exclusivity, geometry and collision feedback: "+n+" checks passed");
 }
}
