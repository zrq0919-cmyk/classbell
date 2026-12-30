package cn.rickystudio.classbell;
/** Same waveform for reminders and their explicit strength previews. */
final class VibrationSpec{
 static long[] times(int v){return v==1?new long[]{0,90}:v==2?new long[]{0,160,80,220}:v==3?new long[]{0,260,60,360}:new long[0];}
 static int amplitude(int v){return v==1?65:v==2?140:v==3?255:0;}
 static int[] amplitudes(int v){long[] t=times(v);int[] a=new int[t.length];for(int i=1;i<t.length;i+=2)a[i]=amplitude(v);return a;}
 static long duration(int v){long sum=0;for(long t:times(v))sum+=t;return sum;}
}
