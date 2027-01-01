package cn.rickystudio.classbell;
/** Timing fitted to user's 60fps ColorOS Clock reference: physical press and brief fade-through. */
final class DockMotion {
 static final int PRESS_MS=80,RELEASE_MS=220,TRAVEL_MS=285,OUT_MS=0,IN_MS=140;
 static final float ENTER_ALPHA=.45f;
 static final float PRESS_SCALE=.95f,SHELL_PRESS_X=.935f,SHELL_PRESS_Y=.90f;
 static final int SHELL_RELEASE_MS=240;
 static float spring(float t){if(t<=0)return 0;if(t>=1)return 1;double z=.78,k=Math.sqrt(1-z*z),x=t*9.2;return (float)(1-Math.exp(-z*x)*(Math.cos(k*x)+z/k*Math.sin(k*x)));}
 static float release(float t){if(t<=0)return 0;if(t>=1)return 1;float x=t-1;return x*x*((1.55f+1)*x+1.55f)+1;}
 static float shellRelease(float t){if(t<=0)return 0;if(t>=1)return 1;float x=t-1;return x*x*(4.2f*x+3.2f)+1;}
 static int hit(float x,int width,int count){if(width<=0)return 0;return Math.max(0,Math.min(count-1,(int)Math.floor(x/width*count)));}
 static float drag(float requested,float max,float limit){float clamped=Math.max(0,Math.min(requested,max));float over=requested-clamped;if(limit<=0)return clamped;return clamped+(float)(Math.signum(over)*limit*(1-1/(Math.abs(over)*.55/limit+1)));}
 static boolean enabled(boolean systemAnimations,boolean visible){return systemAnimations&&visible;}
 // Whole-shell feedback from the accepted 0.5.5 interaction. The native
 // glass and its labels share these transforms; there is no second animator.
 // A brief DOWN/UP still finishes a visible 45ms downstroke before rebound.
 static final class ShellFeedback {
  float x=1,y=1,fromX=1,fromY=1;double elapsed,duration;
  int phase;boolean held;
  boolean busy(){return phase!=0;}
  boolean animating(){return phase==1||phase==3;}
  void reset(){x=y=fromX=fromY=1;elapsed=duration=0;phase=0;held=false;}
  void begin(int next,double seconds){fromX=x;fromY=y;elapsed=0;duration=seconds;phase=next;}
  void press(){held=true;begin(1,PRESS_MS/1000.0);}
  void release(){
   if(!held)return;held=false;
   if(phase==1)begin(1,.045);else if(phase==2)begin(3,SHELL_RELEASE_MS/1000.0);
  }
  void step(double dt){
   while(dt>0&&animating()){
    double take=Math.min(dt,duration-elapsed);elapsed+=take;dt-=take;
    float t=(float)Math.min(1,elapsed/duration);
    if(phase==1){float ease=1-(1-t)*(1-t);x=fromX+(SHELL_PRESS_X-fromX)*ease;y=fromY+(SHELL_PRESS_Y-fromY)*ease;}
    else{float ease=shellRelease(t);x=fromX+(1-fromX)*ease;y=fromY+(1-fromY)*ease;}
    if(elapsed+1e-8<duration)break;
    if(phase==1){x=SHELL_PRESS_X;y=SHELL_PRESS_Y;if(held)phase=2;else begin(3,SHELL_RELEASE_MS/1000.0);}
    else reset();
   }
  }
 }
 // Cross-shell cursor carries its current pose across the transparent gap.
 static final class Cursor {
  final float x,y,w,h;
  Cursor(float x,float y,float w,float h){this.x=x;this.y=y;this.w=w;this.h=h;}

 }
 /** The newest tap owns the fade midpoint and cannot be overtaken by an old completion. */
 static final class Route {
  private int generation; int target;
  Route(int page){target=page;}
  int request(int page){target=page;return ++generation;}
  boolean accepts(int token,int page){return generation==token&&target==page;}
 }
}
