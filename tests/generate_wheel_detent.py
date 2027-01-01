"""Original very short mechanical UI detent; deterministic, non-musical filtered noise."""
import io, math, random, struct, sys, wave
from pathlib import Path
path = Path(__file__).resolve().parents[1]/'res/raw/wheel_detent.wav'
rate = 24000
rng = random.Random(8361)
samples = []
prev = smooth = 0.0
# Two tightly spaced contact impulses with no tones, reverb or loop.
for i in range(int(.026 * rate)):
    t = i / rate
    noise = rng.uniform(-1,1)
    hp = noise-prev
    prev = noise
    smooth = .44*smooth+.56*hp
    impulse = 0.9*math.exp(-t/.0034)
    if t >= .005: impulse += .27*math.exp(-(t-.005)/.0048)
    edge = min(1,t/.00065,max(0,(.026-t)/.003))
    samples.append(int(max(-.48,min(.48,smooth*.49*impulse*edge))*32767))
buf = io.BytesIO()
with wave.open(buf,'wb') as f:
    f.setparams((1,2,rate,len(samples),'NONE','not compressed'))
    f.writeframes(struct.pack('<'+'h'*len(samples),*samples))
if '--check' in sys.argv:
    assert path.read_bytes() == buf.getvalue(), 'wheel detent differs'
else:
    path.write_bytes(buf.getvalue())
