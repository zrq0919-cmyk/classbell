package cn.rickystudio.classbell;
public final class ImmersiveGeometryTest{
 public static void main(String[]args){int count=0;for(int w=240;w<=1440;w+=4)for(int left=0;left<=12;left+=4)for(int right=0;right<=12;right+=4){int available=w-left-right,total=ImmersiveGeometry.dockWidth(w,left,right),l=ImmersiveGeometry.leftWidth(total);if(total>available||total>ImmersiveGeometry.MAX_DOCK||l+ImmersiveGeometry.HEIGHT+ImmersiveGeometry.GAP!=total||l/3<48)throw new AssertionError("dock width");count++;}
  for(int top=0;top<=80;top+=4)for(int bottom=0;bottom<=60;bottom+=4){if(ImmersiveGeometry.contentTop(top)<top||ImmersiveGeometry.dockBottom(bottom)!=Math.max(10,bottom)||ImmersiveGeometry.contentBottom(bottom)<=ImmersiveGeometry.dockBottom(bottom)+ImmersiveGeometry.HEIGHT||bottom>0&&ImmersiveGeometry.bottomFade(bottom)>ImmersiveGeometry.dockBottom(bottom))throw new AssertionError("safe insets");count++;}
  for(int h=320;h<=1200;h+=8)for(int top=24;top<=64;top+=8)for(int bottom=16;bottom<=48;bottom+=8){int dockTop=h-ImmersiveGeometry.dockBottom(bottom)-ImmersiveGeometry.HEIGHT,controlBottom=h-ImmersiveGeometry.contentBottom(bottom)-DialGeometry.CONTROL_BOTTOM;if(controlBottom>dockTop-8||controlBottom-DialGeometry.CONTROL<0||ImmersiveGeometry.contentTop(top)<top)throw new AssertionError("timer controls safe even after scroll end");count++;}
  for(int inset=0;inset<=100;inset++)for(float density:new float[]{1,1.5f,2,2.625f,3,3.5f,4}){
   int screenInset=Math.round(inset*density),margin=Math.round(10*density),gap=ImmersiveGeometry.dockBottom(screenInset,margin);
   if(gap!=Math.max(screenInset,margin)||gap<screenInset||gap<Math.round(10*density)||gap>screenInset+margin)throw new AssertionError("single safe-area margin, shadow/touch boundary");
   count++;
  }
  if(ImmersiveGeometry.dockBottom(8)!=10||ImmersiveGeometry.dockBottom(12)!=12||ImmersiveGeometry.dockBottom(0)!=10||ImmersiveGeometry.dockBottom(24)!=24||ImmersiveGeometry.dockBottom(48)!=48||ImmersiveGeometry.contentBottom(24)!=102)throw new AssertionError("compact max margin and 22dp content clearance");
  if(ImmersiveGeometry.leftIndex(0)!=0||ImmersiveGeometry.leftIndex(1)!=1||ImmersiveGeometry.leftIndex(3)!=2||ImmersiveGeometry.leftIndex(2)!=-1||ImmersiveGeometry.rightIndex(2)!=0||ImmersiveGeometry.rightIndex(3)!=-1)throw new AssertionError("stable page mapping");
  System.out.println("Split dock circle/label layout and immersive safe insets: "+count+" checks passed");}
}
