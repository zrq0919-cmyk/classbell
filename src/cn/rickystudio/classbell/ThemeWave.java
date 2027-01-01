package cn.rickystudio.classbell;

/** Pixel geometry shared by the circular fallback and the host checks for theme_wave.agsl. */
final class ThemeWave {
 static final int DURATION_MS=1380;
 static final float PRELUDE_MAX=.10f;
 static int remaining(float start){return Math.max(1,Math.round(DURATION_MS*(1-Math.max(0,Math.min(PRELUDE_MAX,start)))));}
 static final double START_RADIUS=-.08, END_RADIUS=1.18, EDGE=.013;
 // Five rotated octaves of signed value noise. The detail field is warped, not amplified.
 static final double FIELD_BOUND=.5*.58*(1-Math.pow(.54,5))/(1-.54);
 static final double NOISE_BOUND=(.35+.125)*FIELD_BOUND;
 private ThemeWave(){}
 static double clamp(double x,double a,double b){return Math.max(a,Math.min(x,b));}
 static double ease(double x){double t=clamp(x,0,1);return t*t*(3-2*t);}
 static double envelope(double p){return ease(p/.16)*(1-ease((p-.79)/.21));}
 static double radius(double p){return START_RADIUS+(END_RADIUS-START_RADIUS)*ease(p);}
 static double maxDistance(double width,double height,double x,double y){
  x=clamp(x,0,width);y=clamp(y,0,height);
  return Math.max(1,Math.hypot(Math.max(x,width-x),Math.max(y,height-y)));
 }
 static double distance(double width,double height,double x,double y,double px,double py){
  x=clamp(x,0,width);y=clamp(y,0,height);return Math.hypot(px-x,py-y)/maxDistance(width,height,x,y);
 }
 static double reveal(double p,double d,double noise){
  if(p<=0)return 0;if(p>=1)return 1;
  double sdf=d-radius(p)+clamp(noise,-NOISE_BOUND,NOISE_BOUND)*envelope(p);
  return 1-ease((sdf+EDGE)/(EDGE*2));
 }
 static double crest(double p,double sdf){return Math.exp(-Math.abs(sdf)*17)*envelope(p);}
 static double displacement(double height,double p,double sdf,double detail){
  return height*.065*crest(p,sdf)*(1+detail*.8)*Math.cos(sdf*33);
 }
 static double chroma(double height,double p,double sdf,double flow){
  return height*(.004+.006*Math.abs(flow))*crest(p,sdf);
 }
 static double fallbackRadius(double width,double height,double x,double y,double p){
  return Math.max(0,radius(p))*maxDistance(width,height,x,y);
 }
}
