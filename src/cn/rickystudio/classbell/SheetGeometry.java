package cn.rickystudio.classbell;
/** Course sheets show roughly four choices, not an ever-growing panel. All units are dp. */
final class SheetGeometry{
 static int sheetMax(int screen,int available,boolean landscape){return Math.max(1,Math.min(available,landscape?available:Math.max(1,(int)((long)screen*2/3))));}
 static int sheetMin(int screen,int cap,boolean constrained){return constrained?1:Math.max(1,Math.min(cap,(screen+2)/3));}
 static int bottomFadeSpan(int viewport,int band,int content,int scrollY,int maxDepth){
  return Math.max(0,Math.min(maxDepth,Math.min(viewport-band,content-viewport-scrollY)));
 }
 static float edgeReveal(int scrollY,int distance){float t=Math.max(0f,Math.min(1f,scrollY/(float)Math.max(1,distance)));return t*t*(3f-2f*t);}
 static int footerExtension(int viewport,int content,int room,int requested){return Math.max(0,Math.min(requested,Math.min(room,content-viewport)));}
 static int focusBelowHeader(int rowTop,int band){return Math.max(0,rowTop-band);}

 static final int ENTER_MS=220,STACK_MS=240,HEADER_TOP=20,HEADER_GAP=20,TITLE_SP=24,FOOTER_BOTTOM=16,EDGE_REVEAL=24;
 static final int ROW=49,GAP=7,MAX_LIST=220,CHROME=168,MIN_LIST=48;
 static final int WHEEL_CHROME=167, WHEEL_MAX=268;
 // Pixel units for window-safe placement and dp units for existing body cap.
 static int panelWidth(int viewport,int leftInset,int pane,boolean landscape){
  return landscape?Math.min(Math.max(1,viewport),Math.max(1,leftInset+pane)):Math.max(1,viewport);
 }
 static int contentGutter(int innerDp){return CapsuleGeometry.sheetOuter(innerDp)+CapsuleGeometry.sheetPanel(innerDp);}
 static int imeMargin(int viewport,int rootHeight,int ime){return Math.max(0,ime-Math.max(0,viewport-rootHeight));}
 static int bottomContentInset(int bottom,int ime){return ime>0?0:Math.max(0,bottom);}
 static int availableHeight(int viewport,int rootHeight,int top,int bottom,int ime){
  return Math.max(1,rootHeight-Math.max(0,top)-imeMargin(viewport,rootHeight,ime)-bottomContentInset(bottom,ime));
 }
 // Geometry of one bounded optical-free page transition: common bottom anchor,
 // no WindowManager relayout during interpolation.
 static int transitionSpan(int from,int to){return Math.max(from,to);}
 static float progress(float t){return Math.max(0,Math.min(1,t));}
 static float transitionHeight(int from,int to,float t){return from+(to-from)*progress(t);}
 // Each page retains its natural laid-out height while the common mask
 // morphs. Its bottom is always the real window bottom, even on a frame
 // before WindowManager grows/shrinks the bounded wrap-content surface.
 // A negative translation is deliberate for a taller page in a smaller
 // host; the shared clip masks its top instead of pushing its footer down.
 static float bottomAnchor(int deckHeight,int pageHeight){return deckHeight-pageHeight;}

 // A single non-fullscreen envelope, constrained by the actual available
 // viewport. Portrait reserves the largest supported body plus chrome;
 // landscape uses the existing left pane and available vertical bounds.
 static int windowEnvelope(int maxAvailable,int body,int chrome,int bottom,boolean landscape){
  return Math.max(1,landscape?maxAvailable:Math.min(maxAvailable,Math.max(1,body)+Math.max(0,chrome)+Math.max(0,bottom)));
 }
 static float contentTopOffset(int pageHeight,float contourHeight){return pageHeight-contourHeight;}
 static int visibleBody(int bodyHeight,int bodyTop,int footerLimit,float shift){
  return Math.max(0,Math.min(bodyHeight,(int)Math.floor(footerLimit-bodyTop-shift)));
 }

 static float outgoingX(int w,int direction,float t){return -direction*w*progress(t);}
 static float incomingX(int w,int direction,float t){return direction*w*(1-progress(t));}
 static final class Stack<T>{
  private final java.util.ArrayList<T> list=new java.util.ArrayList<>();
  void push(T page){if(!list.contains(page))list.add(page);}
  T top(){return list.isEmpty()?null:list.get(list.size()-1);}
  int depth(){return list.size();}
  java.util.List<T> pages(){return new java.util.ArrayList<>(list);}
  java.util.List<T> removeThrough(T page){
   java.util.ArrayList<T> removed=new java.util.ArrayList<>();int i=list.indexOf(page);
   if(i>=0)for(int j=list.size()-1;j>=i;j--)removed.add(list.remove(j));return removed;
  }
  java.util.List<T> clear(){return list.isEmpty()?new java.util.ArrayList<T>():removeThrough(list.get(0));}
 }
 // A scrolling title replaces the same fixed chrome. Keep the old
 // body viewport budget, adding the title and its original gap once.
 static int scrollViewportCap(int bodyCap,int titleHeight,int titleGap){
  return Math.max(1,bodyCap)+Math.max(0,titleHeight)+Math.max(0,titleGap);
 }
 static int wheelCap(int safeHeight,int errorHeight){return Math.max(1,Math.min(WHEEL_MAX,safeHeight-WHEEL_CHROME-Math.max(0,errorHeight)));}
 static int listCap(int safeHeight){return Math.max(1,Math.min(MAX_LIST,Math.min(Math.max(1,safeHeight-CHROME),Math.max(MIN_LIST,(int)(safeHeight*.43f)))));}
}
