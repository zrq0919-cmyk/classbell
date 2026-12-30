package cn.rickystudio.classbell;
import java.util.Random;
public class WheelMathTest {
 static int n;static void ok(boolean b){n++;if(!b)throw new AssertionError("Wheel check "+n);}
 static void near(double x,double y){ok(Math.abs(x-y)<1e-6);}
 public static void main(String[] args){
  ok(WheelMath.index(0,0)==-1);ok(WheelMath.index(100,1)==0);ok(WheelMath.index(-8,25)==0);
  ok(WheelMath.index(2.49,10)==2);ok(WheelMath.index(2.5,10)==3);
  ok(WheelMath.fling(0,600,50,3)==0);ok(WheelMath.fling(10,-9000,50,500)==18);
  ok(WheelMath.fling(1.20,0,50,500)==1);ok(WheelMath.tap(3,50,50,10)==4);
  near(WheelMath.projection(1,50),50);near(WheelMath.projection(-1,50),-50);
  near(WheelMath.scale(0),1);near(WheelMath.alpha(0),1);
  Random rng=new Random(603);for(int i=0;i<4096;i++){
   int count=1+rng.nextInt(1500);double position=rng.nextDouble()*(count-1),row=1+rng.nextDouble()*100;
   double d=(rng.nextDouble()-.5)*2*WheelMath.MAX_VISIBLE;
   near(WheelMath.inverseProjection(WheelMath.projection(d,row),row),d);
   int index=WheelMath.index(position,count);ok(index>=0&&index<count);
   double next=WheelMath.drag(position,(rng.nextDouble()-.5)*1000,row,count);ok(next>=0&&next<=count-1);
   int target=WheelMath.fling(position,(rng.nextDouble()-.5)*100000,row,count);ok(target>=0&&target<count);ok(Math.abs(target-position)<=WheelMath.MAX_FLING_ROWS+.5);
   ok(WheelMath.scale(d)>.70&&WheelMath.scale(d)<=1);ok(WheelMath.alpha(d)>=.22&&WheelMath.alpha(d)<=1);
   ok(WheelMath.duration(position,target)>=155&&WheelMath.duration(position,target)<=480);
  }
  ok(WheelMath.rowHeight(80,2,40)==40);ok(WheelMath.textHeight(80,40)==28);
  System.out.println("PASS "+n+" wheel geometry/selection checks");
 }
}
