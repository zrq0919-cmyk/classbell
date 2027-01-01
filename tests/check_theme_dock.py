"""Offline APK shader handoff on synthetic scenes. No Android compositor or timing."""
from pathlib import Path
from zipfile import ZipFile
import sys
import numpy as np
import skia
from check_theme_wave import texture, RGBA


def effect(apk, path):
    source = apk.read(path)
    assert Path(path).read_bytes() == source
    return skia.RuntimeEffect.MakeForShader(source.decode())


def blur(pixels, radius):
    # Same clamped integer box passes as the expanded 2x-density haze channel.
    for axis in [1, 0] * 3:
        pad = [(0, 0)] * 3
        pad[axis] = (radius + 1, radius)
        sums = np.cumsum(np.pad(pixels, pad, mode='edge'), axis=axis, dtype=np.int32)
        pixels = ((np.take(sums, np.arange(pixels.shape[axis]) + 2*radius+1, axis)
                   - np.take(sums, np.arange(pixels.shape[axis]), axis)) // (2*radius+1)).astype(np.uint8)
    return pixels


def scene(w, h, x, y, dark, press):
    yy, xx = np.indices((h, w))
    level = np.where((xx // 29 + yy // 37) % 2, 90, 25)
    bg = np.full((h, w, 4), 255, np.uint8)
    bg[:, :, :3] = (level if dark else 255-level)[:, :, None]
    patch = np.pad(bg, ((96,96),(96,96),(0,0)), mode='edge')[y:y+292:2,x:x+746:2].copy()
    matrix = skia.Matrix.Scale(2., 2.)
    matrix.postTranslate(-96., -96.)
    sharp, haze = [texture(a).makeWithLocalMatrix(matrix) for a in (patch, blur(patch, 16))]
    b = skia.RuntimeShaderBuilder(glass)
    for name, child in [('source', sharp), ('haze', haze), ('previousSource', sharp), ('previousHaze', haze)]:
        b.setChild(name, child)
    if any(c.name=='dragGlyphs' for c in glass.children()):b.setChild('dragGlyphs',skia.Shaders.Color(skia.ColorTRANSPARENT))
    params = dict(single=0.,size=[554.,100.], density=2., leftWidth=438.,
                  leftScale=[.935,.90] if press == 1 else [1.,1.],
                  rightScale=[.935,.90] if press == 2 else [1.,1.],
                  tint=[.218,.218,.245,.48] if dark else [244/255]*3+[147/255],
                  contrast=-.4 if dark else .4, fidelity=1., saturation=1.925 if dark else 2.1,
                  rim=.35 if dark else .6, hairline=0. if dark else .35, tabWeight=1.)
    for k, v in params.items():
        b.setUniform(k, v)
    surface = skia.Surface(554, 100)
    surface.getCanvas().clear(0)
    surface.getCanvas().drawPaint(skia.Paint(Shader=b.makeShader()))
    dock = surface.makeImageSnapshot()
    alpha = dock.toarray()[:, :, 3]
    assert not alpha[:,446].any() and alpha[50,219] == alpha[50,504] == 255
    full = skia.Surface(w, h)
    canvas = full.getCanvas()
    canvas.drawImage(skia.Image.fromarray(bg, colorType=RGBA, copy=True), 0, 0)
    canvas.drawImage(dock, x, y)
    result = full.makeImageSnapshot().toarray(colorType=RGBA)
    assert np.array_equal(result[y:y+100,x+446], bg[y:y+100,x+446])
    return result


def dock_region(old, new, w, h, x, y, p):
    # Evaluate the full-scene shader only over the dock bounds, keeping world coordinates.
    b = skia.RuntimeShaderBuilder(wave)
    b.setChild("sourceScene", old)
    b.setChild("targetScene", new)
    b.setUniform("size", [float(w), float(h)])
    b.setUniform("origin", [float(x+226), float(y-120)])
    b.setUniform("progress", p)
    surface = skia.Surface(554,100)
    canvas = surface.getCanvas()
    canvas.clear(0)
    canvas.translate(-x,-y)
    canvas.drawRect(skia.Rect.MakeWH(w,h),skia.Paint(Shader=b.makeShader()))
    return surface.makeImageSnapshot().toarray(colorType=RGBA)


with ZipFile(sys.argv[1]) as apk:
    glass = effect(apk, 'res/raw/prism_split.agsl')
    wave = effect(apk, 'res/raw/theme_wave.agsl')
frames = 0
for w,h,inset in [(720,1280,0),(1280,720,24)]:
    x = (w-554)//2 if w<h else w-554-38
    y = h-100-2*max(7,inset)
    for dark in [False,True]:
        a = scene(w,h,x,y,dark,1 if dark else 2)
        b = scene(w,h,x,y,not dark,0)
        c = scene(w,h,x,y,dark,0)
        for start,end in [(a,b),(b,c)]:
            old,new = texture(start),texture(end)
            start, end = (a0[y:y+100,x:x+554] for a0 in (start,end))
            for p in [0.,.18,.25,.30,.34,1.]:
                frame = dock_region(old,new,w,h,x,y,p)
                frames += 1
                assert (frame[:,:,3] == 255).all()
                if p in (0.,1.):
                    assert np.array_equal(frame, end if p else start)
                else:
                    assert not np.array_equal(frame,start) and not np.array_equal(frame,end)
print(f'APK AGSL desktop composition: {frames} frames, portrait/landscape, 7/24dp offsets, both directions, opaque dock regions, exact reversal endpoints and transparent dock gap passed')
