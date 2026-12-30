package cn.rickystudio.classbell;
public class AlarmAudioPolicyTest {
 static int n;static void check(boolean ok){n++;if(!ok)throw new AssertionError("alarm policy "+n);}
 static boolean ring(int vol,boolean muted,int filter,boolean priority,String tone){return AlarmAudioPolicy.audible(true,true,vol,muted,filter,priority,tone,70);}
 public static void main(String[] args){
  check(ring(5,false,1,false,"selected"));check(ring(5,false,4,false,"selected"));check(ring(5,false,2,true,"selected"));
  check(!ring(5,false,2,false,"selected"));check(!ring(5,false,3,true,"selected"));check(!ring(5,false,0,true,"selected"));
  check(!ring(0,false,1,false,"selected"));check(!ring(5,true,1,false,"selected"));check(!ring(5,false,1,false,""));
  check(!AlarmAudioPolicy.audible(false,true,5,false,1,false,"selected",70));
  check(!AlarmAudioPolicy.audible(true,false,5,false,1,false,"selected",70));
  check(AlarmAudioPolicy.vibration(false,true,true,1,false,2));check(!AlarmAudioPolicy.vibration(false,true,true,3,true,2));
  check(!AlarmAudioPolicy.vibration(true,true,true,1,false,2));check(!AlarmAudioPolicy.vibration(false,true,true,1,false,0));
  System.out.println("PASS "+n+" alarm sound/vibration policy checks");
 }
}
