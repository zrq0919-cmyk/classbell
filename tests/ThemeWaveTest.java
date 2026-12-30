package cn.rickystudio.classbell;
import java.util.Random;
public final class ThemeWaveTest {
 static int assertions;
 static void check(boolean b){assertions++;if(!b)throw new AssertionError("Wave geometry check "+assertions);}
 static void near(double actual,double expected){check(Math.abs(actual-expected)<1e-9);}
 public static void main(String[] args){
  check(ThemeWave.DURATION_MS>=650&&ThemeWave.DURATION_MS<=1100);
  near(ThemeWave.radius(0),-.08);near(ThemeWave.radius(1),1.18);
  near(ThemeWave.envelope(0),0);near(ThemeWave.envelope(.5),1);near(ThemeWave.envelope(1),0);
  for(int i=0;i<101;i++){
   double p=i/100.0, q=Math.min(1,p+.01);
   check(ThemeWave.radius(q)>=ThemeWave.radius(p));
   check(ThemeWave.envelope(p)>=0&&ThemeWave.envelope(p)<=1.0000001);
  }
  Random r=new Random(6020);for(int i=0;i<4096;i++){
   double w=1+r.nextInt(4200),h=1+r.nextInt(4200);
   double x=w*r.nextDouble(),y=h*r.nextDouble(),px=w*r.nextDouble(),py=h*r.nextDouble();
   double dist=ThemeWave.distance(w,h,x,y,px,py);
   double n=(r.nextDouble()-.5)*ThemeWave.NOISE_BOUND*2,p=r.nextDouble();
   check(dist>=0&&dist<=1.0000001);
   near(ThemeWave.distance(w,h,x,y,Math.max(x,w-x)==x?0:w,Math.max(y,h-y)==y?0:h),1);
   near(ThemeWave.reveal(0,dist,n),0);near(ThemeWave.reveal(1,dist,n),1);
   near(ThemeWave.displacement(Math.min(w,h),0,0),0);near(ThemeWave.chroma(Math.min(w,h),1,0),0);
   double wave=ThemeWave.reveal(p,dist,n);
   check(wave>=0&&wave<=1);
   check(Math.abs(ThemeWave.displacement(Math.min(w,h),p,dist))<=Math.min(w,h)*.010+1e-9);
   check(ThemeWave.chroma(Math.min(w,h),p,dist)<=Math.min(w,h)*.0022+1e-9);
   check(ThemeWave.fallbackRadius(w,h,x,y,1)>ThemeWave.maxDistance(w,h,x,y));
   if(dist-ThemeWave.radius(p)>.16)near(wave,0);
   if(dist-ThemeWave.radius(p)<-.16)near(wave,1);
  }
  near(ThemeWave.maxDistance(1080,2400,540,1200),Math.hypot(540,1200));
  near(ThemeWave.maxDistance(2400,1080,0,1080),Math.hypot(2400,1080));
  // Equal physical distance, regardless of portrait/landscape axes.
  near(ThemeWave.distance(1080,2400,540,1200,540+200,1200),ThemeWave.distance(1080,2400,540,1200,540,1200+200));
  System.out.println("PASS "+assertions+" theme wave geometry assertions");
 }
}
