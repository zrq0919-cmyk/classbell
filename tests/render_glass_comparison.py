"""Illustrative CPU comparison on the same synthetic grayscale backdrop.
Not Android/Flutter screenshots and not a GPU performance benchmark."""
from pathlib import Path
from PIL import Image,ImageDraw,ImageFilter
import numpy as np
S=2; W,H,P=342*S,62*S,48*S
left=(342-10-62)*S
N=H+2*P; M=W+2*P
Y,X=np.mgrid[0:N,0:M]
# Fixed high contrast areas and thin bars across and just outside the glass edge.
bg=np.clip(25+190*(X/M)+35*np.sin(Y/22)+20*np.sin((X+2*Y)/40),0,255).astype(np.uint8)
base=Image.fromarray(bg).convert("RGB");d=ImageDraw.Draw(base)
for j in range(4):
 x=50+j*168;d.rounded_rectangle((x,30+j*14,x+100,68+j*14),12,fill=(245,245,245))
 d.rectangle((x+14,P+15+j*10,x+125,P+22+j*10),fill=(18,18,18))
 d.rectangle((x+6,P+H+15,x+140,P+H+25),fill=(245,245,245))
a=np.asarray(base).astype(float)/255
def blur(img,r):return np.asarray(Image.fromarray(np.uint8(np.clip(img,0,1)*255)).filter(ImageFilter.GaussianBlur(r))).astype(float)/255
def sample(img,x,y):
 x=np.clip(x,0,img.shape[1]-1);y=np.clip(y,0,img.shape[0]-1);x0=np.floor(x).astype(int);y0=np.floor(y).astype(int);x1=np.minimum(x0+1,img.shape[1]-1);y1=np.minimum(y0+1,img.shape[0]-1);dx=(x-x0)[...,None];dy=(y-y0)[...,None]
 return (img[y0,x0]*(1-dx)+img[y0,x1]*dx)*(1-dy)+(img[y1,x0]*(1-dx)+img[y1,x1]*dx)*dy
yy,xx=np.mgrid[0:H,0:W]
def render(next_,night):
 crop=a[P:P+H,P:P+W]
 if next_:source=a;haze=blur(a,15.6*S);offset=P
 else:source=blur(crop,5.5*S);haze=blur(crop,15.6*S);offset=0
 ret=crop.copy();tint=np.array([.218,.218,.245]) if night else np.array([244/255]*3);alpha=.48 if night else 147/255;sat=1.925 if night else 2.1;rim=.35 if night else .6;hair=0 if night else .35
 for origin,width in ((0,left),(W-H,H)):
  px=xx-origin-width/2;py=yy-H/2;r=H/2;qx=np.abs(px)-width/2+r;qy=np.abs(py)-H/2+r
  dist=np.hypot(np.maximum(qx,0),np.maximum(qy,0))+np.minimum(np.maximum(qx,qy),0)-r
  mask=np.clip(.5-dist,0,1);inside=np.maximum(-dist,0)
  qNorm=np.hypot(np.maximum(qx,0),np.maximum(qy,0));corner=(qx>0)&(qy>0)
  nx=np.where(corner,qx/np.maximum(qNorm,.001),qx>qy)*np.where(px<0,-1,1)
  ny=np.where(corner,qy/np.maximum(qNorm,.001),qx<=qy)*np.where(py<0,-1,1)
  rise=1-np.clip(inside/min(20*S,r*.5),0,1);depth=min(60*S,r)*(1-np.sqrt(np.maximum(0,1-rise*rise)))
  sx=xx-nx*depth;sy=yy-ny*depth
  if not next_:sx=np.clip(sx,origin+.5,origin+width-.5);sy=np.clip(sy,.5,H-.5)
  p=.28*sample(source,sx+offset,sy+offset)+.72*sample(haze,sx+offset,sy+offset)
  luma=p@np.array([.2126,.7152,.0722]);color=luma[...,None]*(1-sat)+p*sat
  cover=alpha
  if next_:
   behind=sample(haze,np.array(origin+width/2+offset),np.array(H/2+offset))@np.array([.2126,.7152,.0722])
   contrast=-.4 if night else .4
   cover=alpha+(1-alpha)*np.clip((np.sign(contrast)*(tint@np.array([.2126,.7152,.0722])-behind)-.3)/.5,0,1)*abs(contrast)
  glass=color*(1-cover)+tint*cover
  shine=np.minimum(rim*ny*ny*np.clip(1-np.maximum(inside-.67*S,0)/(1.3*S),0,1),1);glass+=(1-glass)*shine[...,None]
  if hair:
   under=sample(source,xx+offset,yy+offset);dark=np.maximum(under-.298,.22*under);line=np.clip(.67*S-inside+.5,0,1)
   glass=glass*(1-line[...,None])+((1-hair)*under+hair*dark)*line[...,None]
  mask=mask[...,None];ret=ret*(1-mask)+np.clip(glass,0,1)*mask
 result=np.array(base);result[P:P+H,P:P+W]=np.uint8(np.clip(ret,0,1)*255)
 return Image.fromarray(result)
out=Image.new('RGB',(928,350),'#15171C');d=ImageDraw.Draw(out)
d.text((16,9),'Same synthetic detail · CPU optical formula approximation / NOT device screenshots',fill='#f0f0f0')
for i,night in enumerate((False,True)):
 for j,next_ in enumerate((False,True)):
  im=render(next_,night).resize((440,157),Image.Resampling.LANCZOS);x=16+j*456;y=30+i*158;out.paste(im,(x,y));d.text((x+8,y+7),('DAY ' if not night else 'NIGHT ')+('0.6.7 / SHARP + EXTENDED' if next_ else '0.6.6 / SOFT + CLAMP'),fill='white',stroke_width=1,stroke_fill='black')
Path('out').mkdir(exist_ok=True);out.save('out/ClassBell-0.6.7-glass-comparison.png')
