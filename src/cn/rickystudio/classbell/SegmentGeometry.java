package cn.rickystudio.classbell;
/** The text cells and selection capsule share exactly the same geometry. */
final class SegmentGeometry{
 static int edge(int width,int inset,int count,int index){return inset+Math.round((width-2*inset)*index/(float)count);}
 static int cell(int width,int inset,int count,int index){return edge(width,inset,count,index+1)-edge(width,inset,count,index);}
 static int innerHeight(int height,int inset){return height-2*inset;}
}
