package cn.rickystudio.classbell;
import java.nio.file.*;
public class TonePreviewContractTest{
 static void ok(boolean yes,String why){if(!yes)throw new AssertionError(why);}
 static String read(String file)throws Exception{return new String(Files.readAllBytes(Paths.get("src/cn/rickystudio/classbell/"+file+".java")),java.nio.charset.StandardCharsets.UTF_8);}
 public static void main(String[]args)throws Exception{
  String main=read("Main"),preview=read("TonePreview"),sound=read("Sound"),service=read("AlarmToneService");
  ok(main.contains("new TonePreview(this")&&main.contains("audition.start(keys.get(choice))")&&main.contains("停止试听"),"explicit candidate audition");
  ok(main.contains("wheel.setOnChange(i->{audition.stop()")&&main.contains("dialog.setOnDismissListener(d->audition.stop())")&&main.contains("dialog.primary.setOnClickListener(v->{audition.stop();int choice=wheel.finishSelection()")&&main.contains("onPause(){TonePreview.stopActive()"),"selection cancel confirmation and exit stop");
  ok(!preview.contains("saveTone")&&!preview.contains("putString")&&!preview.contains("startForegroundService")&&!preview.contains("setStreamVolume")&&preview.contains("new Sound.Gate(context,true)"),"no preference mutation or system override");
  ok(preview.contains("AlarmToneService.active.current()")&&sound.contains("TonePreview.stopActive();stop();")&&service.contains("TonePreview.stopActive();releasePlayback();"),"real bell priority both before queued and actual service start");
  ok(preview.contains("prepareAsync()")&&preview.contains("Sound.PREPARE_TIMEOUT")&&preview.contains("Sound.duration")&&preview.contains("abandonAudioFocusRequest")&&preview.contains("releaseMedia()"),"bounded async playback and release");
  System.out.println("Tone audition: five candidate selection, cancellation, policy and actual bell priority source contracts passed");
 }
}
