package cn.rickystudio.classbell;
/** Shared dimensions in dp (scaled by the native view density). */
final class DialGeometry {
 static final int PADDING_HORIZONTAL=20,PADDING_TOP=15,PADDING_BOTTOM=105,DIAL_TOP=36,MAX_DIAL=420,MIN_SPACE=24,CONTROL=90,CONTROL_BOTTOM=8,DOCK_HEIGHT=50,DOCK_BOTTOM=7;
 // Collapse the old glyph, then smoothly rebound the replacement; the blue
 // glass stays constant and rapid reversals start at the displayed pose.
 static final int ICON_MOTION_MS=190;
 static final float CAPTION_HEIGHT_RATIO=1.25f,HEADING_SIZE=18f,VALUE_SIZE=36f,CLOCK_VALUE_SIZE=40f,CHART_HEADING_Y=403f,CHART_VALUE_Y=449f,CLOCK_CAPTION_OFFSET=5f;
 static int faceHeight(int diameter){return Math.round(diameter*CAPTION_HEIGHT_RATIO);}
 static final float ICON_SWAP=.22f;
 static float clamp(float f){return Math.max(0,Math.min(1,f));}
 static float ease(float f){float t=clamp(f);return t*t*(3-2*t);}
 static float mix(float a,float b,float t){return a+(b-a)*ease(t);}
 static float iconScale(float start,float elapsed){
  float t=clamp(elapsed);
  if(t<=ICON_SWAP)return mix(start,.68f,t/ICON_SWAP);
  if(t<=.62f)return mix(.68f,1.10f,(t-ICON_SWAP)/(.62f-ICON_SWAP));
  return mix(1.10f,1f,(t-.62f)/.38f);
 }
 static float iconAlpha(float start,float elapsed){
  float t=clamp(elapsed);
  return t<=ICON_SWAP?mix(start,0,t/ICON_SWAP):mix(0,1,(t-ICON_SWAP)/(.52f-ICON_SWAP));
 }
 static int dial(int available,int maximum){return Math.max(1,Math.min(available,maximum));}
 static int controlSize(int viewportWidth){return Math.max(1,Math.min(CONTROL,viewportWidth-2*PADDING_HORIZONTAL));}
 static int minimumHeight(int width){return PADDING_TOP+DIAL_TOP+faceHeight(dial(width-2*PADDING_HORIZONTAL,MAX_DIAL))+MIN_SPACE+CONTROL+CONTROL_BOTTOM+PADDING_BOTTOM;}
 static int controlBottomAtScrollEnd(int viewport,int width){int h=Math.max(viewport,minimumHeight(width));return h-PADDING_BOTTOM-CONTROL_BOTTOM-Math.max(0,h-viewport);}
}
