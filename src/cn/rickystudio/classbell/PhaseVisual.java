package cn.rickystudio.classbell;
/** Native system-notification icon semantics only. ColorOS may render a monochrome tint. */
final class PhaseVisual {
 static final int BELL=0,BOOK=1,COFFEE=2,SUN=3,MOON=4;
 static int kind(Schedule.State state){
  if(state.phase==Schedule.BEFORE||state.phase==Schedule.IN)return BOOK;
  if(state.phase==Schedule.BREAK){
   if("午间休息".equals(state.restLabel))return SUN;
   if("晚间休息".equals(state.restLabel))return MOON;
   return COFFEE;
  }
  return BELL;
 }
 static int color(Schedule.State state){
  switch(kind(state)){
   case BOOK:return 0xfff28b8a;
   case COFFEE:return 0xff91d8a5;
   case SUN:return 0xfff7c95d;
   case MOON:return 0xff6ea8f5;
   default:return 0; // Native default accent (no custom colorized card).
  }
 }
}
