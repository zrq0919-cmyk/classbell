package cn.rickystudio.classbell;
/** All pill buttons share the dock's visual height. Dimensions are dp. */
final class CapsuleGeometry {
 static final int HEIGHT=DialGeometry.DOCK_HEIGHT,VALUE_WIDTH=Math.round(112f*HEIGHT/52f),MIN_TOUCH=48;
 // Two 48dp actions with 12dp gap must still fit the narrowest supported sheet.
 static int sheetOuter(int width){return Math.min(14,Math.max(0,(width-2*MIN_TOUCH-12)/4));}
 static int sheetPanel(int width){return Math.min(20,Math.max(0,(width-2*MIN_TOUCH-12)/2-sheetOuter(width)));}
 static int threeActionGutter(int width){return Math.min(34,Math.max(0,(width-3*HEIGHT-12)/2));}
 static int pairedActionWidth(int content){return Math.min(150,Math.max(MIN_TOUCH,content-HEIGHT-12));}
 static int centerActionWidth(int content){return Math.min(150,Math.max(MIN_TOUCH,content-2*HEIGHT-12));}
 static int centeredActionLeft(int content,int width,int backRight,int gap){return Math.min(content-width,Math.max(backRight+gap,(content-width)/2));}
 private CapsuleGeometry(){}
}
