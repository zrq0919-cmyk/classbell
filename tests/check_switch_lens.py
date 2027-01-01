from pathlib import Path
import re, json, math, sys
import skia
from PIL import Image, ImageDraw
import numpy as np
src=Path("src/cn/rickystudio/classbell/SwitchLens.java").read_text(encoding="utf8")
program=src.split('private static final String PROGRAM=',1)[1].split('static void color',1)[0]
program="".join(json.loads(m) for m in re.findall(r'"(?:[^"\\]|\\.)*"',program))
effect=skia.RuntimeEffect.MakeForShader(program)
geometry=Path("src/cn/rickystudio/classbell/SwitchGeometry.java").read_text(encoding="utf8")
def constant(name):
 return int(re.search(r"\b"+name+r"=(0x[0-9a-fA-F]+|[0-9]+)",geometry).group(1),0)
tw,th,kw,kh,inset=map(constant,("TRACK_W","TRACK_H","THUMB_W","THUMB_H","INSET"))
assert (tw,th,kw,kh,inset)==(54,24,32,20,2)
on=constant("ON_COLOR")
green=((on>>16)&255,(on>>8)&255,on&255)
assert green==(52,199,89)
count=0
out=[]
for density in (1.,2.,3.5):
 for dark in (False,True):
  card=(36,36,40) if dark else (255,255,255)
  off=(86,86,94) if dark else (206,206,211)
  for rtl in (False,True):
   for progress,lift in [(0,.2),(.25,.5),(.5,1),(.75,.5),(1,.2),(0,1),(1,1)]:
    track=tuple(round(a*(1-progress)+b*progress) for a,b in zip(off,green))
    stretch=math.sin(math.pi*progress)
    height=(kh-2*stretch)*(1-lift)+(40-2*stretch)*lift
    desired=30+(.5-progress if rtl else progress-.5)*(tw-2*inset-kw)
    white=max((60-tw+kw)/2,min((60+tw-kw)/2,desired))
    room=2*min(white-(60-tw)/2,(60+tw)/2-white)-kw
    white_width=kw+10*stretch*min(1,max(0,room/10))
    width=white_width*(1-lift)+(40+10*stretch)*lift
    raised=max(width/2+1/density,min(60-width/2-1/density,desired))
    cx=max(width/2+1/density,min(60-width/2-1/density,white+(raised-white)*lift))
    b=skia.RuntimeShaderBuilder(effect)
    for name,value in [('lc',[cx*density,24*density]),('ls',[width/2*density,height/2*density]),('tc',[30*density,24*density]),('ts',[tw/2*density,th/2*density]),('lift',float(lift)),('density',float(density))]:
     if name=='card':continue
     b.setUniform(name,value)
    b.setUniform('card',[v/255 for v in card]+[1.])
    b.setUniform('track',[v/255 for v in track]+[1.])
    surface=skia.Surface(round(60*density),round(48*density));canvas=surface.getCanvas();canvas.clear(0);canvas.drawRect(skia.Rect.MakeWH(60*density,48*density),skia.Paint(Shader=b.makeShader()))
    arr=surface.makeImageSnapshot().toarray(colorType=skia.ColorType.kRGBA_8888_ColorType)
    assert arr[0,0,3]==0 and arr[-1,-1,3]==0 and arr[round(24*density),round(cx*density),3]>=250
    if lift==1:
     centre=arr[round(24*density),round(cx*density),:3].astype(float)
     assert np.linalg.norm(centre-np.array(track))<=100, (centre,track)
     # Lens samples card outside the physical track, not a uniformly tinted pill.
     top=arr[round((24-height/2+2)*density),round(cx*density),:3]
     assert np.linalg.norm(top.astype(float)-centre)>12,(top,centre)
    if density==3.5 and not rtl:
     im=Image.new('RGBA',(round(60*density),round(48*density)),card+(255,));dr=ImageDraw.Draw(im);dr.rounded_rectangle(((30-tw/2)*density,(24-th/2)*density,(30+tw/2)*density,(24+th/2)*density),radius=th/2*density,fill=track+(255,))
     im.alpha_composite(Image.fromarray(arr,'RGBA'));out.append(im.convert('RGB'))
    count+=1
print("Switch lens AGSL: %s actual renders across geometry, lift, density, theme" % count)
board=Image.new('RGB',(out[0].width*7,out[0].height*2),(240,240,240))
for i,im in enumerate(out):board.paste(im,((i%7)*im.width,(i//7)*im.height))
if len(sys.argv)>1:board.save(sys.argv[1])