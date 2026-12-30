package cn.rickystudio.classbell;
import android.app.*;
import android.content.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
final class Sound{
 static MediaPlayer player;static Ringtone ringtone;static long playbackGeneration;
 static Handler handler=new Handler(Looper.getMainLooper());
 static SharedPreferences p(Context c){return c.getSharedPreferences("daily",0);}
 static void stopRingtone(){if(ringtone!=null){try{ringtone.stop();}catch(RuntimeException ignored){}ringtone=null;}}
 static void stop(){++playbackGeneration;stopRingtone();if(player!=null){try{player.release();}catch(Exception ignored){}player=null;}}
 static void cancelReminder(Context c){stop();try{Vibrator vib=c.getSystemService(Vibrator.class);if(vib!=null)vib.cancel();}catch(RuntimeException ignored){}previewUntil=0;}
 static long duration=2400;
 static void migrate(Context c){
  SharedPreferences pref=p(c);if(pref.contains(BellTone.START)&&pref.contains(BellTone.END))return;
  String legacy=pref.getString(BellTone.LEGACY,null),fallback=Settings.System.DEFAULT_NOTIFICATION_URI.toString();SharedPreferences.Editor edit=pref.edit();
  if(!pref.contains(BellTone.START))edit.putString(BellTone.START,BellTone.resolve(null,legacy,fallback));
  if(!pref.contains(BellTone.END))edit.putString(BellTone.END,BellTone.resolve(null,legacy,fallback));edit.apply();
 }
 static String tone(Context c,boolean entering){migrate(c);return BellTone.resolve(p(c).getString(BellTone.key(entering),null),p(c).getString(BellTone.LEGACY,null),Settings.System.DEFAULT_NOTIFICATION_URI.toString());}
 static void saveTone(Context c,boolean entering,String tone){migrate(c);p(c).edit().putString(BellTone.key(entering),tone).apply();}
 static String title(Context c,boolean entering){String s=tone(c,entering);if(s.isEmpty())return "关闭";try{Ringtone r=RingtoneManager.getRingtone(c,Uri.parse(s));return r==null?"默认铃声":r.getTitle(c);}catch(RuntimeException ex){return "系统铃声";}}
 static void play(Context c,boolean preview,boolean entering){
  stop();final long token=playbackGeneration;
  NotificationManager nm=Cue.nm(c);AudioManager am=c.getSystemService(AudioManager.class);if(am==null)return;
  boolean interruptionAllows=nm.getCurrentInterruptionFilter()==NotificationManager.INTERRUPTION_FILTER_ALL;
  if(!preview){
   NotificationChannel ch=nm.getNotificationChannel(Daily.RING);
   if(!nm.areNotificationsEnabled()||ch==null||ch.getImportance()<NotificationManager.IMPORTANCE_DEFAULT||!interruptionAllows)return;
  }
  int mode=am.getRingerMode();String uri=tone(c,entering);int stored=p(c).getInt("volume",70);int systemVolume=am.getStreamVolume(AudioManager.STREAM_NOTIFICATION);
  if(BellPlayback.audible(mode==AudioManager.RINGER_MODE_NORMAL,systemVolume>0,interruptionAllows,uri,stored)){
   final Context app=c.getApplicationContext();final Uri selected=Uri.parse(uri);final float volume=BellPlayback.volume(uri,stored)/100f;
   final AudioAttributes attributes=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
   boolean started=BellPlayback.play(new BellPlayback.Backend(){
    public boolean ringtone(){
     // The platform Ringtone handles picker/default/provider URIs and can delegate to the system ringtone player.
     try{Ringtone r=RingtoneManager.getRingtone(app,selected);if(r==null)return false;ringtone=r;r.setAudioAttributes(attributes);if(Build.VERSION.SDK_INT>=28){r.setLooping(false);r.setVolume(volume);}r.play();return r.isPlaying();}
     catch(RuntimeException ex){android.util.Log.w("ClassBell","Platform ringtone failed: "+ex.getClass().getSimpleName());return false;}
    }
    public void stopRingtone(){Sound.stopRingtone();}
    public boolean media(){
     try{
      // Fallback only if the ringtone backend did not start, after explicitly stopping it.
      Uri resolved=selected;if(RingtoneManager.isDefault(selected)){Uri actual=RingtoneManager.getActualDefaultRingtoneUri(app,RingtoneManager.getDefaultType(selected));if(actual==null)return false;resolved=actual;}
      MediaPlayer m=new MediaPlayer();player=m;m.setAudioAttributes(attributes);m.setDataSource(app,resolved);m.setVolume(volume,volume);m.prepare();m.setOnCompletionListener(o->{if(player==m)stop();});m.start();return true;
     }catch(Exception ex){android.util.Log.w("ClassBell","Media fallback failed: "+ex.getClass().getSimpleName());if(player!=null){try{player.release();}catch(RuntimeException ignored){}player=null;}return false;}
    }
   },Build.VERSION.SDK_INT>=28);
   android.util.Log.i("ClassBell","Course bell attempted; started="+started+" phase="+(entering?"start":"end"));
   if(started)handler.postDelayed(()->{if(playbackGeneration==token)stop();},duration);
  }else android.util.Log.i("ClassBell","Course bell quiet per ringtone/ringer/notification-volume/DND policy");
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
