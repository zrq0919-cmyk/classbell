package cn.rickystudio.classbell;
import java.nio.file.*;
import java.util.Arrays;
public final class CourseSheetTest{
 static void ok(boolean condition,String what){if(!condition)throw new AssertionError(what);}
 static String read(String p)throws Exception{return new String(Files.readAllBytes(Paths.get(p)),java.nio.charset.StandardCharsets.UTF_8);}
 public static void main(String[]args)throws Exception{
  int count=0;
  for(int h=200;h<=1600;h+=4){
   int cap=SheetGeometry.listCap(h);ok(cap<=220&&cap<=h-SheetGeometry.CHROME,"fixed sheet chrome reserved");
   for(int n=1;n<=120;n++){int natural=n*(SheetGeometry.ROW+SheetGeometry.GAP);int visible=Math.min(cap,natural);ok(visible<=220&&visible+SheetGeometry.CHROME<=h,"long list remains scrollable");if(n>=5)ok(visible<natural,"never expand all options");count++;}
  }
  ok(Arrays.equals(Schedule.defaultPlan(),new int[]{540,585,600,645,660,705}),"45-minute class, 15-minute break default");
  String main=read("src/cn/rickystudio/classbell/Main.java"),sheet=read("src/cn/rickystudio/classbell/AppSheet.java"),daily=read("src/cn/rickystudio/classbell/Daily.java");
  ok(main.contains("new AppSheet(this,\"选课\",list,\"返回课表\",null,true)")&&main.contains("new AppSheet(this,\"选择课程\",list,\"取消\",null,true)")&&!main.contains("directoryPage()"),"same style sheet management and selection");
  ok(main.contains("subjectEditor(id,changed)")&&main.contains("subjectEditor(null,changed)")&&main.contains("latest.archive(id)")&&main.contains("SubjectStore.save(this,latest)"),"management CRUD remains");
  ok(sheet.contains("courseList?c.dp(SheetGeometry.listCap(")&&sheet.contains("panel.addView(scroll,bp)")&&sheet.contains("panel.addView(footer,fp)")&&sheet.contains("setVerticalScrollBarEnabled(courseList)"),"fixed chrome with bounded body and scrollbar");
  ok(main.contains("time.setTypeface(Typeface.MONOSPACE)")&&main.contains("new LinearLayout.LayoutParams(dp(128),-2)")&&main.contains("r.setOnClickListener(v->selectLesson(slot))"),"fixed-width range, still selectable without arrow");
  ok(daily.contains("getString(\"plan\",Schedule.serialize(Schedule.defaultPlan()))")&&main.contains("prefs.getInt(\"genLesson\",old[1]-old[0])")&&main.contains("prefs.getInt(\"genRest\",defaultRest)"),"existing persisted plan/settings respected");
  System.out.println("Course sheets "+count+" bounded height checks; management/selection, aligned rows and 45/15 defaults passed");
 }
}
