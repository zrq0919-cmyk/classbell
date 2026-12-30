package cn.rickystudio.classbell;
/** Notification close identity is the current phase, not the day or schedule toggle. */
final class CardScope{
 static boolean dailyMatches(long expected,Schedule.State current){return current.showCard()&&expected>0&&current.edge==expected;}
 static boolean probeMatches(long token,long start,int expected,int current){return start>0&&token==start&&expected>=0&&expected<5&&expected==current;}
 static boolean showDaily(long hidden,Schedule.State current){return current.showCard()&&hidden!=current.edge;}
 static boolean showProbe(int hidden,int current){return current>=0&&current<5&&hidden!=current;}
}
