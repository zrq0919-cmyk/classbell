package cn.rickystudio.classbell;
/** Shared palette and contrast calculations; independent of Android for regression tests. */
final class DockStyle{
 // Exact sampled RGB from Ricky's ChatGPT sent bubble. Derivatives preserve
 // its cyan hue for text/contrast; launcher palettes are separate resources.
 static final int ACCENT=0xff00a6f0, ON_ACCENT=0xffffffff;
 static final int DARK_TEXT=0xfff5f5f5,LIGHT_TEXT=0xff131313,DARK_MUTED=0xffb0b0b0,LIGHT_MUTED=0xff636363;
 static final int DARK_PLATTER=0xb3666770, LIGHT_PLATTER=0xd9dbe8ef;
 static final int DARK_SELECTED_DOCK_TEXT=DARK_TEXT, LIGHT_SELECTED_DOCK_TEXT=LIGHT_TEXT;
 static final int DARK_SEGMENT_TRACK=0xff39393f, LIGHT_SEGMENT_TRACK=0xffe9e9ee;
 static final int DARK_SEGMENT_SELECTED=0xff54555d, LIGHT_SEGMENT_SELECTED=0xffffffff;
 static final int DARK_SEGMENT_TEXT=DARK_TEXT, LIGHT_SEGMENT_TEXT=LIGHT_TEXT;
 static boolean isCommitAction(String label){return "确定".equals(label)||"确认".equals(label)||"保存".equals(label)||"应用课表".equals(label)||"提交".equals(label);}
 static int actionFill(boolean primary,boolean night){return primary?ACCENT:night?0xff343438:0xffe8e9ee;}
 static int actionText(boolean primary,boolean night){return primary?ON_ACCENT:night?DARK_TEXT:LIGHT_TEXT;}
 static int layer(int foreground,int background){
  int a=foreground>>>24,r=255;for(int shift:new int[]{16,8,0})r=(r<<8)|((((foreground>>shift)&255)*a+((background>>shift)&255)*(255-a)+127)/255);return r;
 }
 static double channel(int c){double v=c/255.0;return v<=.04045?v/12.92:Math.pow((v+.055)/1.055,2.4);}
 static double luma(int c){return .2126*channel((c>>16)&255)+.7152*channel((c>>8)&255)+.0722*channel(c&255);}
 static double contrast(int first,int second){double a=luma(first),b=luma(second);return (Math.max(a,b)+.05)/(Math.min(a,b)+.05);}
}
