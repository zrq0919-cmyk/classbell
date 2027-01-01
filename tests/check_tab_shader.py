"""Optional desktop Skia check. Pass the previous AGSL path, optionally an output directory for comparison PNGs. No device timings."""
from pathlib import Path
import sys
import numpy as np
import skia

old, new = [skia.RuntimeEffect.MakeForShader(Path(p).read_text(encoding='utf-8'))
            for p in (sys.argv[1], 'res/raw/prism_split.agsl')]
has_single = 'uniform float single;' in Path(sys.argv[1]).read_text(encoding='utf-8')
has_blend = 'tabWeight' in Path(sys.argv[1]).read_text(encoding='utf-8')
w, h = 554, 100
rng = np.random.default_rng(29)
def texture():
    pixels = rng.integers(0, 256, (h,w,4), dtype=np.uint8)
    pixels[:,:,3] = 255
    return skia.Image.fromarray(pixels, copy=True).makeShader()
left, right = (texture(), texture()), (texture(), texture())

def render(effect, night, pressed, extended, weight):
    builder = skia.RuntimeShaderBuilder(effect)
    tint = [.218,.218,.245,.48] if night else [244/255]*3+[147/255]
    params = dict(size=[float(w),float(h)], density=2., leftWidth=438., tint=tint,
                  leftScale=[.935,.90] if pressed == 1 else [1.,1.],
                  rightScale=[.935,.90] if pressed == 2 else [1.,1.],
                  contrast=(-.4 if night else .4) if extended else 0.,
                  fidelity=float(extended), saturation=1.925 if night else 2.1,
                  rim=.35 if night else .6, hairline=0. if night else .35)
    if effect is new or has_single: params['single']=0.
    if effect is new or has_blend:
        params['tabWeight'] = float(weight)
        builder.setChild('previousSource',left[0])
        builder.setChild('previousHaze',left[1])
    for key,val in params.items():
        builder.setUniform(key,val)
    pair = right if effect is new or has_blend or weight else left
    builder.setChild('source',pair[0])
    builder.setChild('haze',pair[1])
    if any(c.name=='dragGlyphs' for c in effect.children()):builder.setChild('dragGlyphs',skia.Shaders.Color(skia.ColorTRANSPARENT))
    surface = skia.Surface(w,h)
    surface.getCanvas().clear(0)
    surface.getCanvas().drawRect(skia.Rect.MakeWH(w,h),skia.Paint(Shader=builder.makeShader()))
    return surface.makeImageSnapshot().toarray().astype(np.int16)

def canvas_mask(press):
    # Same normalized Canvas path as DockSilhouette; independently rasterized.
    surface = skia.Surface(w,h); c=surface.getCanvas();c.clear(0)
    p=skia.Path()
    for side, x, W in ((1,0,438),(2,454,100)):
        b=50.;a=min(55.,W/2)
        sx,sy=(.935,.90) if press==side else (1.,1.)
        if side==2:
            p.addOval(skia.Rect.MakeXYWH(x+W*(1-sx)/2,b*(1-sy),W*sx,2*b*sy));continue
        X=lambda u:x+W/2+(u-W/2)*sx
        Y=lambda v:b+(v-b)*sy
        angles=np.linspace(0,np.pi/2,33)
        U=np.sin(angles);V=np.sqrt(np.maximum(0,1-U*U*(1-(1-U)**8)))
        p.moveTo(X(a),Y(0));p.lineTo(X(W-a),Y(0))
        for ux,vy in zip(U[1:],V[1:]):p.lineTo(X(W-a+a*ux),Y(b-b*vy))
        for ux,vy in zip(U[-2::-1],V[-2::-1]):p.lineTo(X(W-a+a*ux),Y(b+b*vy))
        p.lineTo(X(a),Y(2*b))
        for ux,vy in zip(U[1:],V[1:]):p.lineTo(X(a-a*ux),Y(b+b*vy))
        for ux,vy in zip(U[-2::-1],V[-2::-1]):p.lineTo(X(a-a*ux),Y(b-b*vy))
        p.close()
    c.drawPath(p,skia.Paint(Color=skia.ColorWHITE,AntiAlias=True))
    return surface.makeImageSnapshot().toarray()[:,:,3].astype(int)
