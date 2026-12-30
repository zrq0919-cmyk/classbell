package cn.rickystudio.classbell;
import android.content.*;
class Daily {
 static SharedPreferences p(Context c){return c.getSharedPreferences("daily",0);}
 static int[] plan(Context c){return Schedule.parse(p(c).getString("plan",Schedule.serialize(Schedule.defaultPlan())));}
 static boolean enabled(Context c){return p(c).getBoolean("enabled",false);}
}
