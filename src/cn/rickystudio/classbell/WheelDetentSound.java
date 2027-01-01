package cn.rickystudio.classbell;

import android.app.NotificationManager;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.SystemClock;
import android.provider.Settings;
import cn.rickystudio.classbell.probe.R;

/** Small one-shot UI sonification, independent of reminder/preview alarm audio. */
final class WheelDetentSound {
 private final Context context;
 private final AudioManager audio;
 private final NotificationManager notifications;
 private static final WheelFeedback TIMING=new WheelFeedback(); // across the two time columns, one bounded UI click stream
 private SoundPool pool;
 private int sound;
 private boolean ready;
 WheelDetentSound(Context context){
  this.context=context;
  audio=context.getSystemService(AudioManager.class);
  notifications=context.getSystemService(NotificationManager.class);
 }
 void prepare(){
  if(pool!=null)return;
  try{
   SoundPool created=new SoundPool.Builder().setMaxStreams(1).setAudioAttributes(new AudioAttributes.Builder()
    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
   pool=created;
   created.setOnLoadCompleteListener((source,id,status)->{if(pool==source&&sound==id)ready=status==0;});
   sound=created.load(context,R.raw.wheel_detent,1);
  }catch(RuntimeException failure){release();}
 }
 void notch(boolean enabled){
  if(pool==null||!ready||!TIMING.clickDue(SystemClock.uptimeMillis(),true,true,enabled))return;
  try{
   boolean effects=Settings.System.getInt(context.getContentResolver(),Settings.System.SOUND_EFFECTS_ENABLED,0)==1;
   boolean normal=audio!=null&&audio.getRingerMode()==AudioManager.RINGER_MODE_NORMAL;
   boolean clear=notifications!=null&&notifications.getCurrentInterruptionFilter()==NotificationManager.INTERRUPTION_FILTER_ALL;
   boolean audible=audio!=null&&!audio.isStreamMute(AudioManager.STREAM_SYSTEM)&&audio.getStreamVolume(AudioManager.STREAM_SYSTEM)>0;
   if(WheelFeedback.audioAllowed(enabled,effects,normal,clear,audible)){
    // Audio policy governs routing and volume. No voice focus, alarm stream or volume override.
    pool.play(sound,.66f,.66f,1,0,1f);
   }
  }catch(RuntimeException ignored){} // Unavailable system settings or OEM restriction: fail silent.
 }
 void release(){
  SoundPool old=pool;pool=null;ready=false;sound=0;
  if(old!=null){try{old.setOnLoadCompleteListener(null);old.release();}catch(RuntimeException ignored){}}
 }
}
