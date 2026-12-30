package cn.rickystudio.classbell;
import java.nio.file.*;
public final class AlarmServiceContractTest {
 static String file(String f)throws Exception{return new String(Files.readAllBytes(Paths.get(f)),java.nio.charset.StandardCharsets.UTF_8);}
 static void ok(boolean value,String why){if(!value)throw new AssertionError(why);}
 public static void main(String[] args)throws Exception{
  String manifest=file("AndroidManifest.xml"),dir="src/cn/rickystudio/classbell/",sound=file(dir+"Sound.java"),service=file(dir+"AlarmToneService.java"),daily=file(dir+"Daily.java");
  ok(manifest.contains("FOREGROUND_SERVICE_MEDIA_PLAYBACK")&&manifest.contains("WAKE_LOCK")&&manifest.contains("AlarmToneService\" android:exported=\"false\" android:foregroundServiceType=\"mediaPlayback\""),"official nonexported short media playback");
  ok(!manifest.contains("ACCESS_NOTIFICATION_POLICY")&&!manifest.contains("android.permission.INTERNET")&&!sound.contains("setStreamVolume")&&!service.contains("setStreamVolume"),"no bypass or network/volume changes");
  ok(sound.contains("STREAM_ALARM")&&sound.contains("USAGE_ALARM")&&!sound.contains("STREAM_NOTIFICATION")&&sound.contains("startForegroundService"),"actual independent system alarm stream");
  ok(service.contains("prepareAsync()")&&service.contains("setOnPreparedListener")&&service.contains("releaseMedia();")&&service.contains("value.play()")&&!service.contains("if(value.isPlaying())"),"deferred startup and single fallback");
  ok(service.contains("STOP_FOREGROUND_REMOVE")&&service.contains("abandonAudioFocusRequest")&&service.contains("wake.release()")&&service.contains("onDestroy()")&&sound.contains("AlarmToneService.cancelActive()"),"bounded lifecycle and release");
  ok(service.contains("NOTIFICATION=83")&&service.contains("IMPORTANCE_LOW")&&daily.contains("CARD=81, ALERT=82")&&daily.contains("Sound.cancelReminder(c)")&&daily.contains("Sound.play(c,false,BellTone.entering(st.phase))"),"untouched native card and correct actual phase route");
  System.out.println("Alarm service: six permission, independent alarm flow, cancellation and notification isolation source contracts passed");
 }
}
