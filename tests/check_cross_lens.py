"""Replay the shipping global AGSL lens on real Java Cross motion poses.
Skia CPU reference, patterned page and synthetic glyph atlas; not a phone FPS measurement."""
from pathlib import Path
import csv,re,sys
import numpy as np,skia
from PIL import Image,ImageDraw
program=Path('res/raw/prism_split.agsl').read_text(encoding='utf8')
effect=skia.RuntimeEffect.MakeForShader(program)
before=skia.RuntimeEffect.MakeForShader(Path(sys.argv[1]).read_text(encoding='utf8'))
rows=list(csv.DictReader(Path(sys.argv[2]).read_text(encoding='utf8').splitlines()))
out=Path(sys.argv[3]);out.mkdir(parents=True,exist_ok=True)
no=program.replace('float2 transformed=shift*lensShellScale();','float2 transformed=float2(0.0);').replace('part*=lensShellScale();','part=float2(0.0);')
no=no.replace('float2 pos=p-edge.yz*depth*shellScale;','float2 pos=p;').replace('float frost=2.5*density*amount*rise*rise;','float frost=0.0;')
no=re.sub(r'float2 part=edge\.zy\*.*?\*shellScale;', 'float2 part=float2(0.0);',no,flags=re.S)
noEffect=skia.RuntimeEffect.MakeForShader(no)
w,h,left,d=554,100,438,2.;px,py=72,34;W,H=w+2*px,h+2*py
atlas=Image.new('RGBA',(w,h));g=ImageDraw.Draw(atlas)
for i,cx in enumerate((83,219,355,504)):
    g.ellipse((cx-21,15,cx+21,57),outline=(255,0,0,255),width=5)
    g.line((cx,22,cx,39,cx+11,39),fill=(255,0,0,255),width=4)
    g.rectangle((cx-25,68,cx+25,82),fill=(0,255,0,128))
    g.text((cx,75),('A','B','C','T')[i],anchor='mm',fill=(0,255,0,255))
glyphPixels=np.array(atlas)
glyphShader=skia.Image.fromarray(glyphPixels,colorType=skia.ColorType.kRGBA_8888_ColorType,alphaType=skia.AlphaType.kUnpremul_AlphaType,copy=True).makeShader()
def render(e,night,row,mode=2.,glyph=True):
    b=skia.RuntimeShaderBuilder(e)
    Y,X=np.mgrid[:h,:w]
    pattern=(np.sin(X*.24+Y*.18)*.5+.5)
    a=np.empty((h,w,4),np.uint8)
    base=24 if night else 203
    a[:,:,:3]=np.stack([base+36*pattern,base+20*pattern,base+12*pattern],axis=-1)
    a[:,:,3]=255
    tex=skia.Image.fromarray(a,colorType=skia.ColorType.kRGBA_8888_ColorType,alphaType=skia.AlphaType.kUnpremul_AlphaType,copy=True).makeShader()
    for n in ('source','haze','previousSource','previousHaze'):b.setChild(n,tex)
    b.setChild('dragGlyphs',glyphShader if glyph else skia.Shaders.Color(skia.ColorTRANSPARENT))
    x,y,ww,hh,mix,sx,sy=[float(row[k]) for k in ('x','y','w','h','lift','sx','sy')]
    body=[float(row.get('bodyX',1)),float(row.get('bodyY',1))]
    bodyLeft=body if row.get('direction')=='1' else [1.,1.]
    bodyRight=body if row.get('direction')=='0' else [1.,1.]
    p=dict(single=0.,size=[float(w),float(h)],leftWidth=float(left),density=d,leftScale=bodyLeft,rightScale=bodyRight,
           tint=[.218,.218,.245,.48] if night else [244/255]*3+[147/255],saturation=1.925 if night else 2.1,contrast=-.4 if night else .4,rim=.35 if night else .6,hairline=0. if night else .35,fidelity=1.,tabWeight=1.,
           dragLensMix=mix,dragLensRect=[x*d,y*d,ww*d,hh*d],dragLensScale=[sx,sy],dragGlyphReady=float(glyph),dragLensRight=mode,dragGlyphSelected=[-1.,0.],
           dragPlatter=[102/255,103/255,112/255,179/255] if night else [219/255,232/255,239/255,217/255])
    for k,v in p.items():b.setUniform(k,v)
    s=skia.Surface(W,H);c=s.getCanvas();c.clear(0);c.translate(px,py)
    c.drawRect(skia.Rect.MakeXYWH(-px,-py,W,H),skia.Paint(Shader=b.makeShader()))
    return s.makeImageSnapshot().toarray(colorType=skia.ColorType.kRGBA_8888_ColorType,alphaType=skia.AlphaType.kUnpremul_AlphaType).astype(int)
