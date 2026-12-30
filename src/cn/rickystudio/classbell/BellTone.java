package cn.rickystudio.classbell;
/** Legacy single tone is used independently for either missing phase; empty means explicitly silent. */
final class BellTone {
 static final String LEGACY="tone",START="startTone",END="endTone";
 static String key(boolean entering){return entering?START:END;}
 static boolean entering(int phase){return phase==Schedule.IN;}
 static String resolve(String selected,String legacy,String fallback){return selected!=null?selected:legacy!=null?legacy:fallback;}
}
