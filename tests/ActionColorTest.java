package cn.rickystudio.classbell;
import java.nio.file.*;
public class ActionColorTest{
 static int n;static void ok(boolean yes,String why){n++;if(!yes)throw new AssertionError(why);}
 static String read(String path)throws Exception{return new String(Files.readAllBytes(Paths.get(path)),java.nio.charset.StandardCharsets.UTF_8);}
 public static void main(String[]args)throws Exception{
  for(boolean night:new boolean[]{false,true}){
   ok(DockStyle.actionFill(true,night)==0xff00a6f0&&DockStyle.actionText(true,night)==0xffffffff,"all primary actions pure white on exact blue");
   ok(DockStyle.actionFill(false,night)==(night?0xff343438:0xffe8e9ee)&&DockStyle.actionText(false,night)==(night?DockStyle.DARK_TEXT:DockStyle.LIGHT_TEXT),"secondary unchanged");
  }
  String main=read("src/cn/rickystudio/classbell/Main.java"),sheet=read("src/cn/rickystudio/classbell/AppSheet.java"),notice=read("res/raw/opensource.txt"),manifest=read("AndroidManifest.xml");
  ok(main.contains("DockStyle.actionFill(prominent,night)")&&main.contains("DockStyle.actionText(prominent,night)")&&main.contains("b.setTextColor(color)"),"styled primary actual text assignment");
  ok(sheet.contains("owner.styleAction(b,primary);if(!primary)")&&main.contains("styleAction(button,primary)"),"both button factories share style");
  ok(sheet.contains("primary=confirm==null?null:button(confirm,true)")&&main.contains("sheetInfo(\"开源许可证\",\"ClassBell \"+versionName()"),"license Close and other confirm entries use style");
  ok(main.contains("getPackageManager().getPackageInfo(getPackageName(),0).versionName")&&!notice.contains("ClassBell 0.5.7")&&notice.contains("chen08209/prism_ui")&&manifest.contains("versionName=\"0.7.5\""),"runtime version title, attribution retained");
  ok(main.contains("night?DockStyle.DARK_SEGMENT_SELECTED:DockStyle.LIGHT_SEGMENT_SELECTED")&&main.contains("i==chosen?(night?DockStyle.DARK_SEGMENT_TEXT:DockStyle.LIGHT_SEGMENT_TEXT):fg")&&DockStyle.DARK_SEGMENT_SELECTED==0xff54555d&&DockStyle.LIGHT_SEGMENT_SELECTED==0xffffffff,"including system capsule, segmented unchanged");
  String glass=read("src/cn/rickystudio/classbell/SheetGlass.java"),shader=read("res/raw/prism_split.agsl");
  ok(main.contains("new SheetGlass(this,night,prominent,fill,cardColor)")&&main.contains("new DockSilhouette.Chip(0xffffffff,false)")&&glass.contains("DockSilhouette.add(silhouette")&&glass.contains("uniform")&&shader.contains("single>0.5?size"),"same continuous glass shape for background/ripple");
  ok(glass.contains("new LruCache<>(12)")&&glass.contains("materials.get(key)")&&glass.contains("materials.put(key,p)")&&glass.contains("d.panel,d.panel")&&!glass.contains("PixelCopy")&&!glass.contains("createBitmap")&&!glass.contains("RenderEffect.create"),"one bounded shared card-material cache; no secondary capture or render effect");
  ok(glass.contains("Build.VERSION.SDK_INT>=33&&canvas.isHardwareAccelerated()")&&glass.contains("if(!drawn)")&&glass.contains("unavailable=true;materials.evictAll()")&&glass.contains("drawPath(silhouette"),"legacy/software/failure fallback retains matching silhouette");
  ok(glass.contains("enabled?alpha:Math.round(alpha*.55f)")&&glass.contains("onStateChange(int[] state)")&&main.contains("b.setMinHeight(dp(52))")&&main.contains("form.addView(controls,new LinearLayout.LayoutParams(-1,dp(48)))")&&main.contains("addp=new LinearLayout.LayoutParams(-1,dp(48))"),"disabled dim, 48dp minimum actual sheet touch targets");
  System.out.println("Action colours and license title: "+n+" checks passed");
 }
}
