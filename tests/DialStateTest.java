package cn.rickystudio.classbell;
import java.time.*;
public final class DialStateTest {
 static long now(LocalDate date,int minute,int second,ZoneId z){return Schedule.at(date,minute,z)+second*1000L;}
 static float idleAngleTest(int[] p,LocalDate d,ZoneId z,long now){return DialState.from(p,false,now,z).minuteAngle(now);}
 static void equal(Object a,Object b){if(!a.equals(b))throw new AssertionError(a+" != "+b);}
 public static void main(String[] args){ZoneId z=ZoneId.of("Asia/Shanghai");LocalDate d=LocalDate.of(2026,12,31);int[] p={540,580,590,630,840,880,1140,1180};long n=now(d,0,0,z);int checks=0;
  for(int i=0;i<86400;i++){
   long at=n+i*1000L;Schedule.State raw=Schedule.state(p,at,z);DialState active=DialState.from(p,true,at,z),idle=DialState.from(p,false,at,z);
   equal(active.status,raw.label());if(active.end!=raw.end||!active.active||idle.active||idle.end!=0||idle.moving(at))throw new AssertionError("phase mapping");
   double a=active.angle(at,true);if(a<0||a>=360||active.minuteAngle(at)<0||active.minuteAngle(at)>=360||active.moving(at)!=(raw.end>at))throw new AssertionError("angle");
   if(raw.end>at&&active.digits(at).equals("00:00"))throw new AssertionError("zero before boundary");checks++;
  }
  DialState wait=DialState.from(p,true,now(d,420,0,z),z);equal(wait.digits(now(d,420,0,z)),"02:00:00");
  long phase=now(d,540,12,z);DialState lesson=DialState.from(p,true,phase,z);equal(lesson.digits(phase),"39:48");
  if(Math.abs(lesson.angle(phase,true)-288)>0.01||Math.abs(lesson.angle(phase+250,true)-286.5)>0.01||Math.abs(lesson.angle(phase+250,false)-288)>0.01)throw new AssertionError("continuous/countdown/reduced angle");
  if(Math.abs(lesson.minuteAngle(phase)-238.8f)>.01||Math.abs(lesson.minuteAngle(phase+250)-238.8f)>.01||Math.abs(lesson.minuteAngle(phase+1000)-238.7f)>.01)throw new AssertionError("whole-second minute mapping");
  if(idleAngleTest(p,d,z,n)!=0f)throw new AssertionError("idle hand");
  equal(DialState.from(p,true,now(d,580,0,z),z).status,"下课中");equal(DialState.from(p,true,now(d,589,50,z),z).status,"即将上课");equal(DialState.from(p,true,now(d,1180,0,z),z).digits(0),"00:00");
  DialState idle=DialState.from(p,false,now(d,1180,1,z),z);equal(idle.detail,"明日首节 09:00");equal(idle.digits(n),"00:00");
  // Dial view stays inside allotted area and control above glass even when scrolled to bottom.
  for(int width=240;width<=1080;width+=5)for(int height=320;height<=1600;height+=10){int face=DialGeometry.dial(width-2*DialGeometry.PADDING_HORIZONTAL,DialGeometry.MAX_DIAL),dockTop=height-DialGeometry.DOCK_BOTTOM-DialGeometry.DOCK_HEIGHT,buttonBottom=DialGeometry.controlBottomAtScrollEnd(height,width);int button=DialGeometry.controlSize(width);if(face<=0||face>width-2*DialGeometry.PADDING_HORIZONTAL||buttonBottom>dockTop-8||buttonBottom-DialGeometry.CONTROL<0||button<48||2*button+DialGeometry.CONTROL_GAP>width-2*DialGeometry.PADDING_HORIZONTAL)throw new AssertionError("dial geometry");checks++;}
  System.out.println("Dial state, sweep, idle, day boundary and geometry: "+checks+" checks passed");
 }
}
