package cn.rickystudio.classbell;

/** Main-thread policy. Only a validated pair can enter publish(). The page never waits for it. */
final class TabBackdrop {
 private boolean urgent, fading, mixing;
 private float progress, start;
 float weight=1f;

 void begin(boolean animate){
  urgent=true;fading=animate;mixing=false;progress=0;
  if(!animate)weight=1;
 }
 boolean canSample(float alpha){return alpha>=.999f || fading;}
 long delay(long warmupLeft){return Math.max(0L,warmupLeft);}
 boolean pending(){return urgent;}
 // true keeps the outgoing shader children bound while the same destination refreshes.
 boolean publish(boolean compatible){
  if(mixing&&compatible&&weight<1)return true;
  // A previous mix frozen by a second tap cannot be used as a new source.
  // Replace it atomically, never make the intervening page fully visible.
  mixing=urgent && fading && compatible && weight==1 && progress<1;
  urgent=false;start=progress;weight=mixing?0:1;return false;
 }
 void advance(float value){
  if(!fading)return;
  progress=Math.min(1f,Math.max(progress,value));
  if(mixing){
   // At publication weight still starts at zero. Reduce the remaining lag from
   // start*(1-q) to start*(1-q)^2 without overtaking the page or extending its fade.
   float q=(progress-start)/(1f-start);
   weight=Math.min(progress,q+start*q*(1f-q));
  }
 }
 void end(boolean replacing){
  fading=mixing=false;
  if(!replacing&&!urgent)weight=1;
 }
 void reset(){urgent=false;end(false);}
}
