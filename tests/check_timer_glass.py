"""Check the same SheetGlass parameter set: single=1 capsule, single=2 circle."""
from pathlib import Path
import sys
import numpy as np
import skia
from PIL import Image,ImageDraw

program=Path("res/raw/prism_split.agsl").read_text(encoding="utf8")
effect=skia.RuntimeEffect.MakeForShader(program)
sheet=Path("src/cn/rickystudio/classbell/SheetGlass.java").read_text(encoding="utf8")
entry="half4 main(float2 p){return dockMaterial(p);}"
assert 'full.indexOf("bool globalLens()")' in sheet and entry in sheet
assert "half4 rest=dockMaterial(p);" in program and "if(single>0.5||" in program
# Execute the shipping source specialization rather than reimplement it in Python.
import subprocess
folder=Path("out/action-source")
folder.mkdir(parents=True,exist_ok=True)
method=sheet[sheet.index("  static String actionSource("):sheet.index("  static synchronized java.util.List<Runnable> finishPending")]
fixture=folder/"ActionSource.java"
fixture.write_text("""class ActionSource {
 public static void main(String[] args)throws Exception{
  String full=java.nio.file.Files.readString(java.nio.file.Path.of(args[0]));
  System.out.print(actionSource(full,full.indexOf("bool globalLens()")));
 }
"""+method+"}",encoding="utf8")
actual=subprocess.check_output(["java","-Dfile.encoding=UTF-8",str(fixture),"res/raw/prism_split.agsl"]).decode("utf8")
assert "bool globalLens()" not in actual and "tabWeight<1.0" not in actual
buttons=skia.RuntimeEffect.MakeForShader(actual)
old=skia.RuntimeEffect.MakeForShader(Path(sys.argv[2]).read_text(encoding="utf8")) if len(sys.argv)>2 else None
def render(w,h,d,night,active,circle=False,shader=effect,timer=False,scene=None,amount=0.):
    panel=(36,36,40) if night else (255,255,255)
    fill=(21,175,241) if timer else (0,166,240) if active else (52,52,56) if night else (232,233,238)
    if timer:active=True
    builder=skia.RuntimeShaderBuilder(shader)
    solid=skia.Shaders.Color(skia.Color(*panel)) if scene is None else skia.Image.fromarray(np.ascontiguousarray(scene),colorType=skia.ColorType.kRGBA_8888_ColorType).makeShader(skia.TileMode.kClamp,skia.TileMode.kClamp)
    for k in ("source","haze","previousSource","previousHaze"):builder.setChild(k,solid)
    builder.setChild("dragGlyphs",skia.Shaders.Color(skia.ColorTRANSPARENT))
    # One parameter set, exactly SheetGlass. The sole difference is shape.
    for k,v in dict(single=2. if circle else 1.,size=[float(w),float(h)],leftWidth=float(w),density=float(d),leftScale=[1.,1.],rightScale=[1.,1.],contrast=0.,fidelity=1.,saturation=1.,tabWeight=1.,dragLensMix=0.,dragGlyphReady=0.,dragLensRight=0.,hairline=0. if night else .35,rim=(.16 if night else .25) if active else (.35 if night else .60),tint=[v/255 for v in fill]+[1. if active else .84]).items():builder.setUniform(k,v)
    if shader==buttons:builder.setUniform("actionBackdrop",[*[v/255 for v in panel],amount])
    surface=skia.Surface(w,h)
    canvas=surface.getCanvas();canvas.clear(0)
    canvas.drawRect(skia.Rect.MakeWH(w,h),skia.Paint(Shader=builder.makeShader()))
    a=surface.makeImageSnapshot().toarray(colorType=skia.ColorType.kRGBA_8888_ColorType)
    return a,panel,fill

