package cn.rickystudio.classbell;
public final class TimelineTest {
 public static void main(String[] args) {
  int checks=0;
  for(int i=0;i<Timeline.END.length;i++){
   long t=Timeline.END[i]*1000L;
   if(Timeline.phase(t-1)!=i||Timeline.phase(t)!=i+1||Timeline.phase(t+1)!=i+1)throw new AssertionError("boundary "+i);
   checks+=3;
  }
  for(long t=0;t<311000;t+=31){
   int i=Timeline.phase(t);
   if(i<5 && Timeline.END[i]*1000L<=t)throw new AssertionError("negative countdown");
   checks++;
  }
  if(!Timeline.clock(10001).equals("00:11")||!Timeline.clock(-1).equals("00:00")||!Timeline.clock(60000).equals("01:00"))throw new AssertionError("format");
  if(Timeline.countdownEnd(2)-130000!=60000 || Timeline.countdownEnd(3)-180000!=10000)throw new AssertionError("break continuity");checks+=2;
  System.out.println((checks+3)+" checks passed");
 }
}
