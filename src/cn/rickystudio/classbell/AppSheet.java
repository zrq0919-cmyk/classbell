package cn.rickystudio.classbell;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.animation.ValueAnimator;
import android.view.animation.DecelerateInterpolator;
import cn.rickystudio.classbell.probe.R;
import android.view.*;
import android.widget.*;
/** App-owned edge-to-edge bottom sheet: top corners only, safe content, standard semantics.
 * No system dialog or time-picker chrome; OS permission flows remain platform-owned. */
final class AppSheet extends Dialog{
 final Main owner;
 final ScrollView scroll;final FrameLayout outer;final LinearLayout panel;
 final Button primary,secondary;
 final TextView error;final boolean courseList,wheelBody;final FrameLayout wheelFrame;
 int insetLeft,insetTop,insetRight,insetBottom,imeBottom;
 boolean insetsReady;ViewTreeObserver.OnPreDrawListener entrance;
 AppSheet(Main c,String heading,View body,String cancel,String confirm){this(c,heading,body,cancel,confirm,false);}
 AppSheet(Main c,String heading,View body,String cancel,String confirm,boolean courseList){this(c,heading,body,cancel,confirm,courseList,false);}
 AppSheet(Main c,String heading,View body,String cancel,String confirm,boolean courseList,boolean wheelBody){
  super(c,c.night?R.style.ClassBellSheetDark:R.style.ClassBellSheetLight);owner=c;this.courseList=courseList;this.wheelBody=wheelBody;requestWindowFeature(Window.FEATURE_NO_TITLE);
  outer=new FrameLayout(c);outer.setBackgroundColor(Color.TRANSPARENT);
  // Full-window overlay handles outside taps; its sheet consumes taps on its own body.
  outer.setOnClickListener(v->cancel());outer.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  panel=new LinearLayout(c);panel.setOrientation(1);panel.setClickable(true);panel.setBackground(topRounded(c.cardColor,c.dp(28)));panel.setPadding(c.dp(34),c.dp(wheelBody?13:20),c.dp(34),c.dp(wheelBody?12:16));
  outer.addView(panel,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM|Gravity.LEFT));
  TextView title=c.sectionCaption(heading);title.setTextSize(wheelBody?22:24);if(android.os.Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);panel.addView(title,new LinearLayout.LayoutParams(-1,-2));
  scroll=new ScrollView(c){
   @Override protected void onMeasure(int w,int h){int safe=safeHeight();int cap=courseList?c.dp(SheetGeometry.listCap(Math.round(safe/c.getResources().getDisplayMetrics().density))):c.landscape()?Math.max(c.dp(48),safe-c.dp(160)):Math.round(c.getResources().getDisplayMetrics().heightPixels*.56f);cap=Math.min(cap,Math.max(1,safe-c.dp(SheetGeometry.CHROME+(error!=null&&error.getVisibility()==View.VISIBLE?32:0))));int available=MeasureSpec.getMode(h)==MeasureSpec.UNSPECIFIED?cap:Math.min(cap,MeasureSpec.getSize(h));super.onMeasure(w,MeasureSpec.makeMeasureSpec(Math.max(1,available),MeasureSpec.AT_MOST));}
  };scroll.setFillViewport(false);scroll.setVerticalScrollBarEnabled(courseList);if(courseList){scroll.setScrollbarFadingEnabled(true);scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);}LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=c.dp(wheelBody?9:16);
  if(wheelBody){
   // A wheel is its own bounded gesture surface, never a child of a ScrollView.
   wheelFrame=new FrameLayout(c){@Override protected void onMeasure(int w,int h){
    int safe=safeHeight(),cap=c.dp(SheetGeometry.wheelCap(Math.round(safe/c.getResources().getDisplayMetrics().density),error!=null&&error.getVisibility()==View.VISIBLE?32:0));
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
  Window window=getWindow();if(window!=null){
   window.setWindowAnimations(ValueAnimator.areAnimatorsEnabled()?R.style.ClassBellSheetAnimation:0);
   window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);window.setDimAmount(.48f);
   window.setGravity(Gravity.TOP|Gravity.LEFT);window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
   edgeBars(window);
  }
  outer.setOnApplyWindowInsetsListener((v,i)->{readInsets(i);return i;});
  outer.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r-l!=or-ol||b-t!=ob-ot)reflow();});
  panel.setFocusableInTouchMode(true);panel.requestFocus();
 }
 Button button(String label,boolean primary){
  Button b=new Button(owner);b.setText(label);b.setAllCaps(false);b.setTextSize(16);owner.styleAction(b,primary);if(!primary)b.setTextColor(owner.fg);return b;
 }
 void error(String message){error.setText(message);error.setVisibility(message.isEmpty()?View.GONE:View.VISIBLE);}
 static GradientDrawable topRounded(int color,float radius){
  GradientDrawable bg=new GradientDrawable();bg.setColor(color);
  bg.setCornerRadii(new float[]{radius,radius,radius,radius,0,0,0,0});return bg;
 }
 void edgeBars(Window w){
  w.setStatusBarColor(Color.TRANSPARENT);w.setNavigationBarColor(Color.TRANSPARENT);
  if(Build.VERSION.SDK_INT>=29){w.setStatusBarContrastEnforced(false);w.setNavigationBarContrastEnforced(false);}
  if(Build.VERSION.SDK_INT>=30){
   w.setDecorFitsSystemWindows(false);WindowInsetsController controller=w.getInsetsController();
   if(controller!=null){int mask=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
    controller.setSystemBarsAppearance(owner.night?0:mask,mask);}
  }else w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|(owner.night?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR));
 }
 void readInsets(WindowInsets i){
  int l=i.getSystemWindowInsetLeft(),t=i.getSystemWindowInsetTop(),r=i.getSystemWindowInsetRight(),b=i.getStableInsetBottom(),ime=0;
  if(Build.VERSION.SDK_INT>=30){
   android.graphics.Insets bars=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
   l=bars.left;t=bars.top;r=bars.right;b=Math.max(bars.bottom,i.getInsets(WindowInsets.Type.mandatorySystemGestures()).bottom);
   if(i.isVisible(WindowInsets.Type.ime()))ime=i.getInsets(WindowInsets.Type.ime()).bottom;
  }else{
   if(Build.VERSION.SDK_INT>=28&&i.getDisplayCutout()!=null){DisplayCutout c=i.getDisplayCutout();l=Math.max(l,c.getSafeInsetLeft());t=Math.max(t,c.getSafeInsetTop());r=Math.max(r,c.getSafeInsetRight());b=Math.max(b,c.getSafeInsetBottom());}
   if(Build.VERSION.SDK_INT>=29)b=Math.max(b,i.getMandatorySystemGestureInsets().bottom);
   if(i.getSystemWindowInsetBottom()>b+owner.dp(40))ime=i.getSystemWindowInsetBottom();
  }
  if(!insetsReady||l!=insetLeft||t!=insetTop||r!=insetRight||b!=insetBottom||ime!=imeBottom){
   insetsReady=true;insetLeft=l;insetTop=t;insetRight=r;insetBottom=b;imeBottom=ime;reflow();
  }
 }
 int rootHeight(){return outer.getHeight()>0?outer.getHeight():owner.viewportHeight();}
 int rootWidth(){return outer.getWidth()>0?outer.getWidth():owner.viewportWidth();}
 int safeTop(){return Math.max(owner.safeTop,insetsReady?insetTop:0)+owner.dp(7);}
 int safeBottom(){return Math.max(owner.safeBottom,insetsReady?insetBottom:0);}
 int keyboard(){
  int missing=Math.max(0,owner.viewportHeight()-rootHeight());
  return Build.VERSION.SDK_INT<30&&missing>owner.dp(80)?Math.max(imeBottom,missing):imeBottom;
 }
 int liftAboveIme(){return SheetGeometry.imeMargin(owner.viewportHeight(),rootHeight(),keyboard());}
 int safeHeight(){return SheetGeometry.availableHeight(owner.viewportHeight(),rootHeight(),safeTop(),safeBottom(),keyboard());}
 void reflow(){
  boolean wide=owner.landscape();int width=rootWidth(),l=Math.max(owner.safeLeft,insetsReady?insetLeft:0),r=Math.max(owner.safeRight,insetsReady?insetRight:0);
  int pane=wide?owner.dp(owner.landscapeLayout().pane):width;
  int target=SheetGeometry.panelWidth(width,l,pane,wide);int rightSafe=wide&&target<width-r?0:r;
  int contentWidth=Math.max(1,target-l-rightSafe);int inner=Math.min(contentWidth,owner.dp(560));
  int innerDp=Math.round(inner/owner.getResources().getDisplayMetrics().density);
  int gutter=owner.dp(SheetGeometry.contentGutter(innerDp)),center=Math.max(0,contentWidth-inner)/2;
  FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)panel.getLayoutParams();
  int bottomMargin=liftAboveIme(),topMargin=safeTop();
  if(lp.width!=target||lp.topMargin!=topMargin||lp.bottomMargin!=bottomMargin){lp.width=target;lp.topMargin=topMargin;lp.bottomMargin=bottomMargin;panel.setLayoutParams(lp);}
  int padLeft=l+gutter+center,padRight=rightSafe+gutter+center;
  int padBottom=owner.dp(wheelBody?12:16)+SheetGeometry.bottomContentInset(safeBottom(),keyboard());
  if(panel.getPaddingLeft()!=padLeft||panel.getPaddingRight()!=padRight||panel.getPaddingBottom()!=padBottom)
   panel.setPadding(padLeft,panel.getPaddingTop(),padRight,padBottom);
  scroll.requestLayout();if(wheelFrame!=null)wheelFrame.requestLayout();
 }
 void clearEntrance(){
  if(entrance==null)return;ViewTreeObserver o=outer.getViewTreeObserver();if(o.isAlive())o.removeOnPreDrawListener(entrance);entrance=null;
 }
 @Override public void show(){
  if(isShowing()){reflow();return;}
  clearEntrance();panel.animate().cancel();panel.setTranslationY(0);
  boolean animate=ValueAnimator.areAnimatorsEnabled();
  panel.setVisibility(animate?View.INVISIBLE:View.VISIBLE);
  // INVISIBLE still measures. First visible draw is already below the window,
  // so no flash of the final panel before its simple bottom-up slide.
  if(animate){
   entrance=()->{
    if(panel.getHeight()<=0)return true;clearEntrance();
    if(!isShowing())return true;
    panel.setTranslationY(panel.getHeight()+liftAboveIme());panel.setVisibility(View.VISIBLE);
    panel.animate().translationY(0).setDuration(SheetGeometry.ENTER_MS).setInterpolator(new DecelerateInterpolator()).start();return true;
   };outer.getViewTreeObserver().addOnPreDrawListener(entrance);
  }
  super.show();owner.openSheets.add(this);
  Window w=getWindow();if(w!=null){w.setWindowAnimations(animate?R.style.ClassBellSheetAnimation:0);w.setLayout(-1,-1);edgeBars(w);}
  reflow();outer.requestApplyInsets();
 }
 @Override protected void onStop(){clearEntrance();panel.animate().cancel();owner.openSheets.remove(this);super.onStop();}

}
