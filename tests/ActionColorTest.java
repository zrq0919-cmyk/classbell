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
  ok(sheet.contains("primary=confirm==null?null:button(confirm,false)")&&main.contains("sheetInfo(\"开源许可证\",\"ClassBell \"+versionName()"),"license Close and other confirm entries use style");
  ok(main.contains("getPackageManager().getPackageInfo(getPackageName(),0).versionName")&&!notice.contains("ClassBell 0.5.7")&&notice.contains("chen08209/prism_ui")&&manifest.contains("versionName=\"0.9.18\""),"runtime version title, attribution retained");
  ok(main.contains("night?DockStyle.DARK_SEGMENT_SELECTED:DockStyle.LIGHT_SEGMENT_SELECTED")&&main.contains("i==chosen?(night?DockStyle.DARK_SEGMENT_TEXT:DockStyle.LIGHT_SEGMENT_TEXT):fg")&&DockStyle.DARK_SEGMENT_SELECTED==0xff54555d&&DockStyle.LIGHT_SEGMENT_SELECTED==0xffffffff,"including system capsule, segmented unchanged");
  String glass=read("src/cn/rickystudio/classbell/SheetGlass.java"),shader=read("res/raw/prism_split.agsl");
  ok(main.contains("new SheetGlass(this,night,prominent,fill,cardColor)")&&main.contains("new DockSilhouette.Chip(0xffffffff,false)")&&glass.contains("DockSilhouette.add(silhouette")&&glass.contains("uniform")&&shader.contains("single>0.5?size"),"same continuous glass shape for background/ripple");
  ok(glass.contains("new LruCache<>(12)")&&glass.contains("materials.get(key)")&&glass.contains("materials.put(key,p)")&&glass.contains("d.panel,d.panel")&&!glass.contains("PixelCopy")&&!glass.contains("createBitmap")&&!glass.contains("RenderEffect.create"),"one bounded shared card-material cache; no secondary capture or render effect");
  ok(glass.contains("Build.VERSION.SDK_INT>=33&&canvas.isHardwareAccelerated()")&&glass.contains("if(!drawn)")&&glass.contains("unavailable=true;materials.evictAll()")&&glass.contains("drawPath(silhouette"),"legacy/software/failure fallback retains matching silhouette");
  ok(glass.contains("(primary||enabled||keepMaterialWhenDisabled)?alpha:Math.round(alpha*.55f)")&&glass.contains("onStateChange(int[] state)")&&main.contains("b.setMinHeight(dp(CapsuleGeometry.HEIGHT))")&&main.contains("form.addView(system,new LinearLayout.LayoutParams(-1,dp(CapsuleGeometry.HEIGHT)))")&&main.contains("sheet.threeActionFooter(\"添加课程\",SheetActionButton.PLUS,true,true)"),"primary and explicitly retained neutral material stay full; other secondary dim and 48dp touch targets");
  ok(CapsuleGeometry.HEIGHT==DialGeometry.DOCK_HEIGHT&&CapsuleGeometry.HEIGHT==50&&CapsuleGeometry.VALUE_WIDTH==108&&CapsuleGeometry.HEIGHT>=CapsuleGeometry.MIN_TOUCH,"one dock height, proportionally scaled field");
  ok(sheet.contains("c.dp(CapsuleGeometry.HEIGHT)")&&main.contains("height=dp(CapsuleGeometry.HEIGHT)")&&main.contains("styleCapsuleText(b);b.setElevation(0)"),"both footer actions, segmented track, and regular buttons share height");
  ok(main.contains("b.setMaxLines(2)")&&main.contains("COMPLEX_UNIT_SP,15")&&main.contains("setAutoSizeTextTypeUniformWithConfiguration(min,max")&&main.contains("b.setMinimumWidth(dp(CapsuleGeometry.MIN_TOUCH))"),"bounded text fitting and minimum touch");
  for(int w=150;w<=560;w++){int content=w-2*(CapsuleGeometry.sheetOuter(w)+CapsuleGeometry.sheetPanel(w));ok((content-12)/2>=48,"narrow footer still has at least 48dp per button");}
  String icons=read("src/cn/rickystudio/classbell/SheetActionButton.java");
  ok(sheet.contains("threeActionFooter(")&&sheet.contains("wheelReduction=54")&&sheet.contains("back.neutralGlass(true)")&&sheet.contains("primary).neutralGlass(false)")&&icons.contains("DockStyle.actionFill(false,owner.night),owner.cardColor,circle")&&icons.contains("setContentDescription(label)")&&!main.contains("list.addView(add,addp)"),"static neutral three-action footer, no duplicate upper action");
  ok(icons.contains("glass.keepMaterialWhenDisabled=!circle")&&main.contains("sheet.directoryActions(!ids.isEmpty(),true)")&&sheet.contains("setAvailable(editable)")&&sheet.contains("rightAction.setLabel(rightLabel)")&&sheet.contains("rightAction.setIcon(rightGlyph,rightLabel)"),"hidden edit and symmetric two/three-action transition");
  for(int width=162;width<=560;width++){
   int content=width-2*CapsuleGeometry.threeActionGutter(width),center=CapsuleGeometry.centerActionWidth(content);
   ok(center>=48&&center<=150&&content>=2*CapsuleGeometry.HEIGHT+center+12,"three touch targets fit with symmetric gaps");
  }
  ok(sheet.contains("setIcon(SheetActionButton.BACK,cancel==null?\"返回\":cancel)")&&sheet.contains("footer.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL)")&&sheet.contains("boolean onlyBack=secondary==null"),"cancel and return use left aligned accessible circular arrow; primary unchanged");
  for(int width=110;width<=560;width++)ok(CapsuleGeometry.pairedActionWidth(width)>=48&&CapsuleGeometry.pairedActionWidth(width)+CapsuleGeometry.HEIGHT+12<=width,"two-action footer fits");
  for(String label:new String[]{"确定","确认","保存","应用课表","提交"})ok(DockStyle.isCommitAction(label),"commit blue");
  for(String label:new String[]{"预览","编辑","添加课程","移除","关闭","返回"})ok(!DockStyle.isCommitAction(label),"ordinary neutral");
  for(int w=162;w<=560;w++){int width=CapsuleGeometry.centerActionWidth(w),left=CapsuleGeometry.centeredActionLeft(w,width,50,6);ok(Math.abs(2*left+width-w)<=1&&left>=56&&left+width<=w,"center action true center at supported widths");}
  ok(sheet.contains("enableCommitColor()")&&sheet.contains("CapsuleGeometry.centeredActionLeft(getWidth(),width")&&sheet.contains("CapsuleGeometry.centerActionWidth(width)"),"two actions keep middle button centered and same width as three actions");
  ok(icons.contains("ValueAnimator.ofFloat(commitProgress,target)")&&icons.contains("blue.setAlpha(Math.round(p*255))")&&icons.contains("if(progress<1)gray.draw(c)")&&icons.contains("showCommitProgress(0)"),"neutral initial material and reversible color animation");
  ok(main.contains("!current.equals(ids.get(i))")&&main.contains("i+min!=value")&&main.contains("!value.isEmpty()&&!value.equals(original)")&&main.contains("!originalDraft.equals(draft)"),"actual draft changes, not clicks, drive confirm colors");
  String elastic=read("src/cn/rickystudio/classbell/ElasticButton.java");
  ok(icons.contains("extends ElasticButton")&&main.contains("new ElasticButton(this)")&&elastic.contains("new DockMotion.ShellFeedback()")&&elastic.contains("feedback.press()")&&elastic.contains("feedback.release()")&&elastic.contains("c.scale(feedback.x,feedback.y")&&elastic.contains("onDetachedFromWindow()")&&elastic.contains("ValueAnimator.areAnimatorsEnabled()"),"same dock shell spring on ordinary static actions, fixed hit bounds and reduced motion");
  ok(elastic.contains("setVisibility(GONE)")&&elastic.contains("setEnabled(false)")&&elastic.contains("revealOnAttach()")&&elastic.contains("animate().alpha(1).scaleX(1).scaleY(1)"),"unavailable actions hidden and reveal animated");
  ok(glass.contains("if(circle&&!primary){circleSide.setAlpha(a)")&&glass.contains("Math.min(rect.width(),rect.height())")&&glass.contains("circleSide.setStrokeWidth(.65f*density)"),"neutral circle sides retain equal-radius optical contour; no change to main buttons or dock");
  System.out.println("Action colours and license title: "+n+" checks passed");
 }
}
