package cn.rickystudio.classbell;

import java.util.function.BooleanSupplier;

/** Owned by one blur thread. Only scratch arrays are reused, never a visible Bitmap. */
final class HazeKernel {
 private int width,height,radius;
 private int[] pixels,tmp,xLo,xHi,yLo,yHi;
 private byte[] quotient;

 int[] prepare(int w,int h,int r){
  if(width!=w||height!=h){
   pixels=new int[w*h];tmp=new int[w*h];
   xLo=new int[w];xHi=new int[w];yLo=new int[h];yHi=new int[h];
   width=w;height=h;radius=0;
  }
  if(radius!=r){
   int window=2*r+1;
   // Every channel sum lies in [0,255*window]. Same integer truncation as 0.7.1.
   quotient=new byte[255*window+1];
   for(int i=0;i<quotient.length;i++)quotient[i]=(byte)(i/window);
   for(int x=0;x<w;x++){xLo[x]=Math.max(0,x-r);xHi[x]=Math.min(w-1,x+r+1);}
   for(int y=0;y<h;y++){yLo[y]=Math.max(0,y-r)*w;yHi[y]=Math.min(h-1,y+r+1)*w;}
   radius=r;
  }
  return pixels;
 }

 // The normalized integer box passes preserve every opaque constant channel exactly.
 static boolean opaqueConstant(int[] input){
  int first=input[0];
  if((first>>>24)!=255)return false;
  for(int i=1;i<input.length;i++)if(input[i]!=first)return false;
  return true;
 }

 boolean filter(BooleanSupplier current){
  final int w=width,h=height,rad=radius;
  final int[] a=pixels,b=tmp;
  final byte[] div=quotient;
  for(int pass=0;pass<3;pass++){
   if(!current.getAsBoolean())return false;
   for(int y=0;y<h;y++){
    int base=y*w,r=0,g=0,bl=0;
    for(int k=-rad;k<=rad;k++){
     int c=a[base+Math.max(0,Math.min(w-1,k))];
     r+=(c>>16)&255;g+=(c>>8)&255;bl+=c&255;
    }
    for(int x=0;x<w;x++){
     b[base+x]=0xff000000|((div[r]&255)<<16)|((div[g]&255)<<8)|(div[bl]&255);
     int lo=a[base+xLo[x]],hi=a[base+xHi[x]];
     r+=((hi>>16)&255)-((lo>>16)&255);g+=((hi>>8)&255)-((lo>>8)&255);bl+=(hi&255)-(lo&255);
    }
   }
   if(!current.getAsBoolean())return false;
   for(int x=0;x<w;x++){
    int r=0,g=0,bl=0;
    for(int k=-rad;k<=rad;k++){
     int c=b[Math.max(0,Math.min(h-1,k))*w+x];
     r+=(c>>16)&255;g+=(c>>8)&255;bl+=c&255;
    }
    for(int y=0;y<h;y++){
     a[y*w+x]=0xff000000|((div[r]&255)<<16)|((div[g]&255)<<8)|(div[bl]&255);
     int lo=b[yLo[y]+x],hi=b[yHi[y]+x];
     r+=((hi>>16)&255)-((lo>>16)&255);g+=((hi>>8)&255)-((lo>>8)&255);bl+=(hi&255)-(lo&255);
    }
   }
  }
  return current.getAsBoolean();
 }
}
