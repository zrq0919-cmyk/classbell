package cn.rickystudio.classbell;
import java.time.*;
import java.util.*;
public final class LessonHistoryTest {
 static int n;static void eq(Object a,Object b){n++;if(!Objects.equals(a,b))throw new AssertionError(a+" != "+b);}
 static String id(){return UUID.randomUUID().toString();}
 static void merge(Map<String,Object> target,LessonHistory.Writes writes){target.putAll(writes.changes);}
 public static void main(String[] args){
  int[] plan={540,570,600,630,650,680,700,730};String[] ids=LessonHistory.reconcile(null,null,plan);
  LocalDate day=LocalDate.of(2026,12,30),yesterday=day.minusDays(1);ZoneId zone=ZoneId.of("Asia/Shanghai");
  String math=id(),eng=id();
  eq(LessonHistory.decodeIds(LessonHistory.encodeIds(ids),4).length,4);
  eq(LessonHistory.decodeIds(ids[0]+","+ids[0],2),null);
  long[] a=LessonHistory.intersections(Schedule.at(day,550,zone),Schedule.at(day,660,zone),plan,day,zone);
  eq(Arrays.toString(a),Arrays.toString(new long[]{1200000,1800000,600000,0}));
  long[] b=LessonHistory.intersections(Schedule.at(day,680,zone),Schedule.at(day,735,zone),plan,day,zone);
  eq(Arrays.toString(b),Arrays.toString(new long[]{0,0,0,1800000}));
  Map<String,Object> disk=new HashMap<>();
  String unknown=LessonHistory.subjectKey(day,"");disk.put(unknown,1000L); // old aggregate only: irreducibly unknown
  LessonHistory.Writes initial=new LessonHistory.Writes(disk);
  for(int i=0;i<4;i++)initial.classTime(day,ids[i],"",a[i]+b[i]);
  initial.classTime(yesterday,ids[0],"",2000L);merge(disk,initial);
  long all=(Long)disk.get(unknown);
  LessonHistory.Writes transfer=new LessonHistory.Writes(disk);
  String[] before={"","","",""},after={math,eng,math,eng};
  LessonHistory.migrate(transfer,day,ids,before,ids,after);
  eq(disk.get(unknown),all); // no writes until committed
  eq(transfer.get(unknown),1000L);eq(transfer.get(LessonHistory.subjectKey(day,math)),1800000L);eq(transfer.get(LessonHistory.subjectKey(day,eng)),3600000L);
  eq(transfer.get(LessonHistory.subjectKey(yesterday,"")),2000L);
  merge(disk,transfer);
  LessonHistory.Writes retry=new LessonHistory.Writes(disk);LessonHistory.migrate(retry,day,ids,before,ids,after);
  eq(retry.changes.isEmpty(),true);
  LessonHistory.Writes switchSubject=new LessonHistory.Writes(disk);
  LessonHistory.migrate(switchSubject,day,ids,after,ids,new String[]{eng,math,eng,math});
  eq(switchSubject.changes.isEmpty(),true); // classified historical time never changes.
  LessonHistory.Writes later=new LessonHistory.Writes(disk);later.classTime(day,ids[0],"",30000);merge(disk,later);
  LessonHistory.Writes reselect=new LessonHistory.Writes(disk);LessonHistory.migrate(reselect,day,ids,new String[]{"",eng,math,eng},ids,new String[]{eng,eng,math,eng});
  eq(reselect.get(LessonHistory.subjectKey(day,eng)),3630000L);eq(reselect.get(LessonHistory.subjectKey(day,math)),1800000L);eq(reselect.get(unknown),1000L);
  int[] edited={500,530,540,570,605,635,650,680};
  String[] next=LessonHistory.reconcile(plan,ids,edited);
  eq(next[1],ids[0]);eq(next[3],ids[2]);eq(next[2].equals(ids[1]),false);eq(next[0].equals(ids[0]),false);
  String[] deleted=LessonHistory.reconcile(plan,ids,new int[]{540,570,600,630,650,680});
  String[] reinserted=LessonHistory.reconcile(new int[]{540,570,600,630,650,680},deleted,plan);
  eq(reinserted[3].equals(ids[3]),false);
  Map<String,Object> damaged=new HashMap<>();damaged.put(unknown,1L);damaged.put(LessonHistory.lessonKey(day,ids[0],""),100L);
  LessonHistory.Writes rejected=new LessonHistory.Writes(damaged);try{rejected.assign(day,ids[0],math);throw new AssertionError("expected rejection");}catch(IllegalStateException expected){}
  eq(rejected.changes.isEmpty(),true);
  System.out.println("PASS "+n+" actual lesson attribution checks");
 }
}
