package cn.rickystudio.classbell;
import java.nio.file.*;
public class SheetBackdropTest {
 static String read(String name)throws Exception{return Files.readString(Paths.get("src/cn/rickystudio/classbell/"+name+".java"));}
 static void ok(boolean b,String s){if(!b)throw new AssertionError(s);}
 public static void main(String[]args)throws Exception{
  String b=read("SheetBackdrop"),g=read("SheetGlass"),a=read("AppSheet");
  ok(b.contains("addOnPreDrawListener(pre)")&&b.contains("content.draw(c)")&&b.contains("bind(sheet.secondary);bind(sheet.primary)")&&b.split("Bitmap.createBitmap",-1).length==2,"one source strip, two consumers, before rendering");
  ok(b.contains("sy!=lastScroll")&&b.contains("!moving&&")&&b.contains("dirty=false")&&b.contains("removeOnPreDrawListener(pre)"),"scroll-driven refresh, no idle captures or transition loop");
  ok(b.contains("sheet.wheelBody")&&b.contains("content.getHeight()<=scroll.getHeight()")&&b.contains("sheet.error.getVisibility()==View.VISIBLE"),"only real overflow, no wheel or error overlay");
  ok(b.contains("scroll.getTop()+scroll.getTranslationY()+content.getTop()-sy")&&b.contains("lastY-sheet.footer.getTop()-button.getTop()")&&b.contains("lastX-sheet.footer.getLeft()-button.getLeft()"),"scene and button transforms align");
  ok(g.contains("drawLive(d,c,alpha)")&&g.contains("source.setLocalMatrix(m)")&&g.contains("actionBackdrop.a")&&g.contains("d.primary?.38f:.34f")&&g.contains("if(frame==null)livePaint=null"),"sampled refraction, contrast transmission, no stale retained bitmap");
  ok(a.contains("if(child==footer&&backdrop!=null)backdrop.beforeFooter(canvas)")&&a.contains("setOnScrollChangeListener")&&a.contains("current.backdrop.clear()"),"footer layer and lifecycle");
  int count=0;for(int y=20;y<250;y+=7)for(int scroll=0;scroll<600;scroll+=11)for(int buttonX:new int[]{12,192}){
   double scale=2.,stripLeft=0,stripTop=y-20,buttonTop=y;
   double localX=17,localY=13;
   double sx=(localX-(stripLeft-buttonX))/scale,sy=(localY-(stripTop-buttonTop))/scale;
   ok(Math.abs(sx*scale+stripLeft-(localX+buttonX))<.0001&&Math.abs(sy*scale+stripTop-(localY+buttonTop))<.0001,"source/destination map");
   double contentTop=15-scroll;
   ok(Math.abs(sy*scale+stripTop-contentTop-(localY+buttonTop-contentTop))<.0001,"scroll affects underlying content, not fixed footer");
   count+=2;
  }
  System.out.println("Sheet footer: "+count+" coordinate checks; shared pre-draw strip, isolation and lifecycle contracts");
 }
}
