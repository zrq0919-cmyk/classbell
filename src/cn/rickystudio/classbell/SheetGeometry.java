package cn.rickystudio.classbell;
/** Course sheets show roughly four choices, not an ever-growing panel. All units are dp. */
final class SheetGeometry{
 static final int ENTER_MS=220;
 static final int ROW=49,GAP=7,MAX_LIST=220,CHROME=168,MIN_LIST=48;
 static final int WHEEL_CHROME=143, WHEEL_MAX=268;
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
 static int wheelCap(int safeHeight,int errorHeight){return Math.max(1,Math.min(WHEEL_MAX,safeHeight-WHEEL_CHROME-Math.max(0,errorHeight)));}
 static int listCap(int safeHeight){return Math.max(1,Math.min(MAX_LIST,Math.min(Math.max(1,safeHeight-CHROME),Math.max(MIN_LIST,(int)(safeHeight*.43f)))));}
}
