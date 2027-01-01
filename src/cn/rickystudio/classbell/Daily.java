package cn.rickystudio.classbell;

import android.app.*;
import android.content.*;
import android.os.*;
import android.net.Uri;
import java.time.ZoneId;

public final class Daily extends BroadcastReceiver {
 static final String RING="daily_class_bell", EVENT="dailyCue", HIDE="dailyHide", CLOSE="dailyClose", PAUSE_ACTION="dailyPause", STOP_ACTION="dailyStop";
 static final int CARD=81, ALERT=82;
 static SharedPreferences p(Context c){return c.getSharedPreferences("daily",0);}
 static int[] plan(Context c){return Schedule.parse(p(c).getString("plan",Schedule.serialize(Schedule.defaultPlan())));}
 static int mode(Context c){return ReminderMode.read(p(c).getBoolean("enabled",false),p(c).getBoolean("paused",false));}
 static boolean enabled(Context c){return ReminderMode.canNotify(mode(c));}
 static long generation(Context c){return p(c).getLong("runGeneration",0);}
 static DialState display(Context c,long now){return mode(c)==ReminderMode.PAUSED?DialState.paused():DialState.from(plan(c),enabled(c),now,ZoneId.systemDefault());}
 static Schedule.State state(Context c){return Schedule.state(plan(c),System.currentTimeMillis(),ZoneId.systemDefault());}
 static int phaseIcon(Schedule.State st){
  switch(PhaseVisual.kind(st)){
   case PhaseVisual.BOOK:return cn.rickystudio.classbell.probe.R.drawable.ic_phase_book;
   case PhaseVisual.COFFEE:return cn.rickystudio.classbell.probe.R.drawable.ic_phase_coffee;
   case PhaseVisual.SUN:return cn.rickystudio.classbell.probe.R.drawable.ic_phase_sun;
   case PhaseVisual.MOON:return cn.rickystudio.classbell.probe.R.drawable.ic_phase_moon;
   default:return cn.rickystudio.classbell.probe.R.drawable.bell;
  }
 }
 static PendingIntent pi(Context c,String action,long expected){
  Intent intent=new Intent(c,Daily.class).setAction(action).putExtra("expected",expected).putExtra("runGeneration",generation(c));
  if(!EVENT.equals(action))intent.setData(Uri.parse("classbell://"+action+"/"+generation(c)+"/"+expected));
  return PendingIntent.getBroadcast(c,action.equals(EVENT)?81:82,intent,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 }
 static void setup(Context c){
  NotificationChannel ch=new NotificationChannel(RING,"课表结束与铃声",NotificationManager.IMPORTANCE_HIGH);ch.setSound(null,null);ch.enableVibration(false);Cue.nm(c).createNotificationChannel(ch);
 }
 static void cancelCurrent(Context c){Cue.alarm(c).cancel(pi(c,EVENT,0));Cue.nm(c).cancel(CARD);Cue.nm(c).cancel(ALERT);Sound.cancelReminder(c);}
 static SharedPreferences.Editor suspend(Context c){return p(c).edit().putBoolean("enabled",false).putLong("runGeneration",generation(c)+1).remove("hiddenEdge").remove("scheduled");}
 static void pause(Context c){
  DailyRefresh.ensure(c);
  if(!enabled(c))return;
  SharedPreferences.Editor edit=suspend(c).putBoolean("paused",true).remove("pauseSeconds").remove("pausePhase");UsageStats.stage(c,edit,false,plan(c));edit.commit();cancelCurrent(c);
 }
 static void stop(Context c){DailyRefresh.ensure(c);SharedPreferences.Editor edit=suspend(c).putBoolean("paused",false).remove("pauseSeconds").remove("pausePhase");UsageStats.stage(c,edit,false,plan(c));edit.commit();cancelCurrent(c);}
 static void activate(Context c){
  DailyRefresh.ensure(c);Cue.stop(c);long now=System.currentTimeMillis();
  SharedPreferences.Editor edit=p(c).edit().putBoolean("enabled",true).putBoolean("paused",false).putLong("runGeneration",generation(c)+1).putLong("activeSince",now).remove("pauseSeconds").remove("pausePhase").remove("lastRing").remove("hiddenEdge").remove("scheduled");UsageStats.stage(c,edit,true,plan(c));edit.commit();sync(c,0);
 }
 // Priority only changes the format of the current notification. Reuse the same
 // card builder without touching alarm scheduling, the usage ledger or bell alerts.
 static void presentCard(Context c,Schedule.State st){
  if(CardScope.showDaily(p(c).getLong("hiddenEdge",Long.MIN_VALUE),st)){
    Notification.Builder b=new Notification.Builder(c,Cue.LIVE).setSmallIcon(phaseIcon(st)).setColor(PhaseVisual.color(st))
    .setContentTitle(st.label()).setContentText(st.countdownText())
    .setContentIntent(Cue.main(c)).setDeleteIntent(pi(c,HIDE,st.edge)).setOngoing(true).setOnlyAlertOnce(true)
    .setWhen(st.end).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true).setCategory(Notification.CATEGORY_STOPWATCH);
    b.addAction(new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(c,cn.rickystudio.classbell.probe.R.drawable.ic_pause_card),"暂停",pi(c,PAUSE_ACTION,st.edge)).build());
    b.addAction(new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(c,cn.rickystudio.classbell.probe.R.drawable.ic_stop_card),"停止",pi(c,STOP_ACTION,st.edge)).build());
    if(Build.VERSION.SDK_INT>=36){Bundle request=new Bundle();request.putBoolean("android.requestPromotedOngoing",true);if(Cue.textFirst(c))request.putCharSequence("android.shortCriticalText",st.label());b.addExtras(request);}
    Cue.nm(c).notify(CARD,b.build());
   }else Cue.nm(c).cancel(CARD);
 }
 static void refreshCard(Context c){
  if(!enabled(c)||!Cue.exact(c)||!Cue.nm(c).areNotificationsEnabled())return;
  try{presentCard(c,state(c));}catch(SecurityException ignored){}
 }
 static boolean sync(Context c,long expected){
  DailyRefresh.ensure(c);
  if(!enabled(c)){UsageStats.checkpoint(c);return false;}
  if(!Cue.exact(c)||!Cue.nm(c).areNotificationsEnabled()){stop(c);return false;}
  UsageStats.checkpoint(c);Schedule.State st=state(c);long now=System.currentTimeMillis();
  long candidate=expected>0?expected:p(c).getLong("scheduled",0);
  try{
   Cue.alarm(c).setAlarmClock(new AlarmManager.AlarmClockInfo(st.next,Cue.main(c)),pi(c,EVENT,st.next));
   p(c).edit().putLong("scheduled",st.next).commit();
   presentCard(c,st);
   // Recompute after reboot or edit; never replay a missed boundary or ring twice.
   if(ReminderMode.mayRing(mode(c),p(c).getLong("activeSince",0),candidate,st.edge,now,p(c).getLong("lastRing",0),st.ring)){
    p(c).edit().putLong("lastRing",candidate).commit();
    String title=st.alertTitle();
    Cue.nm(c).notify(ALERT,new Notification.Builder(c,RING).setContentTitle(title).setContentText("模拟课表")
    .setSmallIcon(phaseIcon(st)).setColor(PhaseVisual.color(st)).setContentIntent(Cue.main(c)).setAutoCancel(true).setTimeoutAfter(st.phase==Schedule.DONE?60000:10000).build());
    Sound.play(c,false,BellTone.entering(st.phase));
    return true;
   }
  }catch(SecurityException ex){stop(c);}
  return false;
 }
 @Override public void onReceive(Context c,Intent i){
  String action=i.getAction();
  if(PAUSE_ACTION.equals(action)||STOP_ACTION.equals(action)){
   long expected=i.getLongExtra("expected",Long.MIN_VALUE);
   if(LiveAction.accepts(mode(c),generation(c),i.getLongExtra("runGeneration",Long.MIN_VALUE),expected,state(c))){if(PAUSE_ACTION.equals(action))pause(c);else stop(c);}return;
  }
  if(HIDE.equals(action)||CLOSE.equals(action)){
   long expected=i.getLongExtra("expected",Long.MIN_VALUE);
   if(enabled(c)&&i.getLongExtra("runGeneration",0)==generation(c)&&CardScope.dailyMatches(expected,state(c))){
    p(c).edit().putLong("hiddenEdge",expected).commit();
    if(CLOSE.equals(action))Cue.nm(c).cancel(CARD);
   }return;
  }
  if(!enabled(c))return;
  if(EVENT.equals(action)&&!ReminderMode.acceptsEvent(mode(c),generation(c),i.getLongExtra("runGeneration",0),p(c).getLong("scheduled",0),i.getLongExtra("expected",0)))return;
  setup(c);
  if(!EVENT.equals(action))p(c).edit().remove("scheduled").putLong("activeSince",System.currentTimeMillis()).commit();
  if(sync(c,EVENT.equals(action)?i.getLongExtra("expected",0):0)){
   PendingResult pending=goAsync();new Handler(Looper.getMainLooper()).postDelayed(pending::finish,Sound.duration+300);
  }
 }
}
