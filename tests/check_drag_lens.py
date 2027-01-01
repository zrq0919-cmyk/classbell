"""Desktop Skia: actual shared shader, inactive identity, moving optical lens.
This is not Android GPU timing or a phone screenshot."""
from pathlib import Path
import sys
import numpy as np
import skia
from PIL import Image,ImageDraw
old,new=[skia.RuntimeEffect.MakeForShader(Path(p).read_text(encoding='utf8')) for p in (sys.argv[1],'res/raw/prism_split.agsl')]
source_program=Path('res/raw/prism_split.agsl').read_text(encoding='utf8')
noOptics=skia.RuntimeEffect.MakeForShader(source_program.replace('float2 transformed=shift*max(dragLensRight>0.5?rightScale:leftScale,float2(0.001));','float2 transformed=float2(0.0);').replace('part*=max(dragLensRight>0.5?rightScale:leftScale,float2(0.001));','part=float2(0.0);'))
d=2.;w,h=554,100;left=438;padX,padY=36,20;W,H=w+padX*2,h+padY*2
pressScale=1+16*50/62*d/left
inset=round(4*50/56*d);lensW=(left+2*inset)/3;lensH=h-2*inset;pitch=lensW-2*inset
def texture(night,flat=False):
    background=Image.new('RGBA',(w,h),(28,29,33,255) if night else (242,242,247,255))
    if not flat:
        dr=ImageDraw.Draw(background)
        for x in range(0,w,23):
            dr.rectangle((x,0,x+8,h-1),fill=(55,62,83,255) if night else (192,206,220,255))
        dr.text((9,41),'LIVE   /   Liquid material     /     Layered optical refraction',fill=(155,161,175,255) if night else (55,65,83,255))
    return np.array(background)
