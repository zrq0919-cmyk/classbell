"""Reproduce the 0.7.2 -> dock candidate A/B using git, JDK 21 and Python 3. No Android/device metrics."""
from pathlib import Path
import subprocess as sp

root = Path('src/cn/rickystudio/classbell')
out = Path('out/compare072')
out.mkdir(parents=True, exist_ok=True)
base = '1a989b451330e1540e5f25baea3c77d227cb0bce'

def original(path):
    return sp.check_output(['git','show',base+':'+path.as_posix()]).decode('utf-8')

# Run the actual pre-change Java loop, with arraycopy replacing the platform getPixels.
source = original(root/'SharedGlass.java')
body = source.split('  // Match upstream haze concept',1)[1]
body = body[body.index('  int window='):body.index('  return generation==revision?Bitmap')]
ref = '''package cn.rickystudio.classbell;
final class Original072 {
 volatile int revision;
 int[] blur(int[] input,int w,int h,int radius,int generation){
  int[] a=input.clone(),b=new int[w*h];
''' + body + '  return a;\n }\n}'
(out/'Original072.java').write_text(ref,encoding='utf-8')
(out/'OriginalTab.java').write_text(original(root/'TabBackdrop.java').replace('class TabBackdrop','class OriginalTab'),encoding='utf-8')
(out/'baseline.agsl').write_text(original(Path('res/raw/prism_split.agsl')),encoding='utf-8')
# Replay the actual scheduling methods, substituting a deterministic queue for the UI looper.
# The mock refresh counts dispatches only. Bitmap/canvas rendering requires a device.
for name,code,tab in [('BaseQueue',source,'OriginalTab'),
                      ('StudyQueue',(root/'SharedGlass.java').read_text(encoding='utf-8'),'TabBackdrop')]:
    schedule = code[code.index(' void inspect(){'):code.index(' void syncTransforms()')]
    if name=='StudyQueue':
        schedule += code[code.index(' private Runnable tabCapture;'):code.index(' final Runnable capture=')]
    (out/(name+'.java')).write_text('package cn.rickystudio.classbell; class '+name+
        ' extends QueueFixture { final '+tab+' tab=new '+tab+'();'+schedule+'}',encoding='utf-8')
sp.run(['javac','-encoding','UTF-8','-d',out, out/'Original072.java',out/'OriginalTab.java',
        out/'BaseQueue.java',out/'StudyQueue.java','tests/QueueFixture.java',root/'HazeKernel.java',root/'TabBackdrop.java','tests/CompareDock072.java'],check=True)
sp.run(['java','-Xms128m','-Xmx256m','-cp',out,'cn.rickystudio.classbell.CompareDock072'],check=True)
