"""Optional Skia rendering regression for the packaged AGSL. No phone timings.
Run from the project root with Python, numpy and skia-python.
"""
from pathlib import Path

import numpy as np
import skia

RGBA = skia.kRGBA_8888_ColorType
EFFECT = skia.RuntimeEffect.MakeForShader(Path("res/raw/theme_wave.agsl").read_text(encoding="utf-8"))


def texture(pixels):
    image = skia.Image.fromarray(pixels, colorType=RGBA, copy=True)
    return image.makeShader(samplingOptions=skia.SamplingOptions(skia.FilterMode.kLinear))


def render(source, target, width, height, origin, progress, effect=EFFECT):
    builder = skia.RuntimeShaderBuilder(effect)
    builder.setChild("sourceScene", source)
    builder.setChild("targetScene", target)
    builder.setUniform("size", [float(width), float(height)])
    builder.setUniform("origin", [float(v) for v in origin])
    builder.setUniform("progress", float(progress))
    surface = skia.Surface(width, height)
    surface.getCanvas().drawPaint(skia.Paint(Shader=builder.makeShader()))
    return surface.makeImageSnapshot().toarray(colorType=RGBA)


def test_wave():
    endpoints = frames = 0
    for w, h in [(160, 320), (320, 160)]:
        y, x = np.indices((h, w))
        # Identical neutral grid in opposite polarities. Any colour comes from the wave.
        level = np.where((x % 17 < 2) | (y % 23 < 3), 106, 12)
        dark = np.full((h, w, 4), 255, dtype=np.uint8)
        dark[:, :, :3] = level[:, :, None]
        light = dark.copy()
        light[:, :, :3] = 255 - dark[:, :, :3]
        for start, end in [(dark, light), (light, dark)]:
            source, target = texture(start), texture(end)
            for origin in [(0, 0), (w, 0), (0, h), (w, h), (w / 2, h / 2), (.8*w, .3*h)]:
                def at(p):
                    return render(source, target, w, h, origin, p)

                assert np.array_equal(at(0), start)
                assert np.array_equal(at(1), end)
                endpoints += 2 * w * h
                seen = []
                for t in [.25, .5, .75]:
                    result = at(t)
                    assert np.all(result[:, :, 3] == 255)
                    assert np.any(np.ptp(result[:, :, :3], axis=2) > 10), (origin, t)
                    seen.append(np.mean(result[:, :, 1] > 128))
                    frames += 1
                assert seen[0] < seen[1] < seen[2] if start is dark else seen[0] > seen[1] > seen[2]
                assert np.array_equal(at(.5), at(.5))
    print(f"Skia {skia.__version__}: {endpoints} exact endpoint pixels, "
          f"{frames} intermediate frames, opacity, colour, progression and determinism passed")


if __name__ == "__main__":
    test_wave()
