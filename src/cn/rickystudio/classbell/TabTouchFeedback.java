package cn.rickystudio.classbell;
import android.content.Context;
import android.media.AudioAttributes;
import android.os.*;
import android.provider.Settings;
import android.view.HapticFeedbackConstants;
import android.view.View;

/** User entry-point haptic. Do not override disabled system touch feedback.
 * One system pulse, or when Android declines it, a supported touch vibration. */
final class TabTouchFeedback{
 static void pulse(View owner,int before,int requested,boolean drag){
  if(!owner.isAttachedToWindow()||!owner.isShown())return;
  Context c=owner.getContext();
  boolean enabled;
  try{enabled=Settings.System.getInt(c.getContentResolver(),Settings.System.HAPTIC_FEEDBACK_ENABLED,1)!=0;}
  catch(RuntimeException ex){return;}
  if(!TabFeedback.accepted(before,requested,drag,owner.isHapticFeedbackEnabled(),enabled))return;
  // VIRTUAL_KEY is the standard button feel and is supported on devices
  // where CONTEXT_CLICK is optional/unmapped. It runs before layout/commit.
  if(owner.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY))return;
  try{
   Vibrator v;
   if(Build.VERSION.SDK_INT>=31){VibratorManager m=c.getSystemService(VibratorManager.class);v=m==null?null:m.getDefaultVibrator();}
   else v=(Vibrator)c.getSystemService(Context.VIBRATOR_SERVICE);
   if(v==null||!v.hasVibrator())return;
   VibrationEffect effect;
   if(Build.VERSION.SDK_INT>=29){
    if(Build.VERSION.SDK_INT>=30&&v.areAllEffectsSupported(VibrationEffect.EFFECT_TICK)==Vibrator.VIBRATION_EFFECT_SUPPORT_NO)
     effect=VibrationEffect.createOneShot(12,VibrationEffect.DEFAULT_AMPLITUDE);
    else effect=VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK);
   }else effect=VibrationEffect.createOneShot(12,VibrationEffect.DEFAULT_AMPLITUDE);
   if(Build.VERSION.SDK_INT>=33)v.vibrate(effect,new VibrationAttributes.Builder().setUsage(VibrationAttributes.USAGE_TOUCH).build());
   else v.vibrate(effect,new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
  }catch(RuntimeException|LinkageError ignored){
   // No second attempt and no override of the platform's vibration policy.
  }
 }
 private TabTouchFeedback(){}
}
