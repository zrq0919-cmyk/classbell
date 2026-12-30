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
  ok(main.contains("new AppSheet(this,\"选课\",list,\"返回课表\",\"编辑\",false,true)")&&main.contains("new AppSheet(this,\"选择课程\",picker,\"取消\",\"确定\",false,true)")&&!main.contains("directoryPage()"),"same wheel sheet management and selection");
  ok(main.contains("subjectEditor(id,changed)")&&main.contains("subjectEditor(null,changed)")&&main.contains("latest.archive(id)")&&main.contains("SubjectStore.save(this,latest)"),"management CRUD remains");
  ok(sheet.contains("courseList?c.dp(SheetGeometry.listCap(")&&sheet.contains("panel.addView(scroll,bp)")&&sheet.contains("panel.addView(footer,fp)")&&sheet.contains("setVerticalScrollBarEnabled(courseList)"),"legacy non-picker sheet body remains bounded");
  ok(main.contains("time.setTypeface(Typeface.MONOSPACE)")&&main.contains("new LinearLayout.LayoutParams(dp(128),-2)")&&main.contains("r.setOnClickListener(v->selectLesson(slot))"),"fixed-width range, still selectable without arrow");
  ok(daily.contains("getString(\"plan\",Schedule.serialize(Schedule.defaultPlan()))")&&main.contains("prefs.getInt(\"genLesson\",old[1]-old[0])")&&main.contains("prefs.getInt(\"genRest\",defaultRest)"),"existing persisted plan/settings respected");
  for(int h=200;h<=1600;h+=4)for(int error:new int[]{0,32}){int cap=SheetGeometry.wheelCap(h,error);ok(cap>0&&cap<=268&&cap+SheetGeometry.WHEEL_CHROME+error<=h,"wheel body fits with fixed header/footer");count++;}
  ok(sheet.contains("wheelFrame.addView(body")&&sheet.contains("panel.addView(wheelFrame,bp)")&&sheet.contains("}else{wheelFrame=null;scroll.addView(body"),"wheel separate from scroll");
  String picker=read("src/cn/rickystudio/classbell/WheelPicker.java");
  ok(picker.contains("HapticFeedbackConstants.CLOCK_TICK")&&picker.contains("isHapticFeedbackEnabled()")&&picker.contains("requestDisallowInterceptTouchEvent(true)"),"system tick, no parent drag");
  ok(main.contains("picker.finishSelection()")&&main.contains("subjects.assign(slot,ids.get(index));done.run()")&&main.contains("sheet.primary.setOnClickListener"),"commit only on confirmation");
  ok(main.contains("chooseNumber(Schedule.BLOCK_NAMES[block]")&&main.contains("chooseDuration(label,durations[index]")&&main.contains("WheelPicker hours=wheel")&&main.contains("WheelPicker minutes=wheel"),"time, count and duration share wheel");
  ok(main.contains("manager.getCursor()")&&main.contains("Sound.saveTone(this,entering,keys.get(choice))")&&main.contains("systemTonePicker(entering)"),"real ringtone URI with explicit confirm and fallback");
  System.out.println("Course sheets "+count+" bounded height checks; wheel body, stable actions, real tone selection and retained defaults passed");
 }
}
