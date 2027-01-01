package cn.rickystudio.classbell;

/** A single accepted tap or changed drag release, never a preview frame. */
final class TabFeedback {
 static boolean accepted(int before,int requested,boolean drag,boolean viewEnabled,boolean systemEnabled){
  return viewEnabled&&systemEnabled&&requested>=0&&(!drag||before!=requested);
 }
 private TabFeedback(){}
}
