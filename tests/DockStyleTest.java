package cn.rickystudio.classbell;
public class DockStyleTest{
 static void contrast(String tag,int text,int back){double ratio=DockStyle.contrast(text,back);if(ratio<4.5)throw new AssertionError(tag+" contrast "+ratio);System.out.printf("%s %.2f:1%n",tag,ratio);}
 public static void main(String[] args){
  contrast("Dark selected segment",DockStyle.DARK_SEGMENT_TEXT,DockStyle.DARK_SEGMENT_SELECTED);
  contrast("Light selected segment",DockStyle.LIGHT_SEGMENT_TEXT,DockStyle.LIGHT_SEGMENT_SELECTED);
  contrast("Dark unselected segment",DockStyle.DARK_TEXT,DockStyle.DARK_SEGMENT_TRACK);
  contrast("Light unselected segment",DockStyle.LIGHT_TEXT,DockStyle.LIGHT_SEGMENT_TRACK);
  contrast("Dark dock selection",DockStyle.DARK_SELECTED_DOCK_TEXT,DockStyle.layer(DockStyle.DARK_PLATTER,0xff35373f));
  contrast("Light dock selection",DockStyle.LIGHT_SELECTED_DOCK_TEXT,DockStyle.layer(DockStyle.LIGHT_PLATTER,0xfff0f0f3));
  if(DockStyle.ON_ACCENT!=0xffffffff)throw new AssertionError("solid blue buttons must be pure white");
  System.out.printf("User-selected cyan/white action contrast %.2f:1 (informational, not WCAG AA) %n",DockStyle.contrast(DockStyle.ON_ACCENT,DockStyle.ACCENT));
  if(DockStyle.ACCENT!=0xff00a6f0)throw new AssertionError("accent drift");
  contrast("Dark secondary text",DockStyle.DARK_MUTED,0xff242428);
  contrast("Light secondary text",DockStyle.LIGHT_MUTED,0xffffffff);
  for(int text:new int[]{DockStyle.DARK_TEXT,DockStyle.LIGHT_TEXT,DockStyle.DARK_MUTED,DockStyle.LIGHT_MUTED,DockStyle.DARK_SEGMENT_TEXT,DockStyle.LIGHT_SEGMENT_TEXT,DockStyle.DARK_SELECTED_DOCK_TEXT,DockStyle.LIGHT_SELECTED_DOCK_TEXT,DockStyle.ON_ACCENT}){int b=text&255,g=(text>>8)&255,r=(text>>16)&255;if(r!=g||g!=b)throw new AssertionError("colored text");}
  System.out.println("All app typography tokens are neutral RGB; cyan graphics retain exact #00A6F0");
  // Alpha compositing endpoints for token tests.
  if(DockStyle.layer(0x00000000,0xff123456)!=0xff123456||DockStyle.layer(0xffabcdef,0xff123456)!=0xffabcdef)throw new AssertionError("blend");
 }
}
