package cn.rickystudio.classbell;
import java.time.*;
import java.util.Arrays;
public class BlocksTest{
 static void check(boolean x,String why){if(!x)throw new AssertionError(why);}
 static void bad(int[] starts,int[] counts,int dur,int rest){try{Schedule.generateBlocks(starts,counts,dur,rest);throw new AssertionError("invalid accepted");}catch(IllegalArgumentException expected){}}
 public static void main(String[] args){
  int[] p=Schedule.generateBlocks(new int[]{540,840,1140},new int[]{3,2,1},40,10);
  check(Schedule.serialize(p).equals("540,580,590,630,640,680,840,880,890,930,1140,1180"),"meal gaps");
  check(Arrays.equals(Schedule.blockCounts(p),new int[]{3,2,1}),"counts");check(Arrays.equals(Schedule.blockStarts(p),new int[]{540,840,1140}),"inferred starts");
  check(Schedule.serialize(Schedule.generateBlocks(new int[]{540,840,1140},new int[]{0,0,2},30,0)).equals("1140,1170,1170,1200"),"zero counts");
  int[] old=Schedule.parse("540,580,700,750,800,840");check(Arrays.equals(Schedule.blockCounts(old),new int[]{2,1,0})&&Schedule.serialize(old).equals("540,580,700,750,800,840"),"migration display nonmutating");
  bad(new int[]{540,840,1140},new int[]{0,0,0},40,10);
  bad(new int[]{540,840,1140},new int[]{25,0,0},40,10);
  bad(new int[]{700,720,1140},new int[]{1,1,0},40,10); // overlap across noon
  bad(new int[]{715,850,1140},new int[]{2,0,0},40,10); // starts in next period
  bad(new int[]{540,840,1430},new int[]{0,0,1},40,10); // midnight
  bad(new int[]{800,840,1140},new int[]{1,0,0},30,10); // wrong segment start
  ZoneId z=ZoneId.of("Asia/Shanghai");LocalDate d=LocalDate.of(2026,12,30);long at=Schedule.at(d,720,z);
  Schedule.State noon=Schedule.state(p,at,z);check(noon.phase==Schedule.BREAK&&noon.end==Schedule.at(d,840,z),"schedule continues lunch interval");
  System.out.println("Morning/afternoon/evening generation and legacy schedule regression passed");
 }
}
