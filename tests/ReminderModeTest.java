package cn.rickystudio.classbell;
import java.time.*;
import java.nio.file.*;
public final class ReminderModeTest {
 static void check(boolean pass,String label){if(!pass)throw new AssertionError(label);}
 static boolean same(float a,float b){return Math.abs(a-b)<.001;}
 public static void main(String[] args)throws Exception{
  int active=ReminderMode.ACTIVE,paused=ReminderMode.PAUSED,stopped=ReminderMode.STOPPED;
  check(ReminderMode.read(false,false)==stopped&&ReminderMode.read(true,false)==active&&ReminderMode.read(false,true)==paused,"persistent modes/old prefs");
  check(!ReminderMode.canNotify(paused)&&!ReminderMode.canNotify(stopped)&&ReminderMode.canNotify(active),"pause suppresses notifications");
  check(!ReminderMode.acceptsEvent(paused,2,1,60000,60000)&&!ReminderMode.acceptsEvent(active,3,1,60000,60000),"queued old generation rejected");
  check(!ReminderMode.acceptsEvent(active,3,3,120000,60000)&&ReminderMode.acceptsEvent(active,3,3,120000,120000),"expected boundary matches");
  ZoneId z=ZoneId.of("Asia/Shanghai");LocalDate d=LocalDate.of(2026,12,31);int[] plan={540,580,590,630};String unchanged=Schedule.serialize(plan);long start=Schedule.at(d,540,z),end=Schedule.at(d,580,z),next=Schedule.at(d,590,z);
  DialState before=DialState.from(plan,true,start+12000,z);check(before.digits(start+12000).equals("39:48"),"active real remaining");
  DialState quiet=DialState.paused();for(long n=start;n<next+60000;n+=1000)check(quiet.digits(n).equals("00:00")&&quiet.angle(n,false)==0&&quiet.minuteAngle(n)==0&&!quiet.moving(n),"paused zero display");
  long resume=end+20000;DialState after=DialState.from(plan,true,resume,z);check(after.status.equals("下课中")&&after.end==next&&after.digits(resume).equals("09:40"),"resume actual break not shifted");
  check(!ReminderMode.mayRing(active,resume,end,end,resume,0,true),"no replay while resuming");
  check(!ReminderMode.mayRing(paused,start,end,end,end,0,true),"no sound in pause");
  check(ReminderMode.mayRing(active,resume,next,next,next,0,true)&&!ReminderMode.mayRing(active,resume,next,next,next,next,true),"future edge rings once");
  check(Schedule.serialize(plan).equals(unchanged),"plan unchanged");
  check(same(ReminderMode.interpolateAngle(288,0,0),288)&&same(ReminderMode.interpolateAngle(288,0,.5f),324)&&same(ReminderMode.interpolateAngle(288,0,1),360),"second short return");
  check(same(ReminderMode.interpolateAngle(0,288,1),-72)&&same(ReminderMode.interpolateAngle(0,90,1),90),"resume short arc");
  check(ReminderMode.interpolateSeconds(600,0,.5f)==300&&ReminderMode.interpolateSeconds(600,0,1)==0&&ReminderMode.interpolateSeconds(0,600,1)==600,"digital transition");
  check(!ReminderMode.shouldAnimateReset(false,true)&&!ReminderMode.shouldAnimateReset(true,false)&&ReminderMode.shouldAnimateReset(true,true),"reduced motion and visibility");
  // Actual single-button entry point: both a legacy paused run and a stopped
  // run activate the real schedule; the active run takes the durable stop branch.
  String dir="src/cn/rickystudio/classbell/";
  String main=new String(Files.readAllBytes(Paths.get(dir+"Main.java")),java.nio.charset.StandardCharsets.UTF_8);
  String control=new String(Files.readAllBytes(Paths.get(dir+"PlayControl.java")),java.nio.charset.StandardCharsets.UTF_8);
  String glass=new String(Files.readAllBytes(Paths.get(dir+"TimerGlass.java")),java.nio.charset.StandardCharsets.UTF_8);
  String daily=new String(Files.readAllBytes(Paths.get(dir+"Daily.java")),java.nio.charset.StandardCharsets.UTF_8);
  String toggle=main.substring(main.indexOf(" void toggleDaily()"),main.indexOf(" void openProbe()"));
  check(toggle.contains("if(Daily.enabled(this))")&&toggle.contains("Daily.stop(this);tick(true);return;")&&!toggle.contains("Daily.pause")&&toggle.contains("if(!permissionReady())return;")&&toggle.contains("Daily.activate(this);tick(true)")&&toggle.split("clockFace.prepareTransition",-1).length==3,"same absolute schedule and stop action, permission check before activate");
  check(main.split("new PlayControl",-1).length==2&&main.contains("new PlayControl(this,night,cardColor,Daily.mode(this))")&&!main.contains("stopControl")&&main.contains("playControl.setMode(mode)"),"one accessible actual-state control, initial/migrated states restored");
  check(control.contains("ReminderMode.canNotify(mode)")&&control.contains("setCheckable(true)")&&control.contains("i.setChecked(ReminderMode.canNotify(mode))")&&control.contains("if(before==active)return")&&control.contains("if(!isShown()||!ValueAnimator.areAnimatorsEnabled())")&&control.contains("if(motion!=a)return")&&control.contains("glyph.setScaleX(v)")&&!control.contains("material.setActive(active)"),"state-only icon feedback, reduced motion and reversal");
  String sheet=new String(Files.readAllBytes(Paths.get(dir+"SheetGlass.java")),java.nio.charset.StandardCharsets.UTF_8);
  String shader=new String(Files.readAllBytes(Paths.get("res/raw/prism_split.agsl")),java.nio.charset.StandardCharsets.UTF_8);
  check(glass.contains("FILL=0xff15aff1")&&glass.contains("new SheetGlass(c,night,true,FILL,panel,true)")&&glass.split("new SheetGlass",-1).length==2&&glass.contains("primary.draw(c)")&&!glass.contains("secondary")&&glass.contains("LAYER_TYPE_HARDWARE")&&!glass.contains("RuntimeShader")&&!glass.contains("PixelCopy")&&!glass.contains("createBitmap")&&!glass.contains("RenderEffect")&&control.contains("p.setColor(DockStyle.ON_ACCENT)"),"one slightly lighter blue sheet action in both states, white glyph, no separate renderer");
  check(sheet.contains("d.circle?2f:1f")&&shader.contains("right||single>1.5")&&sheet.contains("static Paint build(SheetGlass d,int w,int h)")&&sheet.contains("materials.put(key,build(d,w,h))")&&sheet.contains("pending.containsKey(key)")&&glass.contains("primary.prepareAsync(ready)")&&sheet.contains("(primary||enabled)?alpha:Math.round(alpha*.55f)"),"shared one-material async warm and fallback, original disabled-primary fix intact");
  check(control.contains("body.addView(material,new LayoutParams(-1,-1));body.addView(glyph,new LayoutParams(-1,-1));addView(body")&&control.contains("body.setScaleX(bodyFeedback.x);body.setScaleY(bodyFeedback.y)")&&control.contains("bodyFeedback.press();bodyFeedback.step(.010);applyBody()")&&control.contains("bodyFeedback.release()")&&control.contains("postOnAnimation(bodyFrame)")&&!control.contains("material.setScale"),"whole inner shell and glyph transform together; unscaled outer touch area; immediate downstroke");
  check(control.contains("ACTION_DOWN")&&control.contains("ACTION_MOVE&&pointerArmed")&&control.contains("ACTION_CANCEL")&&control.contains("ACTION_UP")&&control.contains("boolean handled=super.onTouchEvent(event)")&&control.contains("skipTouchClick=pointerArmed")&&control.contains("post(clearTouchClick)")&&control.contains("if(!fromTouch&&isEnabled()){pressBody();releaseBody();}")&&control.contains("return super.performClick()")&&control.contains("resetBody();settle();super.onDetachedFromWindow()"),"one touch feedback, cancellation releases, keyboard/accessibility fallback and platform click unchanged");
  String face=new String(Files.readAllBytes(Paths.get(dir+"ClockFace.java")),java.nio.charset.StandardCharsets.UTF_8);
  check(face.contains("new int[]{0x7affffff,0x7affffff,0x3dffffff,0x00ffffff}")&&face.contains("new float[]{0,.50f,.76f,1}")&&face.contains("PorterDuff.Mode.DST_OUT")&&face.contains("c.saveLayer(30,30,370,360,null)")&&face.indexOf("fadeNeedleUnderText(c,shown,151")<face.indexOf("c.restoreToCount(needleLayer)")&&face.indexOf("c.restoreToCount(needleLayer)")<face.indexOf("c.drawText(shown,200,151,p)"),"48 percent softened needle-only mask with tapered edges, text and face unaffected");
  String stop=daily.substring(daily.indexOf(" static void stop(Context"),daily.indexOf(" static void activate(Context"));
  String activate=daily.substring(daily.indexOf(" static void activate(Context"),daily.indexOf(" // Priority only"));
  check(stop.contains("suspend(c).putBoolean(\"paused\",false)")&&stop.contains("UsageStats.stage(c,edit,false,plan(c));edit.commit();cancelCurrent(c)")&&daily.contains("Sound.cancelReminder(c)")&&activate.contains("putLong(\"activeSince\",now)")&&activate.contains("putBoolean(\"paused\",false)")&&activate.contains("UsageStats.stage(c,edit,true,plan(c));edit.commit();sync(c,0)")&&!activate.contains("putString(\"plan\""),"close cancels alerts and settles ledger; reopen clears legacy pause, no schedule shift");
  for(long t=start;t<next+60000;t+=1000){
   DialState off=DialState.from(plan,false,t,z);check(off.digits(t).equals("00:00")&&off.angle(t,false)==0&&off.minuteAngle(t)==0&&!off.moving(t),"closed zero display");
  }
  // Reversing the morph must begin at the visible scale and alpha, and
  // complete at exactly 1 without overshooting the circle or exposing both icons.
  for(int j=0;j<=1000;j++){
   float t=j/1000f,scale=DialGeometry.iconScale(1,t),alphaValue=DialGeometry.iconAlpha(1,t);
   check(scale>=.6799f&&scale<=1.1001f&&alphaValue>=0&&alphaValue<=1,"bounded elastic glyph");
   check(same(DialGeometry.iconScale(scale,0),scale)&&same(DialGeometry.iconAlpha(alphaValue,0),alphaValue)&&DialGeometry.iconScale(scale,1)==1&&DialGeometry.iconAlpha(alphaValue,1)==1,"reversal continuous and settlement");
  }
  check(DialGeometry.ICON_MOTION_MS==190&&same(DialGeometry.iconAlpha(1,DialGeometry.ICON_SWAP),0)&&same(DialGeometry.iconScale(1,.62f),1.10f),"quick hidden glyph swap, elastic rebound");
  System.out.println("Pause/resume/stop, stale alarm generation, no replay, zero and real-time recovery, reduced motion regression passed");
 }
}
