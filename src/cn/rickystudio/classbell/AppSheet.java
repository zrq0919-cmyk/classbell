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
 final ScrollView scroll;
 final Button primary,secondary;
 final TextView error;
 AppSheet(Main c,String heading,View body,String cancel,String confirm){
  super(c,c.night?android.R.style.Theme_Material_Dialog_NoActionBar:android.R.style.Theme_Material_Light_Dialog_NoActionBar);owner=c;requestWindowFeature(Window.FEATURE_NO_TITLE);
  FrameLayout outer=new FrameLayout(c);outer.setPadding(c.dp(14),c.dp(7),c.dp(14),c.dp(12));outer.setBackgroundColor(Color.TRANSPARENT);
  LinearLayout panel=new LinearLayout(c);panel.setOrientation(1);panel.setBackground(c.rounded(c.cardColor,28));panel.setPadding(c.dp(20),c.dp(20),c.dp(20),c.dp(16));outer.addView(panel,new FrameLayout.LayoutParams(-1,-2));
  TextView title=c.simple(heading,24,c.fg);title.setTypeface(Typeface.create("sans-serif-medium",0));if(android.os.Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);panel.addView(title,new LinearLayout.LayoutParams(-1,-2));
  scroll=new ScrollView(c){
   @Override protected void onMeasure(int w,int h){int cap=Math.round(c.getResources().getDisplayMetrics().heightPixels*.56f);int available=MeasureSpec.getMode(h)==MeasureSpec.UNSPECIFIED?cap:Math.min(cap,MeasureSpec.getSize(h));super.onMeasure(w,MeasureSpec.makeMeasureSpec(Math.max(c.dp(48),available),MeasureSpec.AT_MOST));}
  };scroll.setFillViewport(false);scroll.setVerticalScrollBarEnabled(false);scroll.addView(body,new ScrollView.LayoutParams(-1,-2));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=c.dp(16);panel.addView(scroll,bp);
  error=c.simple("",14,c.fg);error.setTypeface(Typeface.create("sans-serif-medium",0));error.setVisibility(View.GONE);error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,-2);ep.topMargin=c.dp(10);panel.addView(error,ep);
  LinearLayout footer=new LinearLayout(c);footer.setGravity(Gravity.CENTER);LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,-2);fp.topMargin=c.dp(20);panel.addView(footer,fp);
  secondary=cancel==null?null:button(cancel,false);
  if(secondary!=null){LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(0,c.dp(53),1);sp.rightMargin=c.dp(6);footer.addView(secondary,sp);secondary.setOnClickListener(v->dismiss());}
  primary=confirm==null?null:button(confirm,true);
  if(primary!=null){LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(0,c.dp(53),1);if(secondary!=null)pp.leftMargin=c.dp(6);footer.addView(primary,pp);primary.setOnClickListener(v->dismiss());}
  setContentView(outer);setCanceledOnTouchOutside(true);
  Window window=getWindow();if(window!=null){window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);window.setDimAmount(.48f);window.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);}
  panel.setFocusableInTouchMode(true);panel.requestFocus();
 }
 Button button(String label,boolean primary){
  Button b=new Button(owner);b.setText(label);b.setAllCaps(false);b.setTextSize(16);owner.styleAction(b,primary);if(!primary)b.setTextColor(owner.fg);return b;
 }
 void error(String message){error.setText(message);error.setVisibility(message.isEmpty()?View.GONE:View.VISIBLE);}
 @Override public void show(){super.show();Window w=getWindow();if(w!=null)w.setLayout(Math.min(owner.getResources().getDisplayMetrics().widthPixels,owner.dp(560)),-2);}
}
