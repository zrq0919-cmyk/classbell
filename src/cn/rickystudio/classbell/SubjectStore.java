package cn.rickystudio.classbell;
import android.content.*;
/** Directory writes validate all records and preserve raw old data in the same transaction. */
final class SubjectStore {
 static final String KEY="subject.directory",ORIGINAL="subject.directory.pre0591",PREVIOUS="subject.directory.lastGood";
 static SubjectModel readRaw(Context c){return SubjectModel.decode(Daily.p(c).getString(KEY,""));}
 static SubjectModel read(Context c){
  DailyRefresh.ensureStrict(c);
  SubjectModel model=readRaw(c);
  model.loadedRefreshDay=DailyRefresh.enabled(c)?Daily.p(c).getString(DailyRefresh.DAY,""):"";
  return model;
 }
 static String diagnostic(Throwable error){String m=error.getMessage();if(error instanceof IllegalArgumentException&&m!=null&&m.matches("E0[1-5] [^\\d]*[0-9]*"))return m;if(error instanceof ClassCastException)return "E08 · 存储类型";if(error instanceof LinkageError)return "E09 · 平台兼容";return "E10 · "+error.getClass().getSimpleName();}
 static SubjectModel readSafely(Context c){return readSafely(c,false);}
 static SubjectModel readSafely(Context c,boolean rawOnly){try{return rawOnly?readRaw(c):read(c);}catch(RuntimeException|LinkageError invalid){
  try{SharedPreferences p=Daily.p(c);Object raw=p.getAll().get(KEY);if(raw instanceof String&&!p.contains(ORIGINAL))p.edit().putString(ORIGINAL,(String)raw).commit();}catch(RuntimeException ignored){}
  android.util.Log.w("ClassBellSubjects","read failed "+diagnostic(invalid));return null;
 }}
 static String status(Context c){try{read(c);return "可读";}catch(RuntimeException|LinkageError invalid){return diagnostic(invalid);}}
 static void stage(Context c,SharedPreferences.Editor transaction,SubjectModel model){
  SharedPreferences p=Daily.p(c);
  if(DailyRefresh.enabled(p)){
   String now=java.time.LocalDate.now().toString();
   if(!now.equals(p.getString(DailyRefresh.DAY,""))||model.loadedRefreshDay!=null&&!now.equals(model.loadedRefreshDay))
    throw new IllegalStateException("日期已变化，请重新打开选课");
  }else if(model.loadedRefreshDay!=null&&!model.loadedRefreshDay.isEmpty())throw new IllegalStateException("选课模式已变化，请重新打开选课");
  stageRaw(c,transaction,model);
 }
 static void stageRaw(Context c,SharedPreferences.Editor transaction,SubjectModel model){
  SharedPreferences p=Daily.p(c);String old=p.getString(KEY,"");SubjectModel.decode(old);
  String encoded=model.encode();if(!encoded.equals(SubjectModel.decode(encoded).encode()))throw new IllegalStateException("课程目录校验失败，原记录未修改");
  if(!p.contains(ORIGINAL)&&p.contains(KEY))transaction.putString(ORIGINAL,old);
  if(p.contains(KEY)&&!old.equals(encoded))transaction.putString(PREVIOUS,old);
  transaction.putString(KEY,encoded);
 }
 static void save(Context c,SubjectModel model){SharedPreferences.Editor transaction=Daily.p(c).edit();stage(c,transaction,model);UsageStats.stage(c,transaction,Daily.enabled(c),Daily.plan(c),model);if(!transaction.commit())throw new IllegalStateException("保存未完成，请重试");}
}
