"""Run real Java controller methods against deterministic frame/copy queues; no device claims."""
from pathlib import Path
import subprocess as sp
s = Path('src/cn/rickystudio/classbell')
out = Path('out/theme-dock-replay')
out.mkdir(parents=True, exist_ok=True)
def piece(name, start, end):
    text = (s/(name+'.java')).read_text(encoding='utf-8')
    begin = text.index(start)
    return text[begin:text.index(end,begin)]

# Keep the actual epoch/stage transitions. Substitute only Android framework boundaries.
controller = piece('ThemeTransition','final class ThemeTransition',' void copyFrame(')
controller += piece('ThemeTransition',' void selectSegment(',' void showCover(')
controller += piece('ThemeTransition',' void animate(int token)', '\n}')
controller = controller.replace('final class ThemeTransition {','final class ThemeTransition extends Platform {')
controller = controller.replace('new android.view.animation.LinearInterpolator()', 'new Object()')
controller = controller.replace('android.animation.AnimatorListenerAdapter','AnimatorListenerAdapter')
controller = controller.replace('android.animation.Animator a','ValueAnimator a')
controller += '''
 void showCover(Bitmap source,float x,float y){
  if(cover!=null)throw new AssertionError("two covers");
  cover=new Dialog();view=new ThemeRevealView();view.before=source;
 }
 void afterFrame(Object v,Runnable r){owner.frames.add(r);}
 void copyFrame(int token,Result r){
  if(!owner.dock.visible)throw new AssertionError("capture hidden optics");
  owner.copies.add(image->{if(current(token))r.value(image);});
 }
}
'''
controller += 'class Motion extends Platform { boolean touching,transferHidden; final DockMotion.ShellFeedback bodyFeedback=new DockMotion.ShellFeedback(); int pressedCell=-1, selected=1; float cellPitch=73,lensAmount; View surface=new View(),pill=new View(); View[] cells={new View()}; Motion(){pill.x=cellPitch;}\n'
controller += piece('GlassDock',' boolean settledForTheme()', ' void invalidateShadow()')+'}\n'
controller += 'class Optics extends MaterialFixture {\n'
controller += piece('SharedGlass',' void setCapturePaused(', ' void captureFailed()')+'}\n'
(out/'ThemeTransition.java').write_text('package cn.rickystudio.classbell;\n'+controller,encoding='utf-8')
sp.run(['javac','-encoding','UTF-8','-d',out,out/'ThemeTransition.java',s/'ThemeWave.java',s/'TabBackdrop.java',s/'DockMotion.java','tests/ThemeDockReplay.java'],check=True)
sp.run(['java','-cp',out,'cn.rickystudio.classbell.ThemeDockReplay'],check=True)
