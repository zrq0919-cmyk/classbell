package cn.rickystudio.classbell;

/** Decisions for settings visuals and feedback, independent of system mutation. */
final class SettingsUiFeedback {
 static boolean shouldPulse(boolean before,boolean requested,boolean saved,boolean hapticEnabled){
  return before!=requested&&saved==requested&&hapticEnabled;
 }
 static String notificationLabel(boolean app,boolean live,boolean ring,boolean promoted){
  return app&&live&&ring&&promoted?"已允许":"建议全部开启";
 }
 private SettingsUiFeedback(){}
}
