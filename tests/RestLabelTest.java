package cn.rickystudio.classbell;
import java.time.*;
import java.nio.file.*;
public final class RestLabelTest{
 static int checks=0;static void c(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 static String read(String f)throws Exception{return new String(Files.readAllBytes(Paths.get(f)),java.nio.charset.StandardCharsets.UTF_8);}
 public static void main(String[] args)throws Exception{
  c(java.util.Arrays.equals(Schedule.BLOCK_NAMES,new String[]{"上午","下午","晚上"}),"timetable section names");
  LocalDate day=LocalDate.of(2026,12,31);ZoneId z=ZoneId.of("Asia/Shanghai");
  int[] plan=Schedule.parse("540,585,600,645,780,825,840,885,1140,1185,1200,1245");
  for(int i=1;i<plan.length/2;i++){
   long end=Schedule.at(day,plan[2*i-1],z),next=Schedule.at(day,plan[2*i],z);
   String expected=i==2?"午间休息":i==4?"晚间休息":"下课中";
   for(long now=end;now<next-10000;now+=1000){
    Schedule.State st=Schedule.state(plan,now,z);
    c(st.phase==Schedule.BREAK&&st.end==next&&st.next==next-10000&&st.edge==end&&st.ring&&st.showCard(),"absolute schedule unchanged");
    c(expected.equals(st.label())&&expected.equals(DialState.from(plan,true,now,z).status)&&st.countdownText().equals("距离上课"),"same live/dial label");
    c(st.alertTitle().equals(i==2||i==4?expected:"下课时间到了"),"phase notification");
   }
   c(Schedule.state(plan,next-10000,z).phase==Schedule.BEFORE&&Schedule.state(plan,next-10000,z).label().equals("即将上课"),"10-second imminence remains");
   c(Schedule.state(plan,next,z).phase==Schedule.IN&&Schedule.state(plan,next,z).alertTitle().equals("上课时间到了"),"lesson starts");
  }
  int[] skip=Schedule.parse("540,585,1140,1185");c(Schedule.state(skip,Schedule.at(day,585,z),z).label().equals("晚间休息"),"missing afternoon destination block");
  int[] late=Schedule.parse("690,735,780,825");c(Schedule.state(late,Schedule.at(day,735,z),z).label().equals("午间休息"),"previous lesson runs past noon; use actual group");
  int[] same=Schedule.parse("730,740,1060,1070");c(Schedule.state(same,Schedule.at(day,740,z),z).label().equals("下课中"),"long gap in same block");
  int[] adjacent=Schedule.parse("690,720,720,765");c(Schedule.state(adjacent,Schedule.at(day,720,z),z).phase==Schedule.IN,"no gap, no invented rest");
  c(Schedule.state(plan,Schedule.at(day,1245,z),z).label().equals("今日课程已结束"),"day ends");
  String p="src/cn/rickystudio/classbell/",main=read(p+"Main.java"),daily=read(p+"Daily.java"),clock=read(p+"ClockFace.java"),chart=read(p+"UsageChart.java");
  c(main.contains("section(\"课程\",null,null)")&&main.contains("section(Schedule.BLOCK_NAMES[block],null,null)")&&main.contains("if(subject.isEmpty())")&&main.contains("simple(subject,17,fg)"),"minimal timetable labels");
  c(daily.contains(".setContentTitle(st.label()).setContentText(st.countdownText())")&&daily.contains("android.shortCriticalText\",st.label()")&&daily.contains("String title=st.alertTitle()"),"all daily system labels same state");
  c(clock.contains("digitsFont=UsageChart.weight(750),headingFont=UsageChart.weight(600)")&&clock.contains("DialGeometry.CHART_VALUE_Y+DialGeometry.CLOCK_CAPTION_OFFSET")&&chart.contains("DialGeometry.CHART_VALUE_Y")&&clock.contains("c.rotate(angle,200,195)"),"captions below disk preserve original hands and common hierarchy");
  String material=read(p+"DialSurface.java");c(clock.contains("DialSurface.draw(")&&chart.contains("DialSurface.draw(")&&material.contains("if(!night){")&&material.contains(".65f*density")&&material.contains("r-outline/2f,p")&&material.contains("p.setStyle(Paint.Style.FILL)"),"both disks share day physical hairline and material");
  c(chart.contains("今日上课时长")&&chart.contains("累计上课时长")&&!chart.contains("学习时长"),"chart title");
  System.out.println("Rest labels, unchanged boundaries and UI/notification contracts: "+checks+" checks passed");
 }
}
