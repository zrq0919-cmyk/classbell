package cn.rickystudio.classbell;
import android.content.*;
import java.time.*;
import java.util.*;
public final class RetroactivePersistenceTest {
 static int n;static void eq(Object a,Object b){n++;if(!Objects.equals(a,b))throw new AssertionError(a+" != "+b);}
 static long value(SharedPreferences p,String key){return p.getLong(key,0);}
 public static void main(String[] args){
  int utc=ZonedDateTime.now(ZoneOffset.UTC).getHour();TimeZone.setDefault(TimeZone.getTimeZone(String.format(Locale.ROOT,"GMT%+03d:00",12-utc)));
  ZoneId z=ZoneId.systemDefault();LocalDate day=LocalDate.now(z),yesterday=day.minusDays(1);
  Context c=new Context();SharedPreferences p=Daily.p(c);SubjectModel model=SubjectModel.decode("");String math=model.add("数学"),eng=model.add("英语");
  // Four real 20 minute classes; all finished before the test host's local noon.
  int[] plan={480,500,510,530,540,560,570,590};String planText=Schedule.serialize(plan);
  String unknown=UsageStats.subjectPrefix(day),other=UsageStats.subjectPrefix(yesterday);long checkpoint=Schedule.at(day,470,z);
  p.edit().putString(SubjectStore.KEY,model.encode()).putString("plan",planText).putBoolean("enabled",true)
   .putLong(unknown,777L).putLong(other,222L)  // old aggregate-only records, do not infer
   .putLong(UsageStats.WALL,checkpoint).putLong(UsageStats.ELAPSED,checkpoint).putInt(UsageStats.BOOT,1).putString(UsageStats.ZONE,z.getId())
   .putBoolean(UsageStats.ACTIVE,true).putString(UsageStats.PLAN,planText).putString(UsageStats.SUBJECTS,",,,").commit();
  // Upgrade with still-continuous anchor: uniquely attributable actual elapsed time is preserved per lesson.
  UsageStats.checkpoint(c);String[] ids=LessonHistory.decodeIds(p.getString(LessonHistory.IDS,null),4);
  eq(ids.length,4);eq(value(p,unknown),4800777L);for(String id:ids)eq(value(p,LessonHistory.lessonKey(day,id,"")),1200000L);
  model.assign(0,math);model.assign(1,eng);model.assign(2,math);model.assign(3,eng);
  SubjectStore.save(c,model);eq(value(p,unknown),777L);eq(value(p,other),222L);
  eq(value(p,UsageStats.subjectPrefix(day)+math),2400000L);eq(value(p,UsageStats.subjectPrefix(day)+eng),2400000L);
  for(String id:ids)eq(value(p,LessonHistory.lessonKey(day,id,"")),0L);
  Map<String,Long> shown=UsageStats.currentSubjects(c);eq(shown.get(math),2400000L);eq(shown.get(eng),2400000L);eq(shown.get(""),777L);
  // Same persisted state through simulated process recreation and retry.
  Context reopened=new Context(c);SubjectStore.save(reopened,SubjectStore.read(reopened));UsageStats.checkpoint(reopened);
  eq(UsageStats.currentSubjects(reopened),shown);eq(value(p,other),222L);
  SubjectModel swapped=SubjectStore.read(c);swapped.assign(0,eng);SubjectStore.save(c,swapped);eq(UsageStats.currentSubjects(c),shown);
  // Legacy-only records never move even if all current slots have a subject.
  Context legacy=new Context();SharedPreferences old=Daily.p(legacy);SubjectModel blank=SubjectModel.decode("");String x=blank.add("旧未分配");
  old.edit().putString(SubjectStore.KEY,blank.encode()).putString("plan",planText).putLong(unknown,999L).commit();
  blank.assign(0,x);SubjectStore.save(legacy,blank);eq(value(old,unknown),999L);eq(value(old,UsageStats.subjectPrefix(day)+x),0L);
  // Corrupt attribution cannot partially write directory or ledger (editor not committed).
  Context fail=new Context();SharedPreferences f=Daily.p(fail);SubjectModel empty=SubjectModel.decode("");String y=empty.add("验证");
  f.edit().putString("plan",planText).putString(SubjectStore.KEY,empty.encode()).commit();
  UsageStats.checkpoint(fail);String[] failIds=LessonHistory.decodeIds(f.getString(LessonHistory.IDS,null),4);
  f.edit().putLong(unknown,10L).putLong(LessonHistory.lessonKey(day,failIds[0],""),20L).commit();
  String oldDirectory=f.getString(SubjectStore.KEY,"");Map<String,?> before=f.getAll();empty.assign(0,y);
  try{SubjectStore.save(fail,empty);throw new AssertionError("failed migration must not save");}catch(IllegalStateException expected){}
  eq(before,f.getAll());eq(f.getString(SubjectStore.KEY,""),oldDirectory);
  System.out.println("PASS "+n+" retroactive persistence checks");
 }
}
