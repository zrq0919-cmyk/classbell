package cn.rickystudio.classbell;
import android.content.*;
import android.os.SystemClock;
import android.provider.Settings;
import java.time.*;
/** Local on-device ledger. State and clock anchors commit with the daily reminder, never poll in background. */
final class UsageStats {
 static final String WALL="usage.anchor.wall",ELAPSED="usage.anchor.elapsed",BOOT="usage.anchor.boot",ZONE="usage.anchor.zone",PLAN="usage.anchor.plan",ACTIVE="usage.anchor.active",DAY="usage.day.";
 static final int KEEP_DAYS=32;
 static class Sample{
  final long wall,elapsed;final int boot;final ZoneId zone;final LocalDate day;
  Sample(Context c){wall=System.currentTimeMillis();elapsed=SystemClock.elapsedRealtime();int b=-1;try{b=Settings.Global.getInt(c.getContentResolver(),Settings.Global.BOOT_COUNT,-1);}catch(RuntimeException ignored){}boot=b;zone=ZoneId.systemDefault();day=Instant.ofEpochMilli(wall).atZone(zone).toLocalDate();}
 }
 static boolean valid(SharedPreferences p,Sample s){return p.getBoolean(ACTIVE,false)&&UsageLedger.continuous(p.getLong(WALL,0),s.wall,p.getLong(ELAPSED,-1),s.elapsed,p.getInt(BOOT,-1),s.boot,p.getString(ZONE,null),s.zone.getId());}
 static int[] oldPlan(SharedPreferences p){try{return Schedule.parse(p.getString(PLAN,""));}catch(RuntimeException ignored){return null;}}
 static long start(SharedPreferences p,Sample s){return Math.max(p.getLong(WALL,0),s.wall-(s.elapsed-p.getLong(ELAPSED,s.elapsed)));}
 static void stage(Context c,SharedPreferences.Editor edit,boolean active,int[] currentPlan){try{stageSafely(c,edit,active,currentPlan);}catch(RuntimeException e){android.util.Log.w("ClassBellStartup","statistics anchor skipped "+e.getClass().getSimpleName());}}
 static void stageSafely(Context c,SharedPreferences.Editor edit,boolean active,int[] currentPlan){
  SharedPreferences p=Daily.p(c);Sample s=new Sample(c);
  if(valid(p,s)){
   int[] plan=oldPlan(p);long from=start(p,s);LocalDate first=Instant.ofEpochMilli(from).atZone(s.zone).toLocalDate();LocalDate earliest=s.day.minusDays(KEEP_DAYS-1);if(first.isBefore(earliest))first=earliest;
   for(LocalDate day=first;!day.isAfter(s.day);day=day.plusDays(1)){
    long add=UsageLedger.eligible(from,s.wall,plan,day,s.zone);String key=DAY+day;if(add>0)edit.putLong(key,UsageLedger.sum(p.getLong(key,0),add));
   }
  }
  for(String key:p.getAll().keySet())if(key.startsWith(DAY))try{if(LocalDate.parse(key.substring(DAY.length())).isBefore(s.day.minusDays(KEEP_DAYS-1)))edit.remove(key);}catch(RuntimeException ignored){}
  edit.putLong(WALL,s.wall).putLong(ELAPSED,s.elapsed).putInt(BOOT,s.boot).putString(ZONE,s.zone.getId()).putString(PLAN,Schedule.serialize(currentPlan)).putBoolean(ACTIVE,active);
 }
 static void checkpoint(Context c){SharedPreferences.Editor edit=Daily.p(c).edit();stage(c,edit,Daily.enabled(c),Daily.plan(c));edit.commit();}
 static long current(Context c){try{return currentSafely(c);}catch(RuntimeException e){android.util.Log.w("ClassBellStartup","statistics display unavailable "+e.getClass().getSimpleName());return 0;}}
 static long currentSafely(Context c){SharedPreferences p=Daily.p(c);Sample s=new Sample(c);long saved=p.getLong(DAY+s.day,0);if(valid(p,s)&&Daily.enabled(c))saved=UsageLedger.sum(saved,UsageLedger.eligible(start(p,s),s.wall,oldPlan(p),s.day,s.zone));return saved;}
}
