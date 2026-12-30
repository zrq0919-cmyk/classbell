package cn.rickystudio.classbell;
import java.nio.file.*;
public class LaunchThemeTest{
 static int n;
 static void check(boolean value,String msg){n++;if(!value)throw new AssertionError(msg);}
 static String file(String name)throws Exception{return new String(Files.readAllBytes(Paths.get(name)),java.nio.charset.StandardCharsets.UTF_8);}
 public static void main(String[] args)throws Exception{
  for(boolean night:new boolean[]{false,true}){
   check(LaunchTheme.dark("system",night)==night,"follow system");
   check(LaunchTheme.dark("dark",night)&&!LaunchTheme.dark("light",night),"manual independent of system");
   check(LaunchTheme.normalized("legacy").equals("system"),"legacy fallback");
  }
  check(LaunchTheme.color(true)==0xff101013&&LaunchTheme.color(false)==0xfff2f2f7,"match real first frame");
  String manifest=file("AndroidManifest.xml"),day=file("res/values/launch_theme.xml"),night=file("res/values-night/launch_theme.xml");
  check(manifest.contains("android:theme=\"@style/ClassBellLaunch\"")&&manifest.contains("smallestScreenSize|uiMode"),"night-aware starting window and no activity restart");
  check(day.contains("#F2F2F7")&&night.contains("#101013")&&day.contains("android:windowBackground")&&night.contains("android:windowBackground"),"pre31 matching window background");
  for(String folder:new String[]{"values-v31","values-night-v31"}){
   String x=file("res/"+folder+"/launch_theme.xml");check(x.contains("windowSplashScreenBackground\">@color/classbell_window_background")&&x.contains("windowSplashScreenAnimatedIcon\">@mipmap/launcher"),"31+ system splash colour and unchanged icon "+folder);
  }
  String dir="src/cn/rickystudio/classbell/",main=file(dir+"Main.java"),mode=file(dir+"ThemeMode.java"),transition=file(dir+"ThemeTransition.java"),receiver=file(dir+"ThemeSyncReceiver.java");
  check(main.indexOf("paintLaunchWindow(themeNight(ThemeMode.choice(this)))")<main.indexOf("Cue.setup(this)"),"first activity window before scheduling/content");
  check(mode.contains("setApplicationNightMode(mode)")&&mode.contains("MODE_NIGHT_AUTO")&&!mode.contains(".setNightMode("),"public app-local, not device theme");
  check(mode.contains("getNightMode()")&&main.contains("!ThemeMode.explicitSystem(this)")&&main.contains("ThemeMode.clearOverride(this)")&&main.contains("handler.postDelayed(followPending,180)"),"scheduled global mode can safely recover effective configuration");
  check(main.contains("CONFIG_UI_MODE")&&main.contains("next!=night")&&transition.contains("owner.edgeBars();owner.queueLaunchThemeSync()"),"same effective theme callback no redundant rebuild, restore before sync");
  check(receiver.contains("ACTION_MY_PACKAGE_REPLACED")&&receiver.contains("ThemeMode.sync(c)")&&manifest.contains("ThemeSyncReceiver"),"best effort first upgrade splash");
  check(!manifest.contains("MODIFY_DAY_NIGHT_MODE"),"no global theme privilege");
  System.out.println("Launch theme: "+n+" day/night, SDK resources and lifecycle source checks passed");
 }
}
