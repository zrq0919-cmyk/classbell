package cn.rickystudio.classbell;
import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.media.*;
import android.net.Uri;
import android.os.*;

/** Short, non-exported playback service. It exists only for a user-triggered class bell. */
public final class AlarmToneService extends Service {
 static final String CHANNEL="alarm_playback_service";static final int NOTIFICATION=83;
 static AlarmToneService active;
 private Handler handler;
 private Runnable pendingPrepare;
 private MediaPlayer player;
 private Ringtone ringtone;
 private AudioManager audio;
 private AudioFocusRequest focus;
 private PowerManager.WakeLock wake;
 private long token;
 private long dailyGeneration;
 private int command;
 private boolean entering,preview,foreground,finishing;
 private float gain;
 private Uri selected;

 @Override public void onCreate(){super.onCreate();handler=new Handler(Looper.getMainLooper());active=this;}
 @Override public IBinder onBind(Intent intent){return null;}
 static void cancelActive(){AlarmToneService service=active;if(service!=null)service.finish(true);}
 boolean current(){return !finishing&&token==Sound.playbackGeneration&&(preview||(Daily.enabled(this)&&dailyGeneration==Daily.generation(this)));}
 boolean stillAllowed(){
  if(!current())return false;
  try{String now=Sound.tone(this,entering);return selected!=null&&selected.toString().equals(now)&&new Sound.Gate(this,preview).audible(now,Sound.p(this).getInt("volume",70));}
  catch(RuntimeException|LinkageError e){return false;}
 }
 Notification notification(){
  NotificationManager manager=getSystemService(NotificationManager.class);
  if(manager!=null){
   NotificationChannel channel=new NotificationChannel(CHANNEL,"课铃短时声音播放",NotificationManager.IMPORTANCE_LOW);
   channel.setSound(null,null);channel.enableVibration(false);channel.setShowBadge(false);manager.createNotificationChannel(channel);
  }
  // Keep the existing ordinary Daily.ALERT and promoted live card untouched.
  return new Notification.Builder(this,CHANNEL).setContentTitle("课铃播放中")
   .setSmallIcon(cn.rickystudio.classbell.probe.R.drawable.bell).setContentIntent(Cue.main(this))
   .setCategory(Notification.CATEGORY_SERVICE).setOnlyAlertOnce(true).build();
 }
 void clearPrepare(){if(pendingPrepare!=null){handler.removeCallbacks(pendingPrepare);pendingPrepare=null;}}
 @Override public int onStartCommand(Intent intent,int flags,int startId){
  TonePreview.stopActive();releasePlayback();command=startId;finishing=false;
  entering=intent!=null&&intent.getBooleanExtra("entering",false);preview=intent!=null&&intent.getBooleanExtra("preview",false);
  token=intent==null?-1:intent.getLongExtra("generation",-1);
  dailyGeneration=intent==null?-1:intent.getLongExtra("dailyGeneration",-1);
  // Always satisfy the foreground-service handshake, even for a stale/cancelled queued request.
  try{if(Build.VERSION.SDK_INT>=29)startForeground(NOTIFICATION,notification(),ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);else startForeground(NOTIFICATION,notification());foreground=true;}
  catch(RuntimeException|LinkageError e){android.util.Log.w("ClassBellAudio","foreground refused "+e.getClass().getSimpleName());finish(true);return START_NOT_STICKY;}
  if(!current()){finish(true);return START_NOT_STICKY;}
  try{
   String uri=Sound.tone(this,entering);if(uri.isEmpty()){finish(false);return START_NOT_STICKY;}
   selected=Uri.parse(uri);gain=BellPlayback.volume(uri,Sound.p(this).getInt("volume",70))/100f;
   if(!stillAllowed()){finish(false);return START_NOT_STICKY;}
   audio=getSystemService(AudioManager.class);if(audio==null){finish(false);return START_NOT_STICKY;}
   final long expected=token;
   focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
     .setAudioAttributes(Sound.alarmAttributes()).setAcceptsDelayedFocusGain(false)
     .setOnAudioFocusChangeListener(change->{if(token==expected&&change<0)finish(false);},handler).build();
   int granted=audio.requestAudioFocus(focus);android.util.Log.i("ClassBellAudio","focus="+granted);
   if(granted!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED){finish(false);return START_NOT_STICKY;}
   try{PowerManager pm=getSystemService(PowerManager.class);if(pm!=null){wake=pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"ClassBell:courseBell");wake.setReferenceCounted(false);wake.acquire(Sound.PREPARE_TIMEOUT+Sound.duration+1000);}}catch(RuntimeException ignored){}
   openMedia(expected);
  }catch(RuntimeException|LinkageError e){android.util.Log.w("ClassBellAudio","start failed "+e.getClass().getSimpleName());finish(false);}
  return START_NOT_STICKY;
 }
 void openMedia(long expected){
  try{
   Uri resolved=selected;if(RingtoneManager.isDefault(selected)){Uri actual=RingtoneManager.getActualDefaultRingtoneUri(this,RingtoneManager.getDefaultType(selected));if(actual==null){finish(false);return;}resolved=actual;}
   MediaPlayer m=new MediaPlayer();player=m;m.setAudioAttributes(Sound.alarmAttributes());m.setDataSource(this,resolved);m.setVolume(gain,gain);m.setLooping(false);
   m.setOnPreparedListener(prepared->{if(player!=m||token!=expected)return;clearPrepare();if(!stillAllowed()){finish(false);return;}try{m.start();android.util.Log.i("ClassBellAudio","alarm MediaPlayer started");handler.postDelayed(()->{if(token==expected)finish(false);},Sound.duration);}catch(RuntimeException e){fallback(expected);}});
   m.setOnErrorListener((failed,what,extra)->{if(player==m&&token==expected){android.util.Log.w("ClassBellAudio","media error "+what+"/"+extra);fallback(expected);}return true;});
   m.setOnCompletionListener(ended->{if(player==m&&token==expected)finish(false);});
   m.prepareAsync();pendingPrepare=()->{if(token==expected&&player==m)fallback(expected);};handler.postDelayed(pendingPrepare,Sound.PREPARE_TIMEOUT);
  }catch(Exception|LinkageError e){android.util.Log.w("ClassBellAudio","media open failed "+e.getClass().getSimpleName());fallback(expected);}
 }
 void fallback(long expected){
  if(token!=expected)return;clearPrepare();releaseMedia();
  if(!stillAllowed()){finish(false);return;}
  try{
   Ringtone value=RingtoneManager.getRingtone(this,selected);if(value==null){finish(false);return;}
   ringtone=value;value.setAudioAttributes(Sound.alarmAttributes());if(Build.VERSION.SDK_INT>=28){value.setLooping(false);value.setVolume(gain);}
   // No premature isPlaying() gate: system/remote ringtone startup can be asynchronous.
   value.play();android.util.Log.i("ClassBellAudio","alarm Ringtone requested");
   handler.postDelayed(()->{if(token==expected&&ringtone==value)try{android.util.Log.i("ClassBellAudio","ringtone playing="+value.isPlaying());}catch(RuntimeException ignored){}},350);
   handler.postDelayed(()->{if(token==expected)finish(false);},Sound.duration);
  }catch(RuntimeException|LinkageError e){android.util.Log.w("ClassBellAudio","ringtone failed "+e.getClass().getSimpleName());finish(false);}
 }
 void releaseMedia(){if(player!=null){try{player.release();}catch(RuntimeException ignored){}player=null;}}
 void releasePlayback(){
  if(handler!=null)handler.removeCallbacksAndMessages(null);pendingPrepare=null;
  releaseMedia();if(ringtone!=null){try{ringtone.stop();}catch(RuntimeException ignored){}ringtone=null;}
  if(audio!=null&&focus!=null)try{audio.abandonAudioFocusRequest(focus);}catch(RuntimeException ignored){}
  audio=null;focus=null;selected=null;
  if(wake!=null){try{if(wake.isHeld())wake.release();}catch(RuntimeException ignored){}wake=null;}
 }
 void finish(boolean removeNotification){
  if(finishing)return;finishing=true;releasePlayback();
  if(foreground){try{stopForeground(STOP_FOREGROUND_REMOVE);}catch(RuntimeException ignored){}foreground=false;}
  stopSelf(command);
 }
 @Override public void onDestroy(){finishing=true;releasePlayback();if(active==this)active=null;super.onDestroy();}
}
