package cn.rickystudio.classbell;
public class ChartFlipTest{
 public static void main(String[] args){
  ChartFlip.Frame begin=ChartFlip.at(0),mid=ChartFlip.at(ChartFlip.OUT),end=ChartFlip.at(ChartFlip.DURATION);
  if(begin.back||begin.yaw!=0||Math.abs(begin.scale-1)>1e-5)throw new AssertionError("front endpoint");
  if(!mid.back||Math.abs(mid.yaw+90)>1e-5||mid.scale>1.101||mid.edge<.999)throw new AssertionError("edge swap");
  if(!end.back||Math.abs(end.yaw)>1e-5||Math.abs(end.scale-1)>1e-5)throw new AssertionError("back endpoint");
  float previous=0;
  for(long t=0;t<=ChartFlip.DURATION;t++){
   ChartFlip.Frame f=ChartFlip.at(t);float angle=f.yaw+(f.back?180:0);
   if(angle<previous-1e-5||f.scale<1||f.scale>1.101||f.edge<0||f.edge>1.001)throw new AssertionError("continuous turn "+t);
   if(f.back!=(t>=ChartFlip.OUT))throw new AssertionError("swap boundary "+t);
   previous=angle;
  }
  if(ChartFlip.at(100).yaw>=ChartFlip.at(300).yaw+180)throw new AssertionError();
  System.out.println("Chart flip: "+(ChartFlip.DURATION+1)+" monotonic perspective frames, exact front/rim/back endpoints");
 }
}
