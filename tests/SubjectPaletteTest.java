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
  List<String> catalogue=new ArrayList<>();Random r=new Random(62);
  for(int i=0;i<72;i++){
   Map<String,Integer> old=SubjectPalette.assignStable(catalogue,Collections.emptyList());catalogue.add(new UUID(r.nextLong(),r.nextLong()).toString());
   Map<String,Integer> next=SubjectPalette.assignStable(catalogue,Collections.emptyList());
   for(String id:old.keySet())if(!old.get(id).equals(next.get(id)))throw new AssertionError("new subject changed existing identity");
   if(new HashSet<>(next.values()).size()!=next.size())throw new AssertionError("colliding colours");
  }
  Map<String,Integer> today=SubjectPalette.assignStable(catalogue,Arrays.asList(catalogue.get(1),catalogue.get(5)));
  Map<String,Integer> all=SubjectPalette.assignStable(catalogue,catalogue);
  if(!today.equals(all))throw new AssertionError("flip changed colour identity");
  for(int i=0;i<5;i++)for(int j=0;j<i;j++)if(SubjectPalette.distance(today.get(catalogue.get(i)),today.get(catalogue.get(j)))<130)throw new AssertionError("early colours visually close");
  System.out.println("Subject palette: 72 additions, no collisions, stable identity across views, neutral unassigned; vivid first five passed");
 }
}
