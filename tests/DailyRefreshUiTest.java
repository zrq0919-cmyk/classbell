package cn.rickystudio.classbell;
import java.nio.file.*;
public final class DailyRefreshUiTest{
 static int n;static void c(boolean v,String m){n++;if(!v)throw new AssertionError(m);}
 static String read(String p)throws Exception{return new String(Files.readAllBytes(Paths.get(p)),java.nio.charset.StandardCharsets.UTF_8);}
 public static void main(String[]args)throws Exception{
  String dir="src/cn/rickystudio/classbell/",main=read(dir+"Main.java"),daily=read(dir+"Daily.java"),sw=read(dir+"RefreshSwitch.java");
  c(main.contains("section(\"课程\",null,null);card();infoRow(\"排课\"")&&main.contains("section(\"课铃\",null,null)")&&main.contains("new AppSheet(this,\"排课\",form"),"brief UI labels");
  c(main.contains("Daily.p(this).contains(\"plan\")?(schedule.length/2)+\" 节\":\"设置时长与节数\"")&&main.contains("subjects.ids().isEmpty()?\"编辑课程\":subjects.active().size()+\" 门\""),"saved schedule and directory counts, virgin hints and archived directory");
  c(main.contains("switchRow(\"每日重置\",DailyRefresh.enabled(this))")&&!main.contains("switchRow(\"每日刷新\""),"reset label only; same persisted switch");
  c(main.indexOf("section(\"课铃\"")<main.indexOf("section(\"系统胶囊\"")&&main.indexOf("section(\"系统胶囊\"")<main.indexOf("section(\"外观\"")&&main.indexOf("section(\"外观\"")<main.indexOf("aboutHeader();card();infoRow(\"开源许可证\""),"settings group order");
  c(main.contains("refreshSwitchRow();timetableDay=java.time.LocalDate.now()")&&main.contains("DailyRefresh.enabled(this)")&&main.contains("DailyRefresh.setEnabled(this,checked)"),"real switch storage");
  c(sw.contains("extends CompoundButton")&&sw.contains("getAccessibilityClassName")&&sw.contains("setCheckable(true)")&&sw.contains("setChecked(isChecked())")&&sw.contains("dp(60)")&&sw.contains("dp(48)"),"accessibility and hit area");
  c(sw.contains("SwitchGeometry.ON_COLOR")&&!sw.contains("DockStyle.ACCENT")&&sw.contains("0xffceced3")&&sw.contains("0xff56565e")&&sw.contains("areAnimatorsEnabled()"),"independent green/gray and reduced motion");
  c(sw.contains("Math.abs(dx)>Math.abs(dy)")&&sw.contains("initial+(getLayoutDirection()==View.LAYOUT_DIRECTION_RTL?-dx:dx)/")&&sw.contains("if((progress>=.5f)!=isChecked()){performClick();}")&&sw.contains("ACTION_CANCEL"),"drag only commits at release");
  c(main.contains("openSheets.isEmpty()")&&main.contains("timetableDay.equals(java.time.LocalDate.now())")&&main.contains("refreshVisibleDay();tick("),"deferred sheet-safe day refresh");
  c(daily.split("DailyRefresh.ensure\\(c\\)",-1).length==5,"all daily state/sync entries ensure date");
  c(ImmersiveGeometry.dockBottom(0)==7&&ImmersiveGeometry.dockBottom(24)==24&&ImmersiveGeometry.dockBottom(48)==48,"lower only when actual safe insets allow");
  for(boolean before:new boolean[]{false,true})for(boolean wanted:new boolean[]{false,true})for(boolean saved:new boolean[]{false,true})for(boolean enabled:new boolean[]{false,true}){
   c(SettingsUiFeedback.shouldPulse(before,wanted,saved,enabled)==(before!=wanted&&wanted==saved&&enabled),"only persisted on/off changes with haptics enabled");
  }
  c(main.contains("catch(RuntimeException ex){reverting[0]=true;")&&main.contains("原选课保留\",Toast.LENGTH_SHORT).show();return;}")&&main.indexOf("toggle.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)")>main.indexOf("if(DailyRefresh.enabled(this)!=checked)"),"failed commit returns before haptic; rollback guarded");
  c(!sw.contains("performHapticFeedback")&&main.split("toggle.performHapticFeedback",-1).length==2,"one haptic path, none during drag or cancellation");
  for(int mask=0;mask<16;mask++){
   c(SettingsUiFeedback.notificationLabel((mask&1)!=0,(mask&2)!=0,(mask&4)!=0,(mask&8)!=0).equals(mask==15?"已允许":"建议全部开启"),"all detectable notification capabilities");
  }
  c(main.contains("notificationStatus=compactInfoRow(\"通知权限\",notificationStatusLabel(),null,")&&main.contains("Settings.ACTION_APP_NOTIFICATION_SETTINGS"),"single status at right, still links to settings");
  c(main.contains("checkSelfPermission(\"android.permission.POST_NOTIFICATIONS\")")&&main.contains("areNotificationsEnabled()")&&main.contains("notificationChannelEnabled(Cue.LIVE)")&&main.contains("notificationChannelEnabled(Daily.RING)")&&main.contains("Build.VERSION.SDK_INT<36||Cue.nm(this).canPostPromotedNotifications()"),"only actual Android notification capabilities");
  c(main.contains("refreshNotificationStatus();refreshVisibleDay();tick(true)")&&main.contains("super.onRequestPermissionsResult(code,p,res);refreshNotificationStatus()")&&main.contains("themeLabels=null;notificationStatus=null")&&main.contains("if(!value.contentEquals(notificationStatus.getText()))notificationStatus.setText(value)"),"refresh on return without rebuilding page or leaking retired view");
  System.out.println("Daily refresh switch and integration source contracts: "+n+" checks passed");
 }
}
