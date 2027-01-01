package cn.rickystudio.classbell;
import java.nio.file.*;
public final class SettingsSwitchTest{
 static int n;static void check(boolean ok,String why){n++;if(!ok)throw new AssertionError(why);}
 static String read(String name)throws Exception{return new String(Files.readAllBytes(Paths.get("src/cn/rickystudio/classbell/"+name+".java")),java.nio.charset.StandardCharsets.UTF_8);}
 public static void main(String[]args)throws Exception{
  check(SwitchGeometry.TRACK_H==24&&SwitchGeometry.TRACK_W==54&&SwitchGeometry.THUMB_H==20&&SwitchGeometry.THUMB_W==32&&SwitchGeometry.INSET==2&&SwitchGeometry.TRAVEL==18&&SwitchGeometry.ON_COLOR==0xff34c759,"flatter reference green switch dimensions");
  check(SwitchGeometry.THUMB_H+2*SwitchGeometry.INSET==SwitchGeometry.TRACK_H,"thumb fits inside track");
  check(SwitchGeometry.thumbWidth(0,0)==32&&SwitchGeometry.thumbHeight(1,0)==20&&SwitchGeometry.thumbWidth(.5f,0)==42&&SwitchGeometry.thumbHeight(.5f,0)==18,"horizontal capsule and native intermediate compression");
  check(SwitchGeometry.thumbWidth(0,1)==40&&SwitchGeometry.thumbWidth(.5f,1)==50&&SwitchGeometry.thumbHeight(.5f,1)==38,"exact lifted lens dimensions");
  check(!SwitchGeometry.optical(true,0)&&!SwitchGeometry.optical(false,1)&&SwitchGeometry.optical(true,.1f),"zero resting / reduced-motion shader");
  check(SwitchGeometry.TOGGLE_MS==220&&SwitchGeometry.PRESS_MS==100&&SwitchGeometry.TAP_LIFT_MS==120&&SwitchGeometry.MOTION_MS==220&&SwitchGeometry.travel(0)==0&&SwitchGeometry.travel(1)==1,"source motion duration and endpoints");
  for(int i=0;i<=300;i++)for(int j=0;j<=150;j++){
   float p=i/300f,l=j/150f,w=SwitchGeometry.thumbWidth(p,l),h=SwitchGeometry.thumbHeight(p,l);
   float x=30+(SwitchGeometry.travel(p)-.5f)*SwitchGeometry.TRAVEL;
   float center=SwitchGeometry.whiteCenter(x,3,54,32),restingWidth=SwitchGeometry.whiteWidth(SwitchGeometry.stretch(p),center,3,54,1);
   float mirrored=SwitchGeometry.whiteCenter(60-x,3,54,32);
   check(center-restingWidth/2>=2.999f&&center+restingWidth/2<=57.001f&&Math.abs(center+mirrored-60)<.001f,"white pill stays inside track without center pinning");
   float actualWidth=SwitchGeometry.lerp(restingWidth,40+10*SwitchGeometry.stretch(p),l);
   check(SwitchGeometry.lensCenter(x,center,restingWidth,60,0)==center,"lifted lens settles continuously onto native track");
   float clamped=SwitchGeometry.lensCenter(x,center,actualWidth,60,l);
   check(w>=32&&w<=50.001f&&h>=17.99f&&h<=40.001f&&clamped-actualWidth/2>=.999f&&clamped+actualWidth/2<=59.001f,"local transient lens never extends beyond safe touch bounds");
   check(actualWidth>=h-.001f,"shader samples horizontal capsule or circle only");
  }
  for(float d:new float[]{.75f,1,1.25f,1.5f,2,2.625f,3,3.5f,4}){
   float left=(Math.round(60*d)-54*d)/2f;
   for(int sign:new int[]{-1,1}){
    float x=left+27*d+sign*9*d,w=SwitchGeometry.THUMB_W*d;
    float center=SwitchGeometry.whiteCenter(x,left,54*d,w);
    check(Math.abs((sign<0?center-w/2-left:left+54*d-center-w/2)-2*d)<.001f,"physical resting inset at every density and layout direction");
   }
  }
  // Across the rapid initial spring, the center follows the position itself;
  // only the white body width is reduced near edges, never a moving center clamp.
  float prev=-1;
  for(int t=0;t<=40;t++){
   float desired=21+18*SwitchGeometry.travel(t/100f);
   float center=SwitchGeometry.whiteCenter(desired,3,54,32);
   check(Math.abs(center-desired)<.001f&&center>=prev,"no early hard clamp/stall during main spring travel");
   prev=center;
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
  check(m.contains("themeTouchX=SwitchGeometry.impact")&&m.contains("moveTheme.accept(index,()->pick.value(index))")&&m.contains("themeTransition.afterFrame(indicator")&&m.contains("if(action!=null&&foreground)action.run()")&&SwitchGeometry.SELECTOR_MS==100,"transition begins after final committed selector frame");
  check(m.contains("SwitchGeometry.selectorPosition(from,target,min,max,t)")&&m.contains("SwitchGeometry.selectorScale(sx,.032f,t)")&&m.contains("indicator.setTranslationX(end-base)")&&m.contains("themeBase[0]=themeTarget[0]")&&m.contains("themeTravel[0].cancel()"),"reversible continuous spring, no anchor relayout on arrival");
  check(s.contains("pressMotion!=null&&pressTarget==end")&&s.contains("SwitchGeometry.whiteWidth")&&s.contains("SwitchGeometry.lensCenter")&&!s.contains("SwitchGeometry.restingCenter"),"do not restart identical lift or pinch center based on evolving width");
  check(optics.contains("lastTX")&&optics.contains("lastDensity")&&optics.contains("static final float[] pair")&&optics.contains("float len=length(q)")&&optics.contains("float3 mixA"),"reuse uniform arrays, cache fixed uniforms, exact capsule coverage");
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
