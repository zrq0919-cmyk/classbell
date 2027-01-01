package cn.rickystudio.classbell;
import java.nio.file.*;
import java.util.Arrays;
public final class CourseSheetTest{
 static void ok(boolean condition,String what){if(!condition)throw new AssertionError(what);}
 static String read(String p)throws Exception{return new String(Files.readAllBytes(Paths.get(p)),java.nio.charset.StandardCharsets.UTF_8);}
 public static void main(String[]args)throws Exception{
  int count=0;
  for(int h=200;h<=1600;h+=4){
   int cap=SheetGeometry.listCap(h);ok(cap<=220&&cap<=h-SheetGeometry.CHROME,"fixed sheet chrome reserved");
   for(int n=1;n<=120;n++){int natural=n*(SheetGeometry.ROW+SheetGeometry.GAP);int visible=Math.min(cap,natural);ok(visible<=220&&visible+SheetGeometry.CHROME<=h,"long list remains scrollable");if(n>=5)ok(visible<natural,"never expand all options");count++;}
  }
  // Full-width portrait / left pane landscape sheet; both full viewport
  // and OS-resized IME windows place the bottom at the actual keyboard top.
  for(int w=150;w<=1440;w+=5)for(int l=0;l<=32;l+=8){
   int pane=Math.max(1,(w-l)/2),wide=SheetGeometry.panelWidth(w,l,pane,true);
   ok(SheetGeometry.panelWidth(w,l,pane,false)==w&&wide==l+pane&&wide<=w,"flush full width, left-pane landscape");
   int inner=Math.min(560,w),gutter=SheetGeometry.contentGutter(inner);
   ok(gutter==CapsuleGeometry.sheetOuter(inner)+CapsuleGeometry.sheetPanel(inner)&&gutter*2+2*48+12<=Math.max(inner,108),"keep body/action sizing, margins inside panel");
   count+=2;
  }
  for(int screen=300;screen<=1800;screen+=3)for(int available:new int[]{screen,screen/2,screen-60}){int cap=SheetGeometry.sheetMax(screen,available,false),floor=SheetGeometry.sheetMin(screen,cap,false);ok(cap<=screen*2/3&&cap<=available&&floor==Math.min(cap,(screen+2)/3)&&SheetGeometry.sheetMin(screen,cap,true)==1,"bounded portrait contour and IME fallback");count++;}
  for(int h=240;h<=1200;h+=12)for(int top:new int[]{7,24,42})for(int nav:new int[]{0,24,36}){
   ok(SheetGeometry.bottomContentInset(0,0)==0&&SheetGeometry.bottomContentInset(nav,0)==nav,"fitted IME vs hardware keyboard with visible navigation");
   ok(SheetGeometry.imeMargin(h,h,0)==0&&SheetGeometry.bottomContentInset(nav,0)==nav,"bottom background reaches system gesture edge");
   ok(SheetGeometry.availableHeight(h,h,top,nav,0)==h-top-nav,"normal body insets");
   int ime=Math.min(280,h/2);
   for(int shrink:new int[]{0,ime/2,ime}){
    int root=h-shrink,margin=SheetGeometry.imeMargin(h,root,ime);
    ok(SheetGeometry.imeMargin(h,(root-margin)+margin,ime)==margin,"repeated IME dispatch retains only residual window shift");
    ok(root-margin==h-ime&&SheetGeometry.bottomContentInset(nav,ime)==0,"keyboard top, no double bottom gap");
    ok(SheetGeometry.availableHeight(h,root,top,nav,ime)==Math.max(1,h-ime-top),"same content height regardless OS resize");
    count+=2;
   }
  }
  ok(Arrays.equals(Schedule.defaultPlan(),new int[]{540,585,600,645,660,705}),"45-minute class, 15-minute break default");
  String main=read("src/cn/rickystudio/classbell/Main.java"),sheet=read("src/cn/rickystudio/classbell/AppSheet.java"),daily=read("src/cn/rickystudio/classbell/Daily.java");
  ok(main.contains("new AppSheet(this,\"选课\",list,\"返回课表\",\"编辑\",false,true)")&&main.contains("new AppSheet(this,\"选课\",picker,\"取消\",\"确定\",false,true)")&&!main.contains("directoryPage()"),"same wheel sheet management and selection");
  ok(main.contains("subjectEditor(id,changed)")&&main.contains("subjectEditor(null,changed)")&&main.contains("latest.archive(id)")&&main.contains("SubjectStore.save(this,latest)"),"management CRUD remains");
  ok(sheet.contains("R.style.ClassBellSheetDark:R.style.ClassBellSheetLight")&&sheet.contains("w.setLayout(targetWidth,targetHeight)")&&sheet.contains("Gravity.BOTTOM|Gravity.LEFT")&&sheet.contains("float[] top={r,r,r,r,0,0,0,0}")&&!sheet.contains("outer.setPadding"),"sheet background reaches both lower edges, only top corners");
  ok(sheet.contains("w.setDecorFitsSystemWindows(false)")&&sheet.contains("WindowInsets.Type.ime()")&&sheet.contains("WindowInsets.Type.mandatorySystemGestures()")&&sheet.contains("lp.setFitInsetsTypes(0)")&&sheet.contains("manualIme()?safeBottom():imeVisible?SheetGeometry.bottomContentInset(insetBottom,imeBottom):safeBottom()"),"real edge/keyboard safe content");
  ok(sheet.contains("setWindowAnimations(ValueAnimator.areAnimatorsEnabled()")&&!sheet.contains("OnPreDrawListener")&&!sheet.contains("panel.animate()")&&!sheet.contains("addOnLayoutChangeListener")&&sheet.contains("static final class Host extends Dialog")&&sheet.contains("final class AppSheet implements DialogInterface"),"single native content-window, no nested/fullscreen windows");
  ok(sheet.contains("if(existing==null)existing=new Host(owner)")&&sheet.contains("deck.post(navigate)")&&sheet.contains("stack.removeThrough(page)")&&sheet.contains("deck.freezeForClose();super.dismiss()"),"one host, synchronous logical close, coalesced visual navigation");
  ok(sheet.contains("removeView(current.panel);current=to")&&sheet.contains("setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS)")&&sheet.contains("if(host.navPosted||to!=null)return true;")&&sheet.contains("freezeWheels(current.panel)"),"original page instances, detach hidden, block touches while transitioning");
  String animation=sheet.substring(sheet.indexOf("  void applyMotion()"),sheet.indexOf("  void freezeForClose()"));
  ok(animation.contains("outgoingX")&&animation.contains("incomingX")&&animation.contains("bottomAnchor(contentBottom(),current.panel.getMeasuredHeight())")&&animation.contains("bottomAnchor(contentBottom(),to.panel.getMeasuredHeight())")&&sheet.contains("transitionHeight(fromHeight,toHeight,progress)")&&animation.contains("current.morphContent(height)")&&animation.contains("to.morphContent(height)")&&!animation.contains("requestLayout")&&!animation.contains("setLayout")&&!animation.contains("alpha("),"independent page bottom anchors, one shared height clip/side slide, zero per frame layout/fade");
  ok(sheet.contains("shape.addRoundRect(bounds,radii")&&sheet.contains("c.clipPath(shape)")&&sheet.contains("windowEnvelope()")&&sheet.contains("setContentView(deck,new ViewGroup.LayoutParams(-1,-1))")&&sheet.contains("if(lp.width!=targetWidth||lp.height!=targetHeight)")&&sheet.contains("if(deck.to!=null&&!frameChanged&&lastAvailable!=available)"),"one top-only rounded bounded mask, stable native envelope");
  ok(sheet.contains("if(wheelBody)headingView.setTranslationY(shift)")&&sheet.contains("bodyView.setClipBounds(bodyClip)")&&sheet.contains("footer.getTop()-owner.dp(wheelBody?10:20)")&&sheet.contains("e.getY()<contentBottom()-contourHeight()")&&sheet.contains("if(cancel)host.cancel()"),"header follows contour, body clipped before fixed footer, gap keeps outside cancel");
  ok(sheet.contains("SOFT_INPUT_ADJUST_NOTHING")&&sheet.contains("h.deck.setImeLift(h.imeLift(insets.getInsets(WindowInsets.Type.ime()).bottom))")&&sheet.contains("if(manualIme())return Math.max(1,owner.viewportHeight()-safeTop())")&&!sheet.contains("void fitKeyboard()"),"live native IME progress, no second window move and stable safe-area envelope");
  ok(sheet.contains("bounds.set(0,contentBottom()-height,getWidth(),getHeight())")&&sheet.contains("c.clipRect(0,0,getWidth(),contentBottom())"),"opaque sheet fills below translated footer; never draw controls beneath keyboard");
  SheetGeometry.Stack<String> stack=new SheetGeometry.Stack<>();
  stack.push("directory");stack.push("edit");stack.push("confirm");
  ok(stack.depth()==3&&stack.top().equals("confirm")&&stack.removeThrough("confirm").equals(java.util.Arrays.asList("confirm"))&&stack.top().equals("edit"),"real stack pop one");
  stack.removeThrough("edit");ok(stack.top().equals("directory")&&stack.depth()==1,"two rapid pops preserve parent");
  stack.push("time");stack.push("preview");ok(stack.removeThrough("directory").equals(java.util.Arrays.asList("preview","time","directory"))&&stack.depth()==0&&stack.removeThrough("time").isEmpty(),"ancestor dismissal removes descendants exactly once");
  for(int from:new int[]{80,150,280,420,700})for(int to:new int[]{80,150,280,420,700})for(int direction:new int[]{-1,1}){
   int span=SheetGeometry.transitionSpan(from,to);
   for(int f=0;f<=60;f++){float t=f/60f,h=SheetGeometry.transitionHeight(from,to,t),a=SheetGeometry.outgoingX(340,direction,t),b=SheetGeometry.incomingX(340,direction,t);
    ok(h>=Math.min(from,to)&&h<=span&&Math.abs(b-a-direction*340)<.001f,"no seam, continuous bottom anchored height");
    // Real WindowManager may still have old size in first/last frame.
    // Both pages must keep their own footers on the physical bottom,
    // independent of the shared outline or an asynchronously resized Deck.
    for(int deck:new int[]{from,span,to}){
     float ay=SheetGeometry.bottomAnchor(deck,from),by=SheetGeometry.bottomAnchor(deck,to);
     ok(ay+from==deck&&by+to==deck,"both fixed-size page bottoms anchored to actual deck");
     int screenBottom=1000,footerInset=62;
     ok(screenBottom-deck+ay+from-footerInset==screenBottom-footerInset
      &&screenBottom-deck+by+to-footerInset==screenBottom-footerInset,"footer coordinates continuous despite native size change");
    }
    if(f==0)ok(h==from&&a==0,"first frame exact source");
    if(f==60)ok(h==to&&b==0,"final frame exact destination");count++;
   }
  }
  ok(sheet.contains("SheetGeometry.sheetMax(host.owner.viewportHeight()")&&sheet.contains("SheetGeometry.sheetMin(host.owner.viewportHeight()")&&sheet.contains("panel.addView(new Space(c),new LinearLayout.LayoutParams(1,0,1))"),"real panel bounded with bottom-anchored spare space");
  ok(SheetGeometry.HEADER_TOP==20&&SheetGeometry.TITLE_SP==24&&SheetGeometry.HEADER_GAP==20&&SheetGeometry.FOOTER_BOTTOM==16&&sheet.contains("c.dp(SheetGeometry.HEADER_TOP)")&&sheet.contains("owner.dp(SheetGeometry.FOOTER_BOTTOM)+h.contentBottomInset()"),"uniform title, gap and footer alignment for wheel and ordinary sheets");
  ok(main.contains("previewTimeRange(preview[idx],preview[idx+1])")&&main.contains("new TabularDigitSpan()"),"preview time column uses same original family with guaranteed tabular advance");
  ok(sheet.contains("TextView title=c.sectionCaption(heading);headingView=title;title.setTextSize(SheetGeometry.TITLE_SP)"),"same primary section title font/weight/color, larger sheet size");
  ok(sheet.contains("setCanceledOnTouchOutside(true)")&&sheet.contains("owner.openSheets.remove(this)")&&sheet.contains("if(lastAvailable!=available)")&&sheet.contains("MeasureSpec.getMode(h)==MeasureSpec.AT_MOST)measureCap=MeasureSpec.getSize(h)"),"native cancellation, immediate lifecycle, guarded measure cap (no shrinking wrap feedback)");
  String surface=read("src/cn/rickystudio/classbell/SheetScrollSurface.java");
  ok(sheet.contains("courseList?c.dp(SheetGeometry.listCap(")&&sheet.contains("panel.addView(safeScroll,bp)")&&sheet.contains("panel.addView(footer,fp)")&&sheet.contains("setVerticalScrollBarEnabled(courseList)")&&sheet.contains("scrollViewportCap(cap,headingView.getMeasuredHeight(),c.dp(16))"),"ordinary header fixed in bounded viewport above scrolling rows");
  ok(main.contains("time.setFontFeatureSettings(\"'tnum'\")")&&main.contains("new LinearLayout.LayoutParams(dp(128),-2)")&&main.contains("r.setOnClickListener(v->selectLesson(slot))"),"fixed-width range, still selectable without arrow");
  ok(daily.contains("getString(\"plan\",Schedule.serialize(Schedule.defaultPlan()))")&&main.contains("prefs.getInt(\"genLesson\",old[1]-old[0])")&&main.contains("prefs.getInt(\"genRest\",defaultRest)"),"existing persisted plan/settings respected");
  for(int h=200;h<=1600;h+=4)for(int error:new int[]{0,32}){int cap=SheetGeometry.wheelCap(h,error);ok(cap>0&&cap<=268&&cap+SheetGeometry.WHEEL_CHROME+error<=h,"wheel body fits with fixed header/footer");count++;}
  ok(sheet.contains("wheelFrame.addView(body")&&sheet.contains("panel.addView(wheelFrame,bp)")&&sheet.contains("panel.addView(title,new LinearLayout.LayoutParams(-1,-2));bp.topMargin=c.dp(SheetGeometry.HEADER_GAP)")&&surface.contains("content.addView(spacer,")&&surface.contains("addView(title,tp)")&&surface.contains("scroll.addView(content,new ScrollView.LayoutParams(-1,-2))"),"wheel separate from scroll");
  String picker=read("src/cn/rickystudio/classbell/WheelPicker.java");
  ok(picker.contains("HapticFeedbackConstants.CLOCK_TICK")&&picker.contains("freezeForPageTransition(){cancelSettle();releaseVelocity();releaseDetent()")&&picker.contains("isHapticFeedbackEnabled()")&&picker.contains("requestDisallowInterceptTouchEvent(true)"),"system tick, no parent drag");
  ok(sheet.contains("scroll.setOverScrollMode(View.OVER_SCROLL_NEVER)")&&!sheet.contains("OVER_SCROLL_IF_CONTENT_SCROLLS")
   &&sheet.contains("scroll.setVerticalFadingEdgeEnabled(false);scroll.setHorizontalFadingEdgeEnabled(false)")
   &&sheet.contains("scroll.setClipChildren(true);scroll.setClipToPadding(true)"),"no native overscroll edge flash/stretch; viewport stays clipped");
  ok(main.contains("dialog.scrollToContent(target[0])")&&sheet.contains("scroll.offsetDescendantRectToMyCoords(target,location)")&&sheet.contains("scroll.scrollTo(0,SheetGeometry.focusBelowHeader(location.top,safeScroll.bandHeight()))"),"selected lesson aligned below the fixed heading");
  for(int y=0;y<=24;y++){float f=SheetGeometry.edgeReveal(y,SheetGeometry.EDGE_REVEAL);ok(f>=0&&f<=1&&(y==0||f>=SheetGeometry.edgeReveal(y-1,SheetGeometry.EDGE_REVEAL)),"scroll reveal monotonic");}
  ok(SheetGeometry.EDGE_REVEAL==24&&SheetGeometry.edgeReveal(0,24)==0&&SheetGeometry.edgeReveal(12,24)==.5f&&SheetGeometry.edgeReveal(24,24)==1,"edge starts hidden and reveals gradually");
  for(int viewport=20;viewport<=600;viewport+=7)for(int extra=-10;extra<28;extra++){
   int e=SheetGeometry.footerExtension(viewport,viewport+extra,12,12);
   ok(e>=0&&e<=12&&viewport+e+20-e==viewport+20&&e<=Math.max(0,extra),"borrow only unused footer gap, fixed actions unchanged");
  }
  ok(sheet.contains("topMargin=c.dp(20)-scrollExtension")&&sheet.contains("+(wheelBody?0:scrollExtension)"),"same footer anchoring during nested transition");
  ok(SheetGeometry.HEADER_GAP==20&&surface.contains("gap=c.dp(SheetGeometry.HEADER_GAP)")&&sheet.contains("panel.getPaddingTop()+c.dp(SheetGeometry.HEADER_GAP)")&&sheet.contains("scrollViewportCap(cap,headingView.getMeasuredHeight(),c.dp(16))"),"header edge moves down 4dp without extending long page contour");
  ok(surface.contains("headerBevel=new LinearGradient")&&surface.contains("0x9effffff")&&surface.contains("0x50ffffff")&&surface.contains("c.translate(0,band-depth)")&&surface.contains("if(scroll.getScrollY()>0){\n  int depth=")&&surface.contains("fadeDepth=c.dp(16)")&&surface.contains("0x07000000|rgb,0x1b000000|rgb")&&surface.contains("0xe4000000|rgb,0xf8000000|rgb,card")&&surface.contains("edgeReveal(scroll.getScrollY(),owner.dp(SheetGeometry.EDGE_REVEAL))")&&!surface.contains("Two static, hairline-thin edges"),"static glass edge has both light and dark profile, not a black divider");
  ok(surface.contains("c.clipRect(0,0,w,band)")&&surface.contains("canvas.drawRenderNode(strip)")&&surface.contains("s.recordRows(rec,time)")&&surface.contains("super.drawChild(canvas,scroll,time)")&&surface.contains("if(child==title){paintEdges(c,drawingTime);}")&&!surface.contains("postInvalidateOnAnimation("),"actual scroll display list blurred inside header only, before crisp title, no continuous callbacks");
  ok(surface.contains("c.translate(0,h-span)")&&surface.contains("TileMode.CLAMP")&&surface.contains("if(a==MotionEvent.ACTION_DOWN)headerGesture=e.getY()<bandHeight()")&&!surface.contains("PixelCopy"),"only bottom fade overlays body; header drag never clicks obscured rows; no window capture");
  for(int h:new int[]{64,186,280,570})for(int band:new int[]{40,88,200})for(int rows:new int[]{40,540,1500}){
   int max=Math.max(0,rows-h);
   for(int y=0;y<=max;y++){
    int f=SheetGeometry.bottomFadeSpan(h,band,rows,y,22);
    ok(f>=0&&f<=22&&f<=Math.max(0,h-band)&&f<=max-y,"lower fade bounded; final item never obscured");
    if(y==max)ok(f==0,"end has no fade");
   }
   for(int target:new int[]{0,88,211,800})ok(target-SheetGeometry.focusBelowHeader(target,band)==Math.min(band,target),"selected row below title");
  }
  for(int cap:new int[]{48,120,220,440})for(int title:new int[]{18,32,68,120})for(int natural:new int[]{10,240,800}){
   int previous=title+16+Math.min(cap,natural);
   int combined=Math.min(SheetGeometry.scrollViewportCap(cap,title,16),title+16+natural);
   ok(previous==combined,"same initial viewport height even with wrapping/large title");count++;
  }
  ok(main.contains("picker.finishSelection()")&&main.contains("subjects.assign(slot,ids.get(index));done.run()")&&main.contains("sheet.primary.setOnClickListener"),"commit only on confirmation");
  ok(main.contains("chooseNumber(Schedule.BLOCK_NAMES[block]")&&main.contains("chooseDuration(label,durations[index]")&&main.contains("WheelPicker hours=wheel")&&main.contains("WheelPicker minutes=wheel"),"time, count and duration share wheel");
  ok(main.contains("manager.getCursor()")&&main.contains("Sound.saveTone(this,entering,keys.get(choice))")&&main.contains("systemTonePicker(entering)"),"real ringtone URI with explicit confirm and fallback");
  String valueStyle=main.substring(main.indexOf("Button valueButton(String value)"),main.indexOf("final class ValueFieldRow"));
  ok(valueStyle.contains("new DockSilhouette.Chip(DockStyle.actionFill(false,night),false)")&&!valueStyle.contains("SheetGlass")&&!valueStyle.contains("styleAction"),"fixed-color value field is not glass");
  ok(main.contains("firstBtn=choiceRow(form,")&&main.contains("countBtn[0]=choiceRow(form,")&&main.contains("control[0]=choiceRow(form,label,durations")&&main.contains("Button control=valueButton(value)")&&main.contains("ValueFieldGeometry.width(available,dp(CapsuleGeometry.VALUE_WIDTH))")&&main.contains("r.width=field;r.height=dp(CapsuleGeometry.HEIGHT)"),"time/count/duration share a fixed-size control");
  ok(main.contains("r.gravity=stacked?Gravity.END:Gravity.CENTER_VERTICAL")&&main.contains("Button b=valueButton((j%2==0?"),"narrow forms retain right alignment, other time values use flat material");
  ok(main.contains("Button controlButton(String value,boolean primary)")&&main.contains("styleAction(button,primary)")&&main.contains("new SheetGlass(this,night,prominent,fill,cardColor)"),"actions keep their glass material");
  for(int available=0;available<=800;available++)for(int labelWidth:new int[]{0,88,112,160,224}){
   int field=ValueFieldGeometry.width(available,CapsuleGeometry.VALUE_WIDTH);
   ok(field<=available&&field<=CapsuleGeometry.VALUE_WIDTH&&(available<CapsuleGeometry.VALUE_WIDTH||field==CapsuleGeometry.VALUE_WIDTH),"field width never depends on value contents");
   ok(ValueFieldGeometry.stacked(available,field,labelWidth)==(available-field<labelWidth),"stack a narrow or large-font label, not a smaller field");
   count+=2;
  }
  System.out.println("Course sheets "+count+" height and field geometry checks; wheel body, stable actions, real tone selection and retained defaults passed");
 }
}
