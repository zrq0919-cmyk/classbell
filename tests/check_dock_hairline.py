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
# Read actual pixels from a narrow inset band; the normal identifies each
# diagonal shoulder rather than treating screen-space corners as a rectangle.
def direction_samples(a,level,d):
    h,w=a.shape[:2];left=round(219*d);bands=[]
    for x0,W,circle in ((0,left,False),(w-h,h,True)):
        row,col=np.indices((h,W))
        X=col+.5-W/2;Y=row+.5-h/2
        b=h/2
        if circle:
            r=np.hypot(X,Y);sgn=r-b;facing=(Y/np.maximum(.0001,r))**2
        else:
            cap=min(W/2,b*1.1);u=np.maximum(0,(abs(X)-W/2+cap)/cap)
            k=np.maximum(0,1-u);ease=1-k**8;v=Y/b
            r=np.sqrt(u*u*ease+v*v);g=u*(ease+4*u*k**7)*b/cap;grad=np.hypot(g,v)
            sgn=np.where(u>0,(r-1)*b*r/np.maximum(.0001,grad),abs(Y)-b)
            facing=np.where(u>0,(v/np.maximum(.0001,grad))**2,1)
        patch=a[:,x0:x0+W]
        alpha=patch[:,:,3]/255
        lum=patch[:,:,:3].mean(axis=2)*alpha+level*(1-alpha)
        edge=(alpha>=225/255)&(sgn<0)&(sgn>-.80*d)
        sides=[float(np.median(lum[edge&(facing<.04)&((X*sign)>0)])) for sign in (-1,1)]
        corners=[float(np.median(lum[edge&(facing>.40)&(facing<.60)&(X*sx>0)&(Y*sy>0)])) for sy in (-1,1) for sx in (-1,1)]
        rails=[float(lum[0,W//2]),float(lum[-1,W//2])]
        bands.append((sides,corners,rails))
    return bands

for level in (215,242,255):
    for d in (2.,3.,4.):
        after=render(new,level,d);before=render(old,level,d)
        for (sides,corners,rails),(oldSides,oldCorners,oldRails) in zip(direction_samples(after,level,d),direction_samples(before,level,d)):
            assert np.isfinite(sides+corners+rails).all()
            assert max(sides)<min(corners)-10,(level,d,sides,corners)
            assert max(sides)<min(rails)-2,(level,d,sides,rails)
            assert min(corners)>=max(rails)+3,(level,d,corners,rails)
            assert max(corners)<=level-5,(level,d,corners)
            assert np.allclose(oldRails,rails,atol=1),"top/bottom retain 075"
            assert max(sides)<=max(oldSides)+1 and min(corners)>=min(oldCorners)-1.5
        if d==2.:
            print(f'{level} / 2x left: sides/diagonals/rails {direction_samples(after,level,d)[0]}')
print('18 actual left/right shell groups: darker side poles, lighter four corners, retained continuous dark rails')

# 4x density resolves the small inward movement of the peak. Compare
# top/bottom of both shapes, not merely the brightest value anywhere.
for level in (215,242,255):
    d=4.;before=render(old,level,d);after=render(new,level,d)
    h,w=after.shape[:2]
    for x in (round(219*d)//2,w-h//2):
        for y,sign in ((0,1),(h-1,-1)):
            a=np.array([pixel(after,x,y+sign*i,level) for i in range(12)])
            b=np.array([pixel(before,x,y+sign*i,level) for i in range(12)])
            assert np.argmax(a)>np.argmax(b),(level,x,y,a,b)
            assert a.max()>=b.max()+2,(level,x,y,a,b)
            assert a[0]<=level-15 and a.max()>=a[0]+18
            assert np.array_equal(a[9:],b[9:]),"no broader interior light"
            if x==round(219*d)//2 and y==0:
                print(f'{level} / 4x: peak {(np.argmax(b)+.5)/d:.3f}→{(np.argmax(a)+.5)/d:.3f}dp, {b.max():.1f}→{a.max():.1f}; outer {a[0]:.1f}')
print('12 resolved highlight tests: inward peak, increased inner glint, unchanged distant interior')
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

    angular=Image.new('RGB',(770,845),'#f5f5f5');text=ImageDraw.Draw(angular)
    for i,level in enumerate((215,242,255)):
        for j,eff in enumerate((old,new)):
            a=render(eff,level,2.);x=15+j*380;y=10+i*275
            rgba=Image.fromarray(a.astype('uint8'),'RGBA')
            bg=Image.new('RGBA',rgba.size,(level,level,level,255));bg.alpha_composite(rgba)
            text.text((x,y),f'{"0.7.5" if not j else "New ridge" } / background {level}',fill='black')
            angular.paste(bg.resize((350,63),Image.Resampling.LANCZOS),(x,y+20))
            # Real cap crop at 2x display scale, not an illustrated contour.
            angular.paste(bg.crop((0,0,62,100)).resize((105,168),Image.Resampling.NEAREST),(x,y+90))
            text.text((x+117,y+100),'Top/bottom: dark fine rim',fill='black')
            text.text((x+117,y+122),'Outer left/right: deeper',fill='black')
            text.text((x+117,y+144),'Diagonal shoulders: lighter',fill='black')
    # Three rows need room for the final enlarged tip.
    angular.save(out/'angular-ab.png')

    ridges=Image.new('RGB',(800,570),'#eeeeee');text=ImageDraw.Draw(ridges)
    for i,(level,night) in enumerate(((215,False),(242,False),(35,True))):
        for j,eff in enumerate((old,new)):
            a=render(eff,level,4.,night);x=18+j*390;y=15+i*185
            im=Image.fromarray(a.astype('uint8'),'RGBA')
            bg=Image.new('RGBA',im.size,(level,level,level,255));bg.alpha_composite(im)
            text.text((x,y),f'{"0.7.6" if j==0 else "New"} / {"dark" if night else f"light {level}"}',fill='black')
            ridges.paste(bg.resize((350,64),Image.Resampling.LANCZOS),(x,y+19))
            c=round(219*4)//2
            ridges.paste(bg.crop((c-23,0,c+23,12)).resize((350,90),Image.Resampling.NEAREST),(x,y+88))
    ridges.save(out/'ridge-ab.png')
