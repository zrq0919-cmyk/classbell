package cn.rickystudio.classbell;
/** Responsive dp geometry. Landscape keeps fixed dock size; clearance uses the same upstream bottom margin as portrait. */
final class LandscapeGeometry {
 static final int DOCK_SIDE=19,SIDE_MARGIN=21, VERTICAL_PAD=15,DIAL_TOP=8,SHADOW_PAD=8;
 static final class Layout {
  final int pane,dock,dockLeft,extraBottom,dial,button,gap,chart;final boolean rightControls;
  Layout(int pane,int dock,int dockLeft,int extraBottom,int dial,int button,int gap,int chart,boolean rightControls){this.rightControls=rightControls;this.pane=pane;this.dock=dock;this.dockLeft=dockLeft;this.extraBottom=extraBottom;this.dial=dial;this.button=button;this.gap=gap;this.chart=chart;}
 }
 static Layout compute(int width,int height,int left,int top,int right,int bottom){
  int w=Math.max(1,width-left-right),h=Math.max(1,height-top-bottom);
  int dock=ImmersiveGeometry.dockWidth(width,left,right);
  int margin=Math.min(DOCK_SIDE,Math.max(0,w-dock));
  int dockLeft=w-dock-margin;
  int pane=Math.max(1,Math.min(w/2,Math.max(Math.min(w/2,220),dockLeft-8)));
  // Extremely narrow split-screen: leave the original dock safe vertical clearance rather than overlap the controls.
  int extraBottom=pane>dockLeft-8?Math.max(0,ImmersiveGeometry.contentBottom(bottom)-bottom-VERTICAL_PAD):0;
  int inner=Math.max(1,pane-2*DialGeometry.PADDING_HORIZONTAL);
  int vertical=Math.max(1,h-2*VERTICAL_PAD-DIAL_TOP-extraBottom);
  int dial=Math.max(1,Math.min(DialGeometry.MAX_DIAL,Math.min(inner,(int)(vertical/1.28f))));
  int button=Math.max(48,Math.min(DialGeometry.CONTROL,Math.round(dial*DialGeometry.CONTROL/(float)DialGeometry.MAX_DIAL)));
  button=Math.max(1,Math.min(button,inner-2*SHADOW_PAD));
  int gap=Math.max(8,Math.round(DialGeometry.MIN_SPACE*dial/(float)DialGeometry.MAX_DIAL));
  dial=Math.max(1,Math.min(dial,(int)((vertical-button-2*SHADOW_PAD-gap)/DialGeometry.CAPTION_HEIGHT_RATIO)));
  boolean rightControls=w-pane>=48+2*SHADOW_PAD+2*SIDE_MARGIN&&h>=230;
  if(rightControls){dial=Math.max(1,Math.min(DialGeometry.MAX_DIAL,Math.min(inner,(int)((h-2*VERTICAL_PAD-extraBottom)/DialGeometry.CAPTION_HEIGHT_RATIO))));button=Math.max(48,Math.min(76,Math.min(h/5,w-pane-2*SIDE_MARGIN-2*SHADOW_PAD)));gap=0;}
  int chart=Math.max(1,Math.min(DialGeometry.MAX_DIAL,Math.min(inner,(int)(Math.max(1,h-2*VERTICAL_PAD-extraBottom-48)/1.20f))));
  return new Layout(pane,dock,dockLeft,extraBottom,dial,button,gap,chart,rightControls);
 }
}
