package cn.rickystudio.classbell;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.view.*;
import android.widget.*;
/** App-owned sheet chrome: custom palette, rounded panel, accessible standard view semantics.
 * No system dialog or time-picker chrome; OS permission flows remain platform-owned. */
final class AppSheet extends Dialog{
 final Main owner;
 final ScrollView scroll;final FrameLayout outer;final LinearLayout panel;
 final Button primary,secondary;
 final TextView error;final boolean courseList,wheelBody;final FrameLayout wheelFrame;
 AppSheet(Main c,String heading,View body,String cancel,String confirm){this(c,heading,body,cancel,confirm,false);}
 AppSheet(Main c,String heading,View body,String cancel,String confirm,boolean courseList){this(c,heading,body,cancel,confirm,courseList,false);}
 AppSheet(Main c,String heading,View body,String cancel,String confirm,boolean courseList,boolean wheelBody){
  super(c,c.night?android.R.style.Theme_Material_Dialog_NoActionBar:android.R.style.Theme_Material_Light_Dialog_NoActionBar);owner=c;this.courseList=courseList;this.wheelBody=wheelBody;requestWindowFeature(Window.FEATURE_NO_TITLE);
  outer=new FrameLayout(c);outer.setPadding(c.dp(14),c.dp(7),c.dp(14),c.dp(12));outer.setBackgroundColor(Color.TRANSPARENT);
  panel=new LinearLayout(c);panel.setOrientation(1);panel.setBackground(c.rounded(c.cardColor,28));panel.setPadding(c.dp(20),c.dp(wheelBody?13:20),c.dp(20),c.dp(wheelBody?12:16));outer.addView(panel,new FrameLayout.LayoutParams(-1,-2));
  TextView title=c.simple(heading,wheelBody?22:24,c.fg);title.setTypeface(Typeface.create("sans-serif-medium",0));if(android.os.Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);panel.addView(title,new LinearLayout.LayoutParams(-1,-2));
  scroll=new ScrollView(c){
   @Override protected void onMeasure(int w,int h){int safe=Math.max(1,c.viewportHeight()-c.safeTop-c.safeBottom);int cap=courseList?c.dp(SheetGeometry.listCap(Math.round(safe/c.getResources().getDisplayMetrics().density))):c.landscape()?Math.max(c.dp(48),safe-c.dp(160)):Math.round(c.getResources().getDisplayMetrics().heightPixels*.56f);int available=MeasureSpec.getMode(h)==MeasureSpec.UNSPECIFIED?cap:Math.min(cap,MeasureSpec.getSize(h));super.onMeasure(w,MeasureSpec.makeMeasureSpec(Math.max(1,available),MeasureSpec.AT_MOST));}
  };scroll.setFillViewport(false);scroll.setVerticalScrollBarEnabled(courseList);if(courseList){scroll.setScrollbarFadingEnabled(true);scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);}LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=c.dp(wheelBody?9:16);
  if(wheelBody){
   // A wheel is its own bounded gesture surface, never a child of a ScrollView.
   wheelFrame=new FrameLayout(c){@Override protected void onMeasure(int w,int h){
    int safe=Math.max(1,c.viewportHeight()-c.safeTop-c.safeBottom),cap=c.dp(SheetGeometry.wheelCap(Math.round(safe/c.getResources().getDisplayMetrics().density),error!=null&&error.getVisibility()==View.VISIBLE?32:0));
    if(MeasureSpec.getMode(h)!=MeasureSpec.UNSPECIFIED)cap=Math.max(1,Math.min(cap,MeasureSpec.getSize(h)));
    super.onMeasure(w,MeasureSpec.makeMeasureSpec(cap,MeasureSpec.EXACTLY));
   }};
   wheelFrame.addView(body,new FrameLayout.LayoutParams(-1,-1));panel.addView(wheelFrame,bp);
  }else{wheelFrame=null;scroll.addView(body,new ScrollView.LayoutParams(-1,-2));panel.addView(scroll,bp);}
  error=c.simple("",14,c.fg);error.setTypeface(Typeface.create("sans-serif-medium",0));error.setVisibility(View.GONE);error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,-2);ep.topMargin=c.dp(10);panel.addView(error,ep);
  LinearLayout footer=new LinearLayout(c);footer.setGravity(Gravity.CENTER);LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,-2);fp.topMargin=c.dp(wheelBody?10:20);panel.addView(footer,fp);
  secondary=cancel==null?null:button(cancel,false);
  if(secondary!=null){LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(0,c.dp(CapsuleGeometry.HEIGHT),1);sp.rightMargin=c.dp(6);footer.addView(secondary,sp);secondary.setOnClickListener(v->dismiss());}
  primary=confirm==null?null:button(confirm,true);
  if(primary!=null){LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(0,c.dp(CapsuleGeometry.HEIGHT),1);if(secondary!=null)pp.leftMargin=c.dp(6);footer.addView(primary,pp);primary.setOnClickListener(v->dismiss());}
  setContentView(outer);setCanceledOnTouchOutside(true);
  Window window=getWindow();if(window!=null){window.setWindowAnimations(android.animation.ValueAnimator.areAnimatorsEnabled()?cn.rickystudio.classbell.probe.R.style.ClassBellSheetAnimation:0);window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);window.setDimAmount(.48f);window.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);}
  panel.setFocusableInTouchMode(true);panel.requestFocus();
 }
 Button button(String label,boolean primary){
  Button b=new Button(owner);b.setText(label);b.setAllCaps(false);b.setTextSize(16);owner.styleAction(b,primary);if(!primary)b.setTextColor(owner.fg);return b;
 }
 void error(String message){error.setText(message);error.setVisibility(message.isEmpty()?View.GONE:View.VISIBLE);}
 void reflow(){Window w=getWindow();if(w!=null){boolean wide=owner.landscape();w.setGravity(Gravity.BOTTOM|(wide?Gravity.LEFT:Gravity.CENTER_HORIZONTAL));int width=wide?owner.dp(owner.landscapeLayout().pane):owner.getResources().getDisplayMetrics().widthPixels;int target=Math.max(owner.dp(150),Math.min(width,owner.dp(560)));int targetDp=Math.round(target/owner.getResources().getDisplayMetrics().density);int outerX=owner.dp(CapsuleGeometry.sheetOuter(targetDp)),panelX=owner.dp(CapsuleGeometry.sheetPanel(targetDp));outer.setPadding(outerX,outer.getPaddingTop(),outerX,outer.getPaddingBottom());panel.setPadding(panelX,panel.getPaddingTop(),panelX,panel.getPaddingBottom());WindowManager.LayoutParams lp=w.getAttributes();if(lp.width!=target||lp.height!=-2)w.setLayout(target,-2);scroll.requestLayout();if(wheelFrame!=null)wheelFrame.requestLayout();}}
 @Override public void show(){super.show();owner.openSheets.add(this);reflow();}
 @Override protected void onStop(){owner.openSheets.remove(this);super.onStop();}
}
