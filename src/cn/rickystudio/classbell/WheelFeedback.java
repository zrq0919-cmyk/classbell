package cn.rickystudio.classbell;

import java.util.function.IntPredicate;

/** Shared pure time/eligibility rules for the selection detent only. */
final class WheelFeedback {
 static final long CLICK_INTERVAL_MS=42,FADE_MS=200;
 private long lastClick=-1;
 boolean clickDue(long uptime,boolean scroll,boolean changed,boolean enabled){
  if(!scroll||!changed||!enabled||uptime<0)return false;
  if(lastClick>=0&&uptime>=lastClick&&uptime-lastClick<CLICK_INTERVAL_MS)return false;
  lastClick=uptime;return true;
 }
 static float indicatorAlpha(boolean moving,long finished,long now,boolean animate){
  if(moving)return 1;
  if(!animate||finished<0||now<finished)return 0;
  float t=Math.min(1,(now-finished)/(float)FADE_MS);
  return (1-t)*(1-t);
 }
 /** The frequent-segment effect may intentionally be silent on an OEM motor.
  * The platform clock detent is a conventional short tick; only if it is
  * rejected on API34+ try the ordinary discrete segment effect. No override
  * flags or direct vibration, so both requests honor system touch settings. */
 static boolean hapticTick(int api,boolean allowed,boolean changed,int clock,int segment,IntPredicate perform){
  if(!allowed||!changed)return false;
  if(perform.test(clock))return true;
  return api>=34&&perform.test(segment);
 }
 static boolean audioAllowed(boolean viewEnabled,boolean systemEffects,boolean ringerNormal,boolean dndClear,boolean systemAudible){
  return viewEnabled&&systemEffects&&ringerNormal&&dndClear&&systemAudible;
 }
}
