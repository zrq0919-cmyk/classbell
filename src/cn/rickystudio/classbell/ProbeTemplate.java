package cn.rickystudio.classbell;
/** Historical system notification layout A/B; never changes the daily configuration. */
final class ProbeTemplate {
 static final int NO_ACTION=0,WITH_ACTION=1;
 static int normalize(int requested){return requested==WITH_ACTION?WITH_ACTION:NO_ACTION;}
 static boolean action(int selected){return normalize(selected)==WITH_ACTION;}
 static String label(int selected){return action(selected)?"B · 0.5.1（有关闭按钮）":"A · 0.4.2（无关闭按钮）";}
}
