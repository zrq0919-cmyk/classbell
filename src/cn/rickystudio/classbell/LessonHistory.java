package cn.rickystudio.classbell;
import java.time.*;
import java.util.*;

/**
 * Actual per-day, stable-lesson, subject records. The compatible aggregate subject keys stay authoritative
 * for displays. A retroactive assignment moves only this lesson's proven unattributed time.
 */
final class LessonHistory {
 static final String PLAN="lesson.identity.plan",IDS="lesson.identity.ids",ANCHOR="usage.anchor.lessons";
 static final String LESSON="usage.lesson.",SUBJECT="usage.subject.";
 private LessonHistory(){}
 static boolean uuid(String value){try{return value!=null&&UUID.fromString(value).toString().equals(value);}catch(RuntimeException e){return false;}}
 static String[] decodeIds(String raw,int count){
  if(raw==null)return null;String[] result=raw.split(",",-1);
  if(result.length!=count)return null;Set<String> used=new HashSet<>();
  for(String id:result)if(!uuid(id)||!used.add(id))return null;
  return result;
 }
 /** Match only identical time intervals. A changed/reinserted interval is a new identity,
  * never silently reattribute time from a deleted or materially changed lesson. */
 static String[] reconcile(int[] oldPlan,String[] oldIds,int[] nextPlan){
  String[] result=new String[nextPlan.length/2];
  if(oldPlan!=null&&oldIds!=null&&oldIds.length==oldPlan.length/2){
   for(int j=0;j<result.length;j++)for(int i=0;i<oldIds.length;i++)
    if(oldPlan[i*2]==nextPlan[j*2]&&oldPlan[i*2+1]==nextPlan[j*2+1]){result[j]=oldIds[i];break;}
  }
  for(int j=0;j<result.length;j++)if(result[j]==null)result[j]=UUID.randomUUID().toString();
  return result;
 }
 static String encodeIds(String[] ids){return String.join(",",ids);}
 static String subjectKey(LocalDate day,String subject){return SUBJECT+day+"."+subject;}
 static String lessonKey(LocalDate day,String lesson,String subject){return LESSON+day+"."+lesson+"."+subject;}
 /** Same per-instant course accounting as SubjectLedger (including DST overlap protection). */
 static long[] intersections(long from,long to,int[] plan,LocalDate day,ZoneId zone){
  long[] result=new long[plan==null?0:plan.length/2];
  if(to<=from||plan==null)return result;
  long left=Math.max(from,day.atStartOfDay(zone).toInstant().toEpochMilli());
  long right=Math.min(to,day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli());
  long accounted=left;
  for(int i=0;i<result.length&&accounted<right;i++){
   long a=Math.max(accounted,Schedule.at(day,plan[i*2],zone)),b=Math.min(right,Schedule.at(day,plan[i*2+1],zone));
   if(b<=a)continue;result[i]=b-a;accounted=b;
  }
  return result;
 }
 /** In-memory staging: no Android editor is touched until accounting and attribution both validate. */
 static final class Writes {
  final Map<String,?> prior;final Map<String,Long> changes=new LinkedHashMap<>();
  Writes(Map<String,?> prior){this.prior=prior;}
  long get(String key){
   Long changed=changes.get(key);if(changed!=null)return changed;
   Object value=prior.get(key);if(value==null)return 0;
   if(!(value instanceof Long))throw new IllegalStateException("计时记录类型异常");
   return Math.max(0,(Long)value);
  }
  void add(String key,long value){if(value>0){long old=get(key);if(old<=UsageLedger.DAY_MS)changes.put(key,UsageLedger.sum(old,value));}}
  void classTime(LocalDate day,String lesson,String subject,long value){
   if(value<=0)return;
   if(subject==null||!subject.isEmpty()&&!uuid(subject))throw new IllegalStateException("科目记录异常");
   String aggregate=subjectKey(day,subject);long old=get(aggregate);
   if(old>=UsageLedger.DAY_MS)return;
   long accepted=Math.min(value,UsageLedger.DAY_MS-old);
   if(lesson!=null){
    if(!uuid(lesson))throw new IllegalStateException("课节编号异常");
    String detail=lessonKey(day,lesson,subject);long previous=get(detail);
    if(previous>UsageLedger.DAY_MS-accepted)throw new IllegalStateException("课节记录异常");
    changes.put(detail,previous+accepted);
   }
   changes.put(aggregate,old+accepted);
  }
  /** Only proven same-day, same-UUID, unassigned detail is moved. Aggregate-only legacy time stays put. */
  void assign(LocalDate day,String lesson,String subject){
   if(!uuid(lesson)||!uuid(subject))throw new IllegalStateException("课节或科目编号异常");
   String pending=lessonKey(day,lesson,""),unassigned=subjectKey(day,"");
   long amount=get(pending);if(amount==0)return;
   String destination=subjectKey(day,subject),detail=lessonKey(day,lesson,subject);
   long allUnknown=get(unassigned),allKnown=get(destination),detailKnown=get(detail);
   if(amount>allUnknown||amount>UsageLedger.DAY_MS-allKnown||amount>UsageLedger.DAY_MS-detailKnown)
    throw new IllegalStateException("归因校验失败，原计时记录保留");
   changes.put(pending,0L);changes.put(unassigned,allUnknown-amount);
   changes.put(destination,allKnown+amount);changes.put(detail,detailKnown+amount);
  }
 }
 /** Assign only if the user's committed change selected a formerly unassigned surviving lesson. */
 static void migrate(Writes writes,LocalDate day,String[] oldIds,String[] oldSubjects,String[] nextIds,String[] nextSubjects){
  if(oldIds==null||oldSubjects==null||nextIds==null||nextSubjects==null)return;
  Map<String,String> previous=new HashMap<>();for(int i=0;i<oldIds.length;i++)previous.put(oldIds[i],oldSubjects[i]);
  for(int i=0;i<nextIds.length;i++){
   String was=previous.get(nextIds[i]),next=nextSubjects[i];
   if("".equals(was)&&next!=null&&!next.isEmpty())writes.assign(day,nextIds[i],next);
  }
 }
}
