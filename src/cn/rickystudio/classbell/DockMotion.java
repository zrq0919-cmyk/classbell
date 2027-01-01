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
 // Cross-shell cursor carries its current pose across the transparent gap.
 static final class Cursor {
  final float x,y,w,h;
  Cursor(float x,float y,float w,float h){this.x=x;this.y=y;this.w=w;this.h=h;}
  Cursor toward(Cursor next,float fraction,float hop){
   float t=spring(fraction),shape=Math.max(0,Math.min(1,t));
   float lift=(float)Math.sin(Math.PI*shape)*hop;
   return new Cursor(x+(next.x-x)*t,y+(next.y-y)*shape-lift,w+(next.w-w)*shape,h+(next.h-h)*shape);
  }
 }
 /** The newest tap owns the fade midpoint and cannot be overtaken by an old completion. */
 static final class Route {
  private int generation; int target;
  Route(int page){target=page;}
  int request(int page){target=page;return ++generation;}
  boolean accepts(int token,int page){return generation==token&&target==page;}
 }
}
