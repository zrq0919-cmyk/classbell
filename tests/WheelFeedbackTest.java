package cn.rickystudio.classbell;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class WheelFeedbackTest {
 private static int count;
 private static void check(boolean value){count++;if(!value)throw new AssertionError("wheel feedback "+count);}
 public static void main(String[] args)throws Exception{
  WheelFeedback timing=new WheelFeedback();
  check(!timing.clickDue(0,false,true,true));check(!timing.clickDue(0,true,false,true));
  check(!timing.clickDue(0,true,true,false));check(timing.clickDue(0,true,true,true));
  for(int ms=1;ms<42;ms++)check(!timing.clickDue(ms,true,true,true));
  check(timing.clickDue(42,true,true,true));check(!timing.clickDue(42,true,true,true));
  int clicks=0;for(int i=43;i<=1000;i++)if(timing.clickDue(i,true,true,true))clicks++;
  check(clicks==22);check(timing.clickDue(4,true,true,true)); // uptime reset cannot mute forever
  for(int bits=0;bits<32;bits++)check(WheelFeedback.audioAllowed((bits&1)!=0,(bits&2)!=0,(bits&4)!=0,(bits&8)!=0,(bits&16)!=0)==(bits==31));
  check(WheelFeedback.indicatorAlpha(true,-1,0,false)==1);
  check(WheelFeedback.indicatorAlpha(false,-1,99,true)==0);
  check(WheelFeedback.indicatorAlpha(false,100,99,true)==0);
  check(WheelFeedback.indicatorAlpha(false,100,100,true)==1);
  check(WheelFeedback.indicatorAlpha(false,100,200,true)==.25f);
  check(WheelFeedback.indicatorAlpha(false,100,300,true)==0);
  check(WheelFeedback.indicatorAlpha(false,100,100,false)==0);
  float last=1;for(int i=0;i<=200;i++){float next=WheelFeedback.indicatorAlpha(false,0,i,true);check(next<=last&&next>=0);last=next;}
  String wheel=new String(Files.readAllBytes(Paths.get("src/cn/rickystudio/classbell/WheelPicker.java")),StandardCharsets.UTF_8);
  check(WheelFeedback.indicatorAlpha(false,100,1000,true)==0);
  check(WheelFeedback.indicatorAlpha(true,100,1000,true)==1);
  // Production drawGear has a zero-alpha early exit before ANY marks (also
  // center), same reveal multiplier for all minor/major marks and center,
  // only a bounded fade invalidation while still visible.
  String gear=wheel.substring(wheel.indexOf("private void drawGear("),wheel.indexOf("private boolean animateAllowed()"));
  check(gear.contains("rulerWidth<dp(3)||items.size()<2"));
  check(gear.contains("boolean moving=dragging||scrollSettle,animate=animateAllowed()"));
  check(gear.contains("WheelFeedback.indicatorAlpha(moving,scrollFinished,SystemClock.uptimeMillis(),animate)"));
  check(gear.indexOf("if(reveal<=0)return;")>=0&&gear.indexOf("if(reveal<=0)return;")<gear.indexOf("canvas.drawLine("));
  check(gear.contains("float emphasis=reveal*enabledAlpha"));
  check(gear.contains("255*emphasis*(float)WheelMath.rulerAlpha(d,major)"));
  check(gear.contains("gear.setAlpha(Math.round(255*emphasis))"));
  check(gear.contains("canvas.drawLine(x-rulerWidth,cy,x,cy,gear)"));
  check(gear.contains("if(!moving&&animate)postInvalidateOnAnimation()"));
  check(gear.contains("WheelMath.rulerFirst(position,items.size(),rowHeight,halfHeight)"));
  check(gear.contains("WheelMath.rulerLast(position,items.size(),rowHeight,halfHeight)"));
  check(!gear.contains(".86f+.14f")&&!gear.contains(".92f+.08f"));
  String audio=new String(Files.readAllBytes(Paths.get("src/cn/rickystudio/classbell/WheelDetentSound.java")),StandardCharsets.UTF_8);
  // Old API, recent supported clock, recent rejected clock with one fallback,
  // both rejected, and off/no selection change. Never ask twice after success.
  for(int api:new int[]{26,33,34,36})for(boolean enabled:new boolean[]{false,true})
   for(boolean changed:new boolean[]{false,true})for(boolean clockOk:new boolean[]{false,true})
   for(boolean segmentOk:new boolean[]{false,true}){
    List<Integer> calls=new ArrayList<>();
    boolean acted=WheelFeedback.hapticTick(api,enabled,changed,4,26,code->{calls.add(code);return code==4?clockOk:segmentOk;});
    if(!enabled||!changed){check(calls.isEmpty());check(!acted);}
    else if(clockOk){check(calls.equals(Arrays.asList(4)));check(acted);}
    else if(api<34){check(calls.equals(Arrays.asList(4)));check(!acted);}
    else{check(calls.equals(Arrays.asList(4,26)));check(acted==segmentOk);}
   }
  check(wheel.contains("WheelFeedback.hapticTick(Build.VERSION.SDK_INT,isHapticFeedbackEnabled()&&isEnabled()&&isShown(),true"));
  check(wheel.contains("HapticFeedbackConstants.CLOCK_TICK,HapticFeedbackConstants.SEGMENT_TICK,hapticDriver"));
  check(wheel.contains("private final IntPredicate hapticDriver=this::performHapticFeedback"));
  check(!wheel.contains("FLAG_IGNORE")&&!wheel.contains("VibrationEffect")&&!wheel.contains("SEGMENT_FREQUENT_TICK"));
  check(wheel.contains("if(scrolling&&detent!=null)detent.notch"));
  check(wheel.contains("move(target,false)"));check(wheel.contains("settleTo(target,false,animate)"));
  check(wheel.contains("onDetachedFromWindow(){cancelSettle();releaseVelocity();releaseDetent()"));
  check(wheel.contains("hasWindowFocus()"));check(audio.contains("SOUND_EFFECTS_ENABLED"));
  check(audio.contains("RINGER_MODE_NORMAL"));check(audio.contains("INTERRUPTION_FILTER_ALL"));
  check(audio.contains("USAGE_ASSISTANCE_SONIFICATION"));check(audio.contains("setMaxStreams(1)"));
  check(audio.contains("pool.play(sound,.66f,.66f,1,0,1f)"));
  check(!audio.contains("USAGE_ALARM")&&!audio.contains("setStreamVolume")&&!audio.contains("AudioFocus"));
  check(audio.contains("old.release()"));
  byte[] wav=Files.readAllBytes(Paths.get("res/raw/wheel_detent.wav"));
  check(wav.length==1292); // 26ms mono, 24kHz PCM, no loop metadata
  System.out.println("PASS "+count+" wheel detent/indicator checks");
 }
}
