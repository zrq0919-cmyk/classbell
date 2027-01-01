package cn.rickystudio.classbell;
import java.nio.file.*;
public final class ListDensityTest {
 static void check(boolean v,String message){if(!v)throw new AssertionError(message);}
 public static void main(String[] args)throws Exception {
  String main=new String(Files.readAllBytes(Paths.get("src/cn/rickystudio/classbell/Main.java")),java.nio.charset.StandardCharsets.UTF_8);
  check(main.contains("caption=simple(label,15,night?0xffa8a8af:0xff6e6e75)")&&main.contains("caption.setTypeface(Typeface.create(\"sans-serif\",Typeface.BOLD))")&&main.contains("caption=sectionCaption(\"关于\")")&&main.contains("caption=sectionCaption(label)"),"shared bold section captions in both themes");
  check(main.contains("wp.topMargin=themeControl?0:dp(compact?4:10);wp.bottomMargin=themeControl?0:dp(4)")&&main.contains("row=sectionHeader()"),"appearance segment gets only the standard header margins");
  check(main.contains("LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-2,-2);tp.leftMargin=dp(8)")&&main.contains("headerHost.setTouchDelegate(new TouchDelegate(hit,tap))"),"compact about header retains enlarged badge touch target");
  check(main.split("rounded\\(cardColor,20\\)",-1).length==3 && main.split("group.setPadding\\(dp\\(16\\),dp\\(2\\),dp\\(16\\),dp\\(2\\)\\)",-1).length==3,"both card types have same tight insets and radius");
  check(main.contains("rp.bottomMargin=dp(5)") && main.contains("row.setPadding(dp(16),dp(1),dp(16),dp(1))"),"aligned header and close card");
  check(main.split("r.setMinimumHeight\\(dp\\(48\\)\\)",-1).length>=4,"minimum 48dp row hit targets");
  check(main.contains("new LinearLayout.LayoutParams(dp(128),-2)") && main.contains("new LinearLayout.LayoutParams(dp(60),dp(48))"),"fixed time column and refresh toggle remain");
  check(!LessonRowGeometry.stacked(312,128,76),"normal portrait keeps a single row");
  check(!LessonRowGeometry.stacked(282,128,76),"left pane in ordinary landscape stays aligned");
  check(LessonRowGeometry.stacked(184,128,76),"narrow left pane reflows");
  check(LessonRowGeometry.stacked(230,198,110),"large text reflows rather than shrinking the range");
  check(!LessonRowGeometry.stacked(204,128,76)&&LessonRowGeometry.stacked(203,128,76),"exact width boundary");
  check(main.contains("label.addView(lessonLabel(slot+1,17)") && main.contains("simple(LessonRowGeometry.ordinal(number),size,fg)") && main.contains("time.getPaint().measureText(time.getText().toString())"),"one native typography run and font-scaled time column");
  check("第一节".equals(LessonRowGeometry.ordinal(1))&&"第二节".equals(LessonRowGeometry.ordinal(2))&&"第三节".equals(LessonRowGeometry.ordinal(3)),"first lessons use Chinese");
  check("第十节".equals(LessonRowGeometry.ordinal(10))&&"第十一节".equals(LessonRowGeometry.ordinal(11))&&"第十九节".equals(LessonRowGeometry.ordinal(19)),"teens use Chinese");
  check("第二十节".equals(LessonRowGeometry.ordinal(20))&&"第二十四节".equals(LessonRowGeometry.ordinal(24)),"maximum supported plan");
  check(main.contains("r.setContentDescription(LessonRowGeometry.ordinal(slot+1)")&&main.contains("TextView name=lessonLabel(idx/2+1,16)")&&main.contains("TextView label=lessonLabel(k/2+1,16)"),"accessibility and all timetable labels agree");
  check(main.contains("subjectText.setEllipsize(android.text.TextUtils.TruncateAt.END)")&&main.contains("subject.isEmpty()")&&main.contains("r.setContentDescription("),"full names remain accessible; empty slots still have numbers");
  String chart=new String(Files.readAllBytes(Paths.get("src/cn/rickystudio/classbell/UsageChart.java")),java.nio.charset.StandardCharsets.UTF_8);
  check(chart.contains("headingFont=weight(600),totalFont=weight(750)")&&chart.contains("brush.setTypeface(headingFont)")&&chart.contains("brush.setTypeface(totalFont)")&&!main.contains("usageTotal")&&main.contains("putBoolean(\"usageCumulative\",cumulative)")&&chart.contains("delegate.selected(requested)"),"statistics weight hierarchy with persisted selector and no duplicate total");
  check(main.contains("text(\"无课程\",17,muted,5)")&&main.contains("empty.setPadding(dp(1),0,dp(1),dp(5))"),"empty course typography matches lesson rows");
  check(main.contains("time.setTypeface(Build.VERSION.SDK_INT>=28?Typeface.create(Typeface.DEFAULT,450,false):Typeface.create(\"sans-serif\",0));time.setLetterSpacing(-.025f)")&&main.contains("time.setFontFeatureSettings(\"'tnum'\")"),"tighter 450-weight tabular clock ranges");
  System.out.println("Compact list typography, responsive time column and labels: 21 checks passed");
 }
}