# Render around physical gap and both ends of the path. One input shader
# source plus its existing haze, no special fake glass or separate renderer.
count=0;views=[];elastic=[]
hasShell='bodyX' in rows[0]
if hasShell:
    for direction in ('0','1'):
        branch=[r for r in rows if r['direction']==direction]
        small=min(branch,key=lambda r:float(r['bodyY']))
        bounce=max(branch,key=lambda r:float(r['bodyY']))
        assert float(small['bodyY'])<.912 and float(bounce['bodyY'])>1.01
        for night in (False,True):
            alphaHeights=[]
            for row in (branch[0],small,bounce,branch[-1]):
                flat=dict(row);flat['lift']='0'
                a=render(effect,night,flat,0.,False)
                xc=px+round((252 if direction=='0' else 109.5)*d)
                alphaHeights.append(np.count_nonzero(a[:,xc,3]>=128))
            assert alphaHeights[1]<=alphaHeights[0]-7 and alphaHeights[2]>=alphaHeights[0]+1 and alphaHeights[3]==alphaHeights[0],(direction,night,alphaHeights)
            elastic.append((direction,night,alphaHeights))
    print('Actual AGSL shell press/rebound alpha heights:',elastic)

for night in (False,True):
    initial=rows[0]
    assert np.array_equal(render(before,night,initial,0.,False),render(effect,night,initial,0.,False)),"static dock changed"
    # Local lens remains exact from previous source.
    local=dict(initial);local.update(lift='.95',x='42',sx='1.16',sy='1.2')
    assert np.array_equal(render(before,night,local,0.),render(effect,night,local,0.)),"left-local lens changed"
    local.update(x='25',w='42',h='42',sx='1.27',sy='1.27')
    assert np.array_equal(render(before,night,local,1.),render(effect,night,local,1.)),"right-local lens changed"
    for direction in ('0','1'):
        branch=[r for r in rows if r['direction']==direction]
        gap=min(branch,key=lambda r:abs(float(r['x'])-223))
        assert float(gap['lift'])>.4,"real raised cursor crosses gap"
        for x in (140,223,250):
            row=min([r for r in branch if float(r['lift'])>.4],key=lambda r:abs(float(r['x'])-x))
            a=render(effect,night,row);b=render(noEffect,night,row)
            changed=np.count_nonzero(np.abs(a-b)[:,:,:3].max(axis=2)>=4)
            assert changed>30,(night,direction,x,changed)
            count+=changed
            if x==223:
                # Gap is optically filled ONLY under travelling glass; above it
                # remains clear. Static material never bridges that gap.
                x0=px+446;y0=py+50
                assert a[y0,x0,3]>240 and a[0,x0,3]==0,(night,direction,a[y0,x0,3])
                plain=render(effect,night,row,glyph=False)
                noPlain=render(noEffect,night,row,glyph=False)
                assert np.count_nonzero(np.abs(plain-noPlain)[:,:,:3].max(axis=2)>=4)>30
                views.append((night,direction,a,b))
        start=render(effect,night,branch[0]);assert np.max(start[:,:,3])==255
        last=render(effect,night,branch[-1]);assert np.max(last[:,:,3])==255
print(f'Global optical cross: {count} actual refracted pixels over 12 sampled Java spring poses; gap mask, glyph input, both directions, unchanged static/local lens')
board=Image.new('RGB',(W+20,(H+24)*len(views)),'#ececf0');draw=ImageDraw.Draw(board)
for n,(night,dir,a,b) in enumerate(views):
    im=Image.fromarray(a.astype('uint8'),'RGBA');bg=Image.new('RGBA',im.size,(30,32,36,255) if night else (242,242,247,255));bg.alpha_composite(im)
    y=n*(H+24);board.paste(bg,(10,y+20));draw.text((10,y+4),('Dark' if night else 'Light')+(' L to R' if dir=='0' else ' R to L'),fill='black')
board.save(out/'actual-cross-optics.png')
if hasShell:
    board=Image.new('RGB',(W+20,(H+24)*4),'#ececf0');draw=ImageDraw.Draw(board)
    branch=[r for r in rows if r['direction']=='0']
    for n,(label,row) in enumerate((('Initial',branch[0]),('Press',min(branch,key=lambda r:float(r['bodyY']))),('Rebound',max(branch,key=lambda r:float(r['bodyY']))),('Rest',branch[-1]))):
        a=render(effect,False,row)
        im=Image.fromarray(a.astype('uint8'),'RGBA');bg=Image.new('RGBA',im.size,(242,242,247,255));bg.alpha_composite(im)
        y=n*(H+24);board.paste(bg,(10,y+20));draw.text((10,y+4),label,fill='black')
    board.save(out/'actual-elastic-cross.png')
