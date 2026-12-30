package cn.rickystudio.classbell;
/** True timer alarm policy, independent of the notification/ringtone volume stream.
 * Uses only system-authorized alarm volume and interruption policy.
 */
final class AlarmAudioPolicy {
 // Android NotificationManager interruption filter constants; kept pure for host tests.
 static final int ALL=1,PRIORITY=2,NONE=3,ALARMS=4,UNKNOWN=0;
 static boolean interruptions(int filter,boolean priorityAllowsAlarms){
  return filter==ALL||filter==ALARMS||(filter==PRIORITY&&priorityAllowsAlarms);
 }
 static boolean audible(boolean notificationsAllowed,boolean channelAllowed,int alarmVolume,boolean alarmMuted,
                        int interruptionFilter,boolean priorityAllowsAlarms,String tone,int legacyVolume){
  return notificationsAllowed&&channelAllowed&&alarmVolume>0&&!alarmMuted
      &&interruptions(interruptionFilter,priorityAllowsAlarms)&&BellPlayback.volume(tone,legacyVolume)>0;
 }
 static boolean vibration(boolean quietRinger,boolean notificationsAllowed,boolean channelAllowed,int filter,boolean priorityAllowsAlarms,int strength){
  return !quietRinger&&notificationsAllowed&&channelAllowed&&interruptions(filter,priorityAllowsAlarms)&&strength>0;
 }
}
