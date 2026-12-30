package cn.rickystudio.classbell;
public final class DockMotionTest {
 static void check(boolean v,String what){if(!v)throw new AssertionError(what);}
 public static void main(String[]args){
  check(DockMotion.spring(0)==0&&DockMotion.spring(1)==1&&DockMotion.release(0)==0&&DockMotion.release(1)==1,"endpoints");
  float peak=0,releasePeak=0;for(int i=0;i<=1000;i++){float t=i/1000f;float v=DockMotion.spring(t);check(v>=0&&v<1.06f,"bounded spring");peak=Math.max(peak,v);releasePeak=Math.max(releasePeak,DockMotion.release(t));}check(peak>1&&releasePeak>1,"elastic overshoot");
  for(int w=180;w<900;w++)for(int cell=0;cell<3;cell++)check(DockMotion.hit((cell+.5f)*w/3,w,3)==cell,"equal hit areas");
  check(DockMotion.drag(-100,180,12)>-12&&DockMotion.drag(300,180,12)<192&&DockMotion.drag(90,180,12)==90,"rubber drag");
  DockMotion.Route r=new DockMotion.Route(0);int a=r.request(1),b=r.request(2);check(!r.accepts(a,1)&&r.accepts(b,2),"latest page only");int c=r.request(0);check(!r.accepts(b,2)&&r.accepts(c,0),"reverse tap cancels stale fade");
  check(!DockMotion.enabled(false,true)&&!DockMotion.enabled(true,false)&&DockMotion.enabled(true,true),"reduced motion");
  check(DockMotion.OUT_MS+DockMotion.IN_MS<=250,"short fade through");System.out.println("Dock press/release, bounded spring, hit geometry, rubber drag and latest-wins cut passed");
 }
}