samples=changed=frames=core_delta=0
canvas=[canvas_mask(i) for i in range(3)]
for dark in (False,True):
    for press in (0,1,2):
        for extended in (False,True):
            args=dark,press,extended
            mid=render(new,*args,.5)
            for k in ((0,.25,.5,.75,1) if has_blend else (0,1)):
                before=render(old,*args,k);after=render(new,*args,k)
                delta=np.abs(after-before);samples+=w*h;frames+=1
                changed+=int(delta.any(axis=2).sum())
                # Deliberate optical delta must not alter unobstructed central
                # material or the timer's interior. Pressed positions included.
                core_delta=max(core_delta,int(delta[23:77,100:330].max()),
                               int(delta[39:61,490:518].max()))
                assert core_delta <= (0 if has_blend else 1),core_delta
                alpha=after[:,:,3]
                assert not alpha[:,438:454].any()
                assert np.all(alpha[:1,:5]==0) and np.all(alpha[-1:,-5:]==0)
                # No coverage changed on the circle; antialias rasterizers may
                # quantize one thin row differently. Binary contour disagreement
                # with the software fallback must be < 0.1% of the sample.
                assert np.abs(before[:,454:,3]-alpha[:,454:]).max()<=1
                xor=np.count_nonzero((alpha>=128)!=(canvas[press]>=128))
                assert xor < np.ceil(.001*w*h),(press,xor)
                if k in (0,1):assert np.any(after != mid)
                if dark and has_single:assert not delta.any(),"dark mode unchanged from 0.7.4"
assert changed>0, "expected a visible optical adjustment"
print(f'Desktop Skia {skia.__version__}: {frames} frames, {samples} pixels, {changed} edge/cap sample changes; central material max delta {core_delta}, circle alpha, gap and fallback contour passed')
# Neutral input isolates edge illumination from the backdrop.
def flat(level):
    p=np.full((h,w,4),level,np.uint8);p[:,:,3]=255
    return skia.Image.fromarray(p,copy=True).makeShader()
flat_image=flat(242);left=right=(flat_image,flat_image)
def color_at(im,x,y):return float(im[y,x,:3].mean())
for night in (False,True):
    im=render(new,night,0,True,1);before=render(old,night,0,True,1)
    side=color_at(im,552,50);top=color_at(im,503,0);bot=color_at(im,503,99)
    diagonal=color_at(im,538,15);mid=color_at(im,503,50)
    if not night:
        # First visible pixel of the edge must be darker than the backdrop,
        # rather than just darker than the former near-white glint.
        for x in (219,503):
            for edge,inner in ((0,2),(99,97)):
                outer=color_at(im,x,edge);glint=color_at(im,x,inner)
                assert im[edge,x,3]>=240
                assert outer<=242-15 and glint>=outer+15 and glint>=mid,(x,edge,outer,glint,mid)
        assert 160<=side<242
        if has_single:assert side<=color_at(before,552,50)+1
    else:
        assert top>diagonal>side and abs(top-bot)<2 and mid>side
        if has_single:assert np.array_equal(im,before)
    print(f'{"dark" if night else "light"}: top/bottom {top:.1f}/{bot:.1f}, inner glint {color_at(im,503,2):.1f}, side {side:.1f}, center {mid:.1f}')
if len(sys.argv)>2:
    from PIL import Image,ImageDraw
    folder=Path(sys.argv[2]);folder.mkdir(parents=True,exist_ok=True)
    board=Image.new("RGB",(594,550),"#eeeeef");labels=ImageDraw.Draw(board)
    for row,(night,effect,label) in enumerate(((False,old,"Light / before"),(False,new,"Light / after"),(True,old,"Dark / before"),(True,new,"Dark / after"))):
        level=46 if night else 215
        content=np.full((h,w,4),level,np.uint8);content[:,:,3]=255
        for j in range(9,100,27):content[j:j+2,:,:3]=level-24 if not night else level+24
        sharp=skia.Image.fromarray(content,copy=True).makeShader();left=right=(sharp,flat(level))
        pic=render(effect,night,0,True,1)
        box=Image.fromarray(content,"RGBA");box.alpha_composite(Image.fromarray(pic[:,:,[2,1,0,3]].astype(np.uint8),"RGBA"))
        labels.text((19,row*136+4),label,fill="#36363a");board.paste(box,(20,row*136+23))
    board.save(folder/'optics-ab.png')
