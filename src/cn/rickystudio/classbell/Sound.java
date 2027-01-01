package cn.rickystudio.classbell;
import android.app.*;
import android.content.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;

/** Real short timer alarms use Android's alarm stream; never change system volume or bypass policy. */
final class Sound {
 static final long duration=2400,PREPARE_TIMEOUT=1200;
 static long playbackGeneration,previewUntil;
 static SharedPreferences p(Context c){return c.getSharedPreferences("daily",0);}
 static void stop(){++playbackGeneration;AlarmToneService.cancelActive();}
 static void cancelReminder(Context c){stop();try{Vibrator vib=c.getSystemService(Vibrator.class);if(vib!=null)vib.cancel();}catch(RuntimeException ignored){}previewUntil=0;}
 static void migrate(Context c){
  SharedPreferences pref=p(c);if(pref.contains(BellTone.START)&&pref.contains(BellTone.END))return;
  // Preserve established selected/default notification URI, including an explicit empty value.
  String legacy=pref.getString(BellTone.LEGACY,null),fallback=Settings.System.DEFAULT_NOTIFICATION_URI.toString();SharedPreferences.Editor edit=pref.edit();
  if(!pref.contains(BellTone.START))edit.putString(BellTone.START,BellTone.resolve(null,legacy,fallback));
  if(!pref.contains(BellTone.END))edit.putString(BellTone.END,BellTone.resolve(null,legacy,fallback));edit.apply();
 }
 static String tone(Context c,boolean entering){migrate(c);return BellTone.resolve(p(c).getString(BellTone.key(entering),null),p(c).getString(BellTone.LEGACY,null),Settings.System.DEFAULT_NOTIFICATION_URI.toString());}
 static void saveTone(Context c,boolean entering,String tone){migrate(c);p(c).edit().putString(BellTone.key(entering),tone).apply();}
 static String title(Context c,boolean entering){return title(c,tone(c,entering));}
 static String title(Context c,String s){
  if(s.isEmpty())return "关闭";
  Ringtone r=null;
  try{r=RingtoneManager.getRingtone(c,Uri.parse(s));return r==null?"默认铃声":r.getTitle(c);}
  catch(RuntimeException ex){return "系统铃声";}
  finally{if(r!=null)try{r.stop();}catch(RuntimeException ignored){}}
 }
 static AudioAttributes alarmAttributes(){return new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();}
 static boolean priorityAllowsAlarms(NotificationManager manager,int filter){
  if(manager==null||filter!=NotificationManager.INTERRUPTION_FILTER_PRIORITY)return false;
  try{NotificationManager.Policy policy=Build.VERSION.SDK_INT>=30?manager.getConsolidatedNotificationPolicy():manager.getNotificationPolicy();
   return policy!=null&&(policy.priorityCategories&NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS)!=0;
  }catch(RuntimeException|LinkageError ignored){return false;}
 }
 static final class Gate {
  final int filter,volume,mode;final boolean priority,muted,notifications,channel;
  Gate(Context c,boolean preview){
   AudioManager am=c.getSystemService(AudioManager.class);NotificationManager nm=c.getSystemService(NotificationManager.class);
   volume=am==null?0:am.getStreamVolume(AudioManager.STREAM_ALARM);
   muted=am==null||am.isStreamMute(AudioManager.STREAM_ALARM);
   mode=am==null?AudioManager.RINGER_MODE_SILENT:am.getRingerMode();
   filter=nm==null?NotificationManager.INTERRUPTION_FILTER_UNKNOWN:nm.getCurrentInterruptionFilter();
   priority=priorityAllowsAlarms(nm,filter);
   notifications=preview||nm!=null&&nm.areNotificationsEnabled();
   NotificationChannel ch=nm==null?null:nm.getNotificationChannel(Daily.RING);
   channel=preview||ch!=null&&ch.getImportance()!=NotificationManager.IMPORTANCE_NONE;
  }
  boolean audible(String uri,int stored){return AlarmAudioPolicy.audible(notifications,channel,volume,muted,filter,priority,uri,stored);}
  void log(String tone,int stored){android.util.Log.i("ClassBellAudio","gate notifications="+notifications+" channel="+channel+" alarmVolume="+volume+" alarmMuted="+muted+" dnd="+filter+" priorityAlarm="+priority+" ringerMode="+mode+" toneEnabled="+(tone!=null&&!tone.isEmpty())+" appVolume="+BellPlayback.volume(tone,stored));}
 }
 static void play(Context c,boolean preview,boolean entering){
  TonePreview.stopActive();stop();final long token=playbackGeneration;
  try{
   Gate gate=new Gate(c,preview);String uri=tone(c,entering);int stored=p(c).getInt("volume",70);gate.log(uri,stored);
   if(gate.audible(uri,stored)){
    Intent service=new Intent(c,AlarmToneService.class).putExtra("generation",token).putExtra("dailyGeneration",Daily.generation(c))
      .putExtra("entering",entering).putExtra("preview",preview);
    // Exact alarm is user-requested. API35+ background focus requires foreground playback.
    try{c.startForegroundService(service);}catch(RuntimeException|LinkageError ex){android.util.Log.w("ClassBellAudio","foreground start refused "+ex.getClass().getSimpleName());}
   }
   int strength=p(c).getInt("vibration",2);
   if(AlarmAudioPolicy.vibration(gate.mode==AudioManager.RINGER_MODE_SILENT,gate.notifications,gate.channel,gate.filter,gate.priority,strength))vibrate(c,strength,false);
  }catch(RuntimeException|LinkageError ex){android.util.Log.w("ClassBellAudio","gate unavailable "+ex.getClass().getSimpleName());}
 }
 static void previewVibration(Context c,int level){
  if(level==0){
   if(android.os.SystemClock.elapsedRealtime()<previewUntil){Vibrator vib=c.getSystemService(Vibrator.class);if(vib!=null)try{vib.cancel();}catch(RuntimeException ignored){}}
   previewUntil=0;return;
  }
  AudioManager am=c.getSystemService(AudioManager.class);
  if(am==null||am.getRingerMode()==AudioManager.RINGER_MODE_SILENT||Cue.nm(c).getCurrentInterruptionFilter()!=NotificationManager.INTERRUPTION_FILTER_ALL
   ||Settings.System.getInt(c.getContentResolver(),Settings.System.HAPTIC_FEEDBACK_ENABLED,1)==0)return;
  vibrate(c,level,true);
 }
 static void vibrate(Context c,int level,boolean strengthPreview){
  if(VibrationSpec.amplitude(level)==0)return;
  try{Vibrator vib=c.getSystemService(Vibrator.class);if(vib!=null&&vib.hasVibrator()){
   long[] times=VibrationSpec.times(level);int[] a=VibrationSpec.amplitudes(level);
   VibrationEffect effect=vib.hasAmplitudeControl()?VibrationEffect.createWaveform(times,a,-1):VibrationEffect.createWaveform(times,-1);
   if(strengthPreview)vib.vibrate(effect);else vib.vibrate(effect,alarmAttributes());
   previewUntil=strengthPreview?android.os.SystemClock.elapsedRealtime()+VibrationSpec.duration(level):0;
  }}catch(RuntimeException ignored){}
 }
}
