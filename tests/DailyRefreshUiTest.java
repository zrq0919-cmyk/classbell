package cn.rickystudio.classbell;
import java.nio.file.*;
public final class DailyRefreshUiTest{
 static int n;static void c(boolean v,String m){n++;if(!v)throw new AssertionError(m);}
 static String read(String p)throws Exception{return new String(Files.readAllBytes(Paths.get(p)),java.nio.charset.StandardCharsets.UTF_8);}
 public static void main(String[]args)throws Exception{
  String dir="src/cn/rickystudio/classbell/",main=read(dir+"Main.java"),daily=read(dir+"Daily.java"),sw=read(dir+"RefreshSwitch.java");
  c(main.contains("section(\"课程\",null,null);card();infoRow(\"排课\"")&&main.contains("section(\"课铃\",null,null)")&&main.contains("new AppSheet(this,\"排课\",form"),"brief UI labels");
  c(main.contains("refreshSwitchRow();timetableDay=java.time.LocalDate.now()")&&main.contains("DailyRefresh.enabled(this)")&&main.contains("DailyRefresh.setEnabled(this,checked)"),"real switch storage");
  c(sw.contains("extends CompoundButton")&&sw.contains("getAccessibilityClassName")&&sw.contains("setCheckable(true)")&&sw.contains("setChecked(isChecked())")&&sw.contains("dp(60)")&&sw.contains("dp(48)"),"accessibility and hit area");
  c(sw.contains("DockStyle.ACCENT")&&sw.contains("0xffceced3")&&sw.contains("0xff56565e")&&sw.contains("areAnimatorsEnabled()"),"blue/gray and reduced motion");
  c(sw.contains("Math.abs(dx)>Math.abs(dy)")&&sw.contains("initial+dx/")&&sw.contains("if((progress>=.5f)!=isChecked())performClick()")&&sw.contains("ACTION_CANCEL"),"drag only commits at release");
  c(main.contains("openSheets.isEmpty()")&&main.contains("timetableDay.equals(java.time.LocalDate.now())")&&main.contains("refreshVisibleDay();tick("),"deferred sheet-safe day refresh");
  c(daily.split("DailyRefresh.ensure\\(c\\)",-1).length==5,"all daily state/sync entries ensure date");
  c(ImmersiveGeometry.dockBottom(0)==10&&ImmersiveGeometry.dockBottom(24)==24&&ImmersiveGeometry.dockBottom(48)==48,"lower only when actual safe insets allow");
  System.out.println("Daily refresh switch and integration source contracts: "+n+" checks passed");
 }
}
