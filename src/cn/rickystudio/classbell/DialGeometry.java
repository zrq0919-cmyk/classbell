package cn.rickystudio.classbell;
/** Shared dimensions in dp (scaled by the native view density). */
final class DialGeometry {
 static final int PADDING_HORIZONTAL=20,PADDING_TOP=15,PADDING_BOTTOM=105,DIAL_TOP=36,MAX_DIAL=420,MIN_SPACE=24,CONTROL=90,CONTROL_GAP=16,CONTROL_BOTTOM=8,DOCK_HEIGHT=56,DOCK_BOTTOM=14;
 static int dial(int available,int maximum){return Math.max(1,Math.min(available,maximum));}
 static int controlSize(int viewportWidth){return Math.max(1,Math.min(CONTROL,(viewportWidth-2*PADDING_HORIZONTAL-CONTROL_GAP)/2));}
 static int minimumHeight(int width){return PADDING_TOP+DIAL_TOP+dial(width-2*PADDING_HORIZONTAL,MAX_DIAL)+MIN_SPACE+CONTROL+CONTROL_BOTTOM+PADDING_BOTTOM;}
 static int controlBottomAtScrollEnd(int viewport,int width){int h=Math.max(viewport,minimumHeight(width));return h-PADDING_BOTTOM-CONTROL_BOTTOM-Math.max(0,h-viewport);}
}
