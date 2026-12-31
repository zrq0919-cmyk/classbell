package cn.rickystudio.classbell;
import java.util.*;
/** Run via compare_dock_072.py. Same process, alternating order. No Bitmap, Canvas or GPU cost. */
public final class CompareDock072 {
 static final HazeKernel kernel=new HazeKernel();
 static final Original072 baseline=new Original072();
 static volatile int checksum;
 static int[] run(boolean original,int[] input,int w,int h,int rad){
  if(original)return baseline.blur(input,w,h,rad,0);
  int[] pixels=kernel.prepare(w,h,rad);
  System.arraycopy(input,0,pixels,0,pixels.length);
  if(!kernel.filter(()->baseline.revision==0))throw new AssertionError();
  return pixels;
 }
 static void benchmark(int density){
  int w=373*density/2,h=146*density/2,r=Math.round(Math.round(15.6f*density)*w/(float)(373*density));
  int[] input=new Random(71).ints(w*h).toArray();
  long[][] ns=new long[2][100];
  for(int i=-40;i<100;i++){
   input[(i+40)*137%input.length]^=0x62af82;
   int[][] result=new int[2][];
   for(int k=0;k<2;k++){
    int j=(i+k)&1;
    long start=System.nanoTime();
    result[j]=run(j==0,input,w,h,r);
    long duration=System.nanoTime()-start;
    if(i>=0)ns[j][i]=duration;
    checksum^=result[j][0];
   }
   if(!Arrays.equals(result[0],result[1]))throw new AssertionError("pixel drift");
  }
  Arrays.sort(ns[0]);Arrays.sort(ns[1]);
  System.out.printf(Locale.ROOT,"%dx%d r=%d 100 pairs + 40 warmups exact; P50/P90 ms old %.3f/%.3f study %.3f/%.3f, median change %+.1f%%%n",
    w,h,r,ns[0][49]/1e6,ns[0][89]/1e6,ns[1][49]/1e6,ns[1][89]/1e6,100.0*(ns[1][49]/(double)ns[0][49]-1));
 }
 static void timing(){
  int first=0,frames=0,oldSteps=0,newSteps=0;
  double oldLag=0,newLag=0;
  for(int hz:new int[]{60,90,120,144})for(int ready=0;ready<=140;ready++){
   OriginalTab a=new OriginalTab();TabBackdrop b=new TabBackdrop();
   a.begin(true);b.begin(true);boolean published=false;
   for(int f=0;f*1000.0/hz<140;f++){
    double ms=f*1000.0/hz;
    float t=(float)(ms/140),page=1-(1-t)*(1-t);
    a.advance(page);b.advance(page);
    if(!published&&ms>=ready){a.publish(true);b.publish(true);published=true;first++;}
    if(published){
     oldLag+=page-a.weight;newLag+=page-b.weight;frames++;
     if(b.weight+1e-6<a.weight||b.weight>page+1e-6)throw new AssertionError("invalid catch-up");
    }
   }
  }
  for(int i=1;i<1000;i++){
   OriginalTab a=new OriginalTab();TabBackdrop b=new TabBackdrop();
   a.begin(true);b.begin(true);a.publish(true);b.publish(true);
   a.advance(i/1000f);b.advance(i/1000f);
   float x=a.weight,y=b.weight;a.publish(true);b.publish(true);
   if(a.weight!=x)oldSteps++;if(b.weight!=y)newSteps++;
  }
  System.out.printf(Locale.ROOT,"Simulated 60/90/120/144 Hz, 0..140 ms ready, %d in-fade publications, %d post-ready frames: mean cover/texture weight gap %.6f -> %.6f; 999 repeated publications: jumps %d -> %d%n",first,frames,oldLag/frames,newLag/frames,oldSteps,newSteps);
 }
 public static void main(String[]args){
  QueueFixture.replay();timing();
  for(int d=2;d<=4;d++)benchmark(d);
 }
}
