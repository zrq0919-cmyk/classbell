package cn.rickystudio.classbell;
import java.nio.file.*;
public final class ListDensityTest {
 static void check(boolean v,String message){if(!v)throw new AssertionError(message);}
 public static void main(String[] args)throws Exception {
  String main=new String(Files.readAllBytes(Paths.get("src/cn/rickystudio/classbell/Main.java")),java.nio.charset.StandardCharsets.UTF_8);
  check(main.contains("caption=simple(label,15,night?0xffa8a8af:0xff6e6e75)") && main.contains("caption=simple(\"关于\",15,night?0xffa8a8af:0xff6e6e75)"),"consistent compact section labels in both themes");
  check(main.split("rounded\\(cardColor,20\\)",-1).length==3 && main.split("group.setPadding\\(dp\\(16\\),dp\\(2\\),dp\\(16\\),dp\\(2\\)\\)",-1).length==3,"both card types have same tight insets and radius");
  check(main.contains("rp.bottomMargin=dp(5)") && main.contains("row.setPadding(dp(16),dp(1),dp(16),dp(1))"),"aligned header and close card");
  check(main.split("r.setMinimumHeight\\(dp\\(48\\)\\)",-1).length>=4,"minimum 48dp row hit targets");
  check(main.contains("new LinearLayout.LayoutParams(dp(128),-2)") && main.contains("new LinearLayout.LayoutParams(dp(60),dp(48))"),"fixed time column and refresh toggle remain");
  check(!LessonRowGeometry.stacked(312,128,76),"normal portrait keeps a single row");
  check(!LessonRowGeometry.stacked(282,128,76),"left pane in ordinary landscape stays aligned");
  check(LessonRowGeometry.stacked(184,128,76),"narrow left pane reflows");
  check(LessonRowGeometry.stacked(230,198,110),"large text reflows rather than shrinking the range");
  check(!LessonRowGeometry.stacked(204,128,76)&&LessonRowGeometry.stacked(203,128,76),"exact width boundary");
  check(main.contains("label.addView(lessonLabel(slot+1,17)") && main.contains("text.setSpan(new LessonNumberSpan()") && main.contains("time.getPaint().measureText(time.getText().toString())"),"one label and font-scaled time column");
  check(LessonRowGeometry.ordinalWidth(17,19,9)==LessonRowGeometry.ordinalWidth(17,19,19),"single/two digit slots share column");
  check(LessonRowGeometry.ordinalWidth(34,38,38)>LessonRowGeometry.ordinalWidth(17,19,19),"column follows font scale");
  float scale=LessonRowGeometry.ordinalScale(20,16),offset=LessonRowGeometry.ordinalOffset(-18,2,-15,1,scale);
  check(Math.abs((-15*scale+offset)-(-18))<.01 && Math.abs((scale+offset)-2)<.01,"digit ink top/bottom match CJK");
  check(LessonRowGeometry.ordinalScale(0,0)==1f,"empty font bounds fall back safely");
  check(main.contains("subjectText.setEllipsize(android.text.TextUtils.TruncateAt.END)")&&main.contains("subject.isEmpty()")&&main.contains("r.setContentDescription("),"full names remain accessible; empty slots still have numbers");
  System.out.println("Compact list typography, responsive time column and labels: 16 checks passed");
 }
}
