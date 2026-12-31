package cn.rickystudio.classbell;

/** A single pulse for a user route commit, never a gesture-preview frame. */
final class TabFeedback {
 static boolean shouldPulse(int before,int requested,int actual,boolean visible,boolean hapticEnabled){
  return before!=requested&&actual==requested&&visible&&hapticEnabled;
 }
 private TabFeedback(){}
}
