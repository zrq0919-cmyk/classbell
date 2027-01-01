"""Replay the actual cache policies with synchronous Android boundary stubs and a queued executor."""
import subprocess
from pathlib import Path

src = Path("src/cn/rickystudio/classbell")
out = Path("out/render-cache-replay")
out.mkdir(parents=True, exist_ok=True)
titles = (src/"ToneTitles.java").read_text(encoding="utf8")
titles = titles[titles.index("final class ToneTitles"):]
base = (src/"DialSurface.java").read_text(encoding="utf8")
base = base[base.index(" static final class Base"):base.index(" static float outline")]
# Preserve production lookup and invalidation. Only dispatch is controlled by the test.
a = titles.index(" private static final ExecutorService worker")
b = titles.index(" private final Handler main", a)
titles = titles[:a] + " static final Queue worker=new Queue();\n" + titles[b:]
code = """
class Uri { static Uri parse(String value){return new Uri();} }
class Settings { static class System {
 static final Uri DEFAULT_NOTIFICATION_URI=new Uri(),DEFAULT_ALARM_ALERT_URI=new Uri(),DEFAULT_RINGTONE_URI=new Uri();
}}
class Looper { static Looper getMainLooper(){return new Looper();} }
class Handler { Handler(Looper l){} void post(Runnable r){r.run();} }
class ContentObserver { ContentObserver(Handler h){} public void onChange(boolean self){} }
class Queue {
 final java.util.ArrayDeque<Runnable> tasks=new java.util.ArrayDeque<>();
 void execute(Runnable r){tasks.add(r);}
 void drain(){while(!tasks.isEmpty())tasks.remove().run();}
}
class Context {
 boolean denied; ContentObserver observer;
 Context getContentResolver(){return this;}
 Context getApplicationContext(){return this;}
 void registerContentObserver(Uri u,boolean children,ContentObserver o){
  if(denied)throw new SecurityException();
  observer=o;
 }
 void unregisterContentObserver(ContentObserver o){if(o!=observer)throw new AssertionError();observer=null;}
}
class Main extends Context {
 boolean foreground=true; Main frame=this;
 void postOnAnimation(Runnable r){r.run();}
}
class Sound {
 static String a="default",b=a;
 static int calls;
 static String tone(Context c,boolean first){return first?a:b;}
 static String title(Context c,String uri){calls++;return uri.isEmpty()?"off":uri;}
}
class Bitmap {
 int bytes=4096;
 int getWidth(){return 100;}
 int getAllocationByteCount(){return bytes;}
}
""" + titles + """
class Replay {
""" + base + """
 static int checks;
 static void check(boolean ok){if(!ok)throw new AssertionError("case "+(checks+1));checks++;}
 public static void main(String[] args){
  Main m=new Main();ToneTitles cache=new ToneTitles();
  cache.resume(m);ToneTitles.worker.drain();
  ToneTitles.Pair both=cache.read(m);
  check(Sound.calls==1&&both.start.equals(both.end));
  check(cache.read(m)==both);
  m.observer.onChange(false);check(cache.read(m)!=both&&Sound.calls==2);
  Sound.b="";check(cache.read(m).end.equals("off"));
  Sound.a="other";check(cache.read(m).start.equals("other"));
  cache.pause(m);check(m.observer==null);
  cache.resume(m);cache.pause(m);ToneTitles.worker.drain();
  int before=Sound.calls;cache.read(m);check(Sound.calls==before+2);
  cache.resume(m);Sound.b="new";ToneTitles.Pair early=cache.read(m);ToneTitles.worker.drain();
  check(cache.read(m)==early&&early.end.equals("new"));
  cache.pause(m);m.denied=true;cache.resume(m);
  check(cache.read(m)!=cache.read(m));cache.pause(m);
  Base face=new Base();Bitmap first=new Bitmap();
  face.put(first,false,.65f);check(face.get(100,false,.65f)==first);
  check(face.get(101,false,.65f)==null);check(face.get(100,true,.65f)==null);
  check(face.get(100,false,.64f)==null);
  face.clear();check(face.get(100,false,.65f)==null);
  first.bytes=4*1024*1024+1;face.put(first,true,.7f);check(face.get(100,true,.7f)==null);
  System.out.println("Foreground title and static dial caches: "+checks+" checks passed");
 }
}
"""
java = out/"Replay.java"
java.write_text(code, encoding="utf8")
subprocess.run(["javac","-encoding","UTF-8","-d",out,java], check=True)
subprocess.run(["java","-cp",out,"Replay"], check=True)

