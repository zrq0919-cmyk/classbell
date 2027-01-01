package cn.rickystudio.classbell;
import java.util.Random;
public final class ThemeWaveTest {
 static int assertions;
 static void check(boolean b){assertions++;if(!b)throw new AssertionError("Wave geometry check "+assertions);}
 static void near(double actual,double expected){check(Math.abs(actual-expected)<1e-9);}
 public static void main(String[] args){
  check(ThemeWave.DURATION_MS==1380);
  check(ThemeWave.radius(ThemeWave.PRELUDE_MAX)<0);
  for(int i=0;i<=100;i++){float start=ThemeWave.PRELUDE_MAX*i/100f;check(Math.abs(Math.round(start*ThemeWave.DURATION_MS)+ThemeWave.remaining(start)-ThemeWave.DURATION_MS)<=1);}
  near(ThemeWave.FIELD_BOUND,.6014874224);near(ThemeWave.NOISE_BOUND,.28570652564);
  near(ThemeWave.envelope(.08),.5);near(ThemeWave.envelope(.16),1);
  near(ThemeWave.envelope(.79),1);near(ThemeWave.envelope(.895),.5);
  near(ThemeWave.displacement(2400,.5,0,0),156);
  near(ThemeWave.chroma(2400,.5,0,0),9.6);
  near(ThemeWave.crest(.5,.08),Math.exp(-1.36));
  check(ThemeWave.displacement(2400,.5,.08,0)<0);
  for(double[] size:new double[][]{{1080,2400},{2400,1080},{1200,1200}}){
   double w=size[0],h=size[1];
   for(double[] origin:new double[][]{{0,0},{w,0},{0,h},{w,h},{w/2,h/2},{w*.8,h*.3}}){
    double x=origin[0],y=origin[1];
    near(ThemeWave.fallbackRadius(w,h,x,y,0),0);
    for(double px:new double[]{0,w})for(double py:new double[]{0,h}){
     double d=ThemeWave.distance(w,h,x,y,px,py);
     near(ThemeWave.reveal(.001,d,-ThemeWave.NOISE_BOUND),0);
     near(ThemeWave.reveal(.999,d,ThemeWave.NOISE_BOUND),1);
     check(ThemeWave.fallbackRadius(w,h,x,y,1)>Math.hypot(px-x,py-y));
    }
    for(double p:new double[]{.25,.5,.75}){
     near(ThemeWave.reveal(p,ThemeWave.radius(p),0),.5);
     check(ThemeWave.displacement(h,p,0,0)>0&&ThemeWave.chroma(h,p,0,0)>0);
    }
   }
  }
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
   double flow=(r.nextDouble()*2-1)*ThemeWave.FIELD_BOUND,detail=(r.nextDouble()*2-1)*ThemeWave.FIELD_BOUND;
   double sdf=dist-ThemeWave.radius(p)+n*ThemeWave.envelope(p);
   near(ThemeWave.displacement(h,0,0,detail),0);near(ThemeWave.chroma(h,1,0,flow),0);
   double wave=ThemeWave.reveal(p,dist,n);
   check(wave>=0&&wave<=1);
   check(Math.abs(ThemeWave.displacement(h,p,sdf,detail))<=h*.065*(1+.8*ThemeWave.FIELD_BOUND)+1e-9);
   check(ThemeWave.chroma(h,p,sdf,flow)<=h*(.004+.006*ThemeWave.FIELD_BOUND)+1e-9);
   check(ThemeWave.fallbackRadius(w,h,x,y,1)>ThemeWave.maxDistance(w,h,x,y));
   double band=ThemeWave.EDGE+ThemeWave.NOISE_BOUND*ThemeWave.envelope(p);
   if(dist-ThemeWave.radius(p)>band)near(wave,0);
   if(dist-ThemeWave.radius(p)<-band)near(wave,1);
  }
  near(ThemeWave.maxDistance(1080,2400,540,1200),Math.hypot(540,1200));
  near(ThemeWave.maxDistance(2400,1080,0,1080),Math.hypot(2400,1080));
  // Equal physical distance, regardless of portrait/landscape axes.
  near(ThemeWave.distance(1080,2400,540,1200,540+200,1200),ThemeWave.distance(1080,2400,540,1200,540,1200+200));
  System.out.println("PASS "+assertions+" theme wave geometry assertions");
 }
}
