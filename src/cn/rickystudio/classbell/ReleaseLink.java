package cn.rickystudio.classbell;
/** Explicit user-clicked external link, no background network requests. */
final class ReleaseLink {
 static final String URL="https://github.com/zrq0919-cmyk/classbell/releases/latest";
 static String badge(String version){return "v"+(version==null||version.isEmpty()?"—":version);}
}
