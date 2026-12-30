package cn.rickystudio.classbell;
import android.app.*;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import android.net.Uri;
import android.media.AudioAttributes;
import android.service.notification.StatusBarNotification;
public final class Cue extends BroadcastReceiver {
 static final String STATE="session", LIVE="current_phase", RING="class_bell", DISMISS="dismiss", CLOSE="closePhase";
 static final int CARD=61, ALERT=62;
 static android.content.SharedPreferences p(Context c){return c.getSharedPreferences(STATE,0);}
 static AlarmManager alarm(Context c){return c.getSystemService(AlarmManager.class);}
 static NotificationManager nm(Context c){return c.getSystemService(NotificationManager.class);}
 static PendingIntent main(Context c){return PendingIntent.getActivity(c,1,new Intent(c,Main.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);}
 static PendingIntent pi(Context c,String action,long start){
  Intent i=new Intent(c,Cue.class).setAction(action).setData(Uri.parse("classbell://"+action+"/"+start));
  return PendingIntent.getBroadcast(c,2,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 }
 static PendingIntent closePi(Context c,long start,int phase){
  Intent i=new Intent(c,Cue.class).setAction(CLOSE).setData(Uri.parse("classbell://"+CLOSE+"/"+start+"/"+phase)).putExtra("token",start).putExtra("phase",phase);
  return PendingIntent.getBroadcast(c,3,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 }
 static Notification.Action closeAction(Context c,PendingIntent click){
  // Platform owns expanded notification button styling. No custom or fake system overlay.
  return new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(c,cn.rickystudio.classbell.probe.R.drawable.ic_close),"关闭本次",click).build();
 }
 static boolean exact(Context c){return Build.VERSION.SDK_INT<31||alarm(c).canScheduleExactAlarms();}
 static void setup(Context c){
  NotificationChannel live=new NotificationChannel(LIVE,"实时倒计时",NotificationManager.IMPORTANCE_DEFAULT);
  live.setSound(null,null);live.enableVibration(false);nm(c).createNotificationChannel(live);
  NotificationChannel ring=new NotificationChannel(RING,"上下课铃声",NotificationManager.IMPORTANCE_HIGH);
  ring.enableVibration(true);ring.setVibrationPattern(new long[]{0,160,90,220});ring.setSound(Settings.System.DEFAULT_NOTIFICATION_URI,new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).build());nm(c).createNotificationChannel(ring);
 }
 static void stop(Context c){long s=p(c).getLong("start",0);if(s!=0)alarm(c).cancel(pi(c,"cue",s));p(c).edit().clear().commit();nm(c).cancel(CARD);nm(c).cancel(ALERT);}
 static int template(Context c){return ProbeTemplate.normalize(p(c).getInt("probeTemplate",ProbeTemplate.NO_ACTION));}
 static void start(Context c){start(c,template(c));}
 static void start(Context c,int selected){if(Daily.mode(c)!=ReminderMode.STOPPED)return;stop(c);p(c).edit().putLong("start",System.currentTimeMillis()).putInt("phase",-1).putInt("probeTemplate",ProbeTemplate.normalize(selected)).commit();sync(c);}
 static void sync(Context c){
  long start=p(c).getLong("start",0);if(start==0)return;
  long now=System.currentTimeMillis();int phase=Timeline.phase(now-start);
  if(p(c).getInt("phase",-1)==phase)return;
  if(!exact(c)||!nm(c).areNotificationsEnabled()){stop(c);return;}
  try{
   if(phase<5){
    long end=start+Timeline.END[phase]*1000L;
    // This is an explicitly enabled sequence of alarm-clock cues, not polling.
    alarm(c).setAlarmClock(new AlarmManager.AlarmClockInfo(end,main(c)),pi(c,"cue",start));
    present(c,start,phase);
   }else nm(c).cancel(CARD);
   if(Timeline.ring(phase)){
    String txt=phase==5?"今日课程已结束":phase==2?"下课时间到了":"上课时间到了";
    nm(c).notify(ALERT,new Notification.Builder(c,RING).setContentTitle(txt)
      .setContentText(phase==5?"本次模拟课表已完成":phase==2?"休息一分钟":"本节两分钟")
      .setSmallIcon(cn.rickystudio.classbell.probe.R.drawable.bell).setContentIntent(main(c))
      .setAutoCancel(true).setTimeoutAfter(phase==5?60000:10000).build());
   }
   p(c).edit().putInt("phase",phase).commit();
  }catch(SecurityException ex){stop(c);}
 }
 static boolean textFirst(Context c){return c.getSharedPreferences("ui",0).getBoolean("textFirst",false);}
 static void present(Context c,long start,int phase){
  if(phase<0||phase>=5)return;
  if(!p(c).getBoolean("hidden",false)&&CardScope.showProbe(p(c).getInt("hiddenPhase",-1),phase)){
     Notification.Builder b=new Notification.Builder(c,LIVE).setSmallIcon(cn.rickystudio.classbell.probe.R.drawable.bell)
      .setContentTitle(Timeline.LABEL[phase]).setContentText(phase==1||phase==4?"距离下课":"距离上课")
      .setContentIntent(main(c)).setDeleteIntent(pi(c,DISMISS,start)).setOngoing(true).setOnlyAlertOnce(true)
      .setWhen(start+Timeline.countdownEnd(phase)).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true).setCategory(Notification.CATEGORY_STOPWATCH);
     if(ProbeTemplate.action(template(c)))b.addAction(closeAction(c,closePi(c,start,phase)));
     if(Build.VERSION.SDK_INT>=36){ Bundle request=new Bundle();request.putBoolean("android.requestPromotedOngoing",true);if(textFirst(c))request.putCharSequence("android.shortCriticalText",Timeline.LABEL[phase]);b.addExtras(request);}
     nm(c).notify(CARD,b.build());
    }
 }
 static void refreshCard(Context c){
  long start=p(c).getLong("start",0);if(start<=0)return;
  try{present(c,start,Timeline.phase(System.currentTimeMillis()-start));}catch(SecurityException ignored){}
 }
 static String diagnostic(Context c){
  if(Build.VERSION.SDK_INT<36)return "此系统未提供 Android 标准实时通知接口";
  NotificationManager n=nm(c);boolean allow=n.canPostPromotedNotifications();NotificationChannel channel=n.getNotificationChannel(LIVE);
  String head="实时通知权限："+(allow?"允许":"未允许")+"\n通知频道重要性："+(channel==null?"无":channel.getImportance());
  for(StatusBarNotification sb:n.getActiveNotifications())if(sb.getId()==CARD||sb.getId()==Daily.CARD){
   Notification card=sb.getNotification();boolean active=(card.flags&Notification.FLAG_PROMOTED_ONGOING)!=0;int actions=card.actions==null?0:card.actions.length;
   String eligible="未知";try{eligible=card.hasPromotableCharacteristics()?"是":"否";}catch(LinkageError|RuntimeException ignored){}
   return head+"\n当前模板："+(sb.getId()==CARD?ProbeTemplate.label(template(c)):"日常（无关闭按钮）")+"\n符合提升特征："+eligible+" · 系统提升："+(active?"是":"否")+"\n操作按钮："+actions+" · 类别："+card.category+"\n短文字优先："+(textFirst(c)?"是":"否");}
  return head+"\n尚无活动通知";
 }
 @Override public void onReceive(Context c,Intent i){
  long start=p(c).getLong("start",0);
  if(CLOSE.equals(i.getAction())){
   int expected=i.getIntExtra("phase",-1),current=Timeline.phase(System.currentTimeMillis()-start);
   if(CardScope.probeMatches(i.getLongExtra("token",0),start,expected,current)){p(c).edit().putInt("hiddenPhase",expected).commit();nm(c).cancel(CARD);}return;
  }
  if(start<=0||i.getData()==null||!String.valueOf(start).equals(i.getData().getLastPathSegment()))return;
  if(DISMISS.equals(i.getAction())){p(c).edit().putBoolean("hidden",true).apply();return;}
  if("cue".equals(i.getAction()))sync(c);
 }
}
