package cn.rickystudio.classbell;

/** All dimensions use the same unit, including the font-measured time range. */
final class LessonRowGeometry {
 static boolean stacked(int available,int time,int leading){return available-time<leading;}
 private LessonRowGeometry(){}
}