count=0;unchanged=0
for d in (1.,2.,3.5):
    for dp in (48,90):
        n=round(dp*.86*d)|1
        for night in (False,True):
            for active in (False,True):
                a,panel,fill=render(n,n,d,night,active,True,timer=True)
                specialized,_,_=render(n,n,d,night,active,True,buttons,timer=True)
                assert np.array_equal(a,specialized),"changed timer material"
                for blue in (False,True):
                    expected,_,_=render(2*n+1,n,d,night,blue)
                    actual,_,_=render(2*n+1,n,d,night,blue,False,buttons)
                    assert np.array_equal(expected,actual),"changed sheet material"
                twin,_,_=render(n,n,d,night,not active,True,timer=True)
                assert np.array_equal(a,twin),"both states exactly same blue material"
                ref,_,_=render(2*n+1,n,d,night,True,timer=True)
                # Both the ordinary Confirm/Cancel and circle use identical
                # vertical center-line shading, normal, color and ridge.
                assert np.array_equal(a[:,n//2],ref[:,n]),(n,d,night,active,np.abs(a[:,n//2].astype(int)-ref[:,n].astype(int)).max())
                if old is not None:
                    prev,_,_=render(2*n+1,n,d,night,active,False,old)
                    normal,_,_=render(2*n+1,n,d,night,active)
                    assert np.array_equal(normal,prev),"regression in ordinary capsule"
                    unchanged+=1
                alpha=a[:,:,3];assert alpha[0,0]==alpha[-1,-1]==0
                assert alpha[n//2,n//2]==255
                yy,xx=np.mgrid[:n,:n]
                signed=np.sqrt((xx+.5-n/2)**2+(yy+.5-n/2)**2)-n/2
                expected=np.rint(np.clip(.5-signed,0,1)*255)
                assert np.abs(alpha.astype(float)-expected).max()<=1,"true circular mask"
                mid=a[n//2,n//2,:3].astype(float)
                expected=np.array(fill)
                assert np.abs(mid-expected).max()<=1
                depth=max(1,round(3*d))
                assert a[:depth,n//2,:3].mean(axis=1).max()>mid.mean()
                assert a[n//2,0,:3].mean()<mid.mean()
                count+=1
print("Sheet entry:",count*3,"identical rasters. Timer glass:",count,"true circle renders; identical center-axis shading to ordinary sheet action; original ordinary capsules unchanged:",unchanged)
# Execute the actual specialized renderer on a changing synthetic content
# strip. A uniform source keeps the original blue and ridge; a real stripe
# shows through the fixed glass and follows scroll in both themes.
for night in (False,True):
    for active in (False,True):
        base,panel,_=render(260,100,2.,night,active,False,buttons)
        scene=np.full((100,260,4),255,dtype=np.uint8);scene[:,:,:3]=panel
        amount=.38 if active else .34
        uniform,_,_=render(260,100,2.,night,active,False,buttons,scene=scene,amount=amount)
        assert np.abs(base.astype(int)-uniform.astype(int)).max()<=1,"uniform background must keep old material"
        ink=245 if night else 20
        scene[38:62,70:115,:3]=ink
        first,_,_=render(260,100,2.,night,active,False,buttons,scene=scene,amount=amount)
        scene[:,:,:3]=panel;scene[38:62,145:190,:3]=ink
        second,_,_=render(260,100,2.,night,active,False,buttons,scene=scene,amount=amount)
        assert np.abs(first[48,90,:3].astype(int)-base[48,90,:3].astype(int)).max()>30,"visible scene contrast"
        assert np.abs(first[48,90,:3].astype(int)-second[48,90,:3].astype(int)).max()>30,"source changes under fixed glass"
        assert np.array_equal(first[:,:,3],second[:,:,3]),"unchanged silhouette"
print("Live sheet glass: both actions and themes pass base-color, scene-transmission, source-motion and mask raster checks")
if len(sys.argv)>1:
    board=Image.new("RGB",(720,430),(232,232,235))
    for j,night in enumerate((False,True)):
        n=155
        for i,active in enumerate((False,True)):
            a,_,_=render(n,n,2.,night,active,True,timer=True)
            bg=(16,16,19) if night else (242,242,247)
            tile=Image.new("RGBA",(360,215),bg+(255,))
            tile.alpha_composite(Image.fromarray(a,"RGBA"),((360-n)//2,(215-n)//2))
            draw=ImageDraw.Draw(tile);x,y=180,215/2;s=n/.86/100
            ink=(255,255,255)
            if active:draw.rounded_rectangle((x-13*s,y-13*s,x+13*s,y+13*s),3*s,fill=ink)
            else:draw.polygon(((x-10*s,y-16*s),(x+17*s,y),(x-10*s,y+16*s)),fill=ink)
            board.paste(tile.convert("RGB"),(i*360,j*215))
    board.save(sys.argv[1])
