package cn.rickystudio.classbell;
/** Two independent material planes. A page change never clears the visible plane. */
final class FrameSwap{
 int generation=0,front=-1,incoming=-1;
 boolean smoothNext=false;
 void contentChanged(){generation++;smoothNext=true;}
 int writable(){return incoming>=0?-1:(front==0?1:0);}
 boolean accepts(int revision,int slot){return revision==generation&&slot==writable();}
 boolean shouldFade(boolean animations){return animations&&front>=0&&smoothNext;}
 void publish(int slot,boolean fade){if(slot!=writable())throw new IllegalStateException("visible plane reused");smoothNext=false;if(fade)incoming=slot;else front=slot;}
 int finish(){if(incoming<0)return front;int old=front;front=incoming;incoming=-1;return old;}
}
