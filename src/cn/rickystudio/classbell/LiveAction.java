package cn.rickystudio.classbell;
/** A card action must belong to the active session and currently visible phase. */
final class LiveAction {
 static boolean accepts(int mode,long generation,long actionGeneration,long expected,Schedule.State current){return ReminderMode.canNotify(mode)&&generation==actionGeneration&&CardScope.dailyMatches(expected,current);}
}
