package cn.rickystudio.classbell;

import java.time.*;
import java.util.Locale;
/** Presentation only; never writes alarms or determines notification eligibility. */
final class DialState {
 final String status,detail,idleText; final long end; final boolean active;
 DialState(String status,String detail,String idleText,long end,boolean active){this.status=status;this.detail=detail;this.idleText=idleText;this.end=end;this.active=active;}
 static DialState from(int[] plan,boolean enabled,long now,ZoneId zone){
  Schedule.State s=Schedule.state(plan,now,zone);
  if(!enabled){
   LocalDate day=Instant.ofEpochMilli(now).atZone(zone).toLocalDate();long next=0;
   for(int i=0;i<plan.length;i+=2){long a=Schedule.at(day,plan[i],zone);if(a>=now){next=a;break;}}
   boolean tomorrow=next==0;if(tomorrow)next=Schedule.at(day.plusDays(1),plan[0],zone);
   LocalTime time=Instant.ofEpochMilli(next).atZone(zone).toLocalTime();
   return new DialState("已停止",(tomorrow?"明日首节 ":"下一节上课 ")+String.format(Locale.ROOT,"%02d:%02d",time.getHour(),time.getMinute()),"00:00",0,false);
  }
  if(s.phase==Schedule.DONE)return new DialState(s.label(),"", "00:00",0,true);
  String detail=s.phase==Schedule.WAIT?"距离首节课":(s.lesson+1)+" / "+plan.length/2+" 节 · "+(s.phase==Schedule.IN?"距离下课":"距离上课");
  return new DialState(s.label(),detail,"00:00",s.end,true);
 }
 static DialState paused(){return new DialState("已暂停","","00:00",0,false);}
 long remaining(long now){return ReminderMode.remaining(end,now);}
 static String formatSeconds(long sec){sec=Math.max(0,sec);return sec>=3600?String.format(Locale.ROOT,"%02d:%02d:%02d",sec/3600,sec/60%60,sec%60):String.format(Locale.ROOT,"%02d:%02d",sec/60,sec%60);}
 String digits(long now){return end<=0?idleText:formatSeconds(remaining(now));}
 float angle(long now,boolean smooth){if(!smooth)return (remaining(now)%60)*6f;if(end<=0||now>=end)return 0;return ((end-now)%60000)*.006f;}
 float minuteAngle(long now){return (remaining(now)%3600)*.1f;}
 boolean moving(long now){return end>now;}
}
