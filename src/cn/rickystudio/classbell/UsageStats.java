package cn.rickystudio.classbell;
import android.content.*;
import android.os.SystemClock;
import android.provider.Settings;
import java.time.*;
import java.util.*;
/** Local ledger: all transitions stage old time and frozen subject IDs before saving the next anchor. */
final class UsageStats {
 static final String WALL="usage.anchor.wall",ELAPSED="usage.anchor.elapsed",BOOT="usage.anchor.boot",ZONE="usage.anchor.zone",PLAN="usage.anchor.plan",ACTIVE="usage.anchor.active",DAY="usage.day.",SUBJECTS="usage.anchor.subjects",SUBJECT_DAY="usage.subject.";
 // Keep all available daily records from 0.6.2 onward. Limit only uncheckpointed catch-up as before.
 static final int MAX_CATCHUP_DAYS=32;
 static class Sample{
  final long wall,elapsed;final int boot;final ZoneId zone;final LocalDate day;
  Sample(long wall,long elapsed,int boot,ZoneId zone){this.wall=wall;this.elapsed=elapsed;this.boot=boot;this.zone=zone;day=Instant.ofEpochMilli(wall).atZone(zone).toLocalDate();}
  Sample(Context c){wall=System.currentTimeMillis();elapsed=SystemClock.elapsedRealtime();int b=-1;try{b=Settings.Global.getInt(c.getContentResolver(),Settings.Global.BOOT_COUNT,-1);}catch(RuntimeException ignored){}boot=b;zone=ZoneId.systemDefault();day=Instant.ofEpochMilli(wall).atZone(zone).toLocalDate();}
 }
 static boolean valid(SharedPreferences p,Sample s){return p.getBoolean(ACTIVE,false)&&UsageLedger.continuous(p.getLong(WALL,0),s.wall,p.getLong(ELAPSED,-1),s.elapsed,p.getInt(BOOT,-1),s.boot,p.getString(ZONE,null),s.zone.getId());}
 static int[] oldPlan(SharedPreferences p){try{return Schedule.parse(p.getString(PLAN,""));}catch(RuntimeException ignored){return null;}}
 static long start(SharedPreferences p,Sample s){return Math.max(p.getLong(WALL,0),s.wall-(s.elapsed-p.getLong(ELAPSED,s.elapsed)));}
 static String[] frozen(SharedPreferences p,int[] plan){if(!p.contains(SUBJECTS)||plan==null)return null;String[] s=p.getString(SUBJECTS,"").split(",",-1);return s.length==plan.length/2?s:null;}
 static String subjectPrefix(LocalDate day){return SUBJECT_DAY+day+".";}
 static void stage(Context c,SharedPreferences.Editor edit,boolean active,int[] currentPlan){
  DailyRefresh.ensure(c);
  account(c,edit,active,currentPlan,SubjectStore.readSafely(c,true),false,false,new Sample(c));
 }
 static void stage(Context c,SharedPreferences.Editor edit,boolean active,int[] currentPlan,SubjectModel model){
  account(c,edit,active,currentPlan,model,true,true,new Sample(c));
 }
 static String[] currentLessonIds(SharedPreferences p,int[] previousPlan){
  if(!p.contains(LessonHistory.PLAN)&&!p.contains(LessonHistory.IDS))return LessonHistory.reconcile(null,null,previousPlan);
  int[] storedPlan=Schedule.parse(p.getString(LessonHistory.PLAN,""));
  String[] stored=LessonHistory.decodeIds(p.getString(LessonHistory.IDS,null),storedPlan.length/2);
  if(stored==null)throw new IllegalStateException("课节编号不可读");
  return LessonHistory.reconcile(storedPlan,stored,previousPlan);
 }
 static void stageRefresh(Context c,SharedPreferences.Editor edit,boolean active,int[] currentPlan,SubjectModel model,Sample s){
  account(c,edit,active,currentPlan,model,false,true,s);
 }
 static void account(Context c,SharedPreferences.Editor edit,boolean active,int[] currentPlan,SubjectModel model,boolean assignmentTransaction,boolean strict,Sample s){
  try{
   SharedPreferences p=Daily.p(c);
   int[] previousPlan=Daily.plan(c);String[] previousIds=currentLessonIds(p,previousPlan);
   String[] nextIds=LessonHistory.reconcile(previousPlan,previousIds,currentPlan);
   String[] nextSubjects=model==null?null:model.slots(currentPlan.length/2);
   LessonHistory.Writes writes=new LessonHistory.Writes(p.getAll());
   if(valid(p,s)){
    int[] plan=oldPlan(p);String[] slots=frozen(p,plan);long from=start(p,s);
    String[] frozenLessons=null;
    if(plan!=null){
     // v0.6.9 did not store lesson IDs. Its still-live, continuous frozen plan
     // can be attributed by exact interval; its already-saved aggregate cannot.
     frozenLessons=p.contains(LessonHistory.ANCHOR)
       ?LessonHistory.decodeIds(p.getString(LessonHistory.ANCHOR,null),plan.length/2)
       :LessonHistory.reconcile(previousPlan,previousIds,plan);
    }
    for(LocalDate day=firstCatchupDay(s,from);!day.isAfter(s.day);day=day.plusDays(1)){
     long add=UsageLedger.eligible(from,s.wall,plan,day,s.zone);writes.add(DAY+day,add);
     if(slots!=null){
      long[] lessons=LessonHistory.intersections(from,s.wall,plan,day,s.zone);
      String[] daySlots=DailyRefresh.subjectsForDay(p,day,slots);
      for(int i=0;i<lessons.length;i++)
       writes.classTime(day,frozenLessons==null?null:frozenLessons[i],daySlots[i],lessons[i]);
     }
    }
   }
   if(assignmentTransaction&&nextSubjects!=null){
    if(DailyRefresh.enabled(p)&&!DailyRefresh.dated(p,s.day))throw new IllegalStateException("日期已变化，请重新打开选课");
    SubjectModel prior=SubjectStore.readRaw(c);
    // An explicit selection moves only current day's actual unassigned time of
    // surviving stable lesson IDs. All prior subject history and dates remain immutable.
    LessonHistory.migrate(writes,s.day,previousIds,prior.slots(previousPlan.length/2),nextIds,nextSubjects);
   }
   // One editor commit persists aggregate, per-lesson detail, subject selection
   // and the new anchor. Never write a partial migration if validation failed.
   for(Map.Entry<String,Long> e:writes.changes.entrySet())edit.putLong(e.getKey(),e.getValue());
   edit.putString(LessonHistory.PLAN,Schedule.serialize(currentPlan)).putString(LessonHistory.IDS,LessonHistory.encodeIds(nextIds))
      .putString(LessonHistory.ANCHOR,LessonHistory.encodeIds(nextIds));
   edit.putLong(WALL,s.wall).putLong(ELAPSED,s.elapsed).putInt(BOOT,s.boot).putString(ZONE,s.zone.getId()).putString(PLAN,Schedule.serialize(currentPlan)).putBoolean(ACTIVE,active);
   if(nextSubjects!=null)edit.putString(SUBJECTS,String.join(",",nextSubjects));else edit.remove(SUBJECTS);
  }catch(RuntimeException failure){
   if(strict)throw new IllegalStateException("科目归因未保存，原记录保留",failure);
   edit.remove(WALL).remove(SUBJECTS).remove(LessonHistory.ANCHOR).putBoolean(ACTIVE,false);
  }
 }
 static void checkpoint(Context c){SharedPreferences.Editor edit=Daily.p(c).edit();stage(c,edit,Daily.enabled(c),Daily.plan(c));edit.commit();}
 static long current(Context c){try{SharedPreferences p=Daily.p(c);Sample s=new Sample(c);long saved=p.getLong(DAY+s.day,0);if(valid(p,s)&&Daily.enabled(c))saved=UsageLedger.sum(saved,UsageLedger.eligible(start(p,s),s.wall,oldPlan(p),s.day,s.zone));return saved;}catch(RuntimeException ignored){return 0;}}
 static Map<String,Long> currentSubjects(Context c){
  Map<String,Long> saved=new LinkedHashMap<>();
  try{SharedPreferences p=Daily.p(c);Sample s=new Sample(c);String prefix=subjectPrefix(s.day);
   for(Map.Entry<String,?> e:p.getAll().entrySet())if(e.getKey().startsWith(prefix)&&e.getValue() instanceof Long&&(Long)e.getValue()>0)saved.put(e.getKey().substring(prefix.length()),(Long)e.getValue());
   if(valid(p,s)&&Daily.enabled(c)){int[] plan=oldPlan(p);String[] slots=frozen(p,plan);if(slots!=null)for(Map.Entry<String,Long> e:SubjectLedger.intersect(start(p,s),s.wall,plan,DailyRefresh.subjectsForDay(p,s.day,slots),s.day,s.zone).entrySet())saved.put(e.getKey(),UsageLedger.sum(saved.getOrDefault(e.getKey(),0L),e.getValue()));}
  }catch(RuntimeException ignored){}
  return saved;
 }
 /** All recorded learning duration, across every retained valid date and live uncommitted class interval. */
 static Map<String,Long> cumulativeSubjects(Context c){
  Map<String,Long> result=new TreeMap<>();
  try{
   SharedPreferences p=Daily.p(c);Sample s=new Sample(c);
   result.putAll(HistoryTotals.subjects(p.getAll()));
   if(valid(p,s)&&Daily.enabled(c)){
    int[] plan=oldPlan(p);String[] slots=frozen(p,plan);long from=start(p,s);
    if(slots!=null)for(LocalDate day=firstCatchupDay(s,from);!day.isAfter(s.day);day=day.plusDays(1)){
     for(Map.Entry<String,Long> entry:SubjectLedger.intersect(from,s.wall,plan,DailyRefresh.subjectsForDay(p,day,slots),day,s.zone).entrySet()){
      String id=entry.getKey();long old=p.getLong(subjectPrefix(day)+id,0);
      // Match checkpoint's per-day safety cap, then sum days without imposing a one-day ceiling.
      HistoryTotals.add(result,id,UsageLedger.sum(old,entry.getValue())-Math.max(0,old));
     }
    }
   }
  }catch(RuntimeException ignored){}
  return result;
 }
 /** Original broader timer-use metric. Includes scheduled breaks; never substitute for learning duration. */
 static long cumulative(Context c){
  long total=0;
  try{
   SharedPreferences p=Daily.p(c);Sample s=new Sample(c);
   total=HistoryTotals.timer(p.getAll());
   if(valid(p,s)&&Daily.enabled(c)){
    int[] plan=oldPlan(p);long from=start(p,s);
    for(LocalDate day=firstCatchupDay(s,from);!day.isAfter(s.day);day=day.plusDays(1)){
     long old=p.getLong(DAY+day,0),add=UsageLedger.eligible(from,s.wall,plan,day,s.zone);
     total=HistoryTotals.plus(total,UsageLedger.sum(old,add)-Math.max(0,old));
    }
   }
  }catch(RuntimeException ignored){}
  return total;
 }
 static LocalDate firstCatchupDay(Sample s,long from){
  LocalDate day=Instant.ofEpochMilli(from).atZone(s.zone).toLocalDate(),earliest=s.day.minusDays(MAX_CATCHUP_DAYS-1);
  return day.isBefore(earliest)?earliest:day;
 }
}
