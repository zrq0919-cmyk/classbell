package cn.rickystudio.classbell;

import android.app.*;
import android.animation.ValueAnimator;
import android.content.*;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;

public final class Main extends Activity {
 final ToneTitles toneTitles=new ToneTitles();
 final DialSurface.Base clockBase=new DialSurface.Base(),chartBase=new DialSurface.Base();
 // One optional static face for the adjacent statistics tab after a timer launch.
 // Never wait for it. A fast tap, resize or background transition keeps the normal path.
 boolean chartWarmAllowed=true;
 void warmTimerNeighbor(){
  if(!chartWarmAllowed||!foreground||page!=2||content==null||landscape())return;
  android.app.ActivityManager manager=getSystemService(android.app.ActivityManager.class);
  if(manager==null||manager.isLowRamDevice())return;
  final View timer=content;
  int width=timer.getWidth()-timer.getPaddingLeft()-timer.getPaddingRight();
  final int drawn=Math.min(width,dp(420)),size=Math.min(840,drawn);
  if(size<=0)return;
  final float edge=DialSurface.outline(getResources().getDisplayMetrics().density,drawn/400f);
  final boolean dark=night;
  if(chartBase.get(size,dark,edge)!=null)return;
  try{
   new Thread(()->{
    try{
     android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
     android.graphics.Bitmap face=UsageChart.makeBase(size,dark,edge);
     handler.post(()->{
      if(chartWarmAllowed&&foreground&&page==2&&content==timer&&night==dark
          &&Math.min(timer.getWidth()-timer.getPaddingLeft()-timer.getPaddingRight(),dp(420))==drawn
          &&chartBase.get(size,dark,edge)==null)chartBase.put(face,dark,edge);
     });
    }catch(RuntimeException|OutOfMemoryError ignored){} // Optional. onSizeChanged still owns the miss.
   },"ClassBell-chart-base").start();
  }catch(RuntimeException|OutOfMemoryError ignored){}
 }
 @Override protected void onStop(){Diagnostics.event("activity stop");chartWarmAllowed=false;clockBase.clear();chartBase.clear();super.onStop();}
 FrameLayout themeLabels;java.util.function.IntConsumer themeSelection,themeSelectionRequest;
 LinearLayout box; ScrollView root; TextView title,digits,details,hint,notificationStatus; Button start; ClockFace clockFace; PlayControl playControl; boolean foreground; int fg,muted,bg,accent; boolean night,testing; int page=0,previousPage=0,cardColor,separator; FrameLayout frame; LinearLayout content; SplitDock dock; DockMotion.Route route;View topShade,bottomShade;int safeLeft,safeTop,safeRight,safeBottom;boolean edgeConfigured,insetsKnown;UsageChart usageChart;boolean cumulativeUsage;long usageSecond=-1;AppSheet directorySheet;LinearLayout usageLegend;String legendKey="";View timerSpace;LinearLayout timerControls;int restoredScroll=-1;final java.util.Set<AppSheet> openSheets=new java.util.HashSet<>();ThemeTransition themeTransition;float themeTouchX,themeTouchY;FrameLayout tabLayer;boolean committingTab;int tabFadeSerial;java.time.LocalDate timetableDay;
 Handler handler=new Handler(Looper.getMainLooper()); Configuration lastConfig;int paintedWindow=0;Runnable followPending;final Runnable launchThemeSync=()->{if(followPending==null&&!isDestroyed()&&(themeTransition==null||!themeTransition.active))ThemeMode.sync(this);};int ticks=0; String message="";
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 TextView text(String s,int size,int color,int margin){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(margin);box.addView(t,p);return t;}
 Button button(String s,int margin,View.OnClickListener action){Button b=controlButton(s,true);b.setOnClickListener(action);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(CapsuleGeometry.HEIGHT));p.topMargin=dp(margin);box.addView(b,p);return b;}
 public void onCreate(Bundle saved){super.onCreate(saved);lastConfig=new Configuration(getResources().getConfiguration());paintLaunchWindow(themeNight(ThemeMode.choice(this)));android.util.Log.i("ClassBellStartup","activity create");Diagnostics.event("activity create");Cue.setup(this);Daily.setup(this);android.util.Log.i("ClassBellStartup","notification channels ready");if(Cue.p(this).getLong("start",0)>0)Cue.stop(this);testing=false;page=saved==null?(Daily.mode(this)!=ReminderMode.STOPPED?2:0):saved.getInt("page",0);if(page<0||page>3)page=0;boolean reopenDirectory=saved!=null&&page==0&&saved.getBoolean("directory");restoredScroll=saved==null?-1:saved.getInt("scroll",-1);cumulativeUsage=Daily.p(this).getBoolean("usageCumulative",saved!=null&&saved.getBoolean("cumulativeUsage",false));previousPage=page;route=new DockMotion.Route(page);layout();android.util.Log.i("ClassBellStartup","content and dock initialized");if(frame!=null)frame.post(()->{android.util.Log.i("ClassBellStartup","window posted first frame");queueLaunchThemeSync();if(reopenDirectory&&page==0)showSubjectDirectory();});}
 @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putInt("page",page);out.putBoolean("cumulativeUsage",cumulativeUsage);out.putBoolean("directory",directorySheet!=null&&directorySheet.isShowing());out.putInt("scroll",root==null?0:root.getScrollY());}
 android.graphics.drawable.GradientDrawable rounded(int fill,int radius){return GlassDock.shape(fill,dp(radius),0);}
 TextView simple(String value,int size,int clr){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(clr);t.setIncludeFontPadding(false);t.setLineSpacing(dp(2),1f);return t;}
 LinearLayout sectionHeader(){
  box=content;LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(16),dp(1),dp(16),dp(1));LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.topMargin=dp(24);rp.bottomMargin=dp(5);box.addView(row,rp);return row;
 }
 TextView sectionCaption(String label){TextView caption=simple(label,15,night?0xffa8a8af:0xff6e6e75);caption.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));return caption;}
 void section(String label,String action,View.OnClickListener click){
  LinearLayout row=sectionHeader();
  TextView caption=sectionCaption(label);row.addView(caption,new LinearLayout.LayoutParams(0,-2,1));
  if(action!=null){TextView a=simple(action,16,fg);a.setGravity(Gravity.CENTER);a.setPadding(dp(9),dp(9),dp(3),dp(9));a.setMinHeight(dp(48));a.setClickable(true);a.setFocusable(true);a.setOnClickListener(click);row.addView(a);}
 }
 void card(){
  box=content;LinearLayout group=new LinearLayout(this);group.setOrientation(1);group.setBackground(rounded(cardColor,20));group.setPadding(dp(16),dp(2),dp(16),dp(2));box.addView(group,new LinearLayout.LayoutParams(-1,-2));box=group;
 }
 void compactCard(){
  box=content;LinearLayout group=new LinearLayout(this);group.setOrientation(1);group.setBackground(rounded(cardColor,20));group.setPadding(dp(16),dp(2),dp(16),dp(2));box.addView(group,new LinearLayout.LayoutParams(-1,-2));box=group;
 }
 void line(){View v=new View(this);v.setBackgroundColor(separator);box.addView(v,new LinearLayout.LayoutParams(-1,Math.max(1,dp(.5f))));}
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 void infoRow(String primary,String secondary,View.OnClickListener action){row(primary,secondary,null,action,false);}
 TextView compactInfoRow(String primary,String secondary,String note,View.OnClickListener action){return row(primary,secondary,note,action,true);}
 TextView row(String primary,String secondary,String note,View.OnClickListener action,boolean compact){
  LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(dp(1),dp(compact?3:6),dp(1),dp(compact?3:6));r.setMinimumHeight(dp(48));box.addView(r,new LinearLayout.LayoutParams(-1,-2));
  TextView l=simple(primary,17,fg);l.setGravity(Gravity.CENTER_VERTICAL);
  if(note==null)r.addView(l,new LinearLayout.LayoutParams(0,-2,1));else{
   LinearLayout left=new LinearLayout(this);left.setGravity(Gravity.CENTER_VERTICAL);left.addView(l,new LinearLayout.LayoutParams(-2,-2));TextView hint=simple(note,11,muted);hint.setMaxLines(2);LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(0,-2,1);hp.leftMargin=dp(7);left.addView(hint,hp);r.addView(left,new LinearLayout.LayoutParams(0,-2,1));
  }
  TextView a=simple(secondary+(action==null?"":"   ›"),15,muted);a.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);a.setMaxWidth(dp(176));r.addView(a,new LinearLayout.LayoutParams(-2,-2));if(action!=null){r.setClickable(true);r.setFocusable(true);r.setOnClickListener(action);}return a;
 }
 RefreshSwitch switchRow(String name,boolean checked){
  LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(dp(1),0,dp(1),0);r.setMinimumHeight(dp(48));box.addView(r,new LinearLayout.LayoutParams(-1,-2));
  TextView label=simple(name,17,fg);r.addView(label,new LinearLayout.LayoutParams(0,-2,1));
  RefreshSwitch toggle=new RefreshSwitch(this,night,checked);toggle.setContentDescription(name);r.addView(toggle,new LinearLayout.LayoutParams(dp(60),dp(48)));
  label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);r.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);r.setOnClickListener(v->toggle.performClick());return toggle;
 }
 void refreshSwitchRow(){
  RefreshSwitch toggle=switchRow("每日重置",DailyRefresh.enabled(this));
  final boolean[] reverting={false},redrawNeeded={false};final View body=content;
  Runnable redraw=()->{redrawNeeded[0]=false;if(page==0&&content==body)layout();};
  toggle.setOnCheckedChangeListener((button,checked)->{
   if(reverting[0])return;
   boolean before=DailyRefresh.enabled(this);
   try{
    redrawNeeded[0]=DailyRefresh.setEnabled(this,checked)||redrawNeeded[0];
    if(DailyRefresh.enabled(this)!=checked)throw new IllegalStateException("未保存");
   }catch(RuntimeException ex){reverting[0]=true;toggle.setChecked(DailyRefresh.enabled(this));reverting[0]=false;Toast.makeText(this,"未保存每日重置设置，原选课保留",Toast.LENGTH_SHORT).show();return;}
   // Use the ordinary OS haptic path (no ignore-global-setting flag), once after a real saved change.
   if(SettingsUiFeedback.shouldPulse(before,checked,DailyRefresh.enabled(this),toggle.isHapticFeedbackEnabled()))
    toggle.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
   if(redrawNeeded[0]){toggle.removeCallbacks(redraw);toggle.postDelayed(redraw,android.animation.ValueAnimator.areAnimatorsEnabled()?SwitchGeometry.MOTION_MS+12:0);}
  });
 }
 void prioritySwitchRows(){
  boolean initial=Cue.textFirst(this);
  RefreshSwitch countdown=switchRow("倒计时优先",!initial);line();
  RefreshSwitch status=switchRow("状态优先",initial);
  countdown.requireSelection();status.requireSelection();final boolean[] syncing={false};
  final Runnable priorityCardRefresh=()->{if(testing)Cue.refreshCard(this);else Daily.refreshCard(this);};
  CompoundButton.OnCheckedChangeListener chosen=(button,checked)->{
   if(syncing[0]||!checked)return;
   boolean before=Cue.textFirst(this),wanted=SwitchGeometry.nextPriority(before,button==status,checked);
   boolean saved=before==wanted||getSharedPreferences("ui",0).edit().putBoolean("textFirst",wanted).commit();
   boolean actual=Cue.textFirst(this);
   if(!saved&&actual!=before){getSharedPreferences("ui",0).edit().putBoolean("textFirst",before).apply();actual=Cue.textFirst(this);}
   syncing[0]=true;countdown.setChecked(!actual);status.setChecked(actual);syncing[0]=false;
   if(!saved||actual!=wanted)return;
   if(before!=actual){
    if(button.isHapticFeedbackEnabled())button.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
    handler.removeCallbacks(priorityCardRefresh);handler.postDelayed(priorityCardRefresh,32);
   }
  };
  countdown.setOnCheckedChangeListener(chosen);status.setOnCheckedChangeListener(chosen);
 }
 // Keep a shared time column. Only wrap the layout when the actual text at the
 // user's font scale would leave no useful space for a lesson label.
 final class LessonListRow extends LinearLayout {
  LessonListRow(){super(Main.this);}
  @Override protected void onMeasure(int widthSpec,int heightSpec){
   if(getChildCount()==2 && MeasureSpec.getMode(widthSpec)!=MeasureSpec.UNSPECIFIED){
    View label=getChildAt(0);TextView time=(TextView)getChildAt(1);
    int width=Math.max(0,MeasureSpec.getSize(widthSpec)-getPaddingLeft()-getPaddingRight());
    int desired=Math.max(dp(128),(int)Math.ceil(time.getPaint().measureText(time.getText().toString()))+dp(1));
    int minLabel=Math.max(dp(76),(int)Math.ceil(time.getTextSize()*4.5f));
    boolean stacked=LessonRowGeometry.stacked(width,desired,minLabel);
    setOrientation(stacked?VERTICAL:HORIZONTAL);
    LinearLayout.LayoutParams l=(LinearLayout.LayoutParams)label.getLayoutParams(),t=(LinearLayout.LayoutParams)time.getLayoutParams();
    l.width=stacked?LayoutParams.MATCH_PARENT:0;l.weight=stacked?0:1;
    t.width=stacked?LayoutParams.MATCH_PARENT:desired;t.topMargin=stacked?dp(2):0;
   }
   super.onMeasure(widthSpec,heightSpec);
  }
 }
 TextView lessonLabel(int number,int size){
  TextView v=simple(LessonRowGeometry.ordinal(number),size,fg);v.setSingleLine(true);return v;
 }
 void lessonRow(int slot,String subject,int begin,int end){
  LessonListRow r=new LessonListRow();r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(dp(1),dp(6),dp(1),dp(6));r.setMinimumHeight(dp(48));box.addView(r,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout label=new LinearLayout(this);label.setGravity(Gravity.CENTER_VERTICAL);r.addView(label,new LinearLayout.LayoutParams(0,-2,1));
  if(subject.isEmpty()){
   label.addView(lessonLabel(slot+1,17),new LinearLayout.LayoutParams(-2,-2));
  }else{
   TextView subjectText=simple(subject,17,fg);subjectText.setSingleLine(true);subjectText.setEllipsize(android.text.TextUtils.TruncateAt.END);label.addView(subjectText,new LinearLayout.LayoutParams(0,-2,1));
  }
  TextView time=simple(format(begin)+" – "+format(end),15,muted);time.setTypeface(Build.VERSION.SDK_INT>=28?Typeface.create(Typeface.DEFAULT,450,false):Typeface.create("sans-serif",0));time.setLetterSpacing(-.025f);time.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);time.setMaxLines(2);time.setFontFeatureSettings("'tnum'");r.addView(time,new LinearLayout.LayoutParams(dp(128),-2));
  r.setClickable(true);r.setFocusable(true);r.setContentDescription(LessonRowGeometry.ordinal(slot+1)+(subject.isEmpty()?"":"，"+subject)+"，"+format(begin)+"至"+format(end)+"，选择课程");r.setOnClickListener(v->selectLesson(slot));
 }
 void styleAction(Button b,boolean prominent){int fill=DockStyle.actionFill(prominent,night);int color=DockStyle.actionText(prominent,night);b.setTextColor(color);b.setTypeface(Typeface.create("sans-serif-medium",0));b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(night?0x36ffffff:0x20000000),new SheetGlass(this,night,prominent,fill,cardColor),new DockSilhouette.Chip(0xffffffff,false)));b.setBackgroundTintList(null);styleCapsuleText(b);b.setElevation(0);b.setStateListAnimator(null);}
 // Retain readable system-scaled text when space allows; for extreme scales or
 // narrow sheets use two lines and a bounded autosize range inside the 50dp pill.
 void styleCapsuleText(Button b){
  b.setMinHeight(dp(CapsuleGeometry.HEIGHT));b.setMinimumWidth(dp(CapsuleGeometry.MIN_TOUCH));
  b.setGravity(Gravity.CENTER);b.setPadding(dp(6),dp(3),dp(6),dp(3));b.setSingleLine(false);b.setMaxLines(2);b.setEllipsize(android.text.TextUtils.TruncateAt.END);
  b.setIncludeFontPadding(false);
  int min=dp(11),max=Math.max(min+1,Math.round(android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,15,getResources().getDisplayMetrics())));
  b.setAutoSizeTextTypeUniformWithConfiguration(min,max,Math.max(1,dp(1)),android.util.TypedValue.COMPLEX_UNIT_PX);
 }
 interface Pick{void value(int i);}
 void segmented(String[] labels,int chosen,Pick pick){segmented(labels,chosen,pick,null);}
 void segmented(String[] labels,int chosen,Pick pick,Pick onTouchPreview){segmented(labels,chosen,pick,onTouchPreview,false);}
 void segmented(String[] labels,int chosen,Pick pick,Pick onTouchPreview,boolean compact){segmented(labels,chosen,pick,onTouchPreview,compact,false);}
 void segmented(String[] labels,int chosen,Pick pick,Pick onTouchPreview,boolean compact,boolean themeControl){
  final int inset=dp(4),height=dp(CapsuleGeometry.HEIGHT);FrameLayout wrap=new FrameLayout(this);
  wrap.setBackground(GlassDock.shape(night?DockStyle.DARK_SEGMENT_TRACK:DockStyle.LIGHT_SEGMENT_TRACK,height/2f,0));
  LinearLayout.LayoutParams wp=new LinearLayout.LayoutParams(-1,height);wp.topMargin=themeControl?0:dp(compact?4:10);wp.bottomMargin=themeControl?0:dp(4);box.addView(wrap,wp);
  View indicator=new View(this);indicator.setBackground(GlassDock.shape(night?DockStyle.DARK_SEGMENT_SELECTED:DockStyle.LIGHT_SEGMENT_SELECTED,(height-2*inset)/2f,0));indicator.setElevation(0);wrap.addView(indicator,new FrameLayout.LayoutParams(1,1));
  FrameLayout labelsLayer=new FrameLayout(this);wrap.addView(labelsLayer,new FrameLayout.LayoutParams(-1,-1));labelsLayer.setTranslationZ(dp(1));
  if(themeControl)themeLabels=labelsLayer;
  TextView[] options=new TextView[labels.length];
  final int[] themeTarget={chosen},themeBase={chosen},themeMotion={0};final View themeBody=content;
  final ValueAnimator[] themeTravel={null};
  final Runnable[] themeArrival={null};
  java.util.function.IntConsumer commitArrival=token->{
   if(token!=themeMotion[0]||themeBody!=content||themeArrival[0]==null)return;
   // Commit the final transformed button frame first, then hand the actual window
   // to PixelCopy. No full-screen capture while the spring is moving.
   if(themeTransition==null)themeTransition=new ThemeTransition(this);
   themeTransition.afterFrame(indicator,()->{
    if(token!=themeMotion[0]||themeBody!=content||!indicator.isAttachedToWindow())return;
    Runnable action=themeArrival[0];themeArrival[0]=null;
    if(action!=null&&foreground)action.run();
   });
  };
  java.util.function.BiConsumer<Integer,Runnable> moveTheme=(index,arrival)->{
   if(!themeControl||themeBody!=content||index==themeTarget[0])return;
   themeTarget[0]=index;int token=++themeMotion[0];themeArrival[0]=arrival;
   if(themeTravel[0]!=null){themeTravel[0].cancel();themeTravel[0]=null;}
   int width=wrap.getWidth(),base=SegmentGeometry.edge(width,inset,labels.length,themeBase[0]);
   int end=SegmentGeometry.edge(width,inset,labels.length,index);
   for(int j=0;j<options.length;j++)if(options[j]!=null)options[j].setSelected(j==index);
   Runnable settled=()->{
    if(token!=themeMotion[0]||themeBody!=content)return;
    // Leave translation anchored to the laid-out base. Changing LayoutParams
    // then zeroing translation here could expose the old anchor for one frame.
    indicator.setTranslationX(end-base);indicator.setScaleX(1);indicator.setScaleY(1);
    if(arrival!=null){
     if(!ValueAnimator.areAnimatorsEnabled()){themeArrival[0]=null;if(foreground)arrival.run();}
     else commitArrival.accept(token);
    }
   };
   if(!ValueAnimator.areAnimatorsEnabled()||width<=inset*2){settled.run();return;}
   SwitchLens.clearActive();float from=indicator.getTranslationX(),target=end-base;
   float min=SegmentGeometry.edge(width,inset,labels.length,0)-base,max=SegmentGeometry.edge(width,inset,labels.length,labels.length-1)-base;
   float sx=indicator.getScaleX(),sy=indicator.getScaleY();
   ValueAnimator travel=ValueAnimator.ofFloat(0,1);themeTravel[0]=travel;
   travel.setDuration(SwitchGeometry.SELECTOR_MS);travel.setInterpolator(new android.view.animation.LinearInterpolator());
   travel.addUpdateListener(a->{
    if(token!=themeMotion[0]||themeBody!=content||!indicator.isAttachedToWindow()){a.cancel();return;}
    float t=(Float)a.getAnimatedValue();
    indicator.setTranslationX(SwitchGeometry.selectorPosition(from,target,min,max,t));
    indicator.setScaleX(SwitchGeometry.selectorScale(sx,.032f,t));indicator.setScaleY(SwitchGeometry.selectorScale(sy,.055f,t));
   });
   travel.addListener(new android.animation.AnimatorListenerAdapter(){boolean canceled;@Override public void onAnimationCancel(android.animation.Animator a){canceled=true;}@Override public void onAnimationEnd(android.animation.Animator a){if(!canceled&&themeTravel[0]==a){themeTravel[0]=null;settled.run();}}});
   travel.start();
  };
  if(themeControl){
   themeSelection=index->moveTheme.accept(index,null);
   themeSelectionRequest=index->{
    if(index<0||index>=options.length||index==themeTarget[0]||themeBody!=content)return;
    TextView t=options[index];if(t==null)return;
    // A reversal during AUTO resolution or source capture owns the next move.
    if(themeTransition!=null&&themeTransition.active)themeTransition.finishNow(false);else cancelFollowPending();
    int width=wrap.getWidth(),start=SegmentGeometry.edge(width,inset,labels.length,themeBase[0]),end=SegmentGeometry.edge(width,inset,labels.length,index);
    float current=start+indicator.getTranslationX();
    int[] framePos=new int[2],labelPos=new int[2];frame.getLocationOnScreen(framePos);t.getLocationOnScreen(labelPos);
    themeTouchX=SwitchGeometry.impact(current,end,labelPos[0]-framePos[0],t.getWidth());themeTouchY=labelPos[1]+t.getHeight()/2f-framePos[1];
    if(foreground&&themeLabels!=null&&themeLabels.isHapticFeedbackEnabled())themeLabels.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
    if(ValueAnimator.areAnimatorsEnabled())ThemeRevealView.warm(this);
    moveTheme.accept(index,()->pick.value(index));
   };
   wrap.postDelayed(()->{if(themeBody==content&&foreground&&ValueAnimator.areAnimatorsEnabled())ThemeRevealView.warm(this);},300);
  }
  for(int i=0;i<labels.length;i++){
   final int index=i;TextView t=simple(labels[i],15,i==chosen?(night?DockStyle.DARK_SEGMENT_TEXT:DockStyle.LIGHT_SEGMENT_TEXT):fg);options[i]=t;
   t.setGravity(Gravity.CENTER);t.setSelected(i==chosen);t.setMaxLines(1);t.setTypeface(Typeface.create("sans-serif-medium",0));t.setFocusable(true);t.setClickable(true);t.setPadding(dp(2),0,dp(2),0);labelsLayer.addView(t,new FrameLayout.LayoutParams(1,1));
   if(android.os.Build.VERSION.SDK_INT>=26){int min=dp(11),max=Math.max(min+1,Math.round(android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,15,getResources().getDisplayMetrics())));t.setAutoSizeTextTypeUniformWithConfiguration(min,max,Math.max(1,dp(1)),android.util.TypedValue.COMPLEX_UNIT_PX);}
   final float[] touch={Float.NaN,Float.NaN};
   if(themeControl)t.setOnTouchListener((v,event)->{if(event.getActionMasked()==MotionEvent.ACTION_UP){touch[0]=event.getRawX();touch[1]=event.getRawY();}return false;});
   t.setOnClickListener(v->{
    if(onTouchPreview!=null)onTouchPreview.value(index);
    boolean switchingTheme=themeControl&&(followPending!=null||(themeTransition!=null&&themeTransition.active));
    if(index==chosen&&!switchingTheme&&(!themeControl||themeTarget[0]==chosen))return;
    if(themeControl){
     if(themeSelectionRequest!=null)themeSelectionRequest.accept(index);
     return;
    }
    if(!android.animation.ValueAnimator.areAnimatorsEnabled()){pick.value(index);return;}
    for(TextView option:options)if(option!=null)option.setClickable(false);
    int width=wrap.getWidth();float shift=SegmentGeometry.edge(width,inset,labels.length,index)-SegmentGeometry.edge(width,inset,labels.length,chosen);
    indicator.animate().translationX(shift).setDuration(155).withEndAction(()->pick.value(index)).start();
   });
  }
  wrap.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
   if(r-l==or-ol&&b-t==ob-ot)return;if(themeControl){++themeMotion[0];if(themeTravel[0]!=null){themeTravel[0].cancel();themeTravel[0]=null;}themeBase[0]=themeTarget[0];indicator.setScaleX(1f);indicator.setScaleY(1f);}int width=wrap.getWidth(),h=SegmentGeometry.innerHeight(wrap.getHeight(),inset);if(width<=inset*2||h<=0)return;
   for(int i=0;i<options.length;i++){
    FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(SegmentGeometry.cell(width,inset,options.length,i),wrap.getHeight());lp.leftMargin=SegmentGeometry.edge(width,inset,options.length,i);lp.topMargin=0;options[i].setLayoutParams(lp);
   }
   int settledIndex=themeControl?themeBase[0]:chosen;FrameLayout.LayoutParams ip=new FrameLayout.LayoutParams(SegmentGeometry.cell(width,inset,options.length,settledIndex),h);ip.leftMargin=SegmentGeometry.edge(width,inset,options.length,settledIndex);ip.topMargin=inset;indicator.setLayoutParams(ip);indicator.setTranslationX(0);if(themeControl&&themeArrival[0]!=null)commitArrival.accept(themeMotion[0]);
  });
 }
 void cancelTabFade(){
  ++tabFadeSerial;
  if(tabLayer!=null){
   FrameLayout old=tabLayer;tabLayer=null;old.animate().cancel();
   if(old.getParent()==frame)frame.removeView(old);
   old.removeAllViews();dock.optics.endTab(false);
  }
  if(content!=null){content.animate().cancel();content.setAlpha(1f);}
  if(timerControls!=null){timerControls.animate().cancel();timerControls.setAlpha(1f);}
 }
 FrameLayout retainPage(View old){
  FrameLayout retained=new FrameLayout(this);retained.setClipChildren(true);retained.setClipToPadding(true);retained.setBackgroundColor(bg);retained.setClickable(true);retained.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
  int ow=old.getWidth(),oh=old.getHeight(),ol=old.getLeft(),ot=old.getTop()-root.getScrollY();
  View oldControls=timerControls;boolean floatingControls=oldControls!=null&&oldControls.getParent()==frame;
  root.removeView(old);FrameLayout.LayoutParams oldParams=new FrameLayout.LayoutParams(ow,oh,Gravity.TOP|Gravity.LEFT);oldParams.leftMargin=ol;oldParams.topMargin=ot;retained.addView(old,oldParams);
  if(floatingControls){int x=oldControls.getLeft(),y=oldControls.getTop(),w=oldControls.getWidth(),h=oldControls.getHeight();frame.removeView(oldControls);FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(w,h,Gravity.TOP|Gravity.LEFT);p.leftMargin=x;p.topMargin=y;retained.addView(oldControls,p);}
  int coverIndex=frame.indexOfChild(root)+1;frame.addView(retained,coverIndex,new FrameLayout.LayoutParams(-1,-1));
  return retained;
 }
 void switchPage(int next){
  if(themeTransition!=null&&themeTransition.active)themeTransition.finishNow(true);
  dock.selectPage(next);
  if(directorySheet!=null&&directorySheet.isShowing())directorySheet.dismiss();
  if(route==null)route=new DockMotion.Route(page);
  if(next==page){dock.requestBackdrop();return;}
  int token=route.request(next);
  View old=content;
  boolean animate=old!=null&&old.getParent()==root&&(tabLayer!=null||old.isLaidOut())
    &&DockMotion.enabled(android.animation.ValueAnimator.areAnimatorsEnabled(),foreground);
  if(!animate){cancelTabFade();commitPage(next);dock.optics.beginTab(false);return;}
  final int serial=++tabFadeSerial;
  // A -> B -> C: keep A fading from its current opacity. Never promote partial B
  // to a new fully opaque cover, and never accumulate a stack of covers.
  boolean interrupted=tabLayer!=null;
  if(interrupted){
   tabLayer.animate().cancel();old.animate().cancel();
   if(timerControls!=null)timerControls.animate().cancel();
   dock.optics.endTab(true);
  }
  float entry=interrupted?old.getAlpha():DockMotion.ENTER_ALPHA;
  final FrameLayout retained=interrupted?tabLayer:retainPage(old);
  tabLayer=retained;
  committingTab=true;try{commitPage(next);}finally{committingTab=false;}
  dock.optics.beginTab(true);
  View incoming=content;
  View floating=timerControls!=null&&timerControls.getParent()==frame?timerControls:null;
  incoming.setAlpha(entry);if(floating!=null)floating.setAlpha(0);
  // Pre-draw already follows measure/layout. Start here, without another VSYNC callback.
  ViewTreeObserver obs=incoming.getViewTreeObserver();
  if(!obs.isAlive()){cancelTabFade();return;}
  obs.addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener(){
   public boolean onPreDraw(){
    if(obs.isAlive())obs.removeOnPreDrawListener(this);
    if(serial!=tabFadeSerial||!route.accepts(token,next)||tabLayer!=retained)return true;
    Trace.beginSection("CB.tab.fadeStart");
    try{
     retained.animate().alpha(0f).setUpdateListener(a->{
      if(serial==tabFadeSerial&&tabLayer==retained)dock.optics.tabProgress(a.getAnimatedFraction());
     }).setDuration(DockMotion.IN_MS).setInterpolator(new android.view.animation.DecelerateInterpolator())
       .withLayer().withEndAction(()->{if(serial==tabFadeSerial&&tabLayer==retained)cancelTabFade();}).start();
     incoming.animate().alpha(1f).setDuration(DockMotion.IN_MS).withLayer().start();
     if(floating!=null)floating.animate().alpha(1f).setDuration(DockMotion.IN_MS).start();
    }finally{Trace.endSection();}
    return true;
   }
  });
 }
 void applyThemeChoice(String choice){
  String normalized=LaunchTheme.normalized(choice);boolean samePalette=themeNight(normalized)==night;
  getSharedPreferences("ui",0).edit().putString("theme",normalized).apply();
  // Changing the selector without changing colors must not replace the moving view.
  if(samePalette&&page==1&&themeSelection!=null){themeSelection.accept("dark".equals(normalized)?2:"light".equals(normalized)?1:0);paintLaunchWindow(night);edgeBars();}
  else layout();
  if(themeTransition==null||!themeTransition.active)queueLaunchThemeSync();
 }
 boolean themeNight(String theme){return ThemeMode.night(this,theme);}
 void queueLaunchThemeSync(){handler.removeCallbacks(launchThemeSync);handler.post(launchThemeSync);}
 void paintLaunchWindow(boolean dark){int color=LaunchTheme.color(dark);if(paintedWindow==color)return;paintedWindow=color;getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(color));}
 void requestTheme(int index){
  if(themeTransition==null)themeTransition=new ThemeTransition(this);
  String requested=new String[]{"system","light","dark"}[index];final float x=themeTouchX,y=themeTouchY;
  String current=followPending!=null?"system":themeTransition.pending!=null?themeTransition.pending:ThemeMode.choice(this);
  if(requested.equals(themeTransition.pending)||requested.equals(current))return;
  cancelTabFade();
  if(followPending!=null){handler.removeCallbacks(followPending);followPending=null;}
  // Finish any stale transition before capturing the actual settled selector.
  // Never capture the underlying window while the previous dock is hidden.
  themeTransition.takeTarget();
  if(Build.VERSION.SDK_INT>=31&&index==0&&!ThemeMode.explicitSystem(this)&&!"system".equals(ThemeMode.choice(this))){
   // Resolve automatic/custom mode after the button settles. The stored
   // manual palette remains painted until the actual system target is known.
   themeTransition.requestFollowSystem(requested,x,y,null);return;
  }
  themeTransition.request(requested,x,y,null);
 }
 void selectAppearanceAfterCover(int index){
  if(themeTransition!=null&&themeTransition.active)themeTransition.finishNow(true);
  if(themeSelectionRequest!=null)themeSelectionRequest.accept(index);
 }
 void cancelFollowPending(){if(followPending!=null){handler.removeCallbacks(followPending);followPending=null;}}
 void awaitSystemTheme(Runnable ready){
  cancelFollowPending();handler.removeCallbacks(launchThemeSync);
  final Runnable[] task={null};
  task[0]=()->{if(followPending!=task[0])return;handler.removeCallbacks(task[0]);followPending=null;if(!isFinishing()&&!isDestroyed())ready.run();};
  followPending=task[0];
  // Register the unchanged-qualifier fallback first: a real configuration
  // callback replaces it with an immediate post, even if Android replies synchronously.
  handler.postDelayed(task[0],180);ThemeMode.clearOverride(this);
 }
 void commitPage(int next){
  if(next==page){if(content!=null)content.setAlpha(1f);return;}
  if(testing&&next!=1){Cue.stop(this);testing=false;}
  previousPage=page;page=next;message="";Trace.beginSection("CB.tab.build");try{layout();}finally{Trace.endSection();}
 }
 void edgeBars(){
  Window w=getWindow();boolean barNight=themeTransition==null?night:themeTransition.barNight(night);try{
   if(!edgeConfigured){w.setStatusBarColor(android.graphics.Color.TRANSPARENT);w.setNavigationBarColor(android.graphics.Color.TRANSPARENT);if(Build.VERSION.SDK_INT>=29){w.setStatusBarContrastEnforced(false);w.setNavigationBarContrastEnforced(false);}if(Build.VERSION.SDK_INT>=30)w.setDecorFitsSystemWindows(false);edgeConfigured=true;}
   if(Build.VERSION.SDK_INT>=30){
    // Before setContentView there may be no decor. frame.post reapplies the flags.
    if(w.peekDecorView()==null)return;
    WindowInsetsController controller=w.getInsetsController();if(controller!=null){int mask=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;controller.setSystemBarsAppearance(barNight?0:mask,mask);}}
   else w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|(barNight?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR));
  }catch(RuntimeException|LinkageError e){android.util.Log.w("ClassBellStartup","edge bars fallback "+e.getClass().getSimpleName());edgeConfigured=true;}
 }
 void applySafeInsets(WindowInsets insets){
  int l=insets.getSystemWindowInsetLeft(),t=insets.getSystemWindowInsetTop(),r=insets.getSystemWindowInsetRight(),b=insets.getSystemWindowInsetBottom();
  try{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());l=bars.left;t=bars.top;r=bars.right;b=bars.bottom;}else if(Build.VERSION.SDK_INT>=28&&insets.getDisplayCutout()!=null){DisplayCutout c=insets.getDisplayCutout();l=Math.max(l,c.getSafeInsetLeft());t=Math.max(t,c.getSafeInsetTop());r=Math.max(r,c.getSafeInsetRight());b=Math.max(b,c.getSafeInsetBottom());}if(Build.VERSION.SDK_INT>=30)b=Math.max(b,insets.getInsets(WindowInsets.Type.mandatorySystemGestures()).bottom);else if(Build.VERSION.SDK_INT>=29)b=Math.max(b,insets.getMandatorySystemGestureInsets().bottom);}catch(RuntimeException|LinkageError e){android.util.Log.w("ClassBellStartup","insets fallback "+e.getClass().getSimpleName());}
  if(!insetsKnown||safeLeft!=l||safeTop!=t||safeRight!=r||safeBottom!=b){insetsKnown=true;safeLeft=l;safeTop=t;safeRight=r;safeBottom=b;updateImmersiveLayout();}
 }
 View makeShade(){View v=new View(this);v.setClickable(false);v.setFocusable(false);v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);return v;}
 boolean landscape(){return getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;}
 int viewportWidth(){return frame!=null&&frame.getWidth()>0?frame.getWidth():getResources().getDisplayMetrics().widthPixels;}
 int viewportHeight(){return frame!=null&&frame.getHeight()>0?frame.getHeight():getResources().getDisplayMetrics().heightPixels;}
 LandscapeGeometry.Layout landscapeLayout(){float density=getResources().getDisplayMetrics().density;return LandscapeGeometry.compute(Math.round(viewportWidth()/density),Math.round(viewportHeight()/density),(int)Math.ceil(safeLeft/density),(int)Math.ceil(safeTop/density),(int)Math.ceil(safeRight/density),(int)Math.ceil(safeBottom/density));}
 int dockGapPx(){return ImmersiveGeometry.dockBottom(safeBottom,dp(DialGeometry.DOCK_BOTTOM));}
 void setContentInsets(){if(content==null)return;LandscapeGeometry.Layout geo=landscape()?landscapeLayout():null;int l=safeLeft+dp(DialGeometry.PADDING_HORIZONTAL),t=safeTop+dp(DialGeometry.PADDING_TOP),r=geo!=null?dp(DialGeometry.PADDING_HORIZONTAL):safeRight+dp(DialGeometry.PADDING_HORIZONTAL),b=geo!=null?safeBottom+dp(LandscapeGeometry.VERTICAL_PAD+geo.extraBottom):dockGapPx()+dp(ImmersiveGeometry.HEIGHT+ImmersiveGeometry.CONTENT_CLEARANCE);
  if(content.getPaddingLeft()!=l||content.getPaddingTop()!=t||content.getPaddingRight()!=r||content.getPaddingBottom()!=b)content.setPadding(l,t,r,b);
  if(content.getParent()==root){int width=geo==null?-1:Math.min(viewportWidth()-safeRight,safeLeft+dp(geo.pane));setFrameParams(content,new ScrollView.LayoutParams(width,-2,Gravity.LEFT|Gravity.TOP));}
 }
 void setLinearParams(View v,int width,int height,int gravity,int top,int bottom,int right,float weight){
  if(v==null)return;ViewGroup.LayoutParams raw=v.getLayoutParams();if(raw instanceof LinearLayout.LayoutParams){LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)raw;if(lp.width==width&&lp.height==height&&lp.gravity==gravity&&lp.topMargin==top&&lp.bottomMargin==bottom&&lp.rightMargin==right&&lp.weight==weight)return;}
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(width,height,weight);lp.gravity=gravity;lp.topMargin=top;lp.bottomMargin=bottom;lp.rightMargin=right;v.setLayoutParams(lp);
 }
 void updateResponsiveContent(){
  boolean wide=landscape();LandscapeGeometry.Layout g=wide?landscapeLayout():null;
  if(clockFace!=null&&timerControls!=null&&playControl!=null){
   boolean right=wide&&g.rightControls;
   int boxSize=wide?dp(g.button+2*PlayControl.SHADOW_PAD):dp(DialGeometry.controlSize(Math.round((getResources().getDisplayMetrics().widthPixels-safeLeft-safeRight)/getResources().getDisplayMetrics().density)-2*PlayControl.SHADOW_PAD)+2*PlayControl.SHADOW_PAD);
   setLinearParams(clockFace,wide?dp(g.dial):-1,wide?dp(DialGeometry.faceHeight(g.dial)):-2,Gravity.CENTER_HORIZONTAL,dp(wide?(right?0:LandscapeGeometry.DIAL_TOP):DialGeometry.DIAL_TOP),0,0,0);
   content.setGravity(right?Gravity.CENTER_VERTICAL:Gravity.TOP);
   setLinearParams(timerSpace,1,dp(wide?g.gap:DialGeometry.MIN_SPACE),-1,0,0,0,right?0:1);
   if(right){
    if(timerControls.getParent()!=frame){if(timerControls.getParent() instanceof ViewGroup)((ViewGroup)timerControls.getParent()).removeView(timerControls);frame.addView(timerControls);}
    FrameLayout.LayoutParams ctl=new FrameLayout.LayoutParams(Math.max(boxSize,viewportWidth()-safeLeft-safeRight-dp(g.pane)),boxSize,Gravity.RIGHT|Gravity.BOTTOM);ctl.rightMargin=safeRight;ctl.bottomMargin=dockGapPx()+dp(ImmersiveGeometry.HEIGHT+14-PlayControl.SHADOW_PAD);setFrameParams(timerControls,ctl);
   }else{
    if(timerControls.getParent()!=content){if(timerControls.getParent() instanceof ViewGroup)((ViewGroup)timerControls.getParent()).removeView(timerControls);content.addView(timerControls);}
    setLinearParams(timerControls,-1,wide?boxSize:dp(DialGeometry.CONTROL+2*PlayControl.SHADOW_PAD),-1,0,dp(wide?0:DialGeometry.CONTROL_BOTTOM-PlayControl.SHADOW_PAD),0,0);
   }
   setLinearParams(playControl,boxSize,boxSize,-1,0,0,0,0);
  }
  if(usageChart!=null)setLinearParams(usageChart,wide?dp(g.chart):-1,-2,Gravity.CENTER_HORIZONTAL,dp(wide?8:38),0,0,0);
 }
 @Override public void onConfigurationChanged(Configuration config){
  int changed=lastConfig==null?0:lastConfig.diff(config);lastConfig=new Configuration(config);super.onConfigurationChanged(config);
  int geometry=android.content.pm.ActivityInfo.CONFIG_ORIENTATION|android.content.pm.ActivityInfo.CONFIG_SCREEN_SIZE|android.content.pm.ActivityInfo.CONFIG_SMALLEST_SCREEN_SIZE|android.content.pm.ActivityInfo.CONFIG_SCREEN_LAYOUT|android.content.pm.ActivityInfo.CONFIG_DENSITY;
  if((changed&android.content.pm.ActivityInfo.CONFIG_UI_MODE)!=0&&(changed&geometry)==0){
   // App-local splash synchronisation changes qualifiers but not the UI already painted by the reveal.
   boolean next=themeNight(ThemeMode.choice(this));if(frame!=null&&next!=night){if(themeTransition!=null)themeTransition.finishNow(true);if(themeNight(ThemeMode.choice(this))!=night)layout();}
   paintLaunchWindow(themeNight(ThemeMode.choice(this)));edgeBars();if(followPending!=null){handler.removeCallbacks(followPending);handler.post(followPending);}return;
  }
  if(usageChart!=null)usageChart.finishFlip();if(themeTransition!=null)themeTransition.finishNow(true);cancelTabFade();if(frame!=null){frame.requestLayout();frame.post(()->{updateImmersiveLayout();for(AppSheet sheet:new java.util.ArrayList<>(openSheets))sheet.reflow();});}
 }
 void setFrameParams(View v,FrameLayout.LayoutParams next){ViewGroup.LayoutParams generic=v.getLayoutParams();if(generic instanceof FrameLayout.LayoutParams){FrameLayout.LayoutParams old=(FrameLayout.LayoutParams)generic;if(old.width==next.width&&old.height==next.height&&old.gravity==next.gravity&&old.leftMargin==next.leftMargin&&old.topMargin==next.topMargin&&old.rightMargin==next.rightMargin&&old.bottomMargin==next.bottomMargin)return;}v.setLayoutParams(next);}
 void updateImmersiveLayout(){
  setContentInsets();updateResponsiveContent();int shade=night?0x000000:0xf2f2f7;int strong=0xb0000000|shade,soft=0x4a000000|shade,clear=shade;
  if(topShade!=null){topShade.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,new int[]{strong,soft,clear}));FrameLayout.LayoutParams t=new FrameLayout.LayoutParams(-1,safeTop>0?safeTop+dp(ImmersiveGeometry.TOP_FADE):0,Gravity.TOP);setFrameParams(topShade,t);}
  if(bottomShade!=null){bottomShade.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.BOTTOM_TOP,new int[]{strong,soft,clear}));FrameLayout.LayoutParams b=new FrameLayout.LayoutParams(-1,safeBottom>0?Math.min(safeBottom+dp(ImmersiveGeometry.BOTTOM_FADE),dockGapPx()):0,Gravity.BOTTOM);setFrameParams(bottomShade,b);}
  if(dock!=null&&frame!=null){int width=frame.getWidth()>0?frame.getWidth():getResources().getDisplayMetrics().widthPixels;float density=getResources().getDisplayMetrics().density;int available=Math.max(1,width-safeLeft-safeRight);int dockW=Math.min(available,dp(ImmersiveGeometry.dockWidth(Math.round(width/density),(int)Math.ceil(safeLeft/density),(int)Math.ceil(safeRight/density))));int shadowX=Math.min(dp(SplitDock.SHADOW_PAD),Math.max(0,(available-dockW)/2)),shadowY=dp(SplitDock.SHADOW_PAD);dock.setShadowPadding(shadowX,shadowY);int outerWidth=dockW+2*shadowX;FrameLayout.LayoutParams d=new FrameLayout.LayoutParams(outerWidth,dp(ImmersiveGeometry.HEIGHT)+2*shadowY,Gravity.BOTTOM|Gravity.LEFT);d.leftMargin=landscape()?Math.max(safeLeft,safeLeft+available-dockW-Math.max(dp(LandscapeGeometry.DOCK_SIDE),shadowX)-shadowX):safeLeft+(available-outerWidth)/2;d.bottomMargin=dockGapPx()-shadowY;setFrameParams(dock,d);dock.requestBackdrop();}
 }
 void layout(){
  DailyRefresh.ensure(this);
  if(!committingTab&&tabLayer!=null)cancelTabFade();
  // A settings-triggered rebuild cancels a not-yet-committed navigation, never revives a stale route.
  if(route!=null&&route.target!=page)route.request(page);
  boolean first=frame==null;int restore=restoredScroll>=0?restoredScroll:page==previousPage&&root!=null?root.getScrollY():0;restoredScroll=-1;
  String theme=getSharedPreferences("ui",0).getString("theme","system");night=themeNight(theme);
  fg=night?DockStyle.DARK_TEXT:DockStyle.LIGHT_TEXT;muted=night?DockStyle.DARK_MUTED:DockStyle.LIGHT_MUTED;bg=LaunchTheme.color(night);paintLaunchWindow(night);accent=DockStyle.ACCENT;cardColor=night?0xff242428:0xffffffff;separator=night?0xff39393f:0xffe5e5ea;
  edgeBars();
  if(first){
   frame=new FrameLayout(this);
   root=new ScrollView(this);root.setFillViewport(true);root.setClipToPadding(false);root.setVerticalScrollBarEnabled(false);frame.addView(root,new FrameLayout.LayoutParams(-1,-1));
   topShade=makeShade();bottomShade=makeShade();frame.addView(topShade,new FrameLayout.LayoutParams(-1,0,Gravity.TOP));frame.addView(bottomShade,new FrameLayout.LayoutParams(-1,0,Gravity.BOTTOM));
   setContentView(frame);frame.post(this::edgeBars);
   frame.setOnApplyWindowInsetsListener((v,i)->{applySafeInsets(i);return i;});
   frame.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r-l!=or-ol||b-t!=ob-ot){updateImmersiveLayout();for(AppSheet sheet:new java.util.ArrayList<>(openSheets))sheet.reflow();}});frame.requestApplyInsets();
  }else{if(usageChart!=null)usageChart.finishFlip();if(content!=null)content.animate().cancel();if(clockFace!=null)clockFace.setRunning(false);if(timerControls!=null&&timerControls.getParent()==frame)frame.removeView(timerControls);root.removeAllViews();}
  frame.setBackgroundColor(bg);root.setBackgroundColor(bg);
  content=new LinearLayout(this);box=content;content.setOrientation(1);setContentInsets();root.addView(content);
  if(restore==0)root.scrollTo(0,0);
  themeLabels=null;notificationStatus=null;themeSelection=null;themeSelectionRequest=null;title=digits=details=hint=null;start=null;clockFace=null;playControl=null;usageChart=null;usageSecond=-1;usageLegend=null;legendKey="";timerSpace=null;timerControls=null;
  if(page==2){
   // A dedicated, quiet dial screen. Fill the usable viewport, but allow
   // scrolling instead of overlapping the dock on short windows.
   clockFace=new ClockFace(this,night,fg,muted,clockBase);LinearLayout.LayoutParams dial=new LinearLayout.LayoutParams(-1,-2);dial.gravity=Gravity.CENTER_HORIZONTAL;dial.topMargin=dp(DialGeometry.DIAL_TOP);content.addView(clockFace,dial);
   if(first)content.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){
    @Override public void onLayoutChange(View v,int l,int t,int r,int b,int ol,int ot,int or,int ob){
     v.removeOnLayoutChangeListener(this);
     if(v==content)warmTimerNeighbor();
    }
   });
   View space=new View(this);timerSpace=space;content.addView(space,new LinearLayout.LayoutParams(1,dp(DialGeometry.MIN_SPACE),1));
   LinearLayout controls=new LinearLayout(this);timerControls=controls;controls.setGravity(Gravity.CENTER);controls.setClipChildren(false);controls.setClipToPadding(false);LinearLayout.LayoutParams ctl=new LinearLayout.LayoutParams(-1,dp(DialGeometry.CONTROL+2*PlayControl.SHADOW_PAD));ctl.bottomMargin=dp(DialGeometry.CONTROL_BOTTOM-PlayControl.SHADOW_PAD);content.addView(controls,ctl);
   playControl=new PlayControl(this,night,cardColor,Daily.mode(this));int boxSize=dp(DialGeometry.controlSize(Math.round((getResources().getDisplayMetrics().widthPixels-safeLeft-safeRight)/getResources().getDisplayMetrics().density)-2*PlayControl.SHADOW_PAD)+2*PlayControl.SHADOW_PAD);
   controls.addView(playControl,new LinearLayout.LayoutParams(boxSize,boxSize));playControl.setOnClickListener(v->toggleDaily());

  }else if(page==3){
   usageChart=new UsageChart(this,night,fg,muted,chartBase);LinearLayout.LayoutParams chart=new LinearLayout.LayoutParams(-1,-2);chart.gravity=Gravity.CENTER_HORIZONTAL;chart.topMargin=dp(38);content.addView(usageChart,chart);usageLegend=new LinearLayout(this);usageLegend.setOrientation(1);usageLegend.setPadding(dp(12),0,dp(12),0);content.addView(usageLegend,new LinearLayout.LayoutParams(-1,-2));box=content;usageSecond=System.currentTimeMillis()/1000; // bind already refreshes this second
   usageChart.bind(cumulativeUsage,new UsageChart.Delegate(){public UsageChart.Data load(boolean cumulative){return loadUsage(cumulative);}public void changed(UsageChart.Data data){applyUsage(data);}public void selected(boolean cumulative){cumulativeUsage=cumulative;Daily.p(Main.this).edit().putBoolean("usageCumulative",cumulative).apply();}});
  }else if(page==0){
   int[] schedule=Daily.plan(this);SubjectModel subjects=SubjectStore.readSafely(this);String[] slots=subjects==null?new String[schedule.length/2]:subjects.slots(schedule.length/2);int[] counts=Schedule.blockCounts(schedule);section("课程",null,null);card();infoRow("排课",Daily.p(this).contains("plan")?(schedule.length/2)+" 节":"设置时长与节数",v->generatePlan());line();infoRow("选课",subjects==null?"目录不可读":subjects.ids().isEmpty()?"编辑课程":subjects.active().size()+" 门",v->showSubjectDirectory());line();refreshSwitchRow();timetableDay=java.time.LocalDate.now();
   for(int block=0;block<3;block++){
    section(Schedule.BLOCK_NAMES[block],null,null);card();
    if(counts[block]==0){TextView empty=text("无课程",17,muted,5);empty.setPadding(dp(1),0,dp(1),dp(5));continue;}
    int shown=0;for(int i=0;i<schedule.length;i+=2)if(Schedule.block(schedule[i])==block){if(shown++>0)line();final int selectedLesson=i/2;lessonRow(selectedLesson,subjects!=null&&!slots[i/2].isEmpty()?subjects.name(slots[i/2]):"",schedule[i],schedule[i+1]);}
   }
  }else{
   section("课铃",null,null);compactCard();
   ToneTitles.Pair names=toneTitles.read(this);
   compactInfoRow("上课铃",names.start,null,v->chooseTone(true));line();compactInfoRow("下课铃",names.end,null,v->chooseTone(false));
   section("系统胶囊",null,null);compactCard();prioritySwitchRows();
   line();notificationStatus=compactInfoRow("通知权限",notificationStatusLabel(),null,v->settings(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName())));
   section("外观",null,null);segmented(new String[]{"跟随系统","浅色","深色"},"dark".equals(theme)?2:"light".equals(theme)?1:0,this::requestTheme,null,false,true);
   aboutHeader();card();infoRow("开源许可证","GPL-3.0",v->showLicense());line();infoRow("诊断日志","本地",v->showDiagnostics());

  }
  box=content;
  if(first){
   dock=new SplitDock(this,root,night,page,previousPage,accent,fg,muted,this::switchPage);
   frame.addView(dock,new FrameLayout.LayoutParams(dp(ImmersiveGeometry.MAX_DOCK),dp(ImmersiveGeometry.HEIGHT),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL));
  }else dock.pageContentChanged(content,night,page,accent,fg,muted);
  updateImmersiveLayout();previousPage=page;
  if(restore>0){View same=content;same.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){@Override public void onLayoutChange(View v,int l,int t,int r,int b,int ol,int ot,int or,int ob){v.removeOnLayoutChangeListener(this);if(v==content){root.scrollTo(0,restore);dock.requestBackdrop();}}});}
  tick(true);
  if(clockFace!=null)clockFace.setRunning(foreground);
 }
 int dialogStyle(){return night?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert;}
 String format(int m){return String.format(java.util.Locale.ROOT,"%02d:%02d",m/60,m%60);}
 void chooseTone(boolean entering){
  java.util.LinkedHashMap<String,String> tones=new java.util.LinkedHashMap<>();
  String current=Sound.tone(this,entering),fallback=Settings.System.DEFAULT_NOTIFICATION_URI.toString();tones.put(fallback,"默认通知铃声");tones.put(Settings.System.DEFAULT_ALARM_ALERT_URI.toString(),"默认闹钟铃声");tones.put("","关闭铃声");
  boolean available=false;
  android.database.Cursor cursor=null;
  // Use the Context overload: the Activity overload registers cursors for requery on restart.
  // This query is a short-lived snapshot; keeping it Activity-managed after close crashes on return.
  try{android.media.RingtoneManager manager=new android.media.RingtoneManager(getApplicationContext());manager.setType(android.media.RingtoneManager.TYPE_NOTIFICATION|android.media.RingtoneManager.TYPE_ALARM);cursor=manager.getCursor();
   if(cursor!=null)for(int n=0;n<cursor.getCount();n++){if(!cursor.moveToPosition(n))continue;String name=cursor.getString(android.media.RingtoneManager.TITLE_COLUMN_INDEX);Uri uri=manager.getRingtoneUri(n);if(uri!=null&&name!=null&&!name.trim().isEmpty()){tones.putIfAbsent(uri.toString(),name);available=true;}}
  }catch(RuntimeException ignored){}finally{if(cursor!=null)try{cursor.close();}catch(RuntimeException ignored){}}
  if(!tones.containsKey(current))tones.put(current,Sound.title(this,entering));
  java.util.List<String> keys=new java.util.ArrayList<>(tones.keySet()),labels=new java.util.ArrayList<>(tones.values());LinearLayout form=sheetColumn();
  WheelPicker wheel=wheel(labels,keys.indexOf(current),entering?"上课铃":"下课铃");form.addView(wheel,new LinearLayout.LayoutParams(-1,0,1));
  AppSheet dialog=new AppSheet(this,entering?"上课铃":"下课铃",form,"取消","确定",false,true);
  // Wheel callbacks are only actual user crossings. Cancel stale candidates immediately,
  // then debounce playback so a fast fling does not start a player for every item.
  TonePreview audition=new TonePreview(this,null);
  final String[] auditionError={""};
  wheel.setOnChange(i->{
   dialog.dirty(i>=0&&i<keys.size()&&!current.equals(keys.get(i)));
   if(!auditionError[0].isEmpty()){auditionError[0]="";dialog.error("");}
   if(i>=0&&i<keys.size())audition.schedule(keys.get(i),()->dialog.isShowing()&&wheel.isShown()&&wheel.hasWindowFocus(),
    error->{String message=error==null?"":error;if(!auditionError[0].equals(message)){auditionError[0]=message;dialog.error(message);}});
  });
  // Preserve the official picker only as a recovery path if a device cannot enumerate its sounds.
  // Normal devices have just the wheel body and the same aligned footer as other pickers.
  if(!available){Button system=controlButton("系统铃声",false);form.addView(system,new LinearLayout.LayoutParams(-1,dp(CapsuleGeometry.HEIGHT)));system.setOnClickListener(v->{audition.stop();dialog.dismiss();systemTonePicker(entering);});}
  dialog.setOnDismissListener(d->audition.stop());
  dialog.primary.setOnClickListener(v->{audition.stop();int choice=wheel.finishSelection();if(choice<0||choice>=keys.size())return;Sound.saveTone(this,entering,keys.get(choice));dialog.dismiss();layout();});dialog.show();
 }
 void systemTonePicker(boolean entering){
  Intent i=new Intent(android.media.RingtoneManager.ACTION_RINGTONE_PICKER).putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TYPE,android.media.RingtoneManager.TYPE_NOTIFICATION).putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT,true).putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT,true);
  String tone=Sound.tone(this,entering);i.putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,tone.isEmpty()?null:Uri.parse(tone));
  try{startActivityForResult(i,entering?47:48);}catch(RuntimeException ex){sheetInfo("系统铃声","系统未提供铃声选择器，请使用默认铃声或关闭铃声。","关闭");}
 }
 @Override protected void onActivityResult(int code,int result,Intent data){super.onActivityResult(code,result,data);if(code==92){if(result==RESULT_OK&&data!=null&&data.getData()!=null)exportDiagnostics(data.getData());return;}if((code==47||code==48)&&result==RESULT_OK&&data!=null){Uri uri=data.getParcelableExtra(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI);Sound.saveTone(this,code==47,uri==null?"":uri.toString());layout();}}
 String versionName(){try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(android.content.pm.PackageManager.NameNotFoundException ignored){return "0.9.18";}}
 void aboutHeader(){
  LinearLayout row=sectionHeader();
  TextView caption=sectionCaption("关于");row.addView(caption,new LinearLayout.LayoutParams(-2,-2));
  FrameLayout tap=new FrameLayout(this);LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-2,-2);tp.leftMargin=dp(8);row.addView(tap,tp);tap.setClickable(true);tap.setFocusable(true);tap.setContentDescription(ReleaseLink.badge(versionName())+"，查看 GitHub 最新版本");
  TextView badge=simple(ReleaseLink.badge(versionName()),12,muted);badge.setPadding(dp(8),dp(1),dp(8),dp(1));badge.setGravity(Gravity.CENTER);badge.setBackground(rounded(night?0xff353535:0xffdedede,10));FrameLayout.LayoutParams bp=new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER);tap.addView(badge,bp);tap.setOnClickListener(v->openLatestRelease());
  // Keep the version badge compact like the timetable header, but give its
  // hit area the unused space above the row rather than increasing row height.
  final LinearLayout headerHost=content;tap.post(()->{
   if(content!=headerHost||!tap.isAttachedToWindow())return;
   android.graphics.Rect hit=new android.graphics.Rect(0,0,tap.getWidth(),tap.getHeight());headerHost.offsetDescendantRectToMyCoords(tap,hit);
   int extra=Math.max(0,dp(48)-hit.height()),below=Math.min(dp(5),extra/2);
   hit.bottom+=below;hit.top-=Math.min(dp(24),extra-below);
   int wide=Math.max(0,dp(48)-hit.width());hit.left-=wide/2;hit.right+=wide-wide/2;
   headerHost.setTouchDelegate(new TouchDelegate(hit,tap));
  });
 }
 void openLatestRelease(){
  try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(ReleaseLink.URL)));}catch(ActivityNotFoundException|SecurityException unavailable){sheetInfo("版本", "无法打开 GitHub。\n"+ReleaseLink.URL,"关闭");}
 }
 void showDiagnostics(){
  String log=Diagnostics.snapshot();String preview=log.length()>6000?"…\n"+log.substring(log.length()-6000):log;
  LinearLayout body=sheetColumn();body.addView(simple(preview.isEmpty()?"暂无诊断记录":preview,13,fg));
  AppSheet sheet=new AppSheet(this,"诊断日志",body,"返回","导出日志");
  sheet.primary.setOnClickListener(v->{try{Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain").putExtra(Intent.EXTRA_TITLE,"ClassBell-diagnostics.txt");startActivityForResult(intent,92);}catch(RuntimeException ex){sheet.error("无法打开文件保存器");}});sheet.show();
 }
 void exportDiagnostics(Uri uri){
  new Thread(()->{boolean saved=false;try(java.io.OutputStream out=getContentResolver().openOutputStream(uri,"w")){if(out!=null){out.write(Diagnostics.snapshot().getBytes(java.nio.charset.StandardCharsets.UTF_8));saved=true;}}catch(java.io.IOException|RuntimeException ignored){}
   final boolean ok=saved;handler.post(()->{if(!isDestroyed())Toast.makeText(this,ok?"日志已导出":"日志导出失败",Toast.LENGTH_SHORT).show();});},"ClassBellExportLog").start();
 }
 void showLicense(){
  String notice=readRaw(cn.rickystudio.classbell.probe.R.raw.opensource);String license=readRaw(cn.rickystudio.classbell.probe.R.raw.gpl3);
  sheetInfo("开源许可证","ClassBell "+versionName()+" — GPL-3.0\n"+notice+"\n\n"+license,"关闭");
 }
 String readRaw(int id){try(java.io.InputStream in=getResources().openRawResource(id);java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){byte[] b=new byte[4096];for(int n;(n=in.read(b))>=0;)out.write(b,0,n);return out.toString("UTF-8");}catch(java.io.IOException ex){return "";}}
 LinearLayout sheetColumn(){LinearLayout col=new LinearLayout(this);col.setOrientation(1);return col;}
 void sheetInfo(String title,String body,String close){TextView text=simple(body,16,fg);new AppSheet(this,title,text,null,close).show();}
 Button controlButton(String value,boolean primary){Button button=new ElasticButton(this);button.setAllCaps(false);button.setText(value);button.setTextSize(16);styleAction(button,primary);return button;}
 WheelPicker wheel(java.util.List<String> values,int selected,String label){
  WheelPicker picker=new WheelPicker(this,night,fg,muted,values,selected,null);picker.setAccessibilityLabel(label);return picker;
 }
 java.util.List<String> numbers(int min,int max,boolean padded,String suffix){java.util.List<String> list=new java.util.ArrayList<>();for(int n=min;n<=max;n++)list.add((padded?two(n):Integer.toString(n))+suffix);return list;}
 String two(int v){return String.format(java.util.Locale.ROOT,"%02d",v);}
 // A value changes an input rather than triggering an action: keep the same solid
 // secondary palette and continuous silhouette, without the optical glass shader.
 Button valueButton(String value){
  Button b=new ElasticButton(this);b.setAllCaps(false);b.setText(value);b.setTextSize(16);
  b.setTextColor(DockStyle.actionText(false,night));b.setTypeface(Typeface.create("sans-serif-medium",0));
  b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(night?0x36ffffff:0x20000000),new DockSilhouette.Chip(DockStyle.actionFill(false,night),false),new DockSilhouette.Chip(0xffffffff,false)));
  b.setBackgroundTintList(null);styleCapsuleText(b);b.setElevation(0);b.setStateListAnimator(null);
  return b;
 }
 // One field geometry for time, count and duration. In extremely narrow windows
 // or with large text, stack only the label rather than squeezing the control.
 final class ValueFieldRow extends LinearLayout {
  ValueFieldRow(){super(Main.this);}
  @Override protected void onMeasure(int widthSpec,int heightSpec){
   if(getChildCount()==2&&MeasureSpec.getMode(widthSpec)!=MeasureSpec.UNSPECIFIED){
    TextView label=(TextView)getChildAt(0);
    int available=Math.max(0,MeasureSpec.getSize(widthSpec)-getPaddingLeft()-getPaddingRight());
    int field=ValueFieldGeometry.width(available,dp(CapsuleGeometry.VALUE_WIDTH));
    int labelRoom=(int)Math.ceil(label.getPaint().measureText(label.getText().toString()))+dp(12);
    boolean stacked=ValueFieldGeometry.stacked(available,field,labelRoom);
    setOrientation(stacked?VERTICAL:HORIZONTAL);
    LinearLayout.LayoutParams l=(LinearLayout.LayoutParams)label.getLayoutParams(),r=(LinearLayout.LayoutParams)getChildAt(1).getLayoutParams();
    l.width=stacked?LayoutParams.MATCH_PARENT:0;l.weight=stacked?0:1;
    r.width=field;r.height=dp(CapsuleGeometry.HEIGHT);r.gravity=stacked?Gravity.END:Gravity.CENTER_VERTICAL;r.topMargin=stacked?dp(4):0;
   }
   super.onMeasure(widthSpec,heightSpec);
  }
 }
 Button choiceRow(LinearLayout parent,String label,String value,View.OnClickListener click){
  LinearLayout row=new ValueFieldRow();row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(6),0,dp(6));parent.addView(row,new LinearLayout.LayoutParams(-1,-2));row.addView(simple(label,16,fg),new LinearLayout.LayoutParams(0,-2,1));
  Button control=valueButton(value);control.setContentDescription(label);row.addView(control,new LinearLayout.LayoutParams(dp(CapsuleGeometry.VALUE_WIDTH),dp(CapsuleGeometry.HEIGHT)));control.setOnClickListener(click);return control;
 }
 void chooseNumber(String name,int value,int min,int max,Pick selected){
  WheelPicker picker=wheel(numbers(min,max,false,""),Math.max(0,Math.min(max-min,value-min)),name);
  AppSheet dialog=new AppSheet(this,name,picker,"取消","确定",false,true);
  picker.setOnChange(i->dialog.dirty(i+min!=value));
  dialog.primary.setOnClickListener(v->{int i=picker.finishSelection();if(i<0)return;selected.value(i+min);dialog.dismiss();});dialog.show();
 }
 void chooseTime(String name,int value,Pick selected){chooseHourMinute(name,value,false,true,selected);}
 void chooseDuration(String name,int minutes,boolean allowZero,Pick selected){chooseHourMinute(name,minutes,true,allowZero,selected);}
 void chooseHourMinute(String name,int value,boolean duration,boolean allowZero,Pick selected){
  LinearLayout columns=new LinearLayout(this);columns.setGravity(Gravity.CENTER_VERTICAL);columns.setOrientation(0);
  WheelPicker hours=wheel(numbers(0,23,true,duration?" 小时":""),Math.max(0,Math.min(23,value/60)),duration?"时长小时":"小时");
  WheelPicker minutes=wheel(numbers(0,59,true,duration?" 分钟":""),Math.floorMod(value,60),duration?"时长分钟":"分钟");
  columns.addView(hours,new LinearLayout.LayoutParams(0,-1,1));TextView divider=simple(duration?" ":":",26,fg);divider.setGravity(Gravity.CENTER);columns.addView(divider,new LinearLayout.LayoutParams(dp(16),-1));columns.addView(minutes,new LinearLayout.LayoutParams(0,-1,1));
  AppSheet dialog=new AppSheet(this,name,columns,"取消","确定",false,true);
  WheelPicker.OnChange updateDirty=i->{int draft=hours.getSelectedIndex()*60+minutes.getSelectedIndex();dialog.dirty((allowZero||draft!=0)&&draft!=value);};hours.setOnChange(updateDirty);minutes.setOnChange(updateDirty);
  dialog.primary.setOnClickListener(v->{int h=hours.finishSelection(),m=minutes.finishSelection();if(h<0||m<0)return;int chosen=h*60+m;if(!allowZero&&chosen==0){dialog.error("上课时长须大于 0 分钟");return;}selected.value(chosen);dialog.dismiss();});dialog.show();
 }
 @Override public void onBackPressed(){if(themeTransition!=null&&themeTransition.active){themeTransition.finishNow(true);return;}if(tabLayer!=null)cancelTabFade();if(directorySheet!=null&&directorySheet.isShowing())directorySheet.dismiss();else super.onBackPressed();}
 /** One central directory wheel, fixed add/edit actions; active subject only. */
 void showSubjectDirectory(){
  if(directorySheet!=null&&directorySheet.isShowing())return;
  final LinearLayout list=sheetColumn();final AppSheet sheet=new AppSheet(this,"选课",list,"返回课表","编辑",false,true);directorySheet=sheet;
  final Button add=sheet.threeActionFooter("添加课程",SheetActionButton.PLUS,true,true);
  sheet.setOnDismissListener(d->{if(directorySheet==sheet)directorySheet=null;});
  final String[] selectedId={null};final WheelPicker[] picker={null};final java.util.List<String> ids=new java.util.ArrayList<>();
  Runnable refresh=new Runnable(){public void run(){
   if(picker[0]!=null&&picker[0].getSelectedIndex()>=0&&picker[0].getSelectedIndex()<ids.size())selectedId[0]=ids.get(picker[0].getSelectedIndex());
   list.removeAllViews();ids.clear();picker[0]=null;
   SubjectModel subjects=SubjectStore.readSafely(Main.this);
   if(subjects==null){sheet.directoryActions(false,false);TextView fail=simple("课程目录不可读，原记录已保留。",16,fg);list.addView(fail);list.addView(simple(SubjectStore.status(Main.this),13,muted));return;}
   Runnable changed=()->{layout();run();};java.util.Map<String,String> active=subjects.active();ids.addAll(active.keySet());
   add.setOnClickListener(v->subjectEditor(null,changed));
   java.util.List<String> labels=new java.util.ArrayList<>(active.values());if(labels.isEmpty())labels.add("暂无课程");
   WheelPicker wheel=wheel(labels,Math.max(0,ids.indexOf(selectedId[0])),"课程目录");picker[0]=wheel;wheel.setEnabled(!ids.isEmpty());list.addView(wheel,new LinearLayout.LayoutParams(-1,0,1));sheet.directoryActions(!ids.isEmpty(),true);
   sheet.primary.setOnClickListener(v->{int index=wheel.finishSelection();if(index<0||index>=ids.size())return;String id=ids.get(index);selectedId[0]=id;subjectEditor(id,changed);});
  }};
  refresh.run();sheet.show();
 }
 void subjectEditor(String id,Runnable changed){
  SubjectModel current=SubjectStore.readSafely(this);if(current==null){sheetInfo("选课","暂时无法读取课程目录，原记录已保留。","关闭");return;}
  LinearLayout form=sheetColumn();EditText input=new EditText(this);input.setSingleLine(true);input.setTextColor(fg);input.setHintTextColor(muted);input.setTextSize(17);input.setHint("输入课程名称");input.setText(id==null?"":current.name(id));input.setSelectAllOnFocus(true);input.setPadding(dp(14),0,dp(14),0);input.setBackground(rounded(night?0xff35353a:0xfff0f0f4,15));form.addView(input,new LinearLayout.LayoutParams(-1,dp(56)));
  AppSheet sheet=new AppSheet(this,id==null?"添加课程":"编辑课程",form,"取消","保存");
  if(id!=null){Button archive=sheet.threeActionFooter("移除课程",SheetActionButton.MINUS,false,false);
   archive.setOnClickListener(v->{TextView question=simple("移除后，本课表中的对应选课会解除，已记录的上课时长仍会保留。",16,fg);AppSheet confirm=new AppSheet(this,"移除课程",question,"取消","移除");confirm.primary.setOnClickListener(a->{SubjectModel latest=SubjectStore.readSafely(this);if(latest==null){confirm.error("目录不可读，原记录未修改");return;}try{latest.archive(id);SubjectStore.save(this,latest);confirm.dismiss();sheet.dismiss();changed.run();}catch(RuntimeException ex){confirm.error("无法保存，原记录未修改");}});confirm.show();});
  }
  final String original=input.getText().toString().trim();input.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){String value=s.toString().trim();sheet.dirty(!value.isEmpty()&&!value.equals(original));}public void afterTextChanged(android.text.Editable s){}});
  sheet.primary.setOnClickListener(v->{try{SubjectModel latest=SubjectStore.read(this);if(id==null)latest.add(input.getText().toString());else latest.rename(id,input.getText().toString());SubjectStore.save(this,latest);sheet.dismiss();changed.run();}catch(RuntimeException e){sheet.error(e.getMessage()==null?"无法保存":e.getMessage());}});sheet.show();
 }
 void selectLesson(int slot){
  SubjectModel model=SubjectStore.readSafely(this);int count=Daily.plan(this).length/2;
  if(model==null){sheetInfo("选课","课程目录不可读，原记录已保留。","关闭");return;}
  if(slot<0||slot>=count)return;
  pickSubject(model,slot,()->{SubjectStore.save(this,model);layout();});
 }
 void pickSubject(SubjectModel subjects,int slot,Runnable done){
  java.util.Map<String,String> choices=new java.util.LinkedHashMap<>();choices.put(SubjectModel.NONE,"未选课");choices.putAll(subjects.active());String current=subjects.slots(slot+1)[slot];
  java.util.List<String> ids=new java.util.ArrayList<>(choices.keySet());WheelPicker picker=wheel(new java.util.ArrayList<>(choices.values()),Math.max(0,ids.indexOf(current)),"选择课程");
  AppSheet sheet=new AppSheet(this,"选课",picker,"取消","确定",false,true);
  picker.setOnChange(i->sheet.dirty(i>=0&&i<ids.size()&&!current.equals(ids.get(i))));
  sheet.primary.setOnClickListener(v->{try{int index=picker.finishSelection();if(index<0||index>=ids.size())return;subjects.assign(slot,ids.get(index));done.run();sheet.dismiss();}catch(RuntimeException ex){String why=ex.getMessage();sheet.error("日期已变化，请重新打开选课".equals(why)||"选课模式已变化，请重新打开选课".equals(why)?why:"无法保存，原记录未修改");}});
  sheet.show();
 }
 void generatePlan(){
  int[] old=Daily.plan(this);SharedPreferences prefs=Daily.p(this);
  int[] first=Schedule.blockStarts(old),c=Schedule.blockCounts(old);
  LinearLayout form=sheetColumn();
  for(int index=0;index<3;index++){
   final int block=index;
   TextView heading=simple(Schedule.BLOCK_NAMES[block],18,fg);heading.setTypeface(Typeface.create("sans-serif-medium",0));LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.topMargin=dp(block==0?0:15);hp.bottomMargin=dp(7);form.addView(heading,hp);
   Button firstBtn=choiceRow(form,"首节上课",format(first[block]),null);firstBtn.setContentDescription(Schedule.BLOCK_NAMES[block]+"第一节开始时间");
   firstBtn.setOnClickListener(v->chooseTime(Schedule.BLOCK_NAMES[block]+"首节上课",first[block],minute->{first[block]=minute;firstBtn.setText(format(minute));}));
   final Button[] countBtn={null};countBtn[0]=choiceRow(form,"课程节数",Integer.toString(c[block]),v->chooseNumber(Schedule.BLOCK_NAMES[block]+"课程节数",c[block],0,24,n->{c[block]=n;countBtn[0].setText(Integer.toString(n));}));
   View separatorView=new View(this);separatorView.setBackgroundColor(separator);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,1);sp.topMargin=dp(9);form.addView(separatorView,sp);
  }
  TextView shared=simple("统一时长",18,fg);shared.setTypeface(Typeface.create("sans-serif-medium",0));LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.topMargin=dp(15);form.addView(shared,rp);
  int defaultRest=old.length>=4&&Schedule.block(old[0])==Schedule.block(old[2])?old[2]-old[1]:Schedule.DEFAULT_BREAK;
  int[] durations={prefs.getInt("genLesson",old[1]-old[0]),prefs.getInt("genRest",defaultRest)};
  for(int i=0;i<2;i++){final int index=i;String label=i==0?"上课时长":"课间时长";final Button[] control={null};control[0]=choiceRow(form,label,durations[index]+" 分钟",v->chooseDuration(label,durations[index],index==1,n->{durations[index]=n;control[0].setText(n+" 分钟");}));}
  AppSheet input=new AppSheet(this,"排课",form,"取消","预览");
  input.primary.setOnClickListener(v->{
   try{
    int l=durations[0],r=durations[1];
    int[] preview=Schedule.generateBlocks(first,c,l,r);boolean different=!java.util.Arrays.equals(old,preview);
    LinearLayout list=sheetColumn();int previousBlock=-1;
    for(int idx=0;idx<preview.length;idx+=2){
     int block=Schedule.block(preview[idx]);if(block!=previousBlock){TextView heading=simple(Schedule.BLOCK_NAMES[block],18,fg);heading.setTypeface(Typeface.create("sans-serif-medium",0));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(previousBlock<0?0:18);lp.bottomMargin=dp(6);list.addView(heading,lp);previousBlock=block;}
     LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setBaselineAligned(true);row.setPadding(0,dp(9),0,dp(9));list.addView(row,new LinearLayout.LayoutParams(-1,-2));TextView name=lessonLabel(idx/2+1,16);row.addView(name,new LinearLayout.LayoutParams(0,-2,1));row.addView(previewTimeRange(preview[idx],preview[idx+1]),new LinearLayout.LayoutParams(-2,-2));if(idx+2<preview.length){View sep=new View(this);sep.setBackgroundColor(separator);list.addView(sep,new LinearLayout.LayoutParams(-1,1));}}
    if(different){TextView note=simple("应用后会替换当前课表。",14,muted);LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,-2);np.topMargin=dp(13);list.addView(note,np);}
    AppSheet confirm=new AppSheet(this,"课表预览",list,"返回修改","应用课表");confirm.dirty(different||l!=prefs.getInt("genLesson",old[1]-old[0])||r!=prefs.getInt("genRest",defaultRest));confirm.primary.setOnClickListener(x->{
      SubjectModel model=SubjectStore.readSafely(this);if(model==null){confirm.error("课程目录不可读，未替换课表");return;}model.remap(old,preview);
      SharedPreferences.Editor save=Daily.p(this).edit().putString("plan",Schedule.serialize(preview)).putInt("genLesson",l).putInt("genRest",r).remove("scheduled").remove("lastRing").remove("hiddenEdge");try{SubjectStore.stage(this,save,model);UsageStats.stage(this,save,Daily.enabled(this),preview,model);if(!save.commit()){confirm.error("保存未完成");return;}}catch(RuntimeException ex){confirm.error("课程目录校验失败，原课表未修改");return;}
      Daily.sync(this,0);confirm.dismiss();input.dismiss();layout();
    });confirm.show();
   }catch(NumberFormatException ex){input.error("请输入有效整数");}catch(IllegalArgumentException ex){input.error(ex.getMessage());}
  });input.show();
 }
 TextView previewTimeRange(int begin,int end){
  String value=format(begin)+" – "+format(end);TextView t=simple(value,16,fg);t.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);t.setFontFeatureSettings("'tnum'");
  android.text.SpannableString aligned=new android.text.SpannableString(value);
  for(int i=0;i<value.length();i++)if(value.charAt(i)>='0'&&value.charAt(i)<='9')aligned.setSpan(new TabularDigitSpan(),i,i+1,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
  t.setText(aligned);return t;
 }
 static final class TabularDigitSpan extends android.text.style.ReplacementSpan{
  @Override public int getSize(android.graphics.Paint paint,CharSequence text,int start,int end,android.graphics.Paint.FontMetricsInt fm){float width=0;for(char digit='0';digit<='9';digit++)width=Math.max(width,paint.measureText(String.valueOf(digit)));return (int)Math.ceil(width);}
  @Override public void draw(android.graphics.Canvas c,CharSequence text,int start,int end,float x,int top,int y,int bottom,android.graphics.Paint paint){String glyph=text.subSequence(start,end).toString();float width=getSize(paint,text,start,end,null);c.drawText(glyph,x+(width-paint.measureText(glyph))*.5f,y,paint);}
 }
 void editPlan(int selectedLesson){
  SubjectModel assignments=SubjectStore.readSafely(this);if(assignments==null){sheetInfo("每日课表","暂时无法读取课程目录，未修改原课表。","关闭");return;}java.util.ArrayList<Integer> draft=new java.util.ArrayList<>();for(int m:Daily.plan(this))draft.add(m);
  LinearLayout rows=sheetColumn();AppSheet dialog=new AppSheet(this,"每日课表",rows,"取消","保存");final View[] target={null};final boolean[] removeWasAvailable={draft.size()>2};final java.util.ArrayList<Integer> originalDraft=new java.util.ArrayList<>(draft);final String[] originalSlots=assignments.slots(draft.size()/2);
  Runnable update=new Runnable(){public void run(){
   dialog.dirty(!originalDraft.equals(draft)||!java.util.Arrays.equals(originalSlots,assignments.slots(draft.size()/2)));
   int scrollY=dialog.scroll.getScrollY();rows.removeAllViews();int lastBlock=-1;
   for(int k=0;k<draft.size();k+=2){final int first=k;int block=Schedule.block(draft.get(k));if(block!=lastBlock){TextView heading=simple(Schedule.BLOCK_NAMES[block],18,fg);heading.setTypeface(Typeface.create("sans-serif-medium",0));heading.setPadding(0,dp(12),0,dp(3));rows.addView(heading);lastBlock=block;}TextView label=lessonLabel(k/2+1,16);label.setPadding(0,dp(10),0,dp(6));rows.addView(label);if(k/2==selectedLesson)target[0]=label;
    LinearLayout row=new LinearLayout(Main.this);row.setGravity(Gravity.CENTER_VERTICAL);
    for(int j=first;j<first+2;j++){final int item=j;Button b=valueButton((j%2==0?"上课 ":"下课 ")+format(draft.get(j)));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,dp(CapsuleGeometry.HEIGHT),1);if(j==first)bp.rightMargin=dp(5);else bp.leftMargin=dp(5);row.addView(b,bp);
      b.setOnClickListener(v->chooseTime(item%2==0?"上课时间":"下课时间",draft.get(item),minute->{draft.set(item,minute);run();}));}
    rows.addView(row,new LinearLayout.LayoutParams(-1,-2));
    final int slot=first/2;String id=assignments.slots(slot+1)[slot];Button subject=controlButton("选课 · "+assignments.name(id)+"  ›",false);
    LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(CapsuleGeometry.HEIGHT));sp.topMargin=dp(6);rows.addView(subject,sp);subject.setOnClickListener(v->pickSubject(assignments,slot,this));
   }
   LinearLayout changes=new LinearLayout(Main.this);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(16);rows.addView(changes,cp);
   Button add=controlButton("增加一节",false);((ElasticButton)add).setAvailable(draft.size()<48&&draft.get(draft.size()-1)+2<1440);changes.addView(add,new LinearLayout.LayoutParams(0,dp(CapsuleGeometry.HEIGHT),1));
   add.setOnClickListener(v->{if(draft.size()>=48){dialog.error("最多 24 节课");return;}int last=draft.get(draft.size()-1);if(last+2>=1440){dialog.error("请先调整最后一节时间");return;}int start=Math.min(1438,last+10);assignments.assign(draft.size()/2,SubjectModel.NONE);draft.add(start);draft.add(Math.min(1439,start+40));dialog.error("");run();dialog.scroll.post(()->dialog.scroll.fullScroll(View.FOCUS_DOWN));});
   Button remove=controlButton("减少一节",false);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(0,dp(CapsuleGeometry.HEIGHT),1);rp.leftMargin=dp(8);changes.addView(remove,rp);((ElasticButton)remove).setAvailable(draft.size()>2);if(draft.size()>2&&!removeWasAvailable[0])((ElasticButton)remove).revealOnAttach();removeWasAvailable[0]=draft.size()>2;remove.setOnClickListener(v->{assignments.assign(draft.size()/2-1,SubjectModel.NONE);draft.remove(draft.size()-1);draft.remove(draft.size()-1);dialog.error("");run();});
   dialog.scroll.post(()->dialog.scroll.scrollTo(0,scrollY));
  }};
  update.run();dialog.primary.setOnClickListener(x->{try{int[] edited=new int[draft.size()];for(int k=0;k<edited.length;k++)edited[k]=draft.get(k);String serialized=Schedule.serialize(edited);Schedule.parse(serialized);SharedPreferences.Editor save=Daily.p(this).edit().putString("plan",serialized).remove("lastRing").remove("hiddenEdge").remove("scheduled");SubjectStore.stage(this,save,assignments);UsageStats.stage(this,save,Daily.enabled(this),edited,assignments);if(!save.commit()){dialog.error("保存未完成");return;}Daily.sync(this,0);dialog.dismiss();layout();}catch(IllegalArgumentException ex){dialog.error("时间需按顺序，每节结束晚于开始，且不重叠（00:01–23:59）");}catch(RuntimeException ex){dialog.error("无法保存，原记录未修改");}});dialog.show();
  // Direct tap on a lesson opens the existing editor at that exact lesson; add/remove/save remain unchanged.
  dialog.scroll.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener(){public void onGlobalLayout(){dialog.scroll.getViewTreeObserver().removeOnGlobalLayoutListener(this);if(target[0]!=null)dialog.scrollToContent(target[0]);}});
 }
 void settings(Intent i){try{startActivity(i);}catch(Exception e){Toast.makeText(this,"请在系统设置中开启相应权限",Toast.LENGTH_LONG).show();tick(true);}}
 boolean enabled(){return Cue.nm(this).areNotificationsEnabled()&&(Build.VERSION.SDK_INT<33||checkSelfPermission("android.permission.POST_NOTIFICATIONS")==android.content.pm.PackageManager.PERMISSION_GRANTED);}
 boolean notificationChannelEnabled(String id){
  NotificationChannel channel=Cue.nm(this).getNotificationChannel(id);
  return channel!=null&&channel.getImportance()!=NotificationManager.IMPORTANCE_NONE;
 }
 String notificationStatusLabel(){
  // Only report notification capabilities exposed by public Android APIs.
  // Exact-alarm access is checked separately by permissionReady(), not by this row.
  boolean promoted=Build.VERSION.SDK_INT<36||Cue.nm(this).canPostPromotedNotifications();
  return SettingsUiFeedback.notificationLabel(enabled(),notificationChannelEnabled(Cue.LIVE),notificationChannelEnabled(Daily.RING),promoted);
 }
 void refreshNotificationStatus(){
  if(page!=1||notificationStatus==null)return;
  String value=notificationStatusLabel()+"   ›";
  if(!value.contentEquals(notificationStatus.getText()))notificationStatus.setText(value);
 }

 boolean permissionReady(){
  if(!enabled()){if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0&&!getPreferences(0).getBoolean("asked",false)){getPreferences(0).edit().putBoolean("asked",true).apply();requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);}else settings(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));return false;}
  if(!Cue.exact(this)){settings(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));return false;}
  return true;
 }
 void toggleDaily(){
  if(Daily.enabled(this)){if(clockFace!=null)clockFace.prepareTransition();Daily.stop(this);tick(true);return;}
  if(!permissionReady())return;
  if(clockFace!=null)clockFace.prepareTransition();testing=false;Daily.activate(this);tick(true);
 }
 void openProbe(){
  if(Daily.mode(this)!=ReminderMode.STOPPED){sheetInfo("实时胶囊验证","先在计时页停止每日提醒，避免两套提醒同时运行。","知道了");return;}
  long begun=Cue.p(this).getLong("start",0);if(testing&&begun>0&&Timeline.phase(System.currentTimeMillis()-begun)<5)return;
  if(!permissionReady())return;
  int[] styles={ProbeTemplate.NO_ACTION,ProbeTemplate.WITH_ACTION};
  WheelPicker picker=wheel(java.util.Arrays.asList(ProbeTemplate.label(styles[0]),ProbeTemplate.label(styles[1])),0,"胶囊样式");
  AppSheet choose=new AppSheet(this,"胶囊样式对比",picker,"取消","确定",false,true);
  picker.setOnChange(i->choose.dirty(i!=0));
  choose.primary.setOnClickListener(v->{int i=picker.finishSelection();if(i<0)return;choose.dismiss();if(Daily.mode(this)!=ReminderMode.STOPPED)return;testing=true;Cue.start(this,styles[i]);layout();});
  choose.show();
 }
 void toggleProbe(){
  long begun=Cue.p(this).getLong("start",0);
  if(begun!=0&&Timeline.phase(System.currentTimeMillis()-begun)<5){Cue.stop(this);testing=false;layout();return;}
  if(Daily.mode(this)!=ReminderMode.STOPPED){sheetInfo("实时胶囊验证","请先停止每日提醒。","知道了");return;}
  if(permissionReady())openProbe();
 }
 public void onRequestPermissionsResult(int code,String[] p,int[] res){super.onRequestPermissionsResult(code,p,res);refreshNotificationStatus();tick(true);}
 void tick(boolean diag){
  if(page==3&&usageChart!=null){long now=System.currentTimeMillis()/1000;if(now!=usageSecond){usageSecond=now;refreshUsage();}return;}
  if(page==2&&clockFace!=null&&playControl!=null){
   int mode=Daily.mode(this);long now=System.currentTimeMillis();DialState display=Daily.display(this,now);
   clockFace.setState(display);playControl.setMode(mode);return;
  }
  if(page!=1||!testing||title==null||digits==null||details==null||start==null)return;
  long s=Cue.p(this).getLong("start",0),elapsed=System.currentTimeMillis()-s;int phase=s==0?-1:Timeline.phase(elapsed);
  title.setText(phase<0?"准备就绪":phase<5?Timeline.LABEL[phase]:"今日课程已结束");digits.setText(phase<0?"05:10":phase==5?"00:00":Timeline.clock(Timeline.countdownEnd(phase)-elapsed));
  details.setText(ProbeTemplate.label(Cue.template(this))+" · "+(phase<0?"5 分 10 秒":phase==5?"本次已结束":(phase==1||phase==4?"距离下课":"距离上课")));
  start.setText(s!=0&&phase<5?"停止本次提醒":phase==5?"再试一次":"开始验证");
 }
 void refreshUsage(){if(usageChart!=null)usageChart.refresh();}
 UsageChart.Data loadUsage(boolean cumulative){
  java.util.Map<String,Long> data=cumulative?UsageStats.cumulativeSubjects(this):UsageStats.currentSubjects(this);long total=cumulative?UsageStats.cumulative(this):UsageStats.current(this);
  SubjectModel model=SubjectStore.readSafely(this);java.util.Map<String,String> names=new java.util.HashMap<>();
  for(String id:data.keySet())names.put(id,id.isEmpty()?"未选课":model==null?"未知课程":model.name(id));
  java.util.Map<String,Integer> palette=SubjectPalette.assignStable(model==null?java.util.Collections.emptyList():model.ids(),data.keySet());
  return new UsageChart.Data(cumulative,data,palette,names,total);
 }
 void applyUsage(UsageChart.Data data){
  java.util.List<String> ids=new java.util.ArrayList<>(data.subjects.keySet());java.util.Collections.sort(ids);StringBuilder key=new StringBuilder().append(data.cumulative).append('|');
  for(String id:ids)key.append(id).append(':').append(data.subjects.get(id)/60000).append(':').append(data.names.get(id)).append(':').append(data.palette.get(id)).append('|');
  if(usageLegend==null||key.toString().equals(legendKey))return;legendKey=key.toString();usageLegend.removeAllViews();
  for(String id:ids){LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(8),0,dp(8));usageLegend.addView(row,new LinearLayout.LayoutParams(-1,-2));
   View dot=new View(this);dot.setBackground(rounded(data.palette.getOrDefault(id,SubjectPalette.UNASSIGNED),7));LinearLayout.LayoutParams dotParam=new LinearLayout.LayoutParams(dp(12),dp(12));dotParam.rightMargin=dp(10);row.addView(dot,dotParam);
   TextView name=simple(data.names.get(id),16,fg);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);row.addView(name,new LinearLayout.LayoutParams(0,-2,1));TextView length=simple(duration(data.subjects.get(id)),15,muted);length.setGravity(Gravity.END);length.setTypeface(Typeface.MONOSPACE);row.addView(length,new LinearLayout.LayoutParams(-2,-2));
  }
 }
 String duration(long ms){return (ms/3600000)+" 小时 "+(ms/60000%60)+" 分钟";}
 void refreshVisibleDay(){
  DailyRefresh.ensure(this);
  // Background alarm may have performed the reset before Activity resumes. Compare actual displayed date,
  // and never destroy an open editor; stale model commits are rejected by SubjectStore.
  if(page==0&&DailyRefresh.enabled(this)&&openSheets.isEmpty()&&timetableDay!=null&&!timetableDay.equals(java.time.LocalDate.now()))layout();
 }
 final Runnable pulse=new Runnable(){public void run(){if(foreground){if(ticks%3==0)refreshVisibleDay();tick(++ticks%5==0);handler.postDelayed(this,400);}}};
 protected void onResume(){super.onResume();Diagnostics.event("activity resume");foreground=true;toneTitles.resume(this);if(page==1&&themeSelection!=null&&followPending==null&&(themeTransition==null||!themeTransition.active)){String choice=ThemeMode.choice(this);themeSelection.accept("dark".equals(choice)?2:"light".equals(choice)?1:0);}if(testing)Cue.sync(this);else Daily.sync(this,0);refreshNotificationStatus();refreshVisibleDay();tick(true);if(clockFace!=null)clockFace.setRunning(true);handler.removeCallbacks(pulse);handler.post(pulse);}
 protected void onPause(){TonePreview.stopActive();Diagnostics.event("activity pause");toneTitles.pause(this);if(followPending!=null){cancelFollowPending();if(themeTransition==null||!themeTransition.active)applyThemeChoice("system");}if(usageChart!=null)usageChart.finishFlip();if(themeTransition!=null)themeTransition.finishNow(true);cancelTabFade();UsageStats.checkpoint(this);foreground=false;if(page==1&&themeSelection!=null&&followPending==null&&(themeTransition==null||!themeTransition.active)){String choice=ThemeMode.choice(this);themeSelection.accept("dark".equals(choice)?2:"light".equals(choice)?1:0);}if(content!=null){content.animate().cancel();content.setAlpha(1f);}if(route!=null&&route.target!=page){int target=route.target;route.request(target);commitPage(target);}if(clockFace!=null)clockFace.setRunning(false);handler.removeCallbacks(pulse);super.onPause();}
}
