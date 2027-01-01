package cn.rickystudio.classbell;

import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Ringtone.getTitle uses a prepared player. Keep only the strings, for one foreground session. */
final class ToneTitles {
 static final class Pair {
  final String a,b,start,end;
  Pair(Context c,String a,String b){
   this.a=a;this.b=b;
   start=Sound.title(c,a);
   end=a.equals(b)?start:Sound.title(c,b);
  }
 }
 private static final ExecutorService worker=new ThreadPoolExecutor(0,1,10,TimeUnit.SECONDS,
  new LinkedBlockingQueue<>(),r->new Thread(r,"ClassBellToneTitles"));
 private final Handler main=new Handler(Looper.getMainLooper());
 private Pair cached;
 private int generation;
 private boolean observing,valid;
 private final ContentObserver changes=new ContentObserver(main){
  @Override public void onChange(boolean self){clear();}
 };
 private void clear(){generation++;cached=null;}
 void resume(Main owner){
  // Wait until the first traversal. Do not wait for the worker from the UI thread.
  int token=generation;
  owner.frame.postOnAnimation(()->main.post(()->{
   if(token!=generation||!owner.foreground)return;
   Context app=owner.getApplicationContext();
   try{
    for(Uri uri:new Uri[]{Settings.System.DEFAULT_NOTIFICATION_URI,Settings.System.DEFAULT_ALARM_ALERT_URI,
                           Settings.System.DEFAULT_RINGTONE_URI,Uri.parse("content://media")}){
     app.getContentResolver().registerContentObserver(uri,true,changes);
     observing=true;
    }
    valid=true;
   }catch(RuntimeException unavailable){return;}
   if(cached!=null)return;
   String a=Sound.tone(app,true),b=Sound.tone(app,false);
   worker.execute(()->{
    Pair pair=new Pair(app,a,b);
    main.post(()->{if(token==generation&&cached==null)cached=pair;});
   });
  }));
 }
 Pair read(Context context){
  String a=Sound.tone(context,true),b=Sound.tone(context,false);
  if(valid&&cached!=null&&cached.a.equals(a)&&cached.b.equals(b))return cached;
  // A very early tap or a changed URI still gets the original exact titles, never placeholders.
  Pair fresh=new Pair(context,a,b);
  if(valid){generation++;cached=fresh;}
  return fresh;
 }
 void pause(Context context){
  clear();valid=false;
  if(observing){
   context.getApplicationContext().getContentResolver().unregisterContentObserver(changes);
   observing=false;
  }
 }
}
