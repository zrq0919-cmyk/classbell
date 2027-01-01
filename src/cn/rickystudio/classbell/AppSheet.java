package cn.rickystudio.classbell;
import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Rect;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import java.util.List;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.animation.ValueAnimator;
import cn.rickystudio.classbell.probe.R;
import android.view.*;
import android.widget.*;
/** App-owned edge-to-edge bottom sheet: top corners only, safe content, standard semantics.
 * No system dialog or time-picker chrome; OS permission flows remain platform-owned. */
final class AppSheet implements DialogInterface{
 final Main owner;
 final ScrollView scroll;final LinearLayout panel;
 final Button primary,secondary;
 final TextView error,headingView;final LinearLayout footer;final View bodyView;final boolean courseList,wheelBody;final FrameLayout wheelFrame;
 final SheetScrollSurface safeScroll;
 final Rect bodyClip=new Rect();
 int measureCap=Integer.MAX_VALUE,lastAvailable=-1,wheelReduction=0,scrollExtension=0;
 SheetActionButton rightAction;String rightLabel;int rightGlyph;
 boolean threeActions,backPair;
 Host host;boolean showing;
 DialogInterface.OnDismissListener dismissListener;DialogInterface.OnCancelListener cancelListener;
 AppSheet(Main c,String heading,View body,String cancel,String confirm){this(c,heading,body,cancel,confirm,false);}
 AppSheet(Main c,String heading,View body,String cancel,String confirm,boolean courseList){this(c,heading,body,cancel,confirm,courseList,false);}
 AppSheet(Main c,String heading,View body,String cancel,String confirm,boolean courseList,boolean wheelBody){
  owner=c;this.courseList=courseList;this.wheelBody=wheelBody;
  panel=new LinearLayout(c){
   @Override protected void onMeasure(int w,int h){
    if(MeasureSpec.getMode(h)==MeasureSpec.AT_MOST)measureCap=MeasureSpec.getSize(h);
    else if(MeasureSpec.getMode(h)==MeasureSpec.UNSPECIFIED)measureCap=Integer.MAX_VALUE;
    super.onMeasure(w,h);
   }
  };panel.setOrientation(1);panel.setClipChildren(false);panel.setClipToPadding(false);panel.setPadding(c.dp(34),c.dp(SheetGeometry.HEADER_TOP),c.dp(34),c.dp(SheetGeometry.FOOTER_BOTTOM));
  TextView title=c.sectionCaption(heading);headingView=title;title.setTextSize(SheetGeometry.TITLE_SP);if(android.os.Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);
  scroll=new ScrollView(c){
   @Override protected void onMeasure(int w,int h){
    int safe=safeHeight();
    int cap=courseList?c.dp(SheetGeometry.listCap(Math.round(safe/c.getResources().getDisplayMetrics().density))):c.landscape()?Math.max(c.dp(48),safe-c.dp(160)):Math.round(c.getResources().getDisplayMetrics().heightPixels*.56f);
    cap=Math.min(cap,Math.max(1,safe-c.dp(SheetGeometry.CHROME+(error!=null&&error.getVisibility()==View.VISIBLE?32:0))));
    // Include the fixed heading and the bleed into the panel's top padding.
    // The visible space available to course rows is unchanged at rest.
    headingView.measure(w,MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED));
    int viewport=SheetGeometry.scrollViewportCap(cap,headingView.getMeasuredHeight(),c.dp(16))+panel.getPaddingTop();
    int available=MeasureSpec.getMode(h)==MeasureSpec.UNSPECIFIED?viewport:Math.min(viewport,MeasureSpec.getSize(h));
    super.onMeasure(w,MeasureSpec.makeMeasureSpec(Math.max(1,available),MeasureSpec.AT_MOST));
    // Extend only an overflowing ordinary body into the unused footer gap.
    // Give back exactly the borrowed height to the footer margin so neither
    // the fixed actions nor the native sheet's outer height move.
    int normal=getMeasuredHeight(),room=MeasureSpec.getMode(h)==MeasureSpec.UNSPECIFIED?c.dp(12):Math.max(0,MeasureSpec.getSize(h)-normal);
    int request=footer!=null&&error!=null&&error.getVisibility()!=View.VISIBLE&&getChildCount()==1?
      SheetGeometry.footerExtension(normal,getChildAt(0).getMeasuredHeight(),room,c.dp(12)):0;
    if(request>0)super.onMeasure(w,MeasureSpec.makeMeasureSpec(normal+request,MeasureSpec.AT_MOST));
    scrollExtension=Math.max(0,getMeasuredHeight()-normal);
    if(footer!=null&&footer.getLayoutParams()!=null)((LinearLayout.LayoutParams)footer.getLayoutParams()).topMargin=c.dp(20)-scrollExtension;
   }
   @Override protected int computeScrollDeltaToGetChildRectOnScreen(Rect rect){
    int previous=super.computeScrollDeltaToGetChildRectOnScreen(rect);
    int safeTop=getScrollY()+headingView.getMeasuredHeight()+panel.getPaddingTop()+c.dp(SheetGeometry.HEADER_GAP);
    // Focus and TalkBack may bring a field into view without calling scrollToContent.
    return rect.top<safeTop?Math.min(previous,rect.top-safeTop):previous;
   }
  };
  scroll.setFillViewport(false);scroll.setVerticalScrollBarEnabled(courseList);
  if(courseList)scroll.setScrollbarFadingEnabled(true);
  // Default Android EdgeEffect stretches/tints the top/bottom at the
  // limit. A sheet already has its own flat rounded contour and scroll
  // bounds; never add a competing edge flash or stretch atop this.
  scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
  scroll.setVerticalFadingEdgeEnabled(false);scroll.setHorizontalFadingEdgeEnabled(false);
  scroll.setClipChildren(true);scroll.setClipToPadding(true);
  LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);
  if(wheelBody){
   // A wheel is its own bounded gesture surface, never a child of a ScrollView.
   // Rotating the wheel changes the chosen item, not the sheet's scroll position.
   safeScroll=null;panel.addView(title,new LinearLayout.LayoutParams(-1,-2));bp.topMargin=c.dp(SheetGeometry.HEADER_GAP);
   wheelFrame=new FrameLayout(c){@Override protected void onMeasure(int w,int h){
    int safe=safeHeight(),cap=c.dp(Math.max(1,SheetGeometry.wheelCap(Math.round(safe/c.getResources().getDisplayMetrics().density),error!=null&&error.getVisibility()==View.VISIBLE?32:0)-wheelReduction));
    if(MeasureSpec.getMode(h)!=MeasureSpec.UNSPECIFIED)cap=Math.max(1,Math.min(cap,MeasureSpec.getSize(h)));
    super.onMeasure(w,MeasureSpec.makeMeasureSpec(cap,MeasureSpec.EXACTLY));
   }};
   wheelFrame.addView(body,new FrameLayout.LayoutParams(-1,-1));panel.addView(wheelFrame,bp);
  }else{
   wheelFrame=null;
   safeScroll=new SheetScrollSurface(c,scroll,title,body,panel.getPaddingTop());
   bp.leftMargin=-panel.getPaddingLeft();bp.rightMargin=-panel.getPaddingRight();bp.topMargin=-panel.getPaddingTop();
   safeScroll.gutters(panel.getPaddingLeft(),panel.getPaddingRight());panel.addView(safeScroll,bp);
  }
  bodyView=wheelBody?wheelFrame:safeScroll;
  error=c.simple("",14,c.fg);error.setTypeface(Typeface.create("sans-serif-medium",0));error.setVisibility(View.GONE);error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,-2);ep.topMargin=c.dp(10);panel.addView(error,ep);
  panel.addView(new Space(c),new LinearLayout.LayoutParams(1,0,1));
  footer=new LinearLayout(c){@Override protected void onMeasure(int w,int h){
   if((threeActions||backPair)&&primary!=null&&primary.getLayoutParams()!=null){
    int width=Math.round(MeasureSpec.getSize(w)/owner.getResources().getDisplayMetrics().density);
    primary.getLayoutParams().width=owner.dp(CapsuleGeometry.centerActionWidth(width));
    if(threeActions&&rightAction!=null)rightAction.getLayoutParams().width=owner.dp(primary.getVisibility()==View.GONE?CapsuleGeometry.centerActionWidth(width):CapsuleGeometry.HEIGHT);
   }
   super.onMeasure(w,h);
  }
  @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
   super.onLayout(changed,l,t,r,b);
   View action=backPair?primary:threeActions&&primary.getVisibility()==View.GONE?rightAction:null;
   if(action!=null&&action.getVisibility()==View.VISIBLE){int width=action.getMeasuredWidth(),left=CapsuleGeometry.centeredActionLeft(getWidth(),width,secondary.getRight(),owner.dp(6));action.layout(left,action.getTop(),left+width,action.getBottom());}
  }};footer.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,-2);fp.topMargin=c.dp(wheelBody?10:20);panel.addView(footer,fp);
  secondary=cancel==null&&confirm==null?button("返回",false):cancel==null?null:button(cancel,false);
  if(secondary!=null){
   ((SheetActionButton)secondary).setIcon(SheetActionButton.BACK,cancel==null?"返回":cancel);
   ((SheetActionButton)secondary).neutralGlass(true);
   footer.addView(secondary,new LinearLayout.LayoutParams(c.dp(CapsuleGeometry.HEIGHT),c.dp(CapsuleGeometry.HEIGHT)));
   secondary.setOnClickListener(v->dismiss());
  }
  primary=confirm==null?null:button(confirm,false);
  if(primary!=null&&secondary!=null&&DockStyle.isCommitAction(confirm))((SheetActionButton)primary).enableCommitColor();
  if(primary!=null){
   boolean onlyBack=secondary==null;
   if(onlyBack){((SheetActionButton)primary).setIcon(SheetActionButton.BACK,confirm);((SheetActionButton)primary).neutralGlass(true);}
   backPair=secondary!=null;
   if(backPair)footer.addView(new Space(owner),new LinearLayout.LayoutParams(0,1,1));
   LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(onlyBack?c.dp(CapsuleGeometry.HEIGHT):backPair?c.dp(150):0,c.dp(CapsuleGeometry.HEIGHT),onlyBack||backPair?0:1);
   footer.addView(primary,pp);primary.setOnClickListener(v->dismiss());
  }
  panel.setFocusableInTouchMode(true);
 }
 Button button(String label,boolean primary){
  SheetActionButton b=new SheetActionButton(owner);b.setText(label);b.setAllCaps(false);b.setTextSize(16);owner.styleAction(b,primary);if(!primary)b.setTextColor(owner.fg);
  if(label.startsWith("返回")){b.setIcon(SheetActionButton.BACK,label);b.neutralGlass(true);}
  return b;
 }
 // Three actions form a single balanced footer; no duplicate action row in the body.
 Button threeActionFooter(String sideLabel,int glyph,boolean neutralCenter,boolean compactWheel){
  if(secondary==null||primary==null)throw new IllegalStateException("Three actions require a back and a center");
  threeActions=true;backPair=false;if(compactWheel)wheelReduction=54;
  SheetActionButton back=(SheetActionButton)secondary;back.setIcon(SheetActionButton.BACK,secondary.getContentDescription()!=null?secondary.getContentDescription().toString():secondary.getText().toString());back.neutralGlass(true);
  if(neutralCenter)((SheetActionButton)primary).neutralGlass(false);
  SheetActionButton side=(SheetActionButton)button(sideLabel,false);rightAction=side;rightLabel=sideLabel;rightGlyph=glyph;side.setIcon(glyph,sideLabel);side.neutralGlass(true);
  footer.removeAllViews();
  int size=owner.dp(CapsuleGeometry.HEIGHT);
  footer.addView(back,new LinearLayout.LayoutParams(size,size));
  footer.addView(new Space(owner),new LinearLayout.LayoutParams(0,1,1));
  footer.addView(primary,new LinearLayout.LayoutParams(owner.dp(150),size));
  footer.addView(new Space(owner),new LinearLayout.LayoutParams(0,1,1));
  footer.addView(side,new LinearLayout.LayoutParams(size,size));
  panel.requestLayout();return side;
 }
 void directoryActions(boolean editable,boolean addable){
  if(rightAction==null)return;boolean was=primary.getVisibility()==View.VISIBLE;
  if(was!=editable&&footer.isShown()&&host!=null&&host.deck.current==this&&host.deck.to==null&&ValueAnimator.areAnimatorsEnabled()){
   android.transition.ChangeBounds change=new android.transition.ChangeBounds();change.setDuration(180);android.transition.TransitionManager.beginDelayedTransition(footer,change);
  }
  ((ElasticButton)primary).setAvailable(editable);rightAction.setAvailable(addable);
  if(editable){rightAction.setIcon(rightGlyph,rightLabel);rightAction.neutralGlass(true);}
  else{rightAction.setLabel(rightLabel);rightAction.neutralGlass(false);}
  footer.requestLayout();
 }
 void dirty(boolean changed){if(primary instanceof SheetActionButton)((SheetActionButton)primary).setDirty(changed);}
 void error(String message){error.setText(message);error.setVisibility(message.isEmpty()?View.GONE:View.VISIBLE);}
 void setOnDismissListener(DialogInterface.OnDismissListener listener){dismissListener=listener;}
 void setOnCancelListener(DialogInterface.OnCancelListener listener){cancelListener=listener;}
 boolean isShowing(){return showing;}
 void show(){
  if(showing){reflow();return;}
  Host existing=null;
  for(AppSheet sheet:owner.openSheets)if(sheet.host!=null&&sheet.host.accepting){existing=sheet.host;break;}
  if(existing==null)existing=new Host(owner);
  existing.push(this);
 }
 @Override public void dismiss(){if(showing&&host!=null)host.popThrough(this,false);}
 @Override public void cancel(){if(showing&&host!=null)host.popThrough(this,true);}
 void logicallyClosed(boolean canceled){
  if(!showing)return;showing=false;host=null;owner.openSheets.remove(this);
  // Mirror Dialog's posted listener semantics, independent of visual transition.
  DialogInterface.OnDismissListener d=dismissListener;DialogInterface.OnCancelListener c=cancelListener;
  if((canceled&&c!=null)||d!=null)owner.handler.post(()->{if(canceled&&c!=null)c.onCancel(this);if(d!=null)d.onDismiss(this);});
 }
 int safeHeight(){
  int available=host==null?Math.max(1,owner.viewportHeight()-owner.safeTop-owner.safeBottom-owner.dp(7)):host.platformAvailable();
  int bottom=host==null?owner.safeBottom:host.contentBottomInset();
  return Math.max(1,Math.min(available,measureCap-bottom));
 }
 void reflow(){if(showing&&host!=null)host.reflow();}
 // Preserve the editor's existing initial jump to the selected lesson:
 // Place the selected row just below the frosted edge, not behind its title.
 void scrollToContent(View target){
  if(wheelBody||target==null)return;
  Rect location=new Rect(0,0,target.getWidth(),target.getHeight());
  scroll.offsetDescendantRectToMyCoords(target,location);
  scroll.scrollTo(0,SheetGeometry.focusBelowHeader(location.top,safeScroll.bandHeight()));
 }
 void applyGeometry(Host h){
  int l=h.safeLeft(),r=h.safeRight(),target=h.panelWidth();
  int rightSafe=h.owner.landscape()&&target<h.owner.viewportWidth()-r?0:r;
  int contentWidth=Math.max(1,target-l-rightSafe),inner=Math.min(contentWidth,owner.dp(560));
  int innerDp=Math.round(inner/owner.getResources().getDisplayMetrics().density);
  int gutter=owner.dp(threeActions?CapsuleGeometry.threeActionGutter(innerDp):SheetGeometry.contentGutter(innerDp));
  int center=Math.max(0,contentWidth-inner)/2,padLeft=l+gutter+center,padRight=rightSafe+gutter+center;
  int padBottom=owner.dp(SheetGeometry.FOOTER_BOTTOM)+h.contentBottomInset();
  if(panel.getPaddingLeft()!=padLeft||panel.getPaddingRight()!=padRight||panel.getPaddingBottom()!=padBottom)
   panel.setPadding(padLeft,panel.getPaddingTop(),padRight,padBottom);
  if(safeScroll!=null){
   LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)safeScroll.getLayoutParams();
   if(lp.leftMargin!=-padLeft||lp.rightMargin!=-padRight){
    lp.leftMargin=-padLeft;lp.rightMargin=-padRight;safeScroll.setLayoutParams(lp);safeScroll.gutters(padLeft,padRight);
   }
  }
  int available=h.platformAvailable();if(lastAvailable!=available){lastAvailable=available;panel.requestLayout();}
 }
 // Move the whole scrolled column, or the wheel and its separate title, with
 // the same changing contour. Only the
 // footer/error remain at the natural page bottom. Crop the body before
 // the footer rather than letting tall content obscure its actions.
 void morphContent(float height){
  float shift=SheetGeometry.contentTopOffset(panel.getMeasuredHeight(),height);
  if(wheelBody)headingView.setTranslationY(shift);
  bodyView.setTranslationY(shift);
  int end=error.getVisibility()==View.VISIBLE?error.getTop()-owner.dp(10):footer.getTop()-owner.dp(wheelBody?10:20)+(wheelBody?0:scrollExtension);
  int visible=SheetGeometry.visibleBody(bodyView.getHeight(),bodyView.getTop(),end,shift);
  if(visible==bodyView.getHeight())bodyView.setClipBounds(null);
  else{bodyClip.set(0,0,bodyView.getWidth(),visible);bodyView.setClipBounds(bodyClip);}
 }
 void resetMorphContent(){if(wheelBody)headingView.setTranslationY(0);bodyView.setTranslationY(0);bodyView.setClipBounds(null);}
 // The single native bounded Window. All nested pages are logical
 // DialogInterface objects; only first/last page use vertical Window animations.
 static final class Host extends Dialog{
  final Main owner;final Deck deck;final SheetGeometry.Stack<AppSheet> stack=new SheetGeometry.Stack<>();
  int insetLeft,insetTop,insetRight,insetBottom,imeBottom,lastWidth=-1,lastAvailable=-1,lastIme=-1;
  boolean insetsReady,imeVisible,accepting=true,navPosted,deferredReflow,imeAnimating;
  WindowInsets deferredImeInsets;
  final Runnable navigate=this::navigateNow;
  Host(Main c){
   super(c,c.night?R.style.ClassBellSheetDark:R.style.ClassBellSheetLight);owner=c;requestWindowFeature(Window.FEATURE_NO_TITLE);
   deck=new Deck(c,this);setContentView(deck,new ViewGroup.LayoutParams(-1,-1));setCanceledOnTouchOutside(true);
   Window w=getWindow();if(w!=null){
    w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);w.setDimAmount(.48f);
    w.setGravity(Gravity.BOTTOM|Gravity.LEFT);w.setSoftInputMode((manualIme()?WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING:WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
    w.setWindowAnimations(ValueAnimator.areAnimatorsEnabled()?R.style.ClassBellSheetAnimation:0);edgeBars(w);
   }
   deck.setOnApplyWindowInsetsListener((v,i)->{readInsets(i);return i;});
   if(Build.VERSION.SDK_INT>=30)ImeMotion.install(this);
  }
  void push(AppSheet page){
   if(!accepting)return;
   page.host=this;page.showing=true;stack.push(page);owner.openSheets.add(page);page.applyGeometry(this);
   if(!isShowing()){
    deck.initial(page,stack.depth());reflow();super.show();reflow();deck.requestApplyInsets();
    deck.post(()->{Window w=getWindow();if(!isShowing()||w==null||Build.VERSION.SDK_INT<30)return;WindowInsetsController bars=w.getInsetsController();if(bars!=null)bars.setSystemBarsAppearance(owner.night?0:WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);});
   }else queueNavigation();
  }
  void popThrough(AppSheet page,boolean canceled){
   if(!accepting)return;List<AppSheet> removed=stack.removeThrough(page);
   if(removed.isEmpty())return;
   for(AppSheet p:removed)p.logicallyClosed(canceled&&p==page);
   if(stack.top()==null){accepting=false;deck.removeCallbacks(navigate);navPosted=false;deck.freezeForClose();super.dismiss();}
   else queueNavigation();
  }
  @Override public void cancel(){AppSheet p=stack.top();if(p!=null)p.cancel();else super.cancel();}
  @Override public void onBackPressed(){AppSheet p=stack.top();if(p!=null)p.cancel();else super.onBackPressed();}
  void queueNavigation(){if(!navPosted){navPosted=true;deck.post(navigate);}}
  void navigateNow(){
   navPosted=false;if(!accepting||stack.top()==null)return;
   AppSheet next=stack.top();
   // Re-entrant close/push in the same dispatch is coalesced before any drawing.
   deck.finishNow();if(deck.current==next)return;
   View focused=deck.findFocus();
   if(focused instanceof EditText){InputMethodManager ime=(InputMethodManager)owner.getSystemService(Context.INPUT_METHOD_SERVICE);if(ime!=null)ime.hideSoftInputFromWindow(focused.getWindowToken(),0);focused.clearFocus();}
   next.applyGeometry(this);deck.transition(next,stack.depth(),ValueAnimator.areAnimatorsEnabled());
  }
  void edgeBars(Window w){
   w.setStatusBarColor(Color.TRANSPARENT);w.setNavigationBarColor(Color.TRANSPARENT);
   if(Build.VERSION.SDK_INT>=29){w.setStatusBarContrastEnforced(false);w.setNavigationBarContrastEnforced(false);}
   if(Build.VERSION.SDK_INT>=30){
    w.setDecorFitsSystemWindows(false);WindowManager.LayoutParams lp=w.getAttributes();lp.setFitInsetsTypes(0);lp.setFitInsetsIgnoringVisibility(false);w.setAttributes(lp);
    WindowInsetsController controller=w.getInsetsController();
    if(controller!=null){int mask=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;controller.setSystemBarsAppearance(owner.night?0:mask,mask);}
   }else{w.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN);w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|(owner.night?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR));}
  }
  void readInsets(WindowInsets i){
   if(imeAnimating){deferredImeInsets=i;return;}
   int l=i.getSystemWindowInsetLeft(),t=i.getSystemWindowInsetTop(),r=i.getSystemWindowInsetRight(),b=i.getStableInsetBottom(),ime=0;boolean visible=false;
   if(Build.VERSION.SDK_INT>=30){
    android.graphics.Insets bars=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
    l=bars.left;t=bars.top;r=bars.right;b=Math.max(bars.bottom,i.getInsets(WindowInsets.Type.mandatorySystemGestures()).bottom);
    visible=i.isVisible(WindowInsets.Type.ime());
    if(visible){
     // The local inset can be clipped to the small dialog height. Read the
     // full keyboard inset before sizing the panel, even if it was fully hidden.
     ime=i.getInsets(WindowInsets.Type.ime()).bottom;
     Window w=getWindow();
     if(w!=null)ime=Math.max(ime,w.getWindowManager().getCurrentWindowMetrics()
         .getWindowInsets().getInsets(WindowInsets.Type.ime()).bottom);
    }
   }else{
    if(Build.VERSION.SDK_INT>=28&&i.getDisplayCutout()!=null){DisplayCutout c=i.getDisplayCutout();l=Math.max(l,c.getSafeInsetLeft());t=Math.max(t,c.getSafeInsetTop());r=Math.max(r,c.getSafeInsetRight());b=Math.max(b,c.getSafeInsetBottom());}
    if(Build.VERSION.SDK_INT>=29)b=Math.max(b,i.getMandatorySystemGestureInsets().bottom);
    if(i.getSystemWindowInsetBottom()>b+owner.dp(40)){visible=true;ime=i.getSystemWindowInsetBottom();}
   }
   if(!insetsReady||l!=insetLeft||t!=insetTop||r!=insetRight||b!=insetBottom||ime!=imeBottom||visible!=imeVisible){
    insetsReady=true;insetLeft=l;insetTop=t;insetRight=r;insetBottom=b;imeBottom=ime;imeVisible=visible;if(manualIme())deck.setImeLift(imeLift(ime));reflow();

   }
  }
  // Android 11+ owns the keyboard timeline, not the sheet's native Window bounds.
  // The native window reserves the safe area; only the visible card travels.
  boolean manualIme(){return Build.VERSION.SDK_INT>=30;}
  int imeLift(int keyboard){return Math.max(0,keyboard-safeBottom());}
  static final class ImeMotion {
   static void install(Host h){
    h.deck.setWindowInsetsAnimationCallback(new WindowInsetsAnimation.Callback(WindowInsetsAnimation.Callback.DISPATCH_MODE_CONTINUE_ON_SUBTREE){
     final java.util.Set<WindowInsetsAnimation> active=new java.util.HashSet<>();
     boolean ime(WindowInsetsAnimation a){return (a.getTypeMask()&WindowInsets.Type.ime())!=0;}
     @Override public void onPrepare(WindowInsetsAnimation a){if(ime(a)&&ValueAnimator.areAnimatorsEnabled()){active.add(a);h.imeAnimating=true;h.deferredImeInsets=null;}}
     @Override public WindowInsets onProgress(WindowInsets insets,java.util.List<WindowInsetsAnimation> running){if(h.imeAnimating){h.deferredImeInsets=insets;h.deck.setImeLift(h.imeLift(insets.getInsets(WindowInsets.Type.ime()).bottom));}return insets;}
     @Override public void onEnd(WindowInsetsAnimation a){if(!active.remove(a)||!active.isEmpty())return;h.imeAnimating=false;WindowInsets end=h.deck.getRootWindowInsets();if(end==null)end=h.deferredImeInsets;h.deferredImeInsets=null;if(h.accepting&&end!=null){h.readInsets(end);h.deck.setImeLift(h.imeLift(h.imeBottom));}}
    });
   }
  }
  int safeLeft(){return Math.max(owner.safeLeft,insetsReady?insetLeft:0);}
  int safeRight(){return Math.max(owner.safeRight,insetsReady?insetRight:0);}
  int safeTop(){return Math.max(owner.safeTop,insetsReady?insetTop:0)+owner.dp(7);}
  int safeBottom(){return Math.max(owner.safeBottom,insetsReady?insetBottom:0);}
  int contentBottomInset(){
   // A hardware keyboard can report visible IME with an empty frame. A window
   // fitted above a real keyboard also gets zero local IME, but no nav overlap.
   return manualIme()?safeBottom():imeVisible?SheetGeometry.bottomContentInset(insetBottom,imeBottom):safeBottom();
  }
  int platformAvailable(){return Math.max(1,owner.viewportHeight()-safeTop()-(manualIme()?imeLift(imeBottom)+contentBottomInset():Math.max(imeBottom,contentBottomInset())));}
  int maxWindowHeight(){return platformAvailable()+contentBottomInset();}
  int panelWidth(){int width=owner.viewportWidth(),pane=owner.landscape()?owner.dp(owner.landscapeLayout().pane):width;return SheetGeometry.panelWidth(width,safeLeft(),pane,owner.landscape());}
  // Reserve the maximum ordinary sheet envelope once, not its current
  // page height. The old WRAP_CONTENT host changed its native Surface
  // bounds at both endpoints; Android could present a newly measured
  // buffer at the old window origin for a frame. Never resize for a page.
  int windowEnvelope(){
   if(manualIme())return Math.max(1,owner.viewportHeight()-safeTop());
   int body=Math.max(owner.dp(SheetGeometry.WHEEL_MAX),Math.round(owner.getResources().getDisplayMetrics().heightPixels*.56f));
   int chrome=owner.dp(160+Math.round(64*owner.getResources().getConfiguration().fontScale));
   return SheetGeometry.windowEnvelope(maxWindowHeight(),body,chrome,contentBottomInset(),owner.landscape());
  }
  void reflow(){
   int width=panelWidth(),available=platformAvailable(),targetWidth=owner.landscape()?width:ViewGroup.LayoutParams.MATCH_PARENT;
   int targetHeight=windowEnvelope();
   boolean frameChanged=lastWidth!=width||(!manualIme()&&lastIme!=imeBottom);
   // Insets can be redispatched between unrelated Window transactions.
   // Do not prematurely finish a page slide on a harmless reflow.
   if(deck.to!=null&&!frameChanged&&lastAvailable!=available){deferredReflow=true;return;}
   deferredReflow=false;if(frameChanged)deck.finishNow();
   lastWidth=width;lastAvailable=available;lastIme=imeBottom;
   Window w=getWindow();if(w!=null){WindowManager.LayoutParams lp=w.getAttributes();if(lp.width!=targetWidth||lp.height!=targetHeight)w.setLayout(targetWidth,targetHeight);}
   for(AppSheet p:stack.pages())p.applyGeometry(this);
  }
  void settleGeometry(){if(deferredReflow&&accepting)deck.post(this::reflow);}
  @Override protected void onStop(){
   accepting=false;deck.removeCallbacks(navigate);navPosted=false;
   for(AppSheet p:stack.clear())p.logicallyClosed(false);
   deck.dispose();super.onStop();
  }
 }
 // One fixed native envelope throughout page navigation; only its
 // drawn contour changes. Original Views keep natural heights, bodies
 // follow the top while footers stay anchored. No per-frame layouts or
 // extra surfaces/bitmap capture. Hidden pages detach.
 static final class Deck extends FrameLayout{
  final Host host;final Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG);final Path shape=new Path();final RectF bounds=new RectF();final float[] radii=new float[8];
  AppSheet current,to;int currentDepth,toDepth,fromHeight,toHeight,direction=1;float progress;
  int imeLift;ValueAnimator anim;boolean waitingLayout,gapTouch;final Runnable begin=this::startMotion;
  Deck(Main c,Host host){
   super(c);this.host=host;float r=c.dp(28);float[] top={r,r,r,r,0,0,0,0};System.arraycopy(top,0,radii,0,8);
   setClipChildren(false);setClipToPadding(false);setWillNotDraw(false);
  }
  void attach(AppSheet p){
   if(p.panel.getParent()==this)return;
   if(p.panel.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)p.panel.getParent()).removeView(p.panel);
   addView(p.panel,new FrameLayout.LayoutParams(-1,-2));
  }
  void reset(AppSheet p){p.resetMorphContent();p.panel.setTranslationX(0);p.panel.setTranslationY(0);p.panel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);}
  void initial(AppSheet p,int depth){current=p;currentDepth=depth;attach(p);reset(p);p.panel.requestFocus();requestLayout();}
  int natural(AppSheet p,int w,int cap){
   int widthSpec=MeasureSpec.makeMeasureSpec(Math.max(1,w),MeasureSpec.EXACTLY);
   p.panel.measure(widthSpec,MeasureSpec.makeMeasureSpec(Math.max(1,cap),MeasureSpec.AT_MOST));
   int floor=SheetGeometry.sheetMin(host.owner.viewportHeight(),cap,host.owner.landscape());
   if(p.panel.getMeasuredHeight()<floor)p.panel.measure(widthSpec,MeasureSpec.makeMeasureSpec(floor,MeasureSpec.EXACTLY));
   return Math.max(1,p.panel.getMeasuredHeight());
  }
  void freezeWheels(View view){
   if(view instanceof WheelPicker)((WheelPicker)view).freezeForPageTransition();
   else if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++)freezeWheels(group.getChildAt(i));}
  }
  void transition(AppSheet next,int depth,boolean animate){
   if(current==null){initial(next,depth);return;}
   if(current==next)return;freezeWheels(current.panel);
   if(!animate||getWidth()<=0||getHeight()<=0){removeView(current.panel);initial(next,depth);return;}
   int w=getWidth(),cap=Math.min(getHeight(),host.maxWindowHeight());
   fromHeight=Math.max(1,current.panel.getHeight());toHeight=natural(next,w,cap);
   direction=depth>currentDepth?1:-1;to=next;toDepth=depth;progress=0;waitingLayout=true;
   current.panel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
   attach(next);next.panel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
   applyMotion();requestLayout();
  }
  void startMotion(){
   if(to==null||!waitingLayout)return;waitingLayout=false;
   if(!ValueAnimator.areAnimatorsEnabled()){finishNow();return;}
   ValueAnimator a=ValueAnimator.ofFloat(0,1);anim=a;a.setDuration(SheetGeometry.STACK_MS);a.setInterpolator(new AccelerateDecelerateInterpolator());
   a.addUpdateListener(v->{if(anim!=a)return;progress=(float)v.getAnimatedValue();applyMotion();});
   a.addListener(new AnimatorListenerAdapter(){@Override public void onAnimationEnd(Animator animation){if(anim==a)finishNow();}});a.start();
  }
  void setImeLift(int pixels){int next=Math.max(0,pixels);if(next!=imeLift){imeLift=next;applyMotion();}}
  int contentBottom(){return Math.max(1,getHeight()-imeLift);}
  float contourHeight(){
   return Math.min(contentBottom(),to==null?(current==null?0:current.panel.getMeasuredHeight()):SheetGeometry.transitionHeight(fromHeight,toHeight,progress));
  }
  void applyMotion(){
   if(current==null)return;
   if(to==null){
    if(contourHeight()<current.panel.getMeasuredHeight())current.morphContent(contourHeight());else current.resetMorphContent();
    current.panel.setTranslationX(0);current.panel.setTranslationY(SheetGeometry.bottomAnchor(contentBottom(),current.panel.getMeasuredHeight()));
    current.panel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);invalidate();return;
   }
   float height=contourHeight();
   current.panel.setTranslationX(SheetGeometry.outgoingX(getWidth(),direction,progress));
   current.panel.setTranslationY(SheetGeometry.bottomAnchor(contentBottom(),current.panel.getMeasuredHeight()));
   current.morphContent(height);
   to.panel.setTranslationX(SheetGeometry.incomingX(getWidth(),direction,progress));
   to.panel.setTranslationY(SheetGeometry.bottomAnchor(contentBottom(),to.panel.getMeasuredHeight()));
   to.morphContent(height);
   invalidate();
  }
  void freezeForClose(){
   waitingLayout=false;removeCallbacks(begin);ValueAnimator previous=anim;anim=null;if(previous!=null)previous.cancel();
  }
  void finishNow(){
   if(to==null)return;freezeForClose();current.resetMorphContent();removeView(current.panel);current=to;currentDepth=toDepth;to=null;progress=0;applyMotion();current.panel.requestFocus();requestLayout();invalidate();host.settleGeometry();
  }
  void dispose(){freezeForClose();removeAllViews();to=current=null;}
  @Override protected void onMeasure(int ws,int hs){
   int w=MeasureSpec.getMode(ws)==MeasureSpec.UNSPECIFIED?host.panelWidth():MeasureSpec.getSize(ws);
   int cap=SheetGeometry.sheetMax(host.owner.viewportHeight(),host.maxWindowHeight(),host.owner.landscape());if(MeasureSpec.getMode(hs)!=MeasureSpec.UNSPECIFIED)cap=Math.min(cap,MeasureSpec.getSize(hs));
   int height=Math.max(1,cap);
   if(current!=null){
    if(to==null)natural(current,w,cap);
    else if(waitingLayout){
     // Both endpoints are measured under the one actual envelope before
     // starting; a stale old WRAP_CONTENT measure can no longer leak in.
     fromHeight=natural(current,w,cap);toHeight=natural(to,w,cap);
    }else{
     current.panel.measure(MeasureSpec.makeMeasureSpec(w,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(Math.min(cap,fromHeight),MeasureSpec.EXACTLY));
     to.panel.measure(MeasureSpec.makeMeasureSpec(w,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(Math.min(cap,toHeight),MeasureSpec.EXACTLY));
    }
   }
   setMeasuredDimension(resolveSize(w,ws),resolveSize(height,hs));
  }
  @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
   int w=r-l;if(current!=null)current.panel.layout(0,0,w,current.panel.getMeasuredHeight());
   if(to!=null)to.panel.layout(0,0,w,to.panel.getMeasuredHeight());
   applyMotion();if(waitingLayout){removeCallbacks(begin);post(begin);}
  }
  void clipShape(){
   float height=contourHeight();
   // Background and child clip share the same contour, including fractional slide heights.
   if(!shape.isEmpty()&&bounds.top==contentBottom()-height&&bounds.right==getWidth()&&bounds.bottom==getHeight())return;
   bounds.set(0,contentBottom()-height,getWidth(),getHeight());shape.rewind();shape.addRoundRect(bounds,radii,Path.Direction.CW);
  }
  @Override protected void onDraw(Canvas c){super.onDraw(c);clipShape();fill.setColor(host.owner.cardColor);c.drawPath(shape,fill);}
  @Override protected void dispatchDraw(Canvas c){clipShape();int save=c.save();c.clipPath(shape);c.clipRect(0,0,getWidth(),contentBottom());super.dispatchDraw(c);c.restoreToCount(save);}
  // The dimmed transparent portion belongs to the native Window now.
  // Keep exactly the old outside-tap cancellation, never expose it as
  // a selectable/accessibility child or forward it into the activity.
  boolean inGap(MotionEvent e){return e.getY()<contentBottom()-contourHeight();}
  @Override public boolean onInterceptTouchEvent(MotionEvent e){
   if(host.navPosted||to!=null)return true;
   if(e.getActionMasked()==MotionEvent.ACTION_DOWN)gapTouch=inGap(e);
   return gapTouch||super.onInterceptTouchEvent(e);
  }
  @Override public boolean onTouchEvent(MotionEvent e){
   if(host.navPosted||to!=null){gapTouch=false;return true;}
   if(gapTouch){
    int action=e.getActionMasked();
    if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
     boolean cancel=action==MotionEvent.ACTION_UP&&inGap(e);gapTouch=false;if(cancel)host.cancel();
    }
    return true;
   }
   return super.onTouchEvent(e);
  }
 }
}
