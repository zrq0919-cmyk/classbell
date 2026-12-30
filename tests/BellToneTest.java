package cn.rickystudio.classbell;
public final class BellToneTest {
 static void check(boolean b,String key){if(!b)throw new AssertionError(key);}
 public static void main(String[] args)throws Exception{
  check(BellTone.key(true).equals("startTone")&&BellTone.key(false).equals("endTone"),"independent keys");
  check(BellTone.entering(Schedule.IN)&&!BellTone.entering(Schedule.BREAK)&&!BellTone.entering(Schedule.DONE)&&!BellTone.entering(Schedule.BEFORE),"phase route");
  check(BellTone.resolve(null,"old","default").equals("old"),"legacy retained");check(BellTone.resolve(null,"","default").equals(""),"legacy silent retained");check(BellTone.resolve(null,null,"default").equals("default"),"new default");
  check(BellTone.resolve("new-start","old","default").equals("new-start")&&BellTone.resolve("new-end","old","default").equals("new-end"),"distinct new selection");check(BellTone.resolve("","old","default").isEmpty(),"explicit per-phase mute wins");
  String sound=new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("src/cn/rickystudio/classbell/Sound.java")),java.nio.charset.StandardCharsets.UTF_8),main=new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("src/cn/rickystudio/classbell/Main.java")),java.nio.charset.StandardCharsets.UTF_8);
  check(sound.contains("getInt(\"volume\",70)")&&sound.contains("getInt(\"vibration\",2)")&&!sound.contains("putInt(\"volume\"")&&!sound.contains("putInt(\"vibration\""),"legacy volume/vibration preserved");
  check(main.contains("section(\"上下课铃\"")&&main.contains("compactInfoRow(\"上课铃\"")&&main.contains("compactInfoRow(\"下课铃\"")&&!main.contains("infoRow(\"试听\"")&&!main.contains("section(\"震动强度\""),"only ringtone chooser rows");
  System.out.println("Independent start/end/finish tone routing and legacy/silent selection migration passed");
 }
}
