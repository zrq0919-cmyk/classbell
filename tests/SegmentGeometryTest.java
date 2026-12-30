package cn.rickystudio.classbell;
public class SegmentGeometryTest{
 public static void main(String[]args){
  int checks=0;for(int count=2;count<=4;count++)for(int width=200;width<1000;width++)for(int inset=4;inset<=20;inset+=4){
   int available=width-2*inset,sum=0,min=width,max=0;
   for(int selected=0;selected<count;selected++){
    int left=SegmentGeometry.edge(width,inset,count,selected),right=SegmentGeometry.edge(width,inset,count,selected+1),cell=SegmentGeometry.cell(width,inset,count,selected);
    if(left<inset||right>width-inset||cell!=right-left||cell<=0)throw new AssertionError("bounds");
    int mirrorLeft=SegmentGeometry.edge(width,inset,count,count-1-selected),mirrorRight=SegmentGeometry.edge(width,inset,count,count-selected);
    if(Math.abs((left+right)+(mirrorLeft+mirrorRight)-2*width)>2)throw new AssertionError("center");
    sum+=cell;min=Math.min(min,cell);max=Math.max(max,cell);checks++;
   }
   if(max-min>1||sum!=available)throw new AssertionError("equal segments");
  }
  if(SegmentGeometry.innerHeight(49,4)!=41)throw new AssertionError("symmetric height");
  System.out.println("Segmented geometry center/equal width regression: "+checks+" cases passed");
 }
}
