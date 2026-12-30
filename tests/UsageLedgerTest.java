package cn.rickystudio.classbell;
import java.time.*;
public final class UsageLedgerTest {
 static void check(boolean yes,String msg){if(!yes)throw new AssertionError(msg);}
 public static void main(String[] args){ZoneId z=ZoneId.of("Asia/Shanghai");LocalDate d=LocalDate.of(2026,12,31);int[] p={540,580,590,630,840,880};long first=Schedule.at(d,540,z),last=Schedule.at(d,880,z),mid=d.atStartOfDay(z).toInstant().toEpochMilli(),tomorrow=d.plusDays(1).atStartOfDay(z).toInstant().toEpochMilli();
 check(UsageLedger.eligible(mid,tomorrow,p,d,z)==last-first+10000,"only active timetable incl prep and breaks");
 check(UsageLedger.eligible(mid,first-10000,p,d,z)==0&&UsageLedger.eligible(last,tomorrow,p,d,z)==0,"waiting and completed no credit");
 long pause=first+60000,resume=first+120000;long prior=UsageLedger.eligible(first,pause,p,d,z),later=UsageLedger.eligible(resume,resume+60000,p,d,z);check(prior+later==120000,"paused gap no credit");
 check(UsageLedger.eligible(last,tomorrow+3600000,p,d.plusDays(1),z)==0,"midnight and overnight waiting no credit");
 check(UsageLedger.eligible(last,tomorrow+10*3600000,p,d.plusDays(1),z)==3600000+10000,"next day first window only");
 check(UsageLedger.continuous(first,pause,1000,61000,5,5,z.getId(),z.getId()),"process restart same boot and monotonic time");
 check(!UsageLedger.continuous(first,pause,1000,61000,5,6,z.getId(),z.getId()),"reboot excludes uncertain interval");
 check(!UsageLedger.continuous(first,pause+3600000,1000,61000,5,5,z.getId(),z.getId()),"clock forward excludes uncertain interval");
 check(!UsageLedger.continuous(first,first-1000,1000,2000,5,5,z.getId(),z.getId()),"clock back excludes negative interval");
 check(!UsageLedger.continuous(first,pause,1000,61000,5,5,z.getId(),"Europe/London"),"zone change no imaginary usage");
 check(UsageLedger.sum(0,0)==0&&UsageLedger.sweep(0)==0&&UsageLedger.sweep(UsageLedger.DAY_MS/2)==180&&UsageLedger.sum(UsageLedger.DAY_MS-1,100)==UsageLedger.DAY_MS,"zero and chart denominator");
 System.out.println("Today's usage intersection, pause/stop gap, overnight, reboot, wall clock and zero chart passed");}
}
