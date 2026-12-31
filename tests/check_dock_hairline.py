"""Prove the *outer* light-dock edge darkens its actual background. Desktop Skia."""
from pathlib import Path
import sys
import numpy as np
import skia
from PIL import Image,ImageDraw
old,new=[skia.RuntimeEffect.MakeForShader(Path(f).read_text(encoding='utf8')) for f in (sys.argv[1],'res/raw/prism_split.agsl')]

def render(effect,level,d,night=False,single=False):
    h=round(50*d);left=round(219*d);w=left if single else left+round(8*d)+h
    b=skia.RuntimeShaderBuilder(effect);child=skia.Shaders.Color(skia.Color(level,level,level))
    for name in ('source','haze','previousSource','previousHaze'):b.setChild(name,child)
    args=dict(single=float(single),size=[float(w),float(h)],density=float(d),leftWidth=float(left),
              leftScale=[1.,1.],rightScale=[1.,1.],tint=[.218,.218,.245,.48] if night else [244/255]*3+[147/255],
              contrast=-.4 if night else .4,fidelity=1.,saturation=1.925 if night else 2.1,
              rim=.35 if night else .6,hairline=0. if night else .35,tabWeight=1.)
    for name,val in args.items():b.setUniform(name,val)
    s=skia.Surface(w,h);s.getCanvas().clear(0)
    s.getCanvas().drawRect(skia.Rect.MakeWH(w,h),skia.Paint(Shader=b.makeShader()))
    return s.makeImageSnapshot().toarray(colorType=skia.ColorType.kRGBA_8888_ColorType).astype(int)

def pixel(a,x,y,level):
    rgb=a[y,x,:3];alpha=a[y,x,3]/255
    return float(rgb.mean()*alpha+level*(1-alpha)) # visible composited edge

rows=[]
for level in (215,242,255):
    for d in (1.,1.5,2.,3.):
        after=render(new,level,d);before=render(old,level,d)
        h,w=after.shape[:2];left=round(219*d)
        for x in (left//2,w-h//2):
            for y,dy in ((0,1),(h-1,-1)):
                first=pixel(after,x,y,level)
                i=round(1.3*d)
                bright=pixel(after,x,y+dy*i,level)
                assert after[y,x,3]>=225,(level,d,x,y,after[y,x,3])
                assert first<=level-12,(level,d,x,y,first)
                assert bright>=first+14,(level,d,x,y,bright,first)
                rows.append((level,d,first,bright))
        assert np.array_equal(after[:,:,3],before[:,:,3])
        assert not after[:,left:left+round(8*d),3].any()
        for night,single in ((True,False),(True,True),(False,True)):
            assert np.array_equal(render(new,level,d,night,single),render(old,level,d,night,single))
        if d==2.:
            print(f'bg {level}: outer top/bottom {pixel(after,left//2,0,level):.1f}/{pixel(after,left//2,h-1,level):.1f}, inner top {pixel(after,left//2,2,level):.1f}')
print(f'{len(rows)} alpha-qualified top/bottom samples at 1–3x; min background separation {min(l-v for l,d,v,i in rows):.1f}; min outer/inner separation {min(i-v for l,d,v,i in rows):.1f}; dark and sheet materials pixel-identical')
if len(sys.argv)>2:
    out=Path(sys.argv[2]);out.mkdir(exist_ok=True,parents=True)
    board=Image.new('RGB',(640,540),'#f5f5f5');label=ImageDraw.Draw(board)
    for i,level in enumerate((215,242,255)):
        for j,eff in enumerate((old,new)):
            a=render(eff,level,2.);x=12+j*314;y=18+i*174
            pic=Image.fromarray(a.astype('uint8'),'RGBA')
            bg=Image.new('RGBA',pic.size,(level,level,level,255));bg.alpha_composite(pic)
            board.paste(bg.resize((300,54),Image.Resampling.LANCZOS),(x,y+18))
            label.text((x,y),f'{"Before" if j==0 else "After"} / backdrop {level}',fill='black')
            detail=bg.crop((188,0,248,12)).resize((300,60),Image.Resampling.NEAREST)
            board.paste(detail,(x,y+84))
            label.text((x,y+145),'5x: outer line at top, highlight within',fill='black')
    board.save(out/'edge-ab.png')
