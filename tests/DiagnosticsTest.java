package cn.rickystudio.classbell;
import java.nio.file.*;
public class DiagnosticsTest{
 static void ok(boolean condition){if(!condition)throw new AssertionError("diagnostic contract");}
 public static void main(String[] args)throws Exception{
  String d=Files.readString(Paths.get("src/cn/rickystudio/classbell/Diagnostics.java"));
  String m=Files.readString(Paths.get("src/cn/rickystudio/classbell/Main.java"));
  String manifest=Files.readString(Paths.get("AndroidManifest.xml"));
  ok(d.contains("LIMIT=32*1024")&&d.contains("MAX_EVENT=8*1024")&&d.contains("file.renameTo(old)")&&d.contains("remaining=LIMIT"));
  ok(d.contains("original.uncaughtException(thread,error)")&&d.contains("getStackTrace()")&&!d.contains("getMessage()")&&!d.contains("printStackTrace"));
  ok(d.contains("getHistoricalProcessExitReasons(null,0,8)")&&!d.contains("getTraceInputStream()")&&!d.contains("getDescription()"));
  ok(m.contains("Intent.ACTION_CREATE_DOCUMENT")&&m.contains("exportDiagnostics(data.getData())")&&m.contains("Diagnostics.snapshot()"));
  // The 0.9.17 device crash was Activity.performRestart requerying a closed ringtone cursor.
  String tone=m.substring(m.indexOf("void chooseTone(boolean entering)"),m.indexOf("void systemTonePicker(boolean entering)"));
  ok(tone.contains("new android.media.RingtoneManager(getApplicationContext())")&&!tone.contains("new android.media.RingtoneManager(this)")&&tone.contains("cursor=manager.getCursor()")&&tone.contains("finally{if(cursor!=null)try{cursor.close();"));
  ok(!manifest.contains("android.permission.INTERNET")&&manifest.contains("cn.rickystudio.classbell.ClassBellApp"));
  System.out.println("Diagnostics: bounded local data, delegated crash, exit info and user-selected export checks passed");
 }
}
