package cn.rickystudio.classbell;
import java.util.*;
/** Stable ordering; distinct palette slots for the first eight recorded subjects. */
final class SubjectPalette {
 static final int[] COLORS={0xff00a6f0,0xff8a7bd1,0xff47a990,0xffe5ad54,0xffd47990,0xff658fb9,0xffac9862,0xffad77ae};
 static final int UNASSIGNED=0xff959ba5;
 static Map<String,Integer> assign(Collection<String> ids){
  Map<String,Integer> result=new LinkedHashMap<>();boolean[] used=new boolean[COLORS.length];
  for(String id:new TreeSet<>(ids)){if(id.isEmpty()){result.put(id,UNASSIGNED);continue;}int start=Math.floorMod(id.hashCode(),COLORS.length),slot=start;
   while(used[slot]){slot=(slot+1)%COLORS.length;if(slot==start)break;}
   used[slot]=true;result.put(id,COLORS[slot]);
  }return result;
 }
}
