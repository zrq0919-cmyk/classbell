"""Actual AGSL button materials on a solid AppSheet card. Desktop Skia, not mobile timings."""
from pathlib import Path
import sys
import numpy as np
import skia
from PIL import Image,ImageDraw

effect=skia.RuntimeEffect.MakeForShader(Path('res/raw/prism_split.agsl').read_text(encoding='utf8'))
def render(w,h,d,night,primary,shader=effect):
    card=(36,36,40) if night else (255,255,255)
    fill=(0,166,240) if primary else (52,52,56) if night else (232,233,238)
    b=skia.RuntimeShaderBuilder(shader)
    texture=skia.Shaders.Color(skia.Color(*card))
    for name in ('source','haze','previousSource','previousHaze'):b.setChild(name,texture)
    if any(c.name=='dragGlyphs' for c in shader.children()):b.setChild('dragGlyphs',skia.Shaders.Color(skia.ColorTRANSPARENT))
    params=dict(single=1.,size=[float(w),float(h)],density=float(d),leftWidth=float(w),
                leftScale=[1.,1.],rightScale=[1.,1.],tint=[n/255 for n in fill]+[1. if primary else .84],
                fidelity=1.,contrast=0.,saturation=1.,hairline=0. if night else .35,
                rim=(.16 if night else .25) if primary else (.35 if night else .60),tabWeight=1.)
    for k,v in params.items():b.setUniform(k,v)
    s=skia.Surface(w,h);s.getCanvas().clear(0)
    s.getCanvas().drawRect(skia.Rect.MakeWH(w,h),skia.Paint(Shader=b.makeShader()))
    a=s.makeImageSnapshot().toarray(colorType=skia.ColorType.kRGBA_8888_ColorType)
    return a,card,fill

baseline=skia.RuntimeEffect.MakeForShader(Path(sys.argv[2]).read_text(encoding='utf8')) if len(sys.argv)>2 else None
soften="--soften" in sys.argv
changes=[]
count=0
for d in (1.,2.,3.5):
    for wdp in (76,112,250):
        for hdp in ((48,) if soften else (48,52,53)):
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
                    if baseline is not None:
                        prior,_,_=render(w,h,d,night,primary,baseline)
                        if not primary or (soften and night):
                            assert np.array_equal(prior,a), "neutral/dark button changed"
                        else:
                            assert np.array_equal(prior[:,:,3],a[:,:,3]),"outline alpha changed"
                            new=a[:h//2,w//2,:3].astype(float)
                            old=prior[:h//2,w//2,:3].astype(float)
                            edge_rows=(np.arange(len(new))+.5)/d<=.8
                            assert np.array_equal(new[edge_rows],old[edge_rows]),"outer rim altered"
                            assert np.array_equal(a[h//2],prior[h//2]),"center/side changed"
                            bright=new.mean(axis=1)-old.mean(axis=1)
                            if soften:
                                assert np.all(bright<=0.1), "light highlight unexpectedly brightened"
                                bright=-bright
                            peak=(np.argmax(bright)+.5)/d
                            assert 1.0<=peak<=2.7 and max(bright)>12,(w,h,d,night,peak,max(bright))
                            if soften: assert max(bright)<30, "highlight over-corrected"
                            assert np.array_equal(a[:,:,3],a[::-1,:,3]),"mask symmetry"
                            assert np.abs(a[:h//2,w//2,:3].astype(int)-a[-1:-(h//2)-1:-1,w//2,:3].astype(int)).max()<=1
                            changes.append((peak,max(bright)))
                    count+=1
print(f'Sheet AGSL: {count} actual material/size/density renders; continuous symmetric outline, blue center, visible interior edge')
if changes: print(f'Primary before/after {len(changes)} cases: unchanged outer contour and non-primary'+('/dark' if soften else '')+f' pixels; shine peak inset {min(x for x,y in changes):.2f}–{max(x for x,y in changes):.2f}dp, '+('reduced ' if soften else 'increased ')+f'{min(y for x,y in changes):.1f}–{max(y for x,y in changes):.1f} mean RGB')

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
    if baseline is not None:
        compare=Image.new('RGB',(800,330),'#eeeeee')
        draw=ImageDraw.Draw(compare)
        for row,night in enumerate((False,True)):
            bg=(36,36,40) if night else (255,255,255)
            draw.text((12,15+row*160),"Dark" if night else "Light",fill="black")
            for col,shader in enumerate((baseline,effect)):
                a,_,_=render(300,100,2,night,True,shader)
                box=Image.new('RGB',(386,136),bg)
                im=Image.fromarray(a,'RGBA')
                box.paste(im,(43,26),im)
                dr=ImageDraw.Draw(box)
                dr.text((193,76),'Save',anchor='mm',fill='white')
                dr.text((12,9),('Before' if col==0 else 'Softened / new' if soften else 'Inside gloss / new'),fill='white' if night else 'black')
                compare.paste(box,(12+col*396,22+row*160))
        compare.save(out/'sheet-primary-ab.png')
