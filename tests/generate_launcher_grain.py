"""Generate the original, deterministic neutral micro-grain used only behind the icon."""
from pathlib import Path
import random,struct,zlib,sys
N=128
rng=random.Random(65536)
raw=bytearray()
for y in range(N):
    raw.append(0) # PNG unfiltered scanline
    for x in range(N):
        n=max(-.045,min(.045,rng.gauss(0,.024)))
        rgb=255 if n>0 else 0
        raw.extend((rgb,rgb,rgb,round(abs(n)*255)))
def chunk(kind,data):
    return struct.pack('>I',len(data))+kind+data+struct.pack('>I',zlib.crc32(kind+data)&0xffffffff)
png=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',N,N,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw,9))+chunk(b'IEND',b'')
out=Path('res/drawable-nodpi/launcher_grain.png')
if '--check' in sys.argv:
    assert out.read_bytes()==png,'launcher grain drift'
    assert max(raw[y*(N*4+1)+1+3+x*4] for y in range(N) for x in range(N))<=12
    print('Launcher grain: deterministic 128×128 grayscale, alpha ≤4.7%, no tint')
else:
    out.parent.mkdir(parents=True,exist_ok=True);out.write_bytes(png)
