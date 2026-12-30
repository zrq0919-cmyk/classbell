package cn.rickystudio.classbell;
import android.content.*;
import java.time.*;
import java.util.*;
public class CumulativePersistenceTest {
 static int n;
 static void eq(Object a,Object b){n++;if(!Objects.equals(a,b))throw new AssertionError(a+" != "+b);}
 public static void main(String[] args){
  int utc=ZonedDateTime.now(ZoneOffset.UTC).getHour();TimeZone.setDefault(TimeZone.getTimeZone(String.format(Locale.ROOT,"GMT%+03d:00",12-utc)));
  ZoneId z=ZoneId.systemDefault();LocalDate today=LocalDate.now(z),a=today.minusDays(90),b=today.minusDays(80);
  Context c=new Context();SharedPreferences p=Daily.p(c);SubjectModel model=SubjectModel.decode("");
  String math=model.add("考研数学"),eng=model.add("英语二");model.assign(0,math);model.assign(1,eng);
  int[] plan={540,570,600,630};
  // Existing history includes previously saved categories and old non-equivalent broader timer.
  p.edit().putString(SubjectStore.KEY,model.encode()).putString("plan",Schedule.serialize(plan))
   .putLong(UsageStats.DAY+a,86400000L).putLong(UsageStats.DAY+b,86400000L)
   .putLong(UsageStats.subjectPrefix(a)+math,43200000L).putLong(UsageStats.subjectPrefix(b)+math,43200000L)
   .putLong(UsageStats.subjectPrefix(a)+eng,3600000L).putLong(UsageStats.subjectPrefix(b),60000L)
   .putBoolean("enabled",true).putBoolean("paused",false)
   .putString("startTone","content://bell").putString("endTone","content://bell2").commit();
  // Eligible live anchor starts two days ago AFTER lessons ended. It spans yesterday+today:
  // each 30min math and 30min English per day, no break minutes.
  long old=Schedule.at(today.minusDays(2),700,z);
  p.edit().putLong(UsageStats.WALL,old).putLong(UsageStats.ELAPSED,old)
   .putInt(UsageStats.BOOT,1).putBoolean(UsageStats.ACTIVE,true)
   .putString(UsageStats.PLAN,Schedule.serialize(plan)).putString(UsageStats.ZONE,z.getId())
   .putString(UsageStats.SUBJECTS,math+","+eng).commit();
  Map<String,?> before=p.getAll();
  Map<String,Long> live=UsageStats.cumulativeSubjects(c);
  eq(live.get(math),90000000L);eq(live.get(eng),7200000L);eq(live.get(""),60000L);
  eq(UsageStats.currentSubjects(c).get(math),1800000L);eq(UsageStats.currentSubjects(c).get(eng),1800000L);
  long broad=UsageStats.cumulative(c);eq(broad,183620000L); // two existing 24h + two 90m10s windows
  eq(before,p.getAll()); // reading must not write or prune.
  UsageStats.checkpoint(c);
  eq(UsageStats.cumulativeSubjects(c),live);eq(UsageStats.cumulative(c),broad);
  eq(p.getLong(UsageStats.subjectPrefix(a)+math,0),43200000L);eq(p.getLong(UsageStats.DAY+a,0),86400000L);
  Context reopened=new Context(c);UsageStats.checkpoint(reopened);
  eq(UsageStats.cumulativeSubjects(reopened),live);eq(UsageStats.cumulative(reopened),broad);
  model.rename(math,"数学一");model.archive(eng);SubjectStore.save(c,model);
  eq(UsageStats.cumulativeSubjects(c),live);eq(SubjectStore.read(c).name(eng),"英语二");
  SharedPreferences.Editor pause=p.edit().putBoolean("enabled",false).putBoolean("paused",true);UsageStats.stage(c,pause,false,plan);pause.commit();
  eq(UsageStats.cumulativeSubjects(c),live);eq(UsageStats.cumulative(c),broad);
  eq(p.getString("startTone",""),"content://bell");eq(p.getString("endTone",""),"content://bell2");
  // A legacy aggregate without classified subject records is not a learning total.
  Context legacy=new Context();Daily.p(legacy).edit().putLong(UsageStats.DAY+a,123000L).commit();
  eq(UsageStats.cumulativeSubjects(legacy).size(),0);eq(UsageStats.cumulative(legacy),123000L);
  eq(UsageStats.cumulativeSubjects(new Context()).size(),0);
  System.out.println("PASS "+n+" cumulative persistence checks");
 }
}
