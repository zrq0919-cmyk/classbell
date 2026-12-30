package cn.rickystudio.classbell;
import java.util.Locale;
// Absolute phase boundaries relative to the explicit Start tap; no 1 Hz worker in background.
public final class Timeline {
  static final int[] END={10,130,180,190,310};
  static final String[] LABEL={"即将上课","上课中","下课中","即将上课","上课中"};
  static int phase(long ms) { for(int i=0;i<END.length;i++)if(ms<END[i]*1000L)return i;return END.length; }
  static long countdownEnd(int phase) {return END[phase==2?3:phase]*1000L;}
  static boolean ring(int phase) { return phase==1||phase==2||phase==4||phase==5; }
  static String clock(long ms) { long s=Math.max(0,(ms+999)/1000);return String.format(Locale.ROOT,"%02d:%02d",s/60,s%60); }
}
