package cn.rickystudio.classbell;
import java.nio.file.*;
public class TonePreviewContractTest{
 static void ok(boolean yes,String why){if(!yes)throw new AssertionError(why);}
 static String read(String file)throws Exception{return new String(Files.readAllBytes(Paths.get("src/cn/rickystudio/classbell/"+file+".java")),java.nio.charset.StandardCharsets.UTF_8);}
 public static void main(String[]args)throws Exception{
  String main=read("Main"),preview=read("TonePreview"),sound=read("Sound"),service=read("AlarmToneService");
  String chooser=main.substring(main.indexOf(" void chooseTone("),main.indexOf(" void systemTonePicker("));
  String wheel=read("WheelPicker");
  ok(chooser.contains("new TonePreview(this,null)")&&chooser.contains("audition.schedule(keys.get(i)")&&chooser.contains("wheel.setOnChange(i->")&&chooser.contains("dialog.isShowing()&&wheel.isShown()&&wheel.hasWindowFocus()")&&!chooser.contains("controlButton(\"试听\")")&&!chooser.contains("停止试听")&&!chooser.contains("LinearLayout controls"),"automatic foreground user selection without preview row or spacer");
  ok(chooser.contains("form.addView(wheel,new LinearLayout.LayoutParams(-1,0,1))")&&chooser.contains("if(!available){Button system")&&chooser.contains("systemTonePicker(entering)"),"wheel uses available picker space; only enumeration failure has fallback");
  ok(wheel.contains("if(!human){chosen=target;}")&&wheel.contains("if(listener!=null)listener.changed(chosen)")&&wheel.contains("setItems(values,selected);"),"human crossings only; no preview on open or silent selection");
  ok(preview.contains("SELECTION_DEBOUNCE_MS=150")&&preview.contains("if(active!=this)stopActive();stop();")&&preview.contains("candidate==null||candidate.isEmpty())return;")&&preview.contains("active=this;long token=generation")&&preview.contains("generation!=token||active!=this")&&preview.contains("handler.postDelayed(pending,SELECTION_DEBOUNCE_MS)")&&preview.contains("handler.removeCallbacks(pending)")&&preview.contains("!visible.getAsBoolean()"),"one bounded debounce, stop and cancel on selection, silence, and no delayed background play");
  ok(main.contains("dialog.setOnDismissListener(d->audition.stop())")&&main.contains("dialog.primary.setOnClickListener(v->{audition.stop();int choice=wheel.finishSelection()")&&main.contains("onPause(){TonePreview.stopActive()"),"dismiss confirm and activity pause stop pending and playing candidates");
  ok(!preview.contains("saveTone")&&!preview.contains("putString")&&!preview.contains("startForegroundService")&&!preview.contains("setStreamVolume")&&preview.contains("new Sound.Gate(context,true)"),"no preference mutation or system override");
  ok(preview.contains("AlarmToneService.active.current()")&&sound.contains("TonePreview.stopActive();stop();")&&service.contains("TonePreview.stopActive();releasePlayback();"),"real bell priority both before queued and actual service start");
  ok(preview.contains("prepareAsync()")&&preview.contains("Sound.PREPARE_TIMEOUT")&&preview.contains("Sound.duration")&&preview.contains("abandonAudioFocusRequest")&&preview.contains("releaseMedia()"),"bounded async playback and release");
  System.out.println("Tone audition: eight automatic candidate selection, cancellation, layout, policy and actual bell priority source contracts passed");
 }
}
