package cn.rickystudio.classbell;
import java.nio.file.*;
/** Static integration checks complement pure geometry. GPU / real PixelCopy remain device tests. */
public final class ThemeIntegrationTest{
 static void check(boolean yes,String msg){if(!yes)throw new AssertionError(msg);}
 static String read(String p)throws Exception{return new String(Files.readAllBytes(Paths.get(p)),java.nio.charset.StandardCharsets.UTF_8);}
 public static void main(String[]args)throws Exception{
  String main=read("src/cn/rickystudio/classbell/Main.java"),controller=read("src/cn/rickystudio/classbell/ThemeTransition.java"),reveal=read("src/cn/rickystudio/classbell/ThemeRevealView.java"),glass=read("src/cn/rickystudio/classbell/SharedGlass.java"),manifest=read("AndroidManifest.xml"),shader=read("res/raw/theme_wave.agsl");
  check(main.contains("event.getRawX()")&&main.contains("frame.getLocationOnScreen(framePos)")&&main.contains("this::requestTheme"),"real touch origin");
  check(controller.contains("PixelCopy.request(owner.getWindow()")&&controller.contains("copyFrame(token,begin)")&&controller.contains("Result begin=source->")&&controller.contains("copyFrame(token,target"),"actual source and target main window captures");
  check(controller.contains("owner.dock.setCapturePaused(true)")&&controller.contains("owner.dock.showOptics(false)")&&controller.contains("owner.dock.showOptics(true)")&&controller.contains("owner.dock.clearMaterialListener()"),"suspend shared optics, restore");
  check(controller.contains("if(!current(token)")&&controller.contains("epoch++")&&controller.contains("cover.dismiss()")&&controller.contains("ValueAnimator.areAnimatorsEnabled()"),"stale generation, dismissal and reduced motion");
  check(!manifest.contains("SYSTEM_ALERT_WINDOW")&&!manifest.contains("INTERNET"),"app scoped overlay and no network");
  check(reveal.split("new RuntimeShader",-1).length==2&&reveal.contains("setInputShader(\"sourceScene\"")&&reveal.contains("setInputShader(\"targetScene\"")&&reveal.contains("setFloatUniform(\"progress\"")&&!reveal.contains("createBitmap"),"one GPU shader and per-frame uniform only");
  check(shader.contains("progress <= 0.0")&&shader.contains("progress >= 1.0")&&shader.contains("sourceScene.eval(p)")&&shader.contains("targetScene.eval(p)"),"real endpoint textures");
  check(main.contains("retained.addView(old,oldParams)")&&main.contains("root.removeView(old)")&&main.contains("commitPage(next);")&&main.contains("retained.animate().alpha(0f)")&&main.contains("obs.addOnPreDrawListener")&&!main.contains("incoming.postOnAnimation")&&main.contains("dock.optics.beginTab(true)")&&main.contains("withLayer()"),"new page builds before transition; old page retained and fade via hardware layers");
  check(glass.contains("newSingleThreadExecutor")&&glass.contains("submitted.execute(()->")&&glass.contains("BackdropRevision.accepts(generation,revision,g,latest)")&&glass.contains("held||working")&&glass.contains("setCapturePaused(boolean"),"one worker blur, stale frame guard and suspension");
  check(glass.split("new RuntimeShader",-1).length==2&&!glass.contains("RenderEffect.create")&&glass.contains("paint.setShader(shader);")&&glass.contains("else c.drawRect(rect,paint)")&&glass.contains("if(lensMix>DragLensMotion.ACTIVE)c.drawRect(")&&glass.contains("setLensUniforms()")&&glass.contains("setInputShader(\"source\""),"retain native AGSL without per-frame RenderEffect");
  check(main.contains("themeTransition.finishNow(true);cancelTabFade()")&&main.contains("themeTransition.finishNow(true);return;"),"rotation/background/back cancellation");
  check(main.contains("themeTransition.takeTarget()")&&main.contains("requested.equals(themeTransition.pending)")&&controller.contains("down==segmentAt(e)")&&controller.contains("begin.value(previousTarget)")&&controller.contains("selectSegment(down)")&&controller.contains("owner.requestTheme(index)")&&controller.contains("current(token)&&stage==5&&queuedSegment>=0"),"only repeat taps on the theme selector can interrupt, reuse complete target");
  check(controller.contains("stage=6;timeout(token,6,400)")&&controller.contains("ValueAnimator.getDurationScale()")&&reveal.contains("onSizeChanged(")&&reveal.contains("shader=null;tried=false;"),"end-of-animation watchdog, system speed and window resize");
  check(main.contains("content!=body||frame.getWidth()!=width||frame.getHeight()!=height")&&main.contains("themeTransition.request(requested,x,y,null)")&&reveal.contains("theme wave fallback"),"deferred follow-system request avoids stale frames, diagnostic fallback");
  check(controller.contains("showCover(source,x,y);startPrelude(token)")&&controller.contains("stage<5)view.setProgress")&&reveal.contains("texture(after!=null?after:before)")&&reveal.contains("if(after==null){canvas.drawBitmap(before"),"source-only optical onset cannot show predicted target colours");
  check(controller.contains("stopPrelude();float start=")&&controller.contains("ThemeWave.remaining(start)")&&controller.contains("ValueAnimator.ofFloat(start,1)")&&reveal.contains("shader.setInputShader(\"targetScene\",texture(after))"),"target arrival continues same optical front without restarting");
  check(controller.contains("epoch++;active=false;stage=0;stopPrelude()")&&controller.contains("current(token)&&stage<5")&&controller.contains("if(stage==3||stage==4){queuedSegment=index;return;}"),"rapid reverse, rotation and lifecycle cancel stale prelude");
  System.out.println("Theme/Tab integration: 17 source contracts passed (real device rendering/frametime still pending)");
 }
}