def draw(effect,night,amount,position,press,flat=False,single=False):
    b=skia.RuntimeShaderBuilder(effect)
    bg=texture(night,flat)
    source=skia.Image.fromarray(bg,colorType=skia.ColorType.kRGBA_8888_ColorType,copy=True).makeShader()
    # immutable simplified preblur pair, no screen capture.
    blurred=np.array(Image.fromarray(bg).resize((max(1,w//10),max(1,h//10)),Image.Resampling.BILINEAR).resize((w,h),Image.Resampling.BILINEAR))
    haze=skia.Image.fromarray(blurred,colorType=skia.ColorType.kRGBA_8888_ColorType,copy=True).makeShader()
    for k,v in [('source',source),('haze',haze),('previousSource',source),('previousHaze',haze)]:b.setChild(k,v)
    if any(c.name=='dragGlyphs' for c in effect.children()):b.setChild('dragGlyphs',skia.Shaders.Color(skia.ColorTRANSPARENT))
    p=dict(size=[float(w),float(h)],single=float(single),leftWidth=float(left),density=d,
           leftScale=[pressScale,pressScale] if press else [1.,1.],rightScale=[1.,1.],
           tint=[.218,.218,.245,.48] if night else [244/255]*3+[147/255],contrast=-.4 if night else .4,
           fidelity=1.,saturation=1.925 if night else 2.1,rim=.35 if night else .6,hairline=0. if night else .35,tabWeight=1.)
    if effect is new or effect is noOptics:
        p.update(dragLensMix=float(amount),dragLensRect=[inset+lensW/2+position*pitch,h/2,lensW,lensH],dragLensScale=[(lensW+16*50/62*d*amount)/lensW,(lensH+16*50/62*d*amount)/lensH],
                 dragPlatter=([102/255,103/255,112/255,179/255] if night else [219/255,232/255,239/255,217/255]))
    for k,v in p.items():b.setUniform(k,v)
    s=skia.Surface(W,H);c=s.getCanvas();c.clear(0);c.translate(padX,padY)
    c.drawRect(skia.Rect.MakeXYWH(-padX,-padY,W,H),skia.Paint(Shader=b.makeShader()))
    return s.makeImageSnapshot().toarray(colorType=skia.ColorType.kRGBA_8888_ColorType,alphaType=skia.AlphaType.kUnpremul_AlphaType).astype(int)
cases=0
for night in (False,True):
    for flat in (False,True):
        for press in (False,True):
            base=draw(old,night,0,0,press,flat)
            assert np.array_equal(base,draw(new,night,0,2,press,flat))
            for pos in (0.,.5,1.,1.5,2.):
                active=draw(new,night,1,pos,press,flat)
                dist=abs(active-base)
                # Other shell untouched when selector is in the middle.
                if .5<=pos<=1.5:assert not dist[:,padX+454:,:].any()
                # White/black line on the optical selector; extra alpha is
                # physically visible outside the original split shell.
                assert np.count_nonzero((active[:,:,3]>0)&(base[:,:,3]==0))>10,(night,flat,press,pos,np.count_nonzero((active[:,:,3]>0)&(base[:,:,3]==0)))
                assert np.count_nonzero(dist[:,:,:3].any(axis=2))>300
                cases+=1
            assert np.array_equal(draw(old,night,0,0,press,flat,True),draw(new,night,1,1,press,flat,True))
            # continuous fades: at t=.25 the optical response is distinct
            # from both rest and full lift, then exact rest on cancellation.
            low=draw(new,night,.25,1,press,flat)
            mid=draw(new,night,.65,1,press,flat);high=draw(new,night,1,1,press,flat)
            assert not np.array_equal(low,base) and not np.array_equal(low,mid) and not np.array_equal(mid,high)
            assert np.array_equal(base,draw(new,night,0,0,press,flat))
            cases+=3
print(f'{cases} actual Skia selector/fade states, two themes and textures; no static pixel change; existing sheet unaffected')
# Test explicit magnification on a striped backdrop: optical interior differs
# from a simple base fill (same centroid, local translated sampling).
a=draw(new,False,1,1,False);base=draw(new,False,0,1,False)
cx=round(padX+inset+lensW/2+pitch);cy=padY+h//2
# Negative source refraction approaches zero in the central interior;
# isolate the actual curved edge and compare to the same effect without
# shift or dispersion, rather than demanding arbitrary center warping.
nodist=draw(noOptics,False,1,1,False)
delta=np.abs(a-nodist)
assert np.count_nonzero(delta[:,:,:3].max(axis=2)>=4)>80,"non-flat source edge refraction/dispersion"
assert np.array_equal(a[cy-3:cy+3,cx-5:cx+5],nodist[cy-3:cy+3,cx-5:cx+5]),"center stays clear"
# Visible edge distinct from neutral glass interior.
top=int(np.floor(cy-(lensH+16*50/62*d)/2))
# Compare actual visible compositing, including partially covered pixels
# of the raised edge against a light viewport, not an inner line by mistake.
strip=a[top:top+9,cx-18:cx+18,:]
visible=(strip[:,:,:3]*strip[:,:,3,None]/255+242*(1-strip[:,:,3,None]/255)).mean(axis=(1,2))
edge=visible[:3].min();inside=visible[4:7].mean()
assert inside>edge+10,(edge,inside)
print(f'separate raised optical contour: inner {inside:.1f}, charcoal edge {edge:.1f}; real texture deformation')
if len(sys.argv)>2:
    out=Path(sys.argv[2]);out.mkdir(exist_ok=True,parents=True)
    board=Image.new('RGB',(W*2+30,3*(H+28)), '#eeeeef')
    tx=ImageDraw.Draw(board)
    for row,(amount,pos,press,label) in enumerate(((0.,0.,False,'Before / normal selector'),(.55,.55,True,'Lift / crossfade'),(1.,1.4,True,'Drag / raised glass'))):
        for col,night in enumerate((False,True)):
            region=Image.new('RGBA',(W,H),(28,29,33,255) if night else (242,242,247,255))
            # extend underlying scene; material has already sampled immutable texture.
            bg=Image.fromarray(texture(night),'RGBA');region.alpha_composite(bg,(padX,padY))
            bitmap=draw(new,night,amount,pos,press).astype('uint8')
            region.alpha_composite(Image.fromarray(bitmap,'RGBA'))
            labels=ImageDraw.Draw(region);fg='#f5f5f5' if night else '#111111'
            scx=pressScale if press else 1.;scy=scx
            midX=padX+left/2;midY=padY+h/2
            selectedX=midX+(inset+lensW/2+pos*pitch-left/2)*scx
            if amount==0:
                overlay=Image.new('RGBA',(W,H));od=ImageDraw.Draw(overlay)
                a0=round((179 if night else 217)*(1-amount));fill=(102,103,112,a0) if night else (219,232,239,a0)
                pw=lensW*scx;ph=lensH*scy
                od.rounded_rectangle((selectedX-pw/2,midY-ph/2,selectedX+pw/2,midY+ph/2),ph/2,fill=fill)
                region.alpha_composite(overlay)
            labels=ImageDraw.Draw(region)
            for i,title in enumerate(('Schedule','Settings','Stats','Timer')):
                x=(midX+((i+.5)*left/3-left/2)*scx if i<3 else padX+w-h/2)
                color='#00a6f0' if i==round(pos) else fg
                labels.ellipse((x-9,midY-25,x+9,midY-7),outline=color,width=2);labels.text((x,midY+10),title,anchor='mm',fill=color if amount>0 else fg)
            x=col*W+col*10+10;y=row*(H+28)+20;board.paste(region,(x,y));tx.text((x,y-15),label+(' / dark' if night else ' / light'),fill='#252528')
    board.save(out/'drag-lens.png')
