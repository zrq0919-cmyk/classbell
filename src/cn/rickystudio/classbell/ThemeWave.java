package cn.rickystudio.classbell;
/** Host-testable geometry for the single GPU theme transition; no Android or renderer dependencies. */
final class ThemeWave {
 static final double START_RADIUS=-0.08, END_RADIUS=1.18, EDGE=0.010;
 static final double NOISE_BOUND=(0.052+0.021+0.009+0.0035)/2;
 static final int DURATION_MS=860;
 private ThemeWave(){}
 static double clamp(double x,double a,double b){return Math.max(a,Math.min(x,b));}
 static double ease(double x){double t=clamp(x,0,1);return t*t*(3-2*t);}
 static double envelope(double p){double t=ease(p);return 4*t*(1-t);}
 static double radius(double p){return START_RADIUS+(END_RADIUS-START_RADIUS)*ease(p);}
 static double maxDistance(double width,double height,double x,double y){
  x=clamp(x,0,width);y=clamp(y,0,height);
  return Math.max(1,Math.hypot(Math.max(x,width-x),Math.max(y,height-y)));
 }
 static double distance(double width,double height,double x,double y,double px,double py){
  x=clamp(x,0,width);y=clamp(y,0,height);return Math.hypot(px-x,py-y)/maxDistance(width,height,x,y);
 }
 /** Signed noise is bounded; exact endpoints are independent of this perturbation. */
 static double reveal(double p,double d,double noise){
  if(p<=0)return 0;if(p>=1)return 1;
  double sdf=d-radius(p)+clamp(noise,-NOISE_BOUND,NOISE_BOUND)*envelope(p);
  return 1-ease((sdf+EDGE)/(EDGE*2));
 }
 static double crest(double p,double sdf){return Math.exp(-Math.abs(sdf)*63)*envelope(p);}
 static double displacement(double shortSide,double p,double sdf){return shortSide*.010*crest(p,sdf)*Math.cos(sdf*115);}
 static double chroma(double shortSide,double p,double sdf){return shortSide*.0022*crest(p,sdf);}
 /** Fallback: same circular physical-pixel radius, with a soft edge and no native shader. */
 static double fallbackRadius(double width,double height,double x,double y,double p){return Math.max(0,radius(p))*maxDistance(width,height,x,y);}
}
