package cn.rickystudio.classbell;
import java.util.Arrays;
/** Scroll requests are soft; page, theme, capture viewport and dimensions are hard boundaries. */
final class BackdropRevision{
 private BackdropRevision(){}
 // The outgoing page may have a different scroll position and content height.
 static boolean sameViewport(int[] a,int[] b){
  if(a==null||b==null||a.length!=13||b.length!=13)return false;
  for(int i=2;i<=11;i++)if(i!=8&&i!=9&&a[i]!=b[i])return false;
  return true;
 }
 static boolean accepts(int capturedScene,int currentScene,int[] captured,int[] current){
  if(capturedScene!=currentScene||captured==null||current==null||captured.length!=13||current.length!=13)return false;
  // 0/1 = scrolling child position; 12 = scrollY. These can change during a valid worker job.
  // 2..11 = dock & viewport offsets/dimensions and body/capture size; never reuse across these.
  for(int i=2;i<=11;i++)if(captured[i]!=current[i])return false;
  return true;
 }
 static boolean needsNext(int capturedSerial,int currentSerial,int[] captured,int[] current){
  return capturedSerial!=currentSerial||!Arrays.equals(captured,current);
 }
}
