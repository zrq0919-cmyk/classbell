package cn.rickystudio.classbell;
import java.time.*;
public final class InteractionTest{
 static void check(boolean x,String label){if(!x)throw new AssertionError(label);}
 public static void main(String[] args){
  check(VibrationSpec.duration(0)==0&&VibrationSpec.amplitude(0)==0,"off");
  for(int v=1;v<=3;v++){
   check(VibrationSpec.amplitude(v)>VibrationSpec.amplitude(v-1),"amp");
   check(VibrationSpec.duration(v)>VibrationSpec.duration(v-1)&&VibrationSpec.duration(v)<1000,"duration");
   int[] a=VibrationSpec.amplitudes(v);for(int i=0;i<a.length;i++)check(a[i]==(i%2==1?VibrationSpec.amplitude(v):0),"silent gap");
  }
  int[] plan=Schedule.generate(540,2,40,10);ZoneId z=ZoneId.of("Asia/Shanghai");LocalDate today=LocalDate.of(2026,12,30);
  long begin=Schedule.at(today,540,z),end=Schedule.at(today,580,z),next=Schedule.at(today,590,z);
  Schedule.State current=Schedule.state(plan,begin+100,z),later=Schedule.state(plan,end+100,z),nextClass=Schedule.state(plan,next+100,z);
  check(CardScope.dailyMatches(begin,current),"close current");check(!CardScope.showDaily(begin,current),"hidden same phase");
  check(!CardScope.dailyMatches(begin,later)&&CardScope.showDaily(begin,later),"next phase returns");
  check(!CardScope.dailyMatches(begin,nextClass)&&CardScope.showDaily(begin,nextClass),"next class visible");
  check(!CardScope.dailyMatches(begin,Schedule.state(plan,next+2400000,z)),"already complete");
  check(CardScope.probeMatches(123,123,1,1)&&!CardScope.showProbe(1,1),"probe close");
  check(!CardScope.probeMatches(122,123,1,1)&&!CardScope.probeMatches(123,123,1,2)&&CardScope.showProbe(1,2),"stale action and future phase");
  System.out.println("Vibration settings and notification phase-scoped close regression passed");
 }
}
