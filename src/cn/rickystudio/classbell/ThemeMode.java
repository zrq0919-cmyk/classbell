package cn.rickystudio.classbell;
import android.app.UiModeManager;
import android.content.*;
import android.content.res.*;
import android.os.Build;
/** Synchronise the app-local (not global) night mode for the platform starting window. */
final class ThemeMode {
 static final String SYNCED="launchThemeSynced";
 static String choice(Context c){return LaunchTheme.normalized(c.getSharedPreferences("ui",0).getString("theme","system"));}
 static boolean darkConfig(Configuration config){return (config.uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;}
 static boolean systemNight(Context c){
  // Explicit *global* modes are authoritative. For auto/custom schedules only the
  // effective configuration after clearing this package's override is reliable.
  int global=systemMode(c);
  if(global==UiModeManager.MODE_NIGHT_YES)return true;
  if(global==UiModeManager.MODE_NIGHT_NO)return false;
  return darkConfig(c.getResources().getConfiguration());
 }
 static int systemMode(Context c){try{UiModeManager manager=c.getSystemService(UiModeManager.class);return manager==null?-1:manager.getNightMode();}catch(RuntimeException|LinkageError e){return -1;}}
 static boolean explicitSystem(Context c){int mode=systemMode(c);return mode==UiModeManager.MODE_NIGHT_NO||mode==UiModeManager.MODE_NIGHT_YES;}
 static void clearOverride(Context c){if(Build.VERSION.SDK_INT>=31)try{UiModeManager manager=c.getSystemService(UiModeManager.class);if(manager!=null)manager.setApplicationNightMode(UiModeManager.MODE_NIGHT_AUTO);}catch(RuntimeException|LinkageError e){android.util.Log.w("ClassBellStartup","follow theme config unavailable "+e.getClass().getSimpleName());}}
 static boolean night(Context c,String choice){return LaunchTheme.dark(LaunchTheme.normalized(choice),systemNight(c));}
 static void sync(Context c){
  if(Build.VERSION.SDK_INT<31)return;
  String desired=choice(c);SharedPreferences ui=c.getSharedPreferences("ui",0);
  // The API persists the package override; marker avoids needless configuration events.
  if(desired.equals(ui.getString(SYNCED,null))&&darkConfig(c.getResources().getConfiguration())==night(c,desired))return;
  try{
   UiModeManager manager=c.getSystemService(UiModeManager.class);if(manager==null)return;
   // Android's public app-local AUTO removes the package night qualifier (global config applies).
   int mode="dark".equals(desired)?UiModeManager.MODE_NIGHT_YES:"light".equals(desired)?UiModeManager.MODE_NIGHT_NO:UiModeManager.MODE_NIGHT_AUTO;
   manager.setApplicationNightMode(mode);ui.edit().putString(SYNCED,desired).apply();
  }catch(RuntimeException|LinkageError e){android.util.Log.w("ClassBellStartup","launch theme sync unavailable "+e.getClass().getSimpleName());}
 }
}
