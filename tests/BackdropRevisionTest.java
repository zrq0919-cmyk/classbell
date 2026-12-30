package cn.rickystudio.classbell;
public final class BackdropRevisionTest{
 static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
 public static void main(String[] args){
  int[] initial={0,0,20,730,0,0,940,2048,940,3200,840,160,0};
  int scene=4,serial=0,published=0;
  // 600 sequential worker jobs: scrolling outpaces blur, but same-scene output never starves.
  for(int i=0;i<600;i++){
   int[] captured=initial.clone();captured[1]=-i*8;captured[12]=i*8;int capturedSerial=serial;
   int[] latest=captured.clone();latest[1]-=32;latest[12]+=32;serial+=4;
   check(BackdropRevision.accepts(scene,scene,captured,latest),"scroll incorrectly discarded");published++;
   check(BackdropRevision.needsNext(capturedSerial,serial,captured,latest),"missed latest frame");
   check(!BackdropRevision.accepts(scene,scene+1,captured,latest),"old page, theme or pause published");
   for(int k=2;k<=11;k++){int[] resized=latest.clone();resized[k]++;check(!BackdropRevision.accepts(scene,scene,captured,resized),"wrong viewport/size");}
   check(!BackdropRevision.needsNext(serial,serial,latest,latest),"stable material must settle");
  }
  check(published==600,"continuous scroll stalled");
  System.out.println("Backdrop continuous scroll: "+published+" worker publications; follow-up and hard scene isolation passed");
 }
}
