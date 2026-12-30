package cn.rickystudio.classbell;
/** A single card turn: accelerate toward the rim, then coast onto the other face. */
final class ChartFlip {
 static final long OUT=300, IN=560, DURATION=OUT+IN;
 static final class Frame {
  final boolean back;final float yaw,scale,edge,shine;
  Frame(boolean b,float y,float s,float e,float sh){back=b;yaw=y;scale=s;edge=e;shine=sh;}
 }
 static Frame at(long elapsed){
  float t=Math.max(0,Math.min(DURATION,elapsed));
  boolean back=t>=OUT;
  float q=back?(t-OUT)/IN:t/OUT;
  float a=back?90f+90f*(1-(float)Math.pow(1-q,2.6)):90f*q*q;
  float intensity=(float)Math.sin(Math.PI*a/180);
  float edge=(float)Math.pow(intensity,9);
  return new Frame(back,back?a-180:a,1+.10f*intensity,edge,.16f*edge);
 }
}
