package cn.rickystudio.classbell;
import android.content.*;
import android.provider.Settings;
import java.time.*;
import java.util.*;

/** Host-only test of the actual UsageStats+SubjectStore implementation against SharedPreferences semantics.
 * Does not simulate Android framework, process disk persistence, or verify APK installation.
 */
public class PersistenceSmoke {
 static int checks;
 static void eq(Object actual,Object expected){checks++;if(!Objects.equals(actual,expected))throw new AssertionError(actual+" != "+expected);}
 static void ok(boolean yes){eq(yes,true);}
 static long wall(SharedPreferences p){return p.getLong(UsageStats.WALL,0);}
 static long total(SharedPreferences p,String key){return p.getLong(key,0);}
 static long sumDelta(long old,long wall,long prev){return old+wall-prev;}
 static void checkpointRotate(Context c){UsageStats.checkpoint(c);UsageStats.checkpoint(new Context(c));}
 public static void main(String[] args)throws Exception{
  // Make local time near 12 noon independent of the test host's current UTC hour.
  int utc=ZonedDateTime.now(ZoneOffset.UTC).getHour();int shift=12-utc;
  TimeZone.setDefault(TimeZone.getTimeZone(String.format(Locale.ROOT,"GMT%+03d:00",shift)));
  ZoneId zone=ZoneId.systemDefault();LocalDate day=LocalDate.now(zone);
  Context ctx=new Context();SharedPreferences p=Daily.p(ctx),ui=ctx.getSharedPreferences("ui",0);
  String key=UsageStats.DAY+day,prefix=UsageStats.subjectPrefix(day);
  eq(Schedule.serialize(Daily.plan(new Context())),"540,585,600,645,660,705");
  // Seed a normal pre-subject upgrade: existing daily total, old active anchor, preferences.
  long t=System.currentTimeMillis()-5000;
  p.edit().putString("plan","1,1439").putBoolean("enabled",true).putBoolean("paused",false)
   .putString("startTone","content://start").putString("endTone","content://end").putInt("vibration",2)
   .putLong("runGeneration",7).putLong(key,50000)
   .putLong(UsageStats.WALL,t).putLong(UsageStats.ELAPSED,t).putInt(UsageStats.BOOT,1)
   .putString(UsageStats.PLAN,"1,1439").putString(UsageStats.ZONE,zone.getId()).putBoolean(UsageStats.ACTIVE,true).commit();
  ui.edit().putString("theme","dark").putBoolean("textFirst",true).commit();
  UsageStats.checkpoint(ctx);
  long old=total(p,key);ok(Math.abs(old-sumDelta(50000,wall(p),t))<=5);
  ok(p.getAll().keySet().stream().noneMatch(k->k.startsWith(prefix))); // old aggregate is never classified
  SubjectModel m=SubjectStore.read(ctx);eq(m.active().size(),0);
  String math=m.add("考研数学"),english=m.add("英语二");m.assign(0,math);SubjectStore.save(ctx,m);
  // Persisted assignments survive recreation; use precise wall-anchor deltas instead of assumed sleep duration.
  long a=wall(p),base=total(p,prefix+math),sum=total(p,key);
  Thread.sleep(30);checkpointRotate(ctx);long b=wall(p);
  ok(Math.abs(total(p,prefix+math)-sumDelta(base,b,a))<=10);
  ok(Math.abs(total(p,key)-sumDelta(sum,b,a))<=10);
  Context recreated=new Context(ctx);SubjectModel recovered=SubjectStore.read(recreated);
  eq(recovered.encode(),m.encode());eq(recovered.slots(1)[0],math);
  long mathBefore=total(p,prefix+math);long mathWall=wall(p);
  Thread.sleep(20);recovered.assign(0,english);SubjectStore.save(recreated,recovered);
  ok(Math.abs(total(p,prefix+math)-sumDelta(mathBefore,wall(p),mathWall))<=10);
  mathBefore=total(p,prefix+math);
  Thread.sleep(20);checkpointRotate(recreated);
  eq(total(p,prefix+math),mathBefore);ok(total(p,prefix+english)>0);
  // Rename and archive preserve historical keys and previously saved durations.
  recovered.rename(english,"英语（二）");SubjectStore.save(recreated,recovered);
  long beforeArchive=total(p,prefix+english);recovered.archive(english);SubjectStore.save(recreated,recovered);
  ok(total(p,prefix+english)>=beforeArchive);eq(SubjectStore.read(recreated).name(english),"英语（二）");
  eq(SubjectStore.read(recreated).slots(1)[0],"");
  SharedPreferences.Editor pause=p.edit().putBoolean("enabled",false).putBoolean("paused",true);
  UsageStats.stage(ctx,pause,false,Daily.plan(ctx));pause.commit();
  Map<String,?> snapshot=p.getAll();long pausedTotal=total(p,key);
  Thread.sleep(30);checkpointRotate(recreated);eq(total(p,key),pausedTotal);eq(p.getBoolean("paused",false),true);
  for(String k: snapshot.keySet())if(k.startsWith(prefix))eq(p.getAll().get(k),snapshot.get(k));
  // Active reboot discontinuity must not invent missing time.
  long rebootWall=System.currentTimeMillis()-60000;
  p.edit().putBoolean("enabled",true).putBoolean("paused",false).putBoolean(UsageStats.ACTIVE,true)
   .putLong(UsageStats.WALL,rebootWall).putLong(UsageStats.ELAPSED,rebootWall).putInt(UsageStats.BOOT,1).commit();
  Settings.Global.boot=2;UsageStats.checkpoint(recreated);eq(total(p,key),pausedTotal);
  // Preserve unrelated settings and complete subject history after the same commit path.
  eq(p.getString("plan",""),"1,1439");eq(p.getString("startTone",""),"content://start");eq(p.getString("endTone",""),"content://end");
  eq(p.getInt("vibration",0),2);eq(p.getLong("runGeneration",0),7L);
  eq(ui.getString("theme",""),"dark");eq(ui.getBoolean("textFirst",false),true);
  eq(SubjectStore.read(ctx).name(math),"考研数学");eq(SubjectStore.read(ctx).name(english),"英语（二）");
  // Simulate the Android serializer's actual old multiline payload after a disk reload.
  String canon=SubjectStore.read(ctx).encode(),legacy=canon+"\n    ";
  p.edit().putString(SubjectStore.KEY,legacy).remove(SubjectStore.ORIGINAL).remove(SubjectStore.PREVIOUS).commit();
  SubjectModel migrated=SubjectStore.readSafely(recreated);ok(migrated!=null);eq(migrated.encode(),canon);eq(p.getString(SubjectStore.KEY,""),legacy);
  SubjectStore.save(recreated,migrated);eq(p.getString(SubjectStore.ORIGINAL,""),legacy);eq(p.getString(SubjectStore.KEY,""),canon);
  String invalid=canon+"\nBAD";p.edit().putString(SubjectStore.KEY,invalid).commit();eq(SubjectStore.readSafely(ctx),null);
  boolean rejected=false;try{SubjectStore.save(ctx,migrated);}catch(IllegalArgumentException e){rejected=true;}ok(rejected);
  eq(p.getString(SubjectStore.KEY,""),invalid);eq(p.getString(SubjectStore.ORIGINAL,""),legacy);
  eq(p.getString("plan",""),"1,1439");ok(p.getLong(prefix+math,0)>=mathBefore);
  System.out.println("PASS "+checks+" real ledger/preferences host checks");
 }
}
