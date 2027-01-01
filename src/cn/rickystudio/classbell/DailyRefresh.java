package cn.rickystudio.classbell;

import android.content.*;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Map;

/** Date-scoped assignments. The directory and immutable historical ledger are never reset. */
final class DailyRefresh {
 static final String ENABLED="subject.refresh.enabled",DAY="subject.refresh.day",TEMPLATE="subject.refresh.template",TEMPLATE_PLAN="subject.refresh.template.plan";
 static boolean enabled(Context c){return enabled(Daily.p(c));}
 static boolean enabled(SharedPreferences p){return p.getBoolean(ENABLED,false);}
 static boolean dated(SharedPreferences p,LocalDate day){return day.toString().equals(p.getString(DAY,""));}
 static String[] subjectsForDay(SharedPreferences p,LocalDate day,String[] frozen){
  if(frozen==null||!enabled(p)||dated(p,day))return frozen;
  String[] result=new String[frozen.length];Arrays.fill(result,"");return result;
 }
 static void clear(SubjectModel model){for(int i=0;i<24;i++)model.assign(i,"");}
 static boolean hasSelection(SubjectModel model,int count){for(String id:model.slots(count))if(!id.isEmpty())return true;return false;}
 static void restore(SubjectModel model,String backup,int[] previousPlan,int[] plan){
  SubjectModel template=SubjectModel.decode(backup);template.remap(previousPlan,plan);
  String[] slots=template.slots(plan.length/2);Map<String,String> available=model.active();clear(model);
  for(int i=0;i<slots.length;i++)if(available.containsKey(slots[i]))model.assign(i,slots[i]);
 }
 static boolean ensure(Context c){
  try{return ensureStrict(c);}
  catch(RuntimeException invalid){android.util.Log.w("ClassBellSubjects","daily refresh not saved");return false;}
 }
 static boolean ensureStrict(Context c){
  SharedPreferences p=Daily.p(c);
  if(!enabled(p)||dated(p,LocalDate.now()))return false;
  return ensure(c,new UsageStats.Sample(c));
 }
 static boolean ensure(Context c,UsageStats.Sample s){
  SharedPreferences p=Daily.p(c);
  if(!enabled(p)||dated(p,s.day))return false;
  SubjectModel model=SubjectStore.readRaw(c);clear(model);
  SharedPreferences.Editor edit=p.edit().putString(DAY,s.day.toString());
  SubjectStore.stageRaw(c,edit,model);
  UsageStats.stageRefresh(c,edit,Daily.enabled(c),Daily.plan(c),model,s);
  if(!edit.commit())throw new IllegalStateException("每日选课刷新未完成，请重试");
  return true;
 }
 static boolean setEnabled(Context c,boolean on){
  UsageStats.Sample s=new UsageStats.Sample(c);boolean changedVisible=ensure(c,s);
  SharedPreferences p=Daily.p(c);
  if(enabled(p)==on)return changedVisible;
  int[] plan=Daily.plan(c);SubjectModel model=SubjectStore.readRaw(c);
  SharedPreferences.Editor edit=p.edit().putBoolean(ENABLED,on);
  if(on){
   // Today's visible choices stay. Future dates are empty, but this stable template
   // remains available if the feature is turned back off on a blank day.
   edit.putString(DAY,s.day.toString()).putString(TEMPLATE,model.encode()).putString(TEMPLATE_PLAN,Schedule.serialize(plan));
  }else{
   if(!hasSelection(model,plan.length/2)){
    if(!p.contains(TEMPLATE)||!p.contains(TEMPLATE_PLAN))throw new IllegalStateException("常驻选课模板不可读，原记录保留");
    restore(model,p.getString(TEMPLATE,""),Schedule.parse(p.getString(TEMPLATE_PLAN,"")),plan);changedVisible=true;
   }
   // Retain the old template backup until next successful enable.
   edit.remove(DAY);
  }
  SubjectStore.stageRaw(c,edit,model);
  // A toggle is never an explicit historical subject selection.
  UsageStats.stageRefresh(c,edit,Daily.enabled(c),plan,model,s);
  if(!edit.commit())throw new IllegalStateException("选课设置未保存，请重试");
  return changedVisible;
 }
}
