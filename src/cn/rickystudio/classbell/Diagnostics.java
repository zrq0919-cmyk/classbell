package cn.rickystudio.classbell;
import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
/** Local, bounded, opt-in export only. No content, identifiers, exception messages or network. */
final class Diagnostics{
 static final int LIMIT=32*1024,MAX_EVENT=8*1024;
 static volatile Context context;
 static final Object LOCK=new Object();
 static final ThreadPoolExecutor worker=new ThreadPoolExecutor(0,1,15,TimeUnit.SECONDS,new ArrayBlockingQueue<Runnable>(48),r->{Thread t=new Thread(r,"ClassBellDiagnostics");t.setDaemon(true);return t;},new ThreadPoolExecutor.DiscardOldestPolicy());
 static synchronized void install(Context c){
  if(context!=null)return;context=c.getApplicationContext();
  final Thread.UncaughtExceptionHandler original=Thread.getDefaultUncaughtExceptionHandler();
  Thread.setDefaultUncaughtExceptionHandler((thread,error)->{
   try{append("CRASH "+stack(error));}catch(Throwable ignored){}
   finally{if(original!=null)original.uncaughtException(thread,error);else{android.os.Process.killProcess(android.os.Process.myPid());System.exit(10);}}
  });
  String version="unknown";try{version=c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName;}catch(Exception ignored){}
  event("start version="+version+" SDK="+Build.VERSION.SDK_INT+" model="+Build.MODEL);
  if(Build.VERSION.SDK_INT>=30)try{worker.execute(()->Api30.collect());}catch(RuntimeException ignored){}
 }
 static String stack(Throwable error){
  StringBuilder b=new StringBuilder();for(int cause=0;error!=null&&cause<3;cause++,error=error.getCause()){
   b.append(error.getClass().getName());StackTraceElement[] frames=error.getStackTrace();
   for(int i=0;i<Math.min(36,frames.length);i++)b.append("\n  at ").append(frames[i]);
   if(error.getCause()!=null)b.append("\nCaused by: ");
  }return b.toString();
 }
 static void event(String message){if(context==null)return;try{worker.execute(()->append(message));}catch(RuntimeException ignored){}}
 static void fallback(String name,Throwable e){event(name+" "+e.getClass().getSimpleName());}
 static File current(){return new File(context.getFilesDir(),"diagnostic.log");}
 static File previous(){return new File(context.getFilesDir(),"diagnostic.previous.log");}
 static void append(String message){
  if(context==null)return;
  try{synchronized(LOCK){
   byte[] bytes=(java.time.Instant.now()+" "+message+"\n").getBytes(StandardCharsets.UTF_8);
   if(bytes.length>MAX_EVENT)bytes=java.util.Arrays.copyOf(bytes,MAX_EVENT);
   File file=current();if(file.length()+bytes.length>LIMIT){File old=previous();if(old.exists()&&!old.delete())return;if(!file.renameTo(old))return;}
   try(FileOutputStream out=new FileOutputStream(file,true)){out.write(bytes);}
  }}catch(IOException|RuntimeException ignored){}
 }
 static String snapshot(){
  if(context==null)return "";
  synchronized(LOCK){StringBuilder b=new StringBuilder();for(File f:new File[]{previous(),current()})if(f.isFile())try(InputStream in=new FileInputStream(f)){
   ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[4096];int remaining=LIMIT;
   for(int n;remaining>0&&(n=in.read(buf,0,Math.min(remaining,buf.length)))>0;remaining-=n)out.write(buf,0,n);
   b.append(new String(out.toByteArray(),StandardCharsets.UTF_8));
  }catch(IOException|RuntimeException ignored){}return b.toString();}
 }
 static final class Api30{
  static void collect(){try{
   Context c=context;ActivityManager mgr=c.getSystemService(ActivityManager.class);if(mgr==null)return;
   android.content.SharedPreferences state=c.getSharedPreferences("diagnostic_state",Context.MODE_PRIVATE);
   long since=state.getLong("exit_time",0),newest=since;
   for(android.app.ApplicationExitInfo e:mgr.getHistoricalProcessExitReasons(null,0,8)){
    long time=e.getTimestamp();if(time<=since)continue;newest=Math.max(newest,time);
    append("previous process exit reason="+e.getReason()+" status="+e.getStatus()+" time="+java.time.Instant.ofEpochMilli(time));
   }state.edit().putLong("exit_time",newest).apply();
  }catch(RuntimeException|LinkageError ignored){}}
 }
 private Diagnostics(){}
}
