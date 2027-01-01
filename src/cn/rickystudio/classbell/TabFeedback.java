package cn.rickystudio.classbell;

/** A single actual drag crossing, never direct taps or release/cancel. */
final class TabFeedback {
 static boolean accepted(int before,int requested,boolean drag,boolean viewEnabled,boolean systemEnabled){
  return viewEnabled&&systemEnabled&&drag&&before>=0&&requested>=0&&before!=requested;
 }
 private TabFeedback(){}
}
