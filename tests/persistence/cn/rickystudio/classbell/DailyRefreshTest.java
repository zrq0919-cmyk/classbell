package cn.rickystudio.classbell;

import android.content.*;
import java.time.*;
import java.util.*;

public final class DailyRefreshTest {
 static int n;
 static void eq(Object actual,Object expected){n++;if(!Objects.equals(actual,expected))throw new AssertionError(actual+" != "+expected);}
 static String[] blank(int n){String[] x=new String[n];Arrays.fill(x,"");return x;}
 static void slots(SubjectModel model,String... expected){eq(Arrays.asList(model.slots(expected.length)),Arrays.asList(expected));}
 static long v(SharedPreferences p,String key){return p.getLong(key,0);}
 static long ms(LocalDate date,int minute,ZoneId zone){return Schedule.at(date,minute,zone);}
 public static void main(String[] args){
  int utc=ZonedDateTime.now(ZoneOffset.UTC).getHour();TimeZone.setDefault(TimeZone.getTimeZone(String.format(Locale.ROOT,"GMT%+03d:00",12-utc)));
  ZoneId z=ZoneId.systemDefault();LocalDate day=LocalDate.now(z),yesterday=day.minusDays(1),before=yesterday.minusDays(1);
  int[] plan={480,500,510,530};long now=System.currentTimeMillis();
  Context c=new Context();SharedPreferences p=Daily.p(c);SubjectModel m=SubjectModel.decode("");
  String math=m.add("数学"),english=m.add("英语");m.assign(0,math);m.assign(1,english);
  p.edit().putString(SubjectStore.KEY,m.encode()).putString("plan",Schedule.serialize(plan)).putBoolean("enabled",true).commit();
  eq(DailyRefresh.enabled(c),false);DailyRefresh.setEnabled(c,true);eq(DailyRefresh.enabled(c),true);slots(SubjectStore.read(c),math,english);
  eq(DailyRefresh.ensure(c),false);slots(SubjectStore.read(new Context(c)),math,english);
  // Simulate old date and a continuous two-day interval which was not checkpointed.
  long from=ms(before,470,z);String[] lessonIds=LessonHistory.decodeIds(p.getString(LessonHistory.IDS,null),2);
  p.edit().putString(DailyRefresh.DAY,before.toString()).putLong(UsageStats.WALL,from).putLong(UsageStats.ELAPSED,from).putBoolean(UsageStats.ACTIVE,true)
   .putString(UsageStats.ZONE,z.getId()).putInt(UsageStats.BOOT,1).putLong(UsageStats.subjectPrefix(yesterday)+math,101L).commit();
  UsageStats.Sample sample=new UsageStats.Sample(c);
  eq(DailyRefresh.ensure(c,sample),true);slots(SubjectStore.readRaw(c),"","");
  eq(v(p,UsageStats.subjectPrefix(before)+math),1200000L);
  eq(v(p,UsageStats.subjectPrefix(before)+english),1200000L);
  eq(v(p,UsageStats.subjectPrefix(yesterday)+math),101L);
  eq(v(p,UsageStats.subjectPrefix(yesterday)),2400000L);
  eq(v(p,UsageStats.subjectPrefix(day)),2400000L);
  eq(v(p,LessonHistory.lessonKey(day,lessonIds[0],"")),1200000L);
  eq(v(p,LessonHistory.lessonKey(day,lessonIds[1],"")),1200000L);
  eq(v(p,LessonHistory.lessonKey(yesterday,lessonIds[0],"")),1200000L);
  eq(SubjectStore.read(c).active().size(),2);eq(DailyRefresh.ensure(c),false);
  // A stale editor from the previous day must not populate the new day's choices.
  SubjectModel stale=SubjectModel.decode(m.encode());stale.loadedRefreshDay=before.toString();
  Map<String,?> snapshot=p.getAll();
  try{SubjectStore.save(c,stale);throw new AssertionError("stale model accepted");}catch(IllegalStateException expected){}
  eq(p.getAll(),snapshot);
  // Explicit same-day selection migrates actual detail, not other dates.
  SubjectModel today=SubjectStore.read(c);today.assign(0,english);SubjectStore.save(c,today);
  eq(v(p,UsageStats.subjectPrefix(day)+english),1200000L);eq(v(p,UsageStats.subjectPrefix(day)),1200000L);
  eq(v(p,UsageStats.subjectPrefix(yesterday)),2400000L);
  eq(DailyRefresh.setEnabled(c,false),false);slots(SubjectStore.read(c),english,"");eq(DailyRefresh.enabled(c),false);
  // Empty-day disable restores the current template, and never rewrites historical attribution.
  SubjectModel fixed=SubjectStore.read(c);fixed.assign(1,math);SubjectStore.save(c,fixed);DailyRefresh.setEnabled(c,true);
  p.edit().putString(DailyRefresh.DAY,yesterday.toString()).commit();DailyRefresh.ensure(c);
  slots(SubjectStore.read(c),"","");eq(DailyRefresh.setEnabled(c,false),true);slots(SubjectStore.read(c),english,math);
  eq(v(p,UsageStats.subjectPrefix(before)+math),1200000L);
  // Archived subjects remain in history, but never restored into active selections.
  DailyRefresh.setEnabled(c,true);p.edit().putString(DailyRefresh.DAY,yesterday.toString()).commit();DailyRefresh.ensure(c);
  SubjectModel archived=SubjectStore.read(c);archived.archive(math);SubjectStore.save(c,archived);
  DailyRefresh.setEnabled(c,false);slots(SubjectStore.read(c),english,"");eq(v(p,UsageStats.subjectPrefix(before)+math),1200000L);
  // Off mode preserves fixed choices and old behavior indefinitely.
  eq(DailyRefresh.ensure(c),false);slots(SubjectStore.read(c),english,"");
  // A fixed-mode editor opened before switching to daily mode is not allowed to save stale choices.
  SubjectModel preSwitch=SubjectStore.read(c);DailyRefresh.setEnabled(c,true);
  try{SubjectStore.save(c,preSwitch);throw new AssertionError("stale fixed model accepted");}catch(IllegalStateException expected){n++;}
  DailyRefresh.setEnabled(c,false);
  // Restore stale template against a changed timetable, retaining active renamed directory, not template names.
  Context moved=new Context();SharedPreferences mp=Daily.p(moved);SubjectModel mm=SubjectModel.decode("");
  String a=mm.add("高数"),b=mm.add("英语二");mm.assign(0,a);mm.assign(1,b);
  mp.edit().putString(SubjectStore.KEY,mm.encode()).putString("plan",Schedule.serialize(plan)).commit();
  DailyRefresh.setEnabled(moved,true);
  mp.edit().putString(DailyRefresh.DAY,yesterday.toString()).commit();DailyRefresh.ensure(moved);
  SubjectModel changed=SubjectStore.read(moved);changed.rename(a,"数学");int[] shifted={510,530,540,560};changed.remap(plan,shifted);
  SharedPreferences.Editor edit=mp.edit().putString("plan",Schedule.serialize(shifted));
  SubjectStore.stage(moved,edit,changed);UsageStats.stage(moved,edit,false,shifted,changed);edit.commit();
  DailyRefresh.setEnabled(moved,false);slots(SubjectStore.read(moved),b,a);eq(SubjectStore.read(moved).name(a),"数学");
  // An OS reboot or wall/zone discontinuity may not create new historical time.
  DailyRefresh.setEnabled(moved,true);
  mp.edit().putString(DailyRefresh.DAY,yesterday.toString()).putLong(UsageStats.WALL,ms(yesterday,470,z)).putBoolean(UsageStats.ACTIVE,true)
   .putString(UsageStats.ZONE,"America/New_York").commit();
  DailyRefresh.ensure(moved);eq(v(mp,UsageStats.subjectPrefix(yesterday)+a),0L);eq(v(mp,UsageStats.subjectPrefix(day)),0L);
  // Calendar re-entry/rollback clears mismatched daily assignments without manufacturing time.
  DailyRefresh.ensure(moved,new UsageStats.Sample(ms(day.plusDays(1),700,z),now+UsageLedger.DAY_MS,1,z));
  eq(mp.getString(DailyRefresh.DAY,""),day.plusDays(1).toString());
  DailyRefresh.ensure(moved);eq(mp.getString(DailyRefresh.DAY,""),day.toString());eq(v(mp,UsageStats.subjectPrefix(day)),0L);
  // Corrupt directory must not get overwritten by a date reset or block timer controls.
  mp.edit().putString(SubjectStore.KEY,"not a directory").putString(DailyRefresh.DAY,yesterday.toString()).commit();
  Map<String,?> corrupted=mp.getAll();eq(DailyRefresh.ensure(moved),false);eq(mp.getAll(),corrupted);
  System.out.println("PASS "+n+" daily refresh checks");
 }
}
