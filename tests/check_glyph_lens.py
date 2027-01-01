"""Rendered transparent glyph lens, neutral text and single composition.
Desktop Skia; atlas masks are synthetic UI geometry, not a phone capture."""
from pathlib import Path
import sys,re
import numpy as np,skia
from PIL import Image,ImageDraw,ImageFont
program=Path('res/raw/prism_split.agsl').read_text()
effect=skia.RuntimeEffect.MakeForShader(program)
old=skia.RuntimeEffect.MakeForShader(Path(sys.argv[1]).read_text())
disabled=program.replace('float2 pos=p-edge.yz*depth*shellScale;','float2 pos=p;').replace('float frost=2.5*density*amount*rise*rise;','float frost=0.0;')
disabled=re.sub(r'float2 part=edge\.zy\*.*?\*shellScale;', 'float2 part=float2(0.0);',disabled,flags=re.S)
noGlyphOptics=skia.RuntimeEffect.MakeForShader(disabled)
w,h,left,d=554,100,438,2.;px,py=76,40;W,H=w+2*px,h+2*py
atlas=Image.new('RGBA',(w,h));g=ImageDraw.Draw(atlas)
for i,cx in enumerate((73,219,365,504)):
    g.ellipse((cx-21,15,cx+21,57),outline=(255,0,0,255),width=5)
    g.line((cx,22,cx,39,cx+11,39),fill=(255,0,0,255),width=4)
    g.rectangle((cx-25,68,cx+25,82),fill=(0,255,0,128))
    g.text((cx,75),('A','B','C','T')[i],anchor='mm',fill=(0,255,0,255))
# Text/icon masks must enter as premultiplied child coverage.
glyphPixels=np.array(atlas)
glyphShader=skia.Image.fromarray(glyphPixels,colorType=skia.ColorType.kRGBA_8888_ColorType,alphaType=skia.AlphaType.kUnpremul_AlphaType,copy=True).makeShader()
def render(e,night,amount,position,right=False,glyph=True):
    b=skia.RuntimeShaderBuilder(e)
    bg=skia.Shaders.Color(skia.Color(32,33,38) if night else skia.Color(242,242,247))
    for name in ('source','haze','previousSource','previousHaze'):b.setChild(name,bg)
    have=any(c.name=='dragGlyphs' for c in e.children())
    if have:b.setChild('dragGlyphs',glyphShader if glyph else skia.Shaders.Color(skia.ColorTRANSPARENT))
    ring=1+(16*50/62*d/(h if right else left))*amount
    p=dict(single=0.,size=[float(w),float(h)],leftWidth=float(left),density=d,leftScale=[1.,1.] if right else [ring,ring],rightScale=[ring,ring] if right else [1.,1.],
           tint=[.218,.218,.245,.48] if night else [244/255]*3+[147/255],saturation=1.925 if night else 2.1,contrast=-.4 if night else .4,rim=.35 if night else .6,hairline=0. if night else .35,fidelity=1.,tabWeight=1.,
           dragLensMix=float(amount),dragLensRect=[50.,50.,86.,86.] if right else [73.+position*146.,50.,151.,86.],
           dragLensScale=[(86+16*50/62*d*amount)/86]*2 if right else [(151+16*50/62*d*amount)/151,(86+16*50/62*d*amount)/86],
           dragPlatter=[102/255,103/255,112/255,179/255] if night else [219/255,232/255,239/255,217/255])
    if have:p.update(dragGlyphReady=float(glyph),dragLensRight=float(right),dragGlyphSelected=[1.,-1.] if not right else [-1.,0.])
    for k,v in p.items():b.setUniform(k,v)
    s=skia.Surface(W,H);c=s.getCanvas();c.clear(0);c.translate(px,py)
    c.drawRect(skia.Rect.MakeXYWH(-px,-py,W,H),skia.Paint(Shader=b.makeShader()))
    return s.makeImageSnapshot().toarray(colorType=skia.ColorType.kRGBA_8888_ColorType,alphaType=skia.AlphaType.kUnpremul_AlphaType).astype(int)
count=0
for night in (False,True):
    assert np.array_equal(render(old,night,0,0,glyph=False),render(effect,night,0,0))
    for position in (.15,.55,1.15,1.55):
        full=render(effect,night,.95,position);undist=render(noGlyphOptics,night,.95,position)
        # Without the glyph input, disabling its optics changes no material
        # pixels: this is actual glyph deformation, not backdrop movement.
        plain=render(effect,night,.95,position,glyph=False)
        assert np.array_equal(plain,render(noGlyphOptics,night,.95,position,glyph=False))
        changed=np.count_nonzero(np.abs(full-undist)[:,:,:3].max(axis=2)>=4)
        assert changed>25,(night,position,changed)
        count+=changed
    # Center text from the red/green atlas is neutral, even when inside
    # the active raised lens in either theme. It has only a single alpha.
    for amount in (.1,.35,.65,.95):
        a=render(effect,night,amount,1.);b=render(effect,night,amount,1.,glyph=False)
        x=px+219+round(13*(1+.16*amount));y=py+50+round(25*(1+.16*amount)*(1+16*50/62*d/left*amount))
        # recover visible foreground against the identical material below
        sample=a[y:y+2,x:x+2,:3].mean(axis=(0,1));under=b[y:y+2,x:x+2,:3].mean(axis=(0,1))
        fg=sample*2-under
        assert np.max(fg)-np.min(fg)<11,(night,amount,sample,under,fg)
        assert np.max(abs(sample-under))>6,(night,amount,sample,under)
    right=render(effect,night,1.,0.,right=True);flat=render(effect,night,0.,0.,right=True)
    assert np.count_nonzero((right[:,:,3]>0)&(flat[:,:,3]==0))>50
    # Right circular lens changes glyphs near its curved edge and doesn't move
    # the other shell. Its material remains centered on the timer.
    assert np.array_equal(render(effect,night,1.,0.,right=True,glyph=False)[:,:px+left-30],flat[:,:px+left-30])
print(f'Glyph optics: {count} actual changed glyph pixels in 8 swipes, neutral text through four lift stages/two themes, single-source alpha, right circle and static identity')
if len(sys.argv)>2:
    out=Path(sys.argv[2]);out.mkdir(exist_ok=True,parents=True)
    board=Image.new('RGB',(W*2+30,(H+28)*3),'#e9e9ec');tx=ImageDraw.Draw(board)
    for row,(pos,right,label) in enumerate(((.55,False,'Cross a destination'),(1.15,False,'Optical edge at text'),(0.,True,'Timer circle lifts'))):
      for col,night in enumerate((False,True)):
        im=Image.fromarray(render(effect,night,1.,pos,right).astype('uint8'),'RGBA')
        bg=Image.new('RGBA',im.size,(32,33,38,255) if night else (242,242,247,255));bg.alpha_composite(im)
        x=10+col*(W+10);y=20+row*(H+28);board.paste(bg,(x,y));tx.text((x,y-15),label+(' dark' if night else ' light'),fill='black')
    board.save(out/'glyph-lens.png')
