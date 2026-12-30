package cn.rickystudio.classbell;
public final class BellPlaybackTest {
 static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
 static class Fake implements BellPlayback.Backend{boolean systemOk,mediaOk,throwsSystem;int system,stop,media;public boolean ringtone(){system++;if(throwsSystem)throw new IllegalStateException();return systemOk;}public void stopRingtone(){stop++;}public boolean media(){media++;check(system==0||stop==1,"stop old sound before fallback");return mediaOk;}}
 public static void main(String[] args){
  check(BellPlayback.volume("",70)==0&&BellPlayback.volume("selected",0)==70&&BellPlayback.volume("selected",45)==45&&BellPlayback.volume("selected",150)==100,"explicit tone and hidden volume policy");
  check(BellPlayback.audible(true,true,true,"selected",0)&&!BellPlayback.audible(false,true,true,"selected",70)&&!BellPlayback.audible(true,false,true,"selected",70)&&!BellPlayback.audible(true,true,false,"selected",70)&&!BellPlayback.audible(true,true,true,"",70),"respect ringer/stream/DND/explicit off");
  Fake a=new Fake();a.systemOk=true;check(BellPlayback.play(a,true)&&a.system==1&&a.media==0&&a.stop==0,"platform ringtone without duplicate playback");
  Fake b=new Fake();b.mediaOk=true;check(BellPlayback.play(b,true)&&b.system==1&&b.stop==1&&b.media==1,"provider failure uses single fallback");
  Fake c=new Fake();c.throwsSystem=true;c.mediaOk=true;check(BellPlayback.play(c,true)&&c.stop==1&&c.media==1,"exception fallback");
  Fake d=new Fake();d.mediaOk=true;check(BellPlayback.play(d,false)&&d.system==0&&d.stop==0&&d.media==1,"legacy API volume-capable backend");
  Fake e=new Fake();check(!BellPlayback.play(e,true)&&e.system==1&&e.stop==1&&e.media==1,"failure remains honest");
  System.out.println("Bell playback policy, explicit selection/hidden legacy zero, fallback and no duplicate playback passed");
 }
}
