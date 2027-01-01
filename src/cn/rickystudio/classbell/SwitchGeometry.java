package cn.rickystudio.classbell;
/** Compact visible track, larger touch area, and a single selected preference. */
final class SwitchGeometry {
 static final int TRACK_W=52,TRACK_H=27,THUMB_W=31,THUMB_H=23,INSET=2,TRAVEL=TRACK_W-THUMB_W-2*INSET;
 static boolean nextPriority(boolean current,boolean candidate,boolean checked){return checked?candidate:current;}
 static float impact(float start,float end,float left,float width){
  return end>start?left+width-2:left+2;
 }
 private SwitchGeometry(){}
}
