package cn.rickystudio.classbell;
import java.time.*;
public final class ReminderModeTest {
 static void check(boolean pass,String label){if(!pass)throw new AssertionError(label);}
 static boolean same(float a,float b){return Math.abs(a-b)<.001;}
 public static void main(String[] args){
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
  System.out.println("Pause/resume/stop, stale alarm generation, no replay, zero and real-time recovery, reduced motion regression passed");
 }
}
