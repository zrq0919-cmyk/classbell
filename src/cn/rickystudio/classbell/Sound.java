package cn.rickystudio.classbell;
import android.app.*;
import android.content.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
final class Sound{
 static MediaPlayer player;
 static Handler handler=new Handler(Looper.getMainLooper());
 static SharedPreferences p(Context c){return c.getSharedPreferences("daily",0);}
 static void stop(){if(player!=null){try{player.release();}catch(Exception ignored){}player=null;}}
 static void cancelReminder(Context c){stop();try{Vibrator vib=c.getSystemService(Vibrator.class);if(vib!=null)vib.cancel();}catch(RuntimeException ignored){}previewUntil=0;}
 static long duration=2400;
 static String tone(Context c){return p(c).getString("tone",Settings.System.DEFAULT_NOTIFICATION_URI.toString());}
 static String title(Context c){String s=tone(c);if(s.isEmpty())return "关闭";try{Ringtone r=RingtoneManager.getRingtone(c,Uri.parse(s));return r==null?"默认铃声":r.getTitle(c);}catch(RuntimeException ex){return "系统铃声";}}
 static void play(Context c,boolean preview){
  stop();
  NotificationManager nm=Cue.nm(c);AudioManager am=c.getSystemService(AudioManager.class);
  if(!preview){
   NotificationChannel ch=nm.getNotificationChannel(Daily.RING);
   if(!nm.areNotificationsEnabled()||ch==null||ch.getImportance()<NotificationManager.IMPORTANCE_DEFAULT||nm.getCurrentInterruptionFilter()!=NotificationManager.INTERRUPTION_FILTER_ALL)return;
  }
  int mode=am.getRingerMode();boolean audible=mode==AudioManager.RINGER_MODE_NORMAL;
  String uri=tone(c);int volume=p(c).getInt("volume",70);
  if(!uri.isEmpty()&&volume>0&&audible){
   try{MediaPlayer m=new MediaPlayer();player=m;
    // Local stream volume only; never modify device volume.
    m.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).build());
    m.setDataSource(c,Uri.parse(uri));m.setVolume(volume/100f,volume/100f);m.prepare();player=m;
    m.setOnCompletionListener(o->{if(player==m)stop();});m.start();
    handler.postDelayed(()->{if(player==m)stop();},duration);
   }catch(Exception ex){stop();}
  }
  int v=p(c).getInt("vibration",2);
  if(v>0&&mode!=AudioManager.RINGER_MODE_SILENT)vibrate(c,v,false);
 }
 static long previewUntil;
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
   if(vib.hasAmplitudeControl())vib.vibrate(VibrationEffect.createWaveform(times,a,-1));else vib.vibrate(VibrationEffect.createWaveform(times,-1));
   previewUntil=strengthPreview?android.os.SystemClock.elapsedRealtime()+VibrationSpec.duration(level):0;
  }}catch(RuntimeException ignored){}
 }
}
