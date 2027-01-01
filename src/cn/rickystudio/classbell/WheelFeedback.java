package cn.rickystudio.classbell;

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
 static boolean audioAllowed(boolean viewEnabled,boolean systemEffects,boolean ringerNormal,boolean dndClear,boolean systemAudible){
  return viewEnabled&&systemEffects&&ringerNormal&&dndClear&&systemAudible;
 }
}
