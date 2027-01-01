package cn.rickystudio.classbell;

/** All dimensions use the same unit, including the font-measured time range. */
final class LessonRowGeometry {
 static boolean stacked(int available,int time,int leading){return available-time<leading;}
 static int ordinalWidth(float textSize,float twoDigits,float actual){
  return (int)Math.ceil(Math.max(textSize*1.3f,Math.max(twoDigits,actual)+textSize*.12f));
 }
 static float ordinalScale(int cjkHeight,int digitHeight){
  return cjkHeight>0&&digitHeight>0?Math.min(1.5f,Math.max(.75f,(float)cjkHeight/digitHeight)):1f;
 }
 static float ordinalOffset(int cjkTop,int cjkBottom,int digitTop,int digitBottom,float scale){
  return ((cjkTop+cjkBottom)-(digitTop+digitBottom)*scale)/2f;
 }
 private LessonRowGeometry(){}
}
