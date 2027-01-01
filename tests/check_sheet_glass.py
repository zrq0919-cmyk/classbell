"""Actual AGSL button materials on a solid AppSheet card. Desktop Skia, not mobile timings."""
from pathlib import Path
import sys
import numpy as np
import skia
from PIL import Image,ImageDraw

effect=skia.RuntimeEffect.MakeForShader(Path('res/raw/prism_split.agsl').read_text(encoding='utf8'))
def render(w,h,d,night,primary):
    card=(36,36,40) if night else (255,255,255)
    fill=(0,166,240) if primary else (52,52,56) if night else (232,233,238)
    b=skia.RuntimeShaderBuilder(effect)
    texture=skia.Shaders.Color(skia.Color(*card))
    for name in ('source','haze','previousSource','previousHaze'):b.setChild(name,texture)
    if any(c.name=='dragGlyphs' for c in effect.children()):b.setChild('dragGlyphs',skia.Shaders.Color(skia.ColorTRANSPARENT))
    params=dict(single=1.,size=[float(w),float(h)],density=float(d),leftWidth=float(w),
                leftScale=[1.,1.],rightScale=[1.,1.],tint=[n/255 for n in fill]+[1. if primary else .84],
                fidelity=1.,contrast=0.,saturation=1.,hairline=0. if night else .35,
                rim=(.16 if night else .25) if primary else (.35 if night else .60),tabWeight=1.)
    for k,v in params.items():b.setUniform(k,v)
    s=skia.Surface(w,h);s.getCanvas().clear(0)
    s.getCanvas().drawRect(skia.Rect.MakeWH(w,h),skia.Paint(Shader=b.makeShader()))
    a=s.makeImageSnapshot().toarray(colorType=skia.ColorType.kRGBA_8888_ColorType)
    return a,card,fill

count=0
for d in (1.,2.,3.5):
    for wdp in (76,112,250):
        for hdp in (48,52,53):
            w,h=round(wdp*d),round(hdp*d)
            for night in (False,True):
                for primary in (False,True):
                    a,card,fill=render(w,h,d,night,primary)
                    alpha=a[:,:,3]
                    assert alpha[h//2,w//2]==255 and alpha[0,0]==alpha[-1,-1]==0
                    assert np.abs(alpha.astype(int)-alpha[::-1,::-1].astype(int)).max()<=1
                    mid=a[h//2,w//2,:3].astype(float)
                    expected=np.array(fill) if primary else .84*np.array(fill)+.16*np.array(card)
                    assert abs(mid-expected).max()<=1
                    # Light/dark rim reads as different from a flat filled pill.
                    edge=a[:max(1,round(d*1.5)),w//2,:3].astype(float)
                    assert edge.mean()>mid.mean()
                    side=a[h//2,0,:3].astype(float)
                    assert side.mean()<mid.mean(),(w,h,d,night,primary,side,mid)
                    count+=1
print(f'Sheet AGSL: {count} actual material/size/density renders; continuous symmetric outline, blue center, visible interior edge')

if len(sys.argv)>1:
    out=Path(sys.argv[1]);out.mkdir(exist_ok=True,parents=True)
    board=Image.new('RGB',(880,540),'#eeeeee')
    for i,night in enumerate((False,True)):
        panelcolor=(36,36,40) if night else (255,255,255)
        col=Image.new('RGB',(410,500),panelcolor);draw=ImageDraw.Draw(col)
        text='white' if night else 'black'
        draw.text((20,15),'Nested sheet / action material',fill=text)
        for j,(x,y,w,h,primary,label) in enumerate([(20,70,370,96,False,'Preview ringtone'),(20,185,175,104,False,'Cancel'),(215,185,175,104,True,'Save'),(20,315,175,96,False,'Add'),(215,315,175,96,False,'Disabled')]):
            a,_,_=render(w,h,2,night,primary)
            im=Image.fromarray(a,'RGBA')
            if label=='Disabled':im.putalpha(im.getchannel('A').point(lambda v:int(v*.55)))
            col.paste(im,(x,y),im);draw.text((x+w/2,y+h/2),label,anchor='mm',fill='white' if primary else text)
        board.paste(col,(15+i*440,20))
    board.save(out/'sheet-glass.png')
