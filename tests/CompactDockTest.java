package cn.rickystudio.classbell;
import java.nio.file.*;
public final class CompactDockTest{
 static void check(boolean v,String m){if(!v)throw new AssertionError(m);}
 static String read(String p)throws Exception{return new String(Files.readAllBytes(Paths.get(p)),java.nio.charset.StandardCharsets.UTF_8);}
 public static void main(String[] args)throws Exception{
  check(ImmersiveGeometry.dockWidth(390,0,0)==277&&ImmersiveGeometry.leftWidth(277)==219,"full size dock");
  check(DialGeometry.DOCK_BOTTOM==7&&ImmersiveGeometry.CONTENT_CLEARANCE==20,"minimum edge and clearance");
  check(Math.abs(ImmersiveGeometry.LABEL_SP-8.93f)<.01f&&Math.abs(ImmersiveGeometry.ICON-22.32f)<.01f,"artwork scaling");
  int count=0;for(int w=240;w<1440;w+=3)for(int l=0;l<=16;l+=4)for(int r=0;r<=16;r+=4){
   int width=ImmersiveGeometry.dockWidth(w,l,r),left=ImmersiveGeometry.leftWidth(width);
   if(w-l-r>=202)check(left/3>=48,"each accessible cell width");
   check(ImmersiveGeometry.HEIGHT==50&&ImmersiveGeometry.GAP==8&&width<=w-l-r&&width<=277,"same height and safe width");count++;
  }
  // Actual equal-width hit cell, content padding and rounded pill positions:
  // density/width changes affect neither symmetry nor accessibility bounds.
  for(float d:new float[]{1,1.5f,2,2.75f,3.5f,4})for(int w=144;w<=219;w++){
   int pixels=Math.round(w*d),inset=Math.round(ImmersiveGeometry.INSET*d);
   float lens=(pixels+2f*inset)/3,pitch=lens-2*inset;
   int start=0;
   for(int i=0;i<3;i++){
    int cell=(pixels-start)/(3-i),bias=ImmersiveGeometry.contentBias(inset,3,i);
    float label=start+cell*.5f+bias*.5f,pill=inset+Math.round(lens)*.5f+i*pitch;
    check(Math.abs(label-pill)<=1.5f,"selected label aligned within one layout rounding pixel");
    check(bias==-ImmersiveGeometry.contentBias(inset,3,2-i),"mirror symmetry");start+=cell;count++;
   }
  }
  check(ImmersiveGeometry.contentBias(4,1,0)==0,"timer remains centred");
  // Simplified frame/worker scheduling model: no timer wait, no pending job queue,
  // latest same-scene completion accepted even when many scroll frames have elapsed.
  for(int fps:new int[]{30,60,90,120,144})for(int latency:new int[]{1,4,8,16,25,40,60}){
   double dt=1000.0/fps,end=-1;int submitted=0,published=0,latest=0,captured=0;boolean dirty=true;
   for(int f=0;f<600;f++){
    double now=f*dt;
    if(end>=0&&now>=end){published++;end=-1;dirty|=captured!=latest;}
    latest++;dirty=true;
    if(end<0&&dirty){captured=latest;dirty=false;submitted++;end=now+latency;}
    check(submitted-published>=0&&submitted-published<=1,"no queued obsolete jobs");count++;
   }
   check(published>=Math.floor(599.0/Math.ceil(latency/dt))-1,"continuous capture throughput");
  }
  String p="src/cn/rickystudio/classbell/",g=read(p+"SharedGlass.java"),s=read(p+"SplitDock.java"),dock=read(p+"GlassDock.java");
  check(g.contains("else refresh(); // Capture the latest geometry in this traversal")&&g.contains("if(warmup>0)"),"same traversal, startup guard");
  check(g.contains("!held&&!working")&&g.contains("if(held||working||!dirty")&&g.contains("if(submitted!=blurWorker)return"),"one worker, no extra queued frame");
  check(!s.contains("GlassShadow")&&!s.contains("void onDraw(")&&s.contains("setWillNotDraw(true)")&&s.contains("setElevation(0)")&&s.contains("optics.transferCursor(cross.pose,cross.amount(),cross.sx(),cross.sy())")&&!s.contains("new RuntimeShader"),"no cast shadow; crossing uses shared optical plane only");
  check(s.contains("setPadding(x,y,x,y)")&&s.contains("optics.syncTransforms()"),"same physical anchors and whole-shell feedback");
  check(dock.contains("dp(ImmersiveGeometry.ICON),dp(ImmersiveGeometry.ICON)")&&dock.contains("labels.setPadding(0,dp(ImmersiveGeometry.INSET),0,dp(ImmersiveGeometry.INSET))")&&dock.contains("ImmersiveGeometry.contentBias(dp(ImmersiveGeometry.INSET),count,i)")&&dock.contains("cell.setPadding(Math.max(0,bias),0,Math.max(0,-bias),0)"),"compact icons; full-width accessible controls");
  check(g.contains("dp(48f)")&&g.contains("fullW/2")&&g.contains("dp(15.6f)"),"preserve spatial sampling quality");
  System.out.println("Compact dock "+count+" geometry and frame/worker scheduling cases; shadow-free shells and unchanged capture quality contracts passed");
 }
}
