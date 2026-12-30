package cn.rickystudio.classbell;
import java.time.*;
public final class LiveActionTest {
 static void check(boolean yes,String message){if(!yes)throw new AssertionError(message);}
 public static void main(String[] args){ZoneId z=ZoneId.of("Asia/Shanghai");int[] p={540,580,590,630};LocalDate d=LocalDate.of(2026,12,31);long start=Schedule.at(d,540,z);Schedule.State in=Schedule.state(p,start+1000,z),rest=Schedule.state(p,Schedule.at(d,580,z)+1000,z);
  check(LiveAction.accepts(ReminderMode.ACTIVE,4,4,in.edge,in),"current active card");check(!LiveAction.accepts(ReminderMode.PAUSED,4,4,in.edge,in),"paused not valid");check(!LiveAction.accepts(ReminderMode.STOPPED,4,4,in.edge,in),"stopped not valid");check(!LiveAction.accepts(ReminderMode.ACTIVE,5,4,in.edge,in),"old generation rejected even same phase");check(!LiveAction.accepts(ReminderMode.ACTIVE,4,4,in.edge,rest),"old phase rejected");check(LiveAction.accepts(ReminderMode.ACTIVE,4,4,rest.edge,rest),"next phase accepted");System.out.println("Live card pause/stop source session and phase authorization regression passed");}
}
