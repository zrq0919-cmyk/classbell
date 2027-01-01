package cn.rickystudio.classbell;

/** All dimensions use the same unit, including the font-measured time range. */
final class LessonRowGeometry {
 static boolean stacked(int available,int time,int leading){return available-time<leading;}
 static int ordinalWidth(float textSize,float twoDigits,float actual){
  return (int)Math.ceil(Math.max(textSize*1.3f,Math.max(twoDigits,actual)+textSize*.12f));
 }
 static float ordinalOffset(int cjkTop,int cjkBottom,int digitTop,int digitBottom){
  return ((cjkTop+cjkBottom)-(digitTop+digitBottom))/2f;
 }
 private LessonRowGeometry(){}
}
