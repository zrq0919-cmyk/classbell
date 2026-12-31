"""Optional desktop Skia check. Pass the unmodified 0.7.2 AGSL path. No device timings."""
from pathlib import Path
import sys
import numpy as np
import skia

old, new = [skia.RuntimeEffect.MakeForShader(Path(p).read_text(encoding='utf-8'))
            for p in (sys.argv[1], 'res/raw/prism_split.agsl')]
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
    if effect is new or has_blend:
        params['tabWeight'] = float(weight)
        builder.setChild('previousSource',left[0])
        builder.setChild('previousHaze',left[1])
    for key,val in params.items():
        builder.setUniform(key,val)
    pair = right if effect is new or has_blend or weight else left
    builder.setChild('source',pair[0])
    builder.setChild('haze',pair[1])
    surface = skia.Surface(w,h)
    surface.getCanvas().clear(0)
    surface.getCanvas().drawRect(skia.Rect.MakeWH(w,h),skia.Paint(Shader=builder.makeShader()))
    return surface.makeImageSnapshot().toarray().astype(np.int16)

samples = max_diff = changed = frames = 0
for dark in (False, True):
    for press in (0,1,2):
        for expanded in (False, True):
            args = dark,press,expanded
            mid = render(new,*args,.5)
            assert not mid[:,446,3].any()
            for endpoint in ((0,.25,.5,.75,1) if has_blend else (0,1)):
                frames += 1
                before = render(old,*args,endpoint)
                after = render(new,*args,endpoint)
                difference = np.abs(after-before)
                samples += w*h
                max_diff = max(max_diff,int(difference.max()))
                changed += int(difference.any(axis=2).sum())
                assert difference.max() <= (0 if has_blend else 1)
                assert not after[:,446,3].any() and after[:,:,3].max() == 255
                if endpoint in (0,1):
                    assert np.any(after != mid)
print(f'Desktop Skia {skia.__version__}: {frames} frames (277x50dp, 2x), {samples} pixels, {changed} changed, max channel delta {max_diff}; transparent gap checks passed')
