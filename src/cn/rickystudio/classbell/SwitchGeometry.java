package cn.rickystudio.classbell;
/** Geometry/motion port: chen08209/prism_ui (GPL-3.0), c661c8040033daac613f12e8bedae0f4d061e69f, lib/switch.dart lines 28-65,116-184. */
final class SwitchGeometry {
 static final int TRACK_W=52,TRACK_H=32,THUMB_W=24,THUMB_H=24,INSET=4,TRAVEL=TRACK_W-TRACK_H;
 static final int SELECTOR_MS=100;
 static final int TOGGLE_MS=220,PRESS_MS=100,TAP_LIFT_MS=120,MOTION_MS=Math.max(TOGGLE_MS,TAP_LIFT_MS+PRESS_MS);
 static boolean nextPriority(boolean current,boolean candidate,boolean checked){return checked?candidate:current;}
 static float impact(float start,float end,float left,float width){return end>start?left+width-2:left+2;}
 static float clamp(float t){return Math.max(0,Math.min(1,t));}
 static float lerp(float a,float b,float t){return a+(b-a)*t;}
 static float stretch(float t){return (float)Math.sin(Math.PI*clamp(t));}
 static float thumbWidth(float position,float lift){float s=stretch(position);return lerp(lerp(24,34,s),40+10*s,lift);}
 static float thumbHeight(float position,float lift){float s=stretch(position);return lerp(lerp(24,22,s),40-2*s,lift);}
 // Flutter Curves.easeOutBack and easeOutCubic use cubic Beziers, not linear overshoot.
 static float cubic(float t,float x1,float y1,float x2,float y2){
  float lo=0,hi=1;for(int i=0;i<12;i++){float u=(lo+hi)/2,v=1-u;float x=3*v*v*u*x1+3*v*u*u*x2+u*u*u;if(x<t)lo=u;else hi=u;}
  float u=(lo+hi)/2,v=1-u;return t<=0?0:t>=1?1:3*v*v*u*y1+3*v*u*u*y2+u*u*u;
 }
 static float travel(float t){return cubic(clamp(t),.175f,.885f,.32f,1.275f);}
 static float press(float t){return cubic(clamp(t),.215f,.61f,.355f,1f);}
 static float lift(float t){return stretch(t);}
 static float selectorPosition(float from,float target,float min,float max,float time){return Math.max(min,Math.min(max,lerp(from,target,travel(time))));}
 static float selectorScale(float from,float amount,float time){return lerp(from,1,clamp(time))+amount*stretch(time);}
 static boolean optical(boolean animations,float lift){return animations&&lift>1f/255f;}
 private SwitchGeometry(){}
}
