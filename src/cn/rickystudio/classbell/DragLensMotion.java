package cn.rickystudio.classbell;
/** GPL-3.0 port of prism_ui navigation_dock.dart c661c804:
 * _Spring, _DockLayout.lensRect, _press/_slide/_release/_dropLift/_wobble.
 * Flutter's analytic SpringSimulation units (destination cells and seconds). */
final class DragLensMotion {
 // Retain the approved ClassBell 0.5.5 travel damping (.78), with the lifted source spring period.
 static final double LIFT_K=stiffness(.250),LIFT_Z=1,TRAVEL_K=stiffness(.400),TRAVEL_Z=.78,FOLLOW_K=1024,FOLLOW_Z=.9,JELLY_K=100,JELLY_Z=.4,PRESS_K=311,PRESS_Z=.593;
 static final double LIFT_SNAP=.975,LIFT_RELEASE=.04,OVERDRAG=.35,FLING=.100,JELLY_REST=.003;
 static final float ACTIVE=1f/255f;
 static double stiffness(double duration){return 4*Math.PI*Math.PI/(duration*duration);}
 static double clamp(double x,double lo,double hi){return Math.max(lo,Math.min(hi,x));}
 static double rubber(double x){return Math.copySign(OVERDRAG*(1-1/(Math.abs(x)*.55/OVERDRAG+1)),x);}
 static double position(double x,int last){return x<0?rubber(x):x>last?last+rubber(x-last):x;}
 static int nearest(double x,int last){return (int)clamp(Math.round(x),0,last);}
 static int fling(double target,double velocity,int pressed,int last){
  return (int)clamp(clamp(Math.round(target+velocity*FLING),pressed-1,pressed+1),0,last);
 }
 static final class Spring {
  double value,target,velocity,k,z;final double rest;
  Spring(){this(.001);}Spring(double rest){this.rest=rest;}
  void jump(double x){value=target=x;velocity=0;}
  void aim(double x,double stiffness,double damping){target=x;k=stiffness;z=damping;}
  boolean moving(){return Math.abs(value-target)>rest||Math.abs(velocity)>rest*Math.sqrt(k);}
  double acceleration(){return -k*(value-target)-2*z*Math.sqrt(k)*velocity;}
  void step(double dt){
   if(!moving()||k<=0){jump(target);return;}
   double x=value-target,v=velocity,w=Math.sqrt(k),a=z*w,e=Math.exp(-a*dt);
   double y,dy;
   if(Math.abs(z-1)<1e-7){double b=v+w*x;y=(x+b*dt)*e;dy=(b-w*(x+b*dt))*e;}
   else{double b=w*Math.sqrt(1-z*z),q=(v+a*x)/b,co=Math.cos(b*dt),si=Math.sin(b*dt);
    y=e*(x*co+q*si);dy=e*(-a*(x*co+q*si)+b*(-x*si+q*co));}
   value=target+y;velocity=dy;
   if(!moving())jump(target);
  }
 }
 final Spring position=new Spring(),lift=new Spring(),jelly=new Spring(JELLY_REST),swell=new Spring();
 boolean held,dropping;
 void jump(int at){held=dropping=false;position.jump(at);lift.jump(0);jelly.jump(0);swell.jump(0);}
 void press(int at){held=true;dropping=false;lift.aim(1,LIFT_K,LIFT_Z);swell.aim(1,PRESS_K,PRESS_Z);position.aim(at,TRAVEL_K,TRAVEL_Z);}
 void slide(double at){position.aim(at,FOLLOW_K,FOLLOW_Z);}
 void travel(int at){position.aim(at,TRAVEL_K,TRAVEL_Z);}
 void release(int at){held=false;dropping=true;swell.aim(0,PRESS_K,PRESS_Z);travel(at);settleLift();}
 void settleLift(){if(dropping&&!held&&lift.value>=LIFT_SNAP&&Math.abs(position.target-position.value)<=LIFT_RELEASE){dropping=false;lift.aim(0,LIFT_K,LIFT_Z);}}
 void step(double dt){
  position.step(dt);lift.step(dt);swell.step(dt);
  double v=position.velocity,braking=Math.max(0,-position.acceleration()*Math.signum(v));
  double stretch=.2*Math.tanh(Math.abs(v)/3)-.15*Math.tanh(braking/25);
  if(Math.abs(stretch)<JELLY_REST&&!position.moving())stretch=0;
  jelly.aim(stretch,JELLY_K,JELLY_Z);jelly.step(dt);settleLift();
 }
 // Shared physical spring for a cursor travelling in global split-dock coordinates.
 // Distances are in the original cell units, not pixels or frame count.
 static final class Cross {
  final DragLensMotion motion=new DragLensMotion();
  final DockMotion.Cursor from,to;final float density,hop;
  final double units;boolean waitingForLift;
  DockMotion.Cursor pose;
  Cross(DockMotion.Cursor from,DockMotion.Cursor to,float pitch,float density,float initialLift,double initialJelly,float velocity){
   this.from=from;this.to=to;this.density=density;hop=2*density;pose=from;
   units=Math.max(1,Math.abs(to.x-from.x)/Math.max(1,pitch));
   // A fresh cursor lifts before crossing the narrow gap next to the timer.
   // Interrupted/reversed motion keeps its existing velocity and lift.
   waitingForLift=initialLift<.45f&&Math.abs(velocity)<.1f;
   motion.position.jump(0);motion.position.aim(waitingForLift?0:units,TRAVEL_K,TRAVEL_Z);
   motion.position.velocity=Math.abs(to.x-from.x)>.1?velocity*units/(to.x-from.x):0;
   motion.lift.jump(initialLift);motion.lift.aim(1,LIFT_K,LIFT_Z);
   motion.jelly.jump(initialJelly);motion.swell.jump(0);motion.dropping=true;
  }
  void step(double dt){
   if(waitingForLift&&motion.amount()>=.45f){waitingForLift=false;motion.position.aim(units,TRAVEL_K,TRAVEL_Z);}
   motion.step(dt);double t=motion.position.value/units,shape=clamp(t,0,1);
   pose=new DockMotion.Cursor((float)(from.x+(to.x-from.x)*t),
    (float)(from.y+(to.y-from.y)*shape-hop*Math.sin(Math.PI*shape)),
    (float)(from.w+(to.w-from.w)*shape),(float)(from.h+(to.h-from.h)*shape));
  }
  float amount(){return motion.amount();}
  float sx(){return motion.sx(Math.max(1,pose.w),density);}
  float sy(){return motion.sy(Math.max(1,pose.h),density);}
  float velocity(){return (float)(motion.position.velocity*(to.x-from.x)/units);}
  double jelly(){return motion.jelly.value;}
  boolean active(){return motion.moving();}
 }
 boolean moving(){return position.moving()||lift.moving()||jelly.moving()||swell.moving()||dropping;}
 float shellScale(float width,float density){return (float)(1+swell.value*Math.min(.25,16*50.0/62*density/Math.max(width,1)));}
 float amount(){return (float)clamp(lift.value,0,1);}
 // Preserve ClassBell's 50dp outer geometry, while scaling the source's
 // 16dp lifted growth from its 62dp dock. Width/height stretch are exact.
 float sx(float w,float density){return (float)((w+16*50.0/62*amount()*density)/Math.max(w,1)*(1+jelly.value));}
 float sy(float h,float density){return (float)((h+16*50.0/62*amount()*density)/Math.max(h,1)*(1-1.4*jelly.value));}
}
