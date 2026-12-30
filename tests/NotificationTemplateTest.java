package cn.rickystudio.classbell;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
/** Source-contract regression: restore the pre-action system-owned live notification template. */
public final class NotificationTemplateTest {
 static void require(boolean yes,String label){if(!yes)throw new AssertionError(label);}
 static void verify(String file,boolean daily)throws Exception{
  String source=new String(Files.readAllBytes(Paths.get("src/cn/rickystudio/classbell/"+file+".java")),StandardCharsets.UTF_8);
  int first=source.indexOf("Notification.Builder b=new Notification.Builder("),last=source.indexOf("notify(CARD,b.build())",first);
  require(first>=0&&last>first,file+" live builder");String live=source.substring(first,last);
  String[] required={".setSmallIcon(cn.rickystudio.classbell.probe.R.drawable.bell)",".setContentTitle(",".setContentText(",".setContentIntent(",".setDeleteIntent(",".setOngoing(true)",".setOnlyAlertOnce(true)",".setWhen(",".setShowWhen(true)",".setUsesChronometer(true)",".setChronometerCountDown(true)",".setCategory(Notification.CATEGORY_STOPWATCH)","android.requestPromotedOngoing", "android.shortCriticalText", "b.addExtras(request)",daily?".setWhen(st.end)":".setWhen(start+Timeline.countdownEnd(phase))"};
  for(String token:required)require(live.contains(token),file+" missing "+token);
  for(String excluded:new String[]{"setColor(","setStyle(","setCustomContentView(","setCustomBigContentView(","setCustomHeadsUpContentView("})require(!live.contains(excluded),file+" changed OEM template: "+excluded);
  if(daily)require(!live.contains("addAction("),"daily always no-action");else{require(live.contains("if(ProbeTemplate.action(template(c)))b.addAction(closeAction(c,closePi(c,start,phase)));"),"only explicit probe B adds historical action");require(live.indexOf("addAction(")==live.lastIndexOf("addAction("),"only one test action");}
  require(source.contains("CLOSE.equals("),file+" legacy pending action safety handler removed");
  System.out.println(file+": native live template retained; "+(daily?"daily no-action":"probe A/B explicit guard"));
 }
 public static void main(String[] args)throws Exception{verify("Cue",false);verify("Daily",true);}
}
