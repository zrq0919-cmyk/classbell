package cn.rickystudio.classbell;
/** Testable routing/policy for a short real course bell. Never sets system volume. */
final class BellPlayback {
 static int volume(String tone,int stored){if(tone==null||tone.isEmpty())return 0;return stored<=0?70:Math.min(stored,100);}
 static boolean audible(boolean normalRinger,boolean systemNotificationAudible,boolean interruptionAllows,String tone,int stored){return normalRinger&&systemNotificationAudible&&interruptionAllows&&volume(tone,stored)>0;}
 interface Backend{boolean ringtone();void stopRingtone();boolean media();}
 static boolean play(Backend backend,boolean ringtoneSupportsVolume){
  if(ringtoneSupportsVolume){try{if(backend.ringtone())return true;}catch(RuntimeException ignored){}backend.stopRingtone();}
  return backend.media();
 }
}
