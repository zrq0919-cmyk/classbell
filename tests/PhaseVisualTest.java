package cn.rickystudio.classbell;
import java.nio.file.*;
public final class PhaseVisualTest {
 static int n;static void c(boolean v,String m){n++;if(!v)throw new AssertionError(m);}
 static String read(String p)throws Exception{return new String(Files.readAllBytes(Paths.get(p)),java.nio.charset.StandardCharsets.UTF_8);}
 static void check(int phase,String label,int kind,int color){
  Schedule.State s=new Schedule.State(phase,0,0,0,0,false,label);
  c(PhaseVisual.kind(s)==kind&&PhaseVisual.color(s)==color,"icon / tint");
 }
 public static void main(String[] args)throws Exception{
  check(Schedule.WAIT,"",PhaseVisual.BELL,0);check(Schedule.DONE,"",PhaseVisual.BELL,0);
  check(Schedule.BEFORE,"",PhaseVisual.BOOK,0xfff28b8a);check(Schedule.IN,"",PhaseVisual.BOOK,0xfff28b8a);
  check(Schedule.BREAK,"下课中",PhaseVisual.COFFEE,0xff91d8a5);
  check(Schedule.BREAK,"午间休息",PhaseVisual.SUN,0xfff7c95d);check(Schedule.BREAK,"晚间休息",PhaseVisual.MOON,0xff6ea8f5);
  for(String icon:new String[]{"book","coffee","sun","moon"}){
   String xml=read("res/drawable/ic_phase_"+icon+".xml");c(xml.contains("viewportWidth=\"24\"")&&xml.contains("#FFFFFFFF")&&!xml.contains("#FF000000"),"small icon monochrome alpha resource");
  }
  String daily=read("src/cn/rickystudio/classbell/Daily.java");
  c(daily.split("setSmallIcon\\(phaseIcon\\(st\\)\\)\\.setColor\\(PhaseVisual.color\\(st\\)\\)",-1).length==3&&!daily.contains("setColorized("),"same daily card + alert accent; no synthetic colored card");
  System.out.println("Native phase icon and color hint: "+n+" checks passed");
 }
}
