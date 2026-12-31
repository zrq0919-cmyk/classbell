"""Run actual GlassDock.onTouchEvent/lens controller with deterministic host UI stubs."""
from pathlib import Path
import subprocess as sp
s=Path('src/cn/rickystudio/classbell');o=Path('out/drag-lens-replay');o.mkdir(parents=True,exist_ok=True)
code=(s/'GlassDock.java').read_text(encoding='utf8')
def piece(a,b):
    start=code.index(a);return code[start:code.index(b,start)]
body=piece(' void travel(', ' void pressCell(')+piece(' boolean settledForTheme()', ' void invalidateShadow()')+piece(' void selectTab(', ' @Override public boolean performClick()')
body=body.replace('@Override ','').replace('android.view.MotionEvent','MotionEvent').replace('new android.view.animation.DecelerateInterpolator()','t->t')
header="""package cn.rickystudio.classbell;
class Motion extends DragLensPlatform {
 int count=3,selected=0,previous=0,activeTarget,pressedCell=-1,previewIndex=-1,commits,committed=-1,visual,updates;
 float lensAmount,cellPitch=69,lensWidth=76,downX,downY;
 boolean touching,dragging;
 final View surface=new View(),pill=new View();
 final View[] cells={new View(),new View(),new View()};
 ValueAnimator lensAnimation;
 final Runnable liftHold=()->{if(touching&&!dragging&&this.selected>=0)liftLens(true);};
 final Runnable surfaceChanged=()->updates++;
 interface Action{void select(int i);}
 final Action action=i->{commits++;committed=i;};
 void selectIndex(int i){if(selected!=i){previous=selected;selected=i;syncLabels();travel(i);}}
 void syncLabels(){visual=previewIndex>=0?previewIndex:selected;}
 void pressCell(int i){pressedCell=i;} void releaseCell(){pressedCell=-1;}
 void pressShell(){} void releaseShell(){} void performClick(){}
 int dp(float n){return Math.round(n);}
 int getWidth(){return 219;} int getHeight(){return 50;}
 Object getContext(){return null;}
 """
(o/'Motion.java').write_text(header+body+'}',encoding='utf8')
sp.run(['javac','-encoding','UTF-8','-d',o,o/'Motion.java',s/'DragLensMotion.java',s/'DockMotion.java',s/'ImmersiveGeometry.java',s/'DialGeometry.java','tests/DragLensReplay.java'],check=True)
sp.run(['java','-cp',o,'cn.rickystudio.classbell.DragLensReplay'],check=True)
