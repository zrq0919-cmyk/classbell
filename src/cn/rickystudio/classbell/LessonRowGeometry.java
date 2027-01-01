package cn.rickystudio.classbell;

/** All dimensions use the same unit, including the font-measured time range. */
final class LessonRowGeometry {
 static boolean stacked(int available,int time,int leading){return available-time<leading;}
 // Schedule supports 1–24 classes. Chinese ordinals share the same native glyph family.
 static String ordinal(int n){
  if(n<1||n>99)return "第"+n+"节";
  String digits="零一二三四五六七八九";
  String value=n<10?digits.substring(n,n+1):(n<20?"":digits.substring(n/10,n/10+1))+"十"+(n%10==0?"":digits.substring(n%10,n%10+1));
  return "第"+value+"节";
 }
 private LessonRowGeometry(){}
}
