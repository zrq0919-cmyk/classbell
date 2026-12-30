package cn.rickystudio.classbell;
/** Course sheets show roughly four choices, not an ever-growing panel. All units are dp. */
final class SheetGeometry{
 static final int ROW=49,GAP=7,MAX_LIST=220,CHROME=168,MIN_LIST=48;
 static int listCap(int safeHeight){return Math.max(1,Math.min(MAX_LIST,Math.min(Math.max(1,safeHeight-CHROME),Math.max(MIN_LIST,(int)(safeHeight*.43f)))));}
}
