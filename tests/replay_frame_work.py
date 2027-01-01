"""Replay real drawing decisions with Android calls recorded by small host stubs."""
from pathlib import Path
import subprocess as sp

src = Path("src/cn/rickystudio/classbell")
out = Path("out/frame-work")
out.mkdir(parents=True, exist_ok=True)
chart = (src/"UsageChart.java").read_text(encoding="utf8")
glass = (src/"SharedGlass.java").read_text(encoding="utf8")
def part(s, a, b):
    start = s.index(a)
    return s[start:s.index(b, start)]

main = (src/"Main.java").read_text(encoding="utf8")
warm = part(main, ' boolean chartWarmAllowed=', ' @Override protected void onStop()')
warm = warm.replace('android.app.ActivityManager','Manager').replace('android.graphics.Bitmap','Bitmap')
warm = warm.replace('android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);','')
code = """package cn.rickystudio.classbell;
import java.util.*;
class FrameWork {
 static void check(boolean valid){if(!valid)throw new AssertionError();}
 static class View{
  int x,width=200;
  int getPaddingLeft(){return 10;}int getPaddingRight(){return 10;}
  int getWidth(){return width;} int getHeight(){return 60;}
  void getLocationInWindow(int[] pos){pos[0]=x;pos[1]=10;}
  int getScrollY(){return x;}
  boolean isLayoutRequested(){return false;}
  View getChildAt(int ignored){return this;}
 }
 static class Warm {
  static class Bitmap{}
  static class Manager {boolean low; boolean isLowRamDevice(){return low;}}
  static class Thread {Runnable work;Thread(Runnable r,String name){work=r;} void start(){work.run();}}
  static class UsageChart {static Bitmap makeBase(int size,boolean night,float edge){check(size==180);return new Bitmap();}}
  static class DialSurface {static float outline(float density,float scale){return density/scale;}}
  final Manager manager=new Manager();
  boolean wide;boolean landscape(){return wide;}
  Manager getSystemService(Class<?> cls){return manager;}
  Warm getResources(){return this;} Warm getDisplayMetrics(){return this;} float density=1;
  int dp(int d){return d;}
  boolean foreground=true,night;int page=2;
  View content=new View(); Runnable pending;
  final Warm handler=this,chartBase=this;
  void post(Runnable r){pending=r;}
  Bitmap value;
  Bitmap get(int size,boolean dark,float edge){return value;}
  void put(Bitmap b,boolean dark,float edge){value=b;}
""" + warm + """
  static void checkPublication(){
   for(int n=0;n<10;n++){
    Warm w=new Warm();
    if(n==1)w.manager.low=true;
    if(n==9)w.wide=true;
    w.warmTimerNeighbor();
    if(n==1||n==9){check(w.pending==null);continue;}
    Bitmap live=new Bitmap();
    if(n==2)w.chartWarmAllowed=false;
    if(n==3)w.foreground=false;
    if(n==4)w.content=new View();
    if(n==5)w.content.width++;
    if(n==6)w.night=true;
    if(n==7)w.page=3;
    if(n==8)w.value=live;
    w.pending.run();
    if(n==8)check(w.value==live);else check((w.value!=null)==(n==0));
   }
   System.out.println("Chart preparation: 10 cache, landscape, low RAM and stale publication cases passed.");
  }
 }
 static class Dock extends View{
  boolean held,dirty,working,queued,nativeReady=true,materialNight,night;
  View source=new View(),currentBody=source;
  Object tabCapture,capture;
  int revision,requestSerial,requests;
  TabBackdrop tab=new TabBackdrop();
  int[] materialGeometry; Dock(){materialGeometry=geometry(currentBody).clone();}
  void requestBackdrop(){dirty=true;requests++;}
  boolean stable(){return true;}
  void cancelTabCapture(){} void removeCallbacks(Object x){}
""" + part(glass,' final int[] location=', ' boolean stable()') + part(glass,' void setCapturePaused(', ' void whenMaterialReady(') + """
 }
 static class Color{
  static int red(int c){return c>>16&255;}static int green(int c){return c>>8&255;}
  static int blue(int c){return c&255;}static int alpha(int c){return c>>>24;}
 }
 static class Lens{
  static class Shader{
   int calls;
   Map<String,String> values=new HashMap<>();
   void setFloatUniform(String key,float... v){calls++;values.put(key,Arrays.toString(v));}
  }
  Shader shader=new Shader();Object glyphShader;
  boolean lensRight,lensGlobal,materialNight;
  int glyphLeft,glyphRight;
  float lensMix,lensX,lensY,lensW,lensH,lensSX,lensSY;
""" + part(glass,' void setLensUniforms()', ' String raw()') + """
  void pose(int i){
    lensGlobal=i%93<17;lensRight=i%127<40;materialNight=i%411<215;
    glyphShader=i%121<30?null:this;glyphLeft=(i/60)%3;glyphRight=(i/85)%2;
    lensMix=(i%100)/100f;lensX=i;lensY=2;lensW=23;lensH=17;lensSX=1;lensSY=1+lensMix;
  }
  void replay(){
   Lens full=new Lens();
   Shader incremental=shader,reference=full.shader;
   for(int i=0;i<10000;i++){
    pose(i);setLensUniforms(i%311==0);
    full.pose(i);reference.values.clear();full.setLensUniforms();
    check(reference.values.size()==7&&incremental.values.equals(reference.values));
   }
   check(incremental.calls<reference.calls/2);
   System.out.println("Lens writes over 10000 poses: "+reference.calls+" full, "+incremental.calls+" cached. Same final bindings on every pose.");
  }
 }
 static class Chart {
  static class Bitmap {}
  int renders,callbacks,draws;
  Data shown,rasterData; Bitmap diskBitmap; String durationText;
  boolean displayed;
  void setContentDescription(String s){} void invalidate(){draws++;}
  Bitmap renderDisk(Data next){renders++;return new Bitmap();}
  Chart delegate=this;void changed(Data next){callbacks++;}
""" + part(chart,' static final class Data', ' interface Delegate') + part(chart,' void publish(Data next)', ' void toggle()') + """
  Data data(long a,long b,long total,boolean mode,String name,int color){
   return new Data(mode,Map.of("a",a,"b",b),Map.of("a",color),Map.of("a",name),total);
  }
  void replay(){
   for(int i=0;i<3600;i++)publish(data(10000,10000,3000+i,false,"A",1));
   check(draws==1&&renders==1&&callbacks==1&&shown.total==6599);
   for(int i=1;i<=25;i++)publish(data(10000+i,10000,6599,false,"A",1));
   check(renders>1&&renders<5&&callbacks==1&&shown.elapsed==20025);
   publish(data(10025,10000,60000,false,"A",1));check(callbacks==2);
   publish(data(10025,10000,60000,false,"B",1));check(callbacks==3);
   publish(data(10025,10000,60000,false,"B",2));check(callbacks==4);
   Bitmap ready=new Bitmap();
   publish(data(10025,10000,60000,true,"B",2),ready);
   check(displayed&&callbacks==5&&diskBitmap==ready);
   publish(data(60000,10000,60000,true,"B",2));check(callbacks==6);
   publish(data(0,0,0,false,"B",2));check(callbacks==7&&!displayed);
  }
 }
 public static void main(String[] args){
  new Chart().replay();new Lens().replay();Warm.checkPublication();
  for(int mode=0;mode<9;mode++){
   Dock d=new Dock();
   if(mode==1)d.working=true;
   if(mode==2)d.tab.begin(true);
   if(mode==3)d.queued=true;
   if(mode==4)d.nativeReady=false;
   d.setCapturePaused(true);
   if(mode==5)d.source.x++;
   if(mode==6)d.night=true;
   if(mode==7)d.currentBody=new View();
   if(mode==8)d.dirty=true;
   d.setCapturePaused(false);
   check(d.requests==(mode==0?0:1)&&d.materialGeometry[0]==0);
  }
  for(int hz:new int[]{60,90,120,144}){
   for(int i=1;i<=250;i++){
    DockMotion.Cursor start=new DockMotion.Cursor(40,25,72,44),end=new DockMotion.Cursor(252,25,44,44);
    DragLensMotion.Cross c=new DragLensMotion.Cross(start,end,70,1,0,0,0);
    for(int j=0;j<3;j++){
     for(int k=0;k<1+(i+j*11)%(hz/3);k++)c.step(1d/hz);
     DockMotion.Cursor was=c.pose;
     c=new DragLensMotion.Cross(was,j%2==0?start:end,70,1,c.amount(),c.jelly(),c.velocity());
     check(c.pose==was);
    }
    for(int k=0;k<4*hz;k++){
     c.step(1d/hz);
     check(Float.isFinite(c.pose.x)&&c.sx()>0&&c.sy()>0);
    }
    check(!c.active()&&Math.abs(c.pose.x-start.x)<.01&&c.amount()==0);
   }
   int swaps=0;boolean prev=false;
   for(int k=0;k<=hz;k++){
    ChartFlip.Frame f=ChartFlip.at(Math.round(1000d*k/hz));
    if(prev!=f.back)swaps++;prev=f.back;
    float t=k*1000f/hz/SwitchGeometry.TOGGLE_MS;
    check(f.scale>=1&&f.shine>=0&&SwitchGeometry.thumbWidth(SwitchGeometry.travel(t),SwitchGeometry.press(t))>0);
   }
   check(swaps==1);
  }
  System.out.println("Chart: 3600 stable updates, drift and labels. Dock: 9 resume cases, 1000 reversals at 60/90/120/144 Hz. Flip and switch geometry passed.");
 }
}"""
fixture=out/"FrameWork.java"
fixture.write_text(code,encoding="utf8")
files=["DockStyle","DragLensMotion","DockMotion","ImmersiveGeometry","DialGeometry","TabBackdrop","SwitchGeometry","ChartFlip"]
sp.run(["javac","-encoding","UTF-8","-d",out,fixture,*[src/(f+".java") for f in files]],check=True)
sp.run(["java","-cp",out,"cn.rickystudio.classbell.FrameWork"],check=True)
