package cn.rickystudio.classbell;
/** Pure geometry and selection rules of the bounded one-column picker. */
final class WheelMath {
 static final double ANGLE_STEP=.31,MAX_VISIBLE=3.50;
 static final double MAX_FLING_ROWS=13,MAX_VELOCITY=36;
 private WheelMath(){}
 static double clamp(double value,double min,double max){return Math.max(min,Math.min(max,value));}
 static double position(double value,int size){return size<=0?0:clamp(Double.isFinite(value)?value:0,0,size-1);}
 static int index(double position,int size){return size<=0?-1:(int)Math.round(position(position,size));}
 static double drag(double position,double deltaPixels,double row,int size){return position(position-deltaPixels/Math.max(1,row),size);}
 /** Visual y offset on a cylinder. Center spacing equals one physical row. */
 static double projection(double offset,double row){return Math.sin(clamp(offset,-MAX_VISIBLE,MAX_VISIBLE)*ANGLE_STEP)*Math.max(1,row)/Math.sin(ANGLE_STEP);}
 static double inverseProjection(double pixels,double row){
  return clamp(Math.asin(clamp(pixels*Math.sin(ANGLE_STEP)/Math.max(1,row),-1,1))/ANGLE_STEP,-MAX_VISIBLE,MAX_VISIBLE);
 }
 /** Ruler agrees with every projected text row. Beyond the last visible text
  * row only faint decorative graduations continue to the viewport edge. */
 static double rulerProjection(double offset,double row){
  double d=Math.abs(offset),sign=Math.signum(offset);
  if(d<=MAX_VISIBLE)return projection(offset,row);
  double edge=projection(MAX_VISIBLE,row),slope=Math.max(1,row)*Math.cos(MAX_VISIBLE*ANGLE_STEP)*ANGLE_STEP/Math.sin(ANGLE_STEP);
  return sign*(edge+(d-MAX_VISIBLE)*slope);
 }
 static double rulerExtent(double halfHeight,double row){
  double edge=projection(MAX_VISIBLE,row),slope=Math.max(1,row)*Math.cos(MAX_VISIBLE*ANGLE_STEP)*ANGLE_STEP/Math.sin(ANGLE_STEP);
  return Math.max(MAX_VISIBLE,MAX_VISIBLE+Math.max(0,halfHeight-edge)/slope)+.25;
 }
 static double rulerAlpha(double offset,boolean major){
  // Follow text's cylindrical fade; minor marks never dominate the labels.
  double d=Math.abs(offset),fade=d<=MAX_VISIBLE?alpha(d):Math.max(.12,alpha(MAX_VISIBLE)-.10*(d-MAX_VISIBLE));
  return fade*(major?.95:.64);
 }
 static float rulerWidth(float content,float widestLabel,float density){
  float gap=(content-Math.min(Math.max(0,widestLabel),Math.max(0,content-16*density)))*.5f;
  return Math.max(0,Math.min(13*density,gap-2.9f*density));
 }
 static double scale(double offset){return .70+.30*Math.cos(clamp(Math.abs(offset),0,MAX_VISIBLE)*ANGLE_STEP);}
 static double alpha(double offset){double d=Math.abs(offset);return clamp(1-.22*d,.22,1);}
 static int tap(double position,double pixels,double row,int size){return index(position+inverseProjection(pixels,row),size);}
 /** Short amortized inertia; not a long uncontrolled fling through large directories. */
 static int fling(double position,double pixelsPerSecond,double row,int size){
  double velocity=clamp(-pixelsPerSecond/Math.max(1,row),-MAX_VELOCITY,MAX_VELOCITY);
  double far=Math.abs(velocity)<1.2?0:clamp(velocity*.23,-MAX_FLING_ROWS,MAX_FLING_ROWS);
  return index(position+far,size);
 }
 static int duration(double from,int to){return (int)clamp(155+Math.sqrt(Math.abs(to-from))*85,155,480);}
 /** Adaptive row height maintains at least one readable center row in small sheets. */
 static float rowHeight(float requestedText,float density,int actualHeight){
  return Math.max(1,Math.min(Math.max(42*density,requestedText*1.65f),Math.max(1,actualHeight)));
 }
 static float textHeight(float requested,float row){return Math.max(1,Math.min(requested,row*.70f));}
}
