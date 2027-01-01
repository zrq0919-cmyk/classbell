package cn.rickystudio.classbell;
import android.content.Context;
import android.media.*;
import android.net.Uri;
import android.os.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
/** Foreground-only short audition of a candidate URI, independent of daily state and alarm service. */
final class TonePreview {
 static TonePreview active;
 final Context context;final Runnable ended;final Handler handler=new Handler(Looper.getMainLooper());
 MediaPlayer media;Ringtone ringtone;AudioManager audio;AudioFocusRequest focus;
 static final long SELECTION_DEBOUNCE_MS=150;
 Runnable deadline,pending;long generation;boolean running;
 TonePreview(Context c,Runnable ended){context=c;this.ended=ended;}
 static void stopActive(){if(active!=null)active.stop();}
 /** The pending candidate participates in the same foreground/real-bell cancellation as playback. */
 void schedule(String candidate,BooleanSupplier visible,Consumer<String> result){
  if(active!=this)stopActive();stop();
  if(candidate==null||candidate.isEmpty())return;
  active=this;long token=generation;
  pending=()->{
   if(generation!=token||active!=this)return;
   pending=null;
   if(!visible.getAsBoolean()){stop();return;}
   result.accept(start(candidate));
  };
  handler.postDelayed(pending,SELECTION_DEBOUNCE_MS);
 }
 String start(String candidate){
  stopActive();
  if(candidate==null||candidate.isEmpty())return "当前选择为关闭铃声";
  // An actual class bell always has priority and is never stopped by an audition.
  if(AlarmToneService.active!=null&&AlarmToneService.active.current())return "正在播放课程铃声，请稍后试听";
  try{
   if(!new Sound.Gate(context,true).audible(candidate,Sound.p(context).getInt("volume",70)))return "闹钟音量或勿扰设置不允许试听";
   Uri selected=Uri.parse(candidate),resolved=selected;
   if(RingtoneManager.isDefault(selected)){resolved=RingtoneManager.getActualDefaultRingtoneUri(context,RingtoneManager.getDefaultType(selected));if(resolved==null)return "系统默认铃声未设置";}
   audio=context.getSystemService(AudioManager.class);if(audio==null)return "当前无法试听";
   final long token=++generation;
   focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
    .setAudioAttributes(Sound.alarmAttributes()).setAcceptsDelayedFocusGain(false)
    .setOnAudioFocusChangeListener(change->{if(change<0&&token==generation)stop();},handler).build();
   if(audio.requestAudioFocus(focus)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED){stop();return "当前音频不可用，请稍后试听";}
   active=this;running=true;float gain=BellPlayback.volume(candidate,Sound.p(context).getInt("volume",70))/100f;
   open(token,selected,resolved,gain);return null;
  }catch(RuntimeException|LinkageError e){stop();return "当前无法试听";}
 }
 void open(long token,Uri selected,Uri resolved,float gain){
  try{
   MediaPlayer m=new MediaPlayer();media=m;m.setAudioAttributes(Sound.alarmAttributes());m.setDataSource(context,resolved);m.setVolume(gain,gain);m.setLooping(false);
   m.setOnPreparedListener(p->{if(!running||generation!=token||media!=m)return;clearDeadline();try{if(!allowed(selected)){stop();return;}m.start();endAfter(token,Sound.duration);}catch(RuntimeException e){fallback(token,selected,gain);}});
   m.setOnCompletionListener(p->{if(running&&generation==token&&media==m)stop();});
   m.setOnErrorListener((p,what,extra)->{if(running&&generation==token&&media==m)fallback(token,selected,gain);return true;});
   m.prepareAsync();deadline=()->{if(running&&generation==token&&media==m)fallback(token,selected,gain);};handler.postDelayed(deadline,Sound.PREPARE_TIMEOUT);
  }catch(Exception|LinkageError e){fallback(token,selected,gain);}
 }
 boolean allowed(Uri uri){try{return new Sound.Gate(context,true).audible(uri.toString(),Sound.p(context).getInt("volume",70));}catch(RuntimeException e){return false;}}
 void fallback(long token,Uri selected,float gain){
  if(!running||generation!=token)return;clearDeadline();releaseMedia();
  try{
   if(!allowed(selected)){stop();return;}
   Ringtone r=RingtoneManager.getRingtone(context,selected);if(r==null){stop();return;}
   ringtone=r;r.setAudioAttributes(Sound.alarmAttributes());if(Build.VERSION.SDK_INT>=28){r.setVolume(gain);r.setLooping(false);}r.play();endAfter(token,Sound.duration);
  }catch(RuntimeException|LinkageError e){stop();}
 }
 void endAfter(long token,long delay){clearDeadline();deadline=()->{if(generation==token)stop();};handler.postDelayed(deadline,delay);}
 void clearDeadline(){if(deadline!=null){handler.removeCallbacks(deadline);deadline=null;}}
 void releaseMedia(){if(media!=null){try{media.release();}catch(RuntimeException ignored){}media=null;}}
 void stop(){
  boolean wasRunning=running;running=false;++generation;
  if(pending!=null){handler.removeCallbacks(pending);pending=null;}
  clearDeadline();releaseMedia();
  if(ringtone!=null){try{ringtone.stop();}catch(RuntimeException ignored){}ringtone=null;}
  if(audio!=null&&focus!=null)try{audio.abandonAudioFocusRequest(focus);}catch(RuntimeException ignored){}
  audio=null;focus=null;if(active==this)active=null;if(wasRunning&&ended!=null)ended.run();
 }
}
