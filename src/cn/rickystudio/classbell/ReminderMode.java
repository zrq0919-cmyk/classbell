package cn.rickystudio.classbell;
/** Persistent reminder state; the absolute timetable never changes when pausing. */
final class ReminderMode {
 static final int STOPPED=0,ACTIVE=1,PAUSED=2;
 static int read(boolean enabled,boolean paused){return enabled?ACTIVE:paused?PAUSED:STOPPED;}
 static boolean canNotify(int mode){return mode==ACTIVE;}
 static long remaining(long end,long now){return end<=0?0:Math.max(0,(end-now+999)/1000);}
 static boolean acceptsEvent(int mode,long activeGeneration,long eventGeneration,long scheduled,long expected){return canNotify(mode)&&activeGeneration==eventGeneration&&scheduled>0&&expected==scheduled;}
 static boolean mayRing(int mode,long activeSince,long expected,long edge,long now,long lastRing,boolean ring){return canNotify(mode)&&ring&&expected>0&&expected>=activeSince&&expected==edge&&now>=expected&&now-expected<15000&&lastRing!=expected;}
 static float interpolateAngle(float from,float to,float fraction){float delta=((to-from+540)%360)-180;return from+delta*Math.max(0,Math.min(1,fraction));}
 static long interpolateSeconds(long from,long to,float fraction){return Math.max(0,Math.round(from+(to-from)*(double)Math.max(0,Math.min(1,fraction))));}
 static boolean shouldAnimateReset(boolean enabledBySystem,boolean visible){return enabledBySystem&&visible;}
}
