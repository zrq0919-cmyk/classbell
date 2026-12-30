package cn.rickystudio.classbell;
import java.util.*;
public class SubjectPaletteTest{
 public static void main(String[] args){
  List<String> ids=Arrays.asList("","Aa","BB","AB","Ba","A1","B1","D1","F1");
  Map<String,Integer> colors=SubjectPalette.assign(ids);
  if(new HashSet<>(colors.values()).size()!=ids.size())throw new AssertionError("duplicate color in palette");
  List<String> reversed=new ArrayList<>(ids);Collections.reverse(reversed);
  if(!colors.equals(SubjectPalette.assign(reversed)))throw new AssertionError("unstable order");
  if(colors.get("")!=SubjectPalette.UNASSIGNED)throw new AssertionError("unassigned");
  System.out.println("Subject visual palette: distinct colors, stable order, neutral unassigned passed");
 }
}
