package cn.rickystudio.classbell;
import java.time.*;
/** Pure, absolute-time accounting: only enabled periods in actual daily timer window. */
final class UsageLedger {
 static final long DAY_MS=86_400_000L;
 static boolean continuous(long fromWall,long toWall,long fromElapsed,long toElapsed,int fromBoot,int toBoot,String fromZone,String toZone){
  if(fromWall<=0||fromElapsed<0||toWall<=fromWall||toElapsed<fromElapsed||fromZone==null||!fromZone.equals(toZone))return false;
  if(fromBoot>=0&&toBoot>=0&&fromBoot!=toBoot)return false;
  long wall=toWall-fromWall,elapsed=toElapsed-fromElapsed;
  return Math.abs(wall-elapsed)<=1500L;
 }
 static long eligible(long start,long end,int[] plan,LocalDate day,ZoneId zone){
  if(end<=start||plan==null||plan.length<2)return 0;
  long dayStart=day.atStartOfDay(zone).toInstant().toEpochMilli(),dayEnd=day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli();
  long first=Math.max(dayStart,Schedule.at(day,plan[0],zone)-1000L*Schedule.IMMINENT),last=Math.min(dayEnd,Schedule.at(day,plan[plan.length-1],zone));
  return Math.max(0,Math.min(end,last)-Math.max(start,first));
 }
 static long sum(long old,long addition){return Math.min(DAY_MS,Math.max(0,old)+Math.max(0,addition));}
 static float sweep(long ms){return Math.max(0,Math.min(1,ms/(float)DAY_MS))*360f;}
}
