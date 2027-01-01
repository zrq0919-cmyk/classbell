package cn.rickystudio.classbell;
/** Stable geometry in dp. Layout safe area belongs to content, not the viewport. */
final class ImmersiveGeometry {
 static final int HEIGHT=DialGeometry.DOCK_HEIGHT,GAP=8,MAX_DOCK=277,MIN_TAP=48,BASE_MARGIN=18,TOP_FADE=18,BOTTOM_FADE=20,CONTENT_CLEARANCE=20;
 // Scale dock artwork from the 56dp shell. Keep minimum hit sizes and system insets independent.
 static final float SCALE=HEIGHT/56f,INSET=4*SCALE,ICON=25*SCALE,LABEL_SP=10*SCALE;
 static final int[] LEFT_PAGES={0,1,3};
 static int leftIndex(int page){for(int i=0;i<LEFT_PAGES.length;i++)if(LEFT_PAGES[i]==page)return i;return -1;}
 static int rightIndex(int page){return page==2?0:-1;}
 static int dockWidth(int width,int left,int right){int usable=Math.max(1,width-left-right);int minimum=HEIGHT+GAP+3*MIN_TAP;int margin=Math.min(BASE_MARGIN,Math.max(0,(usable-minimum)/2));return Math.min(MAX_DOCK,Math.max(1,usable-2*margin));}
 // A chip has 2*inset overlap width and its centres run over the smaller pitch.
 // Keep full cell hit bounds; bias only the contents by twice their centre offset.
 static int contentBias(int inset,int count,int index){return count<=1?0:Math.round(4f*inset*(count-1-2*index)/count);}
 static int leftWidth(int total){return Math.max(0,total-HEIGHT-GAP);}
 static int contentTop(int inset){return Math.max(0,inset)+DialGeometry.PADDING_TOP;}
 static int contentBottom(int inset){return dockBottom(inset)+HEIGHT+CONTENT_CLEARANCE;}
 // Keep shell above actual system safe boundary; smaller 7dp minimum on gesture-free edges.
 static int dockBottom(int inset){return dockBottom(inset,DialGeometry.DOCK_BOTTOM);}
 static int dockBottom(int inset,int margin){return Math.max(Math.max(0,inset),margin); }
 static int topFade(int inset){return inset>0?inset+TOP_FADE:0;}
 static int bottomFade(int inset){return inset>0?Math.min(inset+BOTTOM_FADE,dockBottom(inset)):0;}
}
