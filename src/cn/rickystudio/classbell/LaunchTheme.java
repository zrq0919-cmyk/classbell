package cn.rickystudio.classbell;
/** Absolute colours match the existing app backgrounds. Public app-local night mode values. */
final class LaunchTheme {
 static final int LIGHT=0xfff2f2f7,DARK=0xff101013;
 static String normalized(String choice){return "light".equals(choice)||"dark".equals(choice)?choice:"system";}
 static boolean dark(String choice,boolean systemDark){return "dark".equals(choice)||(!"light".equals(choice)&&systemDark);}
 static int color(boolean dark){return dark?DARK:LIGHT;}
}
