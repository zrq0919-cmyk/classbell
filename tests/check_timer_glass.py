"""Render the timer's original split-dock right circle, not a simulated gradient."""
from pathlib import Path
import math,sys
import numpy as np
import skia
from PIL import Image,ImageDraw

effect=skia.RuntimeEffect.MakeForShader(Path("res/raw/prism_split.agsl").read_text(encoding="utf8"))
def render(n,d,night,active,full=False):
    bg=(16,16,19) if night else (242,242,247)
    tint=(0,166,240) if active else (69,69,75) if night else (119,119,128)
    builder=skia.RuntimeShaderBuilder(effect)
    solid=skia.Shaders.Color(skia.Color(*bg))
    for k in ("source","haze","previousSource","previousHaze"):builder.setChild(k,solid)
    builder.setChild("dragGlyphs",skia.Shaders.Color(skia.ColorTRANSPARENT))
    for k,v in dict(single=0.,size=[2.*n,float(n)],leftWidth=float(n),density=float(d),leftScale=[1.,1.],rightScale=[1.,1.],contrast=0.,fidelity=1.,saturation=1.,tabWeight=1.,dragLensMix=0.,dragGlyphReady=0.,dragLensRight=0.,hairline=0. if night else .35,rim=.35 if night else .60,tint=[v/255 for v in tint]+[1.]).items():builder.setUniform(k,v)
    surface=skia.Surface(2*n if full else n,n)
    canvas=surface.getCanvas();canvas.clear(0)
    if not full:canvas.translate(-n,0)
    canvas.drawRect(skia.Rect.MakeLTRB(n,0,2*n,n),skia.Paint(Shader=builder.makeShader()))
    a=surface.makeImageSnapshot().toarray(colorType=skia.ColorType.kRGBA_8888_ColorType)
    return (a[:,n:] if full else a),bg,tint

count=0
for d in (1.,2.,3.5):
    for size in (round(48*.86*d),round(76*.86*d),round(90*.86*d)):
        for night in (False,True):
            for active in (False,True):
                a,bg,tint=render(size,d,night,active)
                exact,_,_=render(size,d,night,active,True)
                assert np.array_equal(a,exact),"cropped real dock circle and isolated timer differ"
                alpha=a[:,:,3]
                assert alpha[0,0]==0 and alpha[-1,-1]==0
                assert alpha[size//2,size//2]==255
                yy,xx=np.mgrid[:size,:size]
                signed=np.sqrt((xx+.5-size/2)**2+(yy+.5-size/2)**2)-size/2
                expected=np.rint(np.clip(.5-signed,0,1)*255)
                assert np.abs(alpha.astype(float)-expected).max()<=1,"true circular mask"
                mid=a[size//2,size//2,:3].astype(float)
                assert np.abs(mid-np.array(tint)).max()<=1
                depth=max(1,round(3*d))
                top=a[:depth,size//2,:3].astype(float).mean(axis=1).max()
                side=a[size//2,0,:3].astype(float)
                assert top>mid.mean(),(size,d,night,active,mid,top)
                assert side.mean()<mid.mean()
                assert np.abs(alpha.astype(int)-alpha[::-1,::-1].astype(int)).max()<=1
                count+=1
print("Timer glass:",count,"real AGSL right-circle renders; exact crop identity, circular alpha, blue/gray tint, rim highlights")
if len(sys.argv)>1:
    board=Image.new("RGB",(500,430),(232,232,235))
    for j,night in enumerate((False,True)):
        n=154
        for i,active in enumerate((False,True)):
            a,bg,_=render(n,2.,night,active)
            tile=Image.new("RGBA",(250,215),bg+(255,))
            tile.alpha_composite(Image.fromarray(a,"RGBA"),((250-n)//2,(215-n)//2))
            draw=ImageDraw.Draw(tile)
            x,y=125,215/2
            s=n/.86/100
            if active:draw.rounded_rectangle((x-13*s,y-13*s,x+13*s,y+13*s),3*s,fill=(245,245,245))
            else:draw.polygon(((x-10*s,y-16*s),(x+17*s,y),(x-10*s,y+16*s)),fill=(245,245,245))
            board.paste(tile.convert("RGB"),(i*250,j*215))
    board.save(sys.argv[1])
