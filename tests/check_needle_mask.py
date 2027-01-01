"""Raster-check the dial's dedicated text-depth needle mask, not the dial/text."""
from pathlib import Path
import re
import numpy as np
import skia

source=Path("src/cn/rickystudio/classbell/ClockFace.java").read_text(encoding="utf8")
m=re.search(r"textDepthMask=new RadialGradient\(0,0,1,new int\[\]\{([^}]+)\},new float\[\]\{([^}]+)\}",source)
assert m
colors=[int(v.strip(),16) for v in m.group(1).split(",")]
positions=[float(v.strip().removesuffix("f")) for v in m.group(2).split(",")]
assert colors==[0x7affffff,0x7affffff,0x3dffffff,0x00ffffff] and positions==[0,.50,.76,1]
count=0
for density in (1.,2.,3.5):
    for needle in (0xff00a6f0,0xff68727a,0xff9ca8b1):
        n=round(400*density)
        surface=skia.Surface(n,n);c=surface.getCanvas();c.clear(0);c.scale(n/400,n/400)
        # Use actual vertical needle width/extent and an ellipse centered in
        # the countdown text area. DstOut applies only to its transparent layer.
        c.drawLine(200,196,200,49,skia.Paint(Color=needle,StrokeWidth=3.1,AntiAlias=True,StrokeCap=skia.Paint.kRound_Cap))
        before=surface.makeImageSnapshot().toarray(colorType=skia.ColorType.kRGBA_8888_ColorType)
        mask=skia.GradientShader.MakeRadial(skia.Point(0,0),1,colors,positions,skia.TileMode.kClamp)
        c.save();c.translate(200,136);c.scale(80,32)
        c.drawCircle(0,0,1,skia.Paint(Shader=mask,BlendMode=skia.BlendMode.kDstOut,AntiAlias=True));c.restore()
        after=surface.makeImageSnapshot().toarray(colorType=skia.ColorType.kRGBA_8888_ColorType)
        alpha=after[:,:,3];old=before[:,:,3]
        col=round(200*density)
        center=alpha[round(136*density),col]/old[round(136*density),col]
        assert .50<=center<=.55,center
        outside=np.abs(np.arange(n)/density-136)>33
        assert np.array_equal(alpha[outside],old[outside]),"other needle areas dimmed"
        assert np.array_equal(alpha>0,old>0),"attenuation changed needle silhouette"
        # Soft taper returns toward the original full opacity at its boundary.
        sample=[alpha[round((136+r)*density),col]/old[round((136+r)*density),col] for r in (0,16,24,31,33)]
        assert np.all(np.diff(sample)>=-.015) and sample[-1]==1,sample
        count+=1
print("Needle text-depth mask:",count,"actual local DstOut raster cases: 48% center, monotonic tapered alpha, unchanged silhouette and outside area")
