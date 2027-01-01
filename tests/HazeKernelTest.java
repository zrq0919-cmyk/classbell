package cn.rickystudio.classbell;
import java.util.Arrays;
import java.util.Random;

/** Independent direct convolution, including edges, reinitialization and cancellation. */
public final class HazeKernelTest {
 static int[] naive(int[] input,int w,int h,int r){
  int[] a=input.clone(),b=new int[a.length];
  for(int pass=0;pass<6;pass++){
   for(int y=0;y<h;y++)for(int x=0;x<w;x++){
    int red=0,green=0,blue=0;
    for(int i=-r;i<=r;i++){
     int ix=pass%2==0?Math.max(0,Math.min(w-1,x+i)):x;
     int iy=pass%2!=0?Math.max(0,Math.min(h-1,y+i)):y;
     int v=a[iy*w+ix];red+=(v>>16)&255;green+=(v>>8)&255;blue+=v&255;
    }
    int n=2*r+1;b[y*w+x]=0xff000000|red/n<<16|green/n<<8|blue/n;
   }
   int[] t=b;b=a;a=t;
  }
  return a;
 }
 public static void main(String[] args){
  HazeKernel worker=new HazeKernel();Random random=new Random(710);
  long pixels=0;
  for(int w:new int[]{1,7,32,64})for(int h:new int[]{1,11,25})for(int r:new int[]{1,6,8,16,24,31,6}){
   int[] input=worker.prepare(w,h,r);
   if(input!=worker.prepare(w,h,r))throw new AssertionError("scratch allocation");
   for(int frame=0;frame<4;frame++){
    for(int i=0;i<input.length;i++)input[i]=frame==0?-1:frame==1?0:random.nextInt();
    int[] expected=naive(input,w,h,r);
    if(HazeKernel.opaqueConstant(input)&&!Arrays.equals(input,expected))throw new AssertionError("unsafe shortcut");
    if(!worker.filter(()->true)||!Arrays.equals(input,expected))throw new AssertionError("blur mismatch");
    pixels+=input.length;
   }
  }
  int[] flat=new int[489*191];
  for(int color:new int[]{0xff101013,0xfff2f2f7,0xffffffff,0xff000000}){
   Arrays.fill(flat,color);
   if(!HazeKernel.opaqueConstant(flat))throw new AssertionError("constant missed");
   for(int i:new int[]{0,1,flat.length/2,flat.length-1}){
    flat[i]^=1;
    if(HazeKernel.opaqueConstant(flat))throw new AssertionError("single pixel lost");
    flat[i]=color;
   }
  }
  Arrays.fill(flat,0x7f010101);
  if(HazeKernel.opaqueConstant(flat))throw new AssertionError("transparent input");
  for(int step=0;step<7;step++){
   int[] remaining={step};
   if(worker.filter(()->remaining[0]-->0)||remaining[0]!=-1)throw new AssertionError("stale job");
  }
  System.out.println("Haze kernel: "+pixels+" exact pixels vs direct convolution; seven cancellation points passed");
 }
}
