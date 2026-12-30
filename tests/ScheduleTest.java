package cn.rickystudio.classbell;
import java.time.*;
public class ScheduleTest{
 static void eq(Object a,Object b){if(!a.equals(b))throw new AssertionError(a+" != "+b);}
 public static void main(String[] args){
 ZoneId z=ZoneId.of("Asia/Shanghai");LocalDate day=LocalDate.of(2026,12,30);
 int[] p=Schedule.parse("540,580,590,630");
 long a=Schedule.at(day,540,z),b=Schedule.at(day,580,z),c=Schedule.at(day,590,z),d=Schedule.at(day,630,z);
 eq(Schedule.state(p,a-10001,z).phase,Schedule.WAIT);eq(Schedule.state(p,a-10000,z).phase,Schedule.BEFORE);
 eq(Schedule.state(p,a,z).phase,Schedule.IN);eq(Schedule.state(p,a,z).next,b);
 eq(Schedule.state(p,b,z).phase,Schedule.BREAK);eq(Schedule.state(p,b,z).end,c);
 eq(Schedule.state(p,c-10000,z).phase,Schedule.BEFORE);eq(Schedule.state(p,c-10000,z).end,c);
 eq(Schedule.state(p,c,z).phase,Schedule.IN);eq(Schedule.state(p,d,z).phase,Schedule.DONE);
 eq(Schedule.state(p,d,z).next,day.plusDays(1).atStartOfDay(z).toInstant().toEpochMilli());
 eq(Schedule.serialize(p),"540,580,590,630");
 for(String bad:new String[]{"","0,10","600,599","30,40,39,60","1,1440","1,1","20"}){
  try{Schedule.parse(bad);throw new AssertionError("accepted "+bad);}catch(IllegalArgumentException expected){}
 }
 eq(Schedule.serialize(Schedule.generate(540,3,40,10)),"540,580,590,630,640,680");
 eq(Schedule.serialize(Schedule.generate(540,2,35,0)),"540,575,575,610");
 eq(Schedule.serialize(Schedule.generate(1438,1,1,100)),"1438,1439");
 for(int[] bad:new int[][]{{0,2,40,10},{540,0,40,10},{540,25,1,0},{540,2,0,10},{540,2,40,-1},{1400,2,30,5},{1439,1,1,0}}){try{Schedule.generate(bad[0],bad[1],bad[2],bad[3]);throw new AssertionError("accepted invalid generation");}catch(IllegalArgumentException expected){}}
 long min=day.atStartOfDay(z).toInstant().toEpochMilli();
 for(long now=min;now<min+86400000;now+=1000){
  Schedule.State st=Schedule.state(p,now,z);if(st.next<=now||st.showCard()&&st.end<=now)throw new AssertionError("time "+now);
 }
 System.out.println("Schedule: 86400 seconds and 29 boundary/validation checks passed");
 }
}
