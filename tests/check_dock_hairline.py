"""Prove the *outer* light-dock edge darkens its actual background. Desktop Skia."""
from pathlib import Path
import sys
import numpy as np
import skia
from PIL import Image,ImageDraw
old,new=[skia.RuntimeEffect.MakeForShader(Path(f).read_text(encoding='utf8')) for f in (sys.argv[1],'res/raw/prism_split.agsl')]

def render(effect,level,d,night=False,single=False,captureAlpha=255):
    h=round(50*d);left=round(219*d);w=left if single else left+round(8*d)+h
    b=skia.RuntimeShaderBuilder(effect);child=skia.Shaders.Color(skia.Color(level,level,level,captureAlpha))
    for name in ('source','haze','previousSource','previousHaze'):b.setChild(name,child)
    if any(c.name=='dragGlyphs' for c in effect.children()):b.setChild('dragGlyphs',skia.Shaders.Color(skia.ColorTRANSPARENT))
    args=dict(single=float(single),size=[float(w),float(h)],density=float(d),leftWidth=float(left),
              leftScale=[1.,1.],rightScale=[1.,1.],tint=[.218,.218,.245,.48] if night else [244/255]*3+[147/255],
              contrast=-.4 if night else .4,fidelity=1.,saturation=1.925 if night else 2.1,
              rim=.35 if night else .6,hairline=0. if night else .35,tabWeight=1.)
    for name,val in args.items():b.setUniform(name,val)
    s=skia.Surface(w,h);s.getCanvas().clear(0)
    s.getCanvas().drawRect(skia.Rect.MakeWH(w,h),skia.Paint(Shader=b.makeShader()))
    return s.makeImageSnapshot().toarray(colorType=skia.ColorType.kRGBA_8888_ColorType,alphaType=skia.AlphaType.kUnpremul_AlphaType).astype(int)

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
                i=round(1.6*d)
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
        edge=(alpha>=(225/255)*alpha.max())&(sgn<0)&(sgn>-.80*d)
        sides=[float(np.median(lum[edge&(facing<.04)&((X*sign)>0)])) for sign in (-1,1)]
        arcs=[float(np.mean(lum[edge&(facing<=.40)&(X*sign>0)])) for sign in (-1,1)]
        corners=[float(np.median(lum[edge&(facing>.40)&(facing<.60)&(X*sx>0)&(Y*sy>0)])) for sy in (-1,1) for sx in (-1,1)]
        rails=[float(lum[0,W//2]),float(lum[-1,W//2])]
        bands.append((sides,corners,rails,arcs))
    return bands

for level in (215,242,255):
    for d in (2.,3.,4.):
        after=render(new,level,d);before=render(old,level,d)
        for (sides,corners,rails,arcs),(oldSides,oldCorners,oldRails,oldArcs) in zip(direction_samples(after,level,d),direction_samples(before,level,d)):
            assert np.isfinite(sides+corners+rails).all()
            assert max(sides)<min(corners)-10,(level,d,sides,corners)
            assert max(sides)<min(rails)-2,(level,d,sides,rails)
            assert min(corners)>=max(rails)+3,(level,d,corners,rails)
            assert max(corners)<=level-5,(level,d,corners)
            assert np.allclose(oldRails,rails,atol=1),"top/bottom retain 075"
            assert min(np.array(oldArcs)-arcs)>=12,(level,d,oldArcs,arcs)
            assert min(corners)>=min(oldCorners)-2.5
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
            a=np.array([pixel(after,x,y+sign*i,level) for i in range(16)])
            b=np.array([pixel(before,x,y+sign*i,level) for i in range(16)])
            peak=lambda p:float(np.flatnonzero(p==p.max()).mean()+.5)/d
            baseline=a[-1]
            width=lambda p:np.count_nonzero(p>=baseline+(p.max()-baseline)*.5)/d
            assert .25<=peak(a)-peak(b)<=.75,(level,x,y,a,b)
            assert width(a)>=width(b)+.5,(level,x,y,width(a),width(b))
            assert a.max()>=b.max()+1,(level,x,y,a,b)
            assert a[0]<=level-15 and a.max()>=a[0]+18
            assert np.array_equal(a[13:],b[13:]),"no glow into main body"
            if x==round(219*d)//2 and y==0:
                print(f'{level} / 4x: peak {peak(b):.3f}→{peak(a):.3f}dp, wide {width(b):.2f}→{width(a):.2f}dp, {b.max():.1f}→{a.max():.1f}; outer {a[0]:.1f}')
print('12 resolved highlight tests: inward peak, increased inner glint, unchanged distant interior')
# Stress the material through premultiplied capture alpha and actual
# compositing over the same light viewport (normal Android capture is opaque).
for alpha in (128,192,255):
    a=render(new,244,3.5,captureAlpha=alpha);b=render(old,244,3.5,captureAlpha=alpha)
    for (sides,corners,rails,arcs),(os,oc,orr,oa) in zip(direction_samples(a,244,3.5),direction_samples(b,244,3.5)):
        assert min(np.array(oa)-arcs)>={128:2,192:6,255:12}[alpha],(alpha,oa,arcs)
        assert max(arcs)<min(corners)-12 and max(rails)<244-10
        assert np.array_equal(a[:,:,3],b[:,:,3])
        print(f'alpha {alpha}: side arc mean {np.mean(oa):.1f}→{np.mean(arcs):.1f}, corners {np.mean(corners):.1f}')
print('capture alpha + visible compositing: broad side arcs remain distinct')
def fallback(level,d):
    # Same Canvas path/table and three clipped light gradient strokes from
    # SharedGlass. Rasterized with Skia's Canvas, independently of AGSL.
    h=round(50*d);left=round(219*d);w=left+round(8*d)+h;b=h/2;a=min(left/2,b*1.10)
    u=np.sin(np.linspace(0,np.pi/2,33));v=np.sqrt(1-u*u*(1-(1-u)**8))
    path=skia.Path();path.moveTo(a,0);path.lineTo(left-a,0)
    for U,V in zip(u[1:],v[1:]):path.lineTo(left-a+a*U,b-b*V)
    for U,V in zip(u[-2::-1],v[-2::-1]):path.lineTo(left-a+a*U,b+b*V)
    path.lineTo(a,h)
    for U,V in zip(u[1:],v[1:]):path.lineTo(a-a*U,b+b*V)
    for U,V in zip(u[-2::-1],v[-2::-1]):path.lineTo(a-a*U,b-b*V)
    path.close();path.addOval(skia.Rect.MakeXYWH(w-h,0,h,h))
    surf=skia.Surface(w,h);c=surf.getCanvas();c.clear(0);c.save();c.clipPath(path,True)
    c.drawColor(skia.Color(level,level,level))
    def gradient(colors,positions):
        return skia.GradientShader.MakeLinear([(0,0),(0,h)],colors,positions,skia.TileMode.kClamp)
    c.drawRect(skia.Rect.MakeWH(w,h),skia.Paint(Shader=gradient([0xc6ffffff,0x83f4f4f4,0xbfe9ebef],None)))
    for width,colors in ((6.0,[0x47ffffff,0x20ffffff,0x00ffffff,0x20ffffff,0x47ffffff]),
                          (4.3,[0x99ffffff,0x20ffffff,0x00ffffff,0x20ffffff,0x99ffffff]),
                          (1.34,[skia.Color(level,level,level)]*5),
                          (1.34,[0x20000000,0x08000000,0x55000000,0x08000000,0x20000000])):
        c.drawPath(path,skia.Paint(AntiAlias=True,Style=skia.Paint.kStroke_Style,StrokeWidth=width*d,Shader=gradient(colors,[0,.15,.5,.85,1])))
    c.restore();return surf.makeImageSnapshot().toarray(colorType=skia.ColorType.kRGBA_8888_ColorType,alphaType=skia.AlphaType.kUnpremul_AlphaType).astype(int)
for level in (215,242,255):
    a=fallback(level,3.5);h,w=a.shape[:2]
    for sides,corners,rails,arcs in direction_samples(a,level,3.5):
        assert max(arcs)<min(corners)-12 and max(arcs)<min(rails)-2,(level,arcs,corners,rails)
        assert max(rails)<level-8,(level,rails)
    x=round(219*3.5)//2
    p=[pixel(a,x,y,level) for y in range(12)]
    assert max(p[3:8])>=p[0]+13 and sum(v>=max(p)-4 for v in p[3:9])>=3,(level,p)
    assert not a[:,round(219*3.5):w-h,3].any()
    print(f'Canvas {level}: arcs {direction_samples(a,level,3.5)[0][-1]}, rail/inner {p[0]:.1f}/{max(p[3:8]):.1f}')
print('Canvas low-API path: visible full side curves, wide shine, no outer casting')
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
            text.text((x,y),f'{"0.7.7" if j==0 else "New"} / {"dark" if night else f"light {level}"}',fill='black')
            ridges.paste(bg.resize((350,64),Image.Resampling.LANCZOS),(x,y+19))
            c=round(219*4)//2
            ridges.paste(bg.crop((c-23,0,c+23,16)).resize((350,90),Image.Resampling.NEAREST),(x,y+88))
    ridges.save(out/'ridge-ab.png')

    full=Image.new('RGB',(1060,690),'#f2f2f7');draw=ImageDraw.Draw(full)
    for i,(label,renderer) in enumerate((('0.7.7 original',lambda:render(old,244,3.5)),('New native',lambda:render(new,244,3.5)),('New Canvas fallback',lambda:fallback(244,3.5)))):
        a=renderer();hh,ww=a.shape[:2];x=(1060-ww)//2;y=30+i*225
        bg=Image.new('RGBA',(ww,hh),(244,244,244,255));bg.alpha_composite(Image.fromarray(a.astype('uint8'),'RGBA'))
        p=ImageDraw.Draw(bg);left=round(219*3.5)
        for pos,name,icon in ((left/6,'Schedule','■'),(left/2,'Settings','≡'),(left*5/6,'Stats','◔'),(ww-hh/2,'Timer','◷')):
            # Simple glyph geometry inserted only for a realistic reading scale.
            p.ellipse((pos-20,hh*.32-20,pos+20,hh*.32+20),outline='#171717',width=3)
            p.line((pos,hh*.32-13,pos,hh*.32+1,pos+12,hh*.32+1),fill='#171717',width=3)
            p.text((pos,hh*.71),name,anchor='mm',fill='#171717')
        draw.text((16,y-19),label,fill='black');full.paste(bg,(x,y))
    full.save(out/'normal-size-ab.png')
