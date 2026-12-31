"""Rasterize the actual adaptive foreground via SVG, with two representative
launcher masks. This is a resource preview, not a phone screenshot."""
from xml.etree import ElementTree as ET
from pathlib import Path
import html,base64
A='{http://schemas.android.com/apk/res/android}'
R=Path('res/drawable/launcher_foreground.xml')
root=ET.parse(R).getroot()
defs=[]
items=[]
def a(e,key,default=None): return e.attrib.get(A+key,default)
def convert(e):
 tag=e.tag.split('}')[-1]
 if tag=='group':
  transform=f'translate({a(e,"translateX","0")} {a(e,"translateY","0")}) translate({a(e,"pivotX","0")} {a(e,"pivotY","0")}) rotate({a(e,"rotation","0")}) scale({a(e,"scaleX","1")} {a(e,"scaleY","1")}) translate(-{a(e,"pivotX","0")} -{a(e,"pivotY","0")})'
  return '<g transform="'+transform+'">'+''.join(convert(p) for p in e)+'</g>'
 if tag!='path': return ''
 fill=a(e,'fillColor','none')
 grad=e.find('.//gradient')
 if grad is not None:
  n='grad'+str(len(defs))
  if a(grad,'type')=='radial':
   spec=f'<radialGradient id="{n}" gradientUnits="userSpaceOnUse" cx="{a(grad,"centerX")}" cy="{a(grad,"centerY")}" r="{a(grad,"gradientRadius")}">'
   closing='</radialGradient>'
  else:
   spec=f'<linearGradient id="{n}" gradientUnits="userSpaceOnUse" x1="{a(grad,"startX")}" y1="{a(grad,"startY")}" x2="{a(grad,"endX")}" y2="{a(grad,"endY")}">'
   closing='</linearGradient>'
  stops=[(a(v,'offset'),a(v,'color')) for v in grad.findall('item')] or [('0',a(grad,'startColor')),('1',a(grad,'endColor'))]
  defs.append(spec+''.join(f'<stop offset="{k}" stop-color="{v}"/>' for k,v in stops)+closing)
  fill=f'url(#{n})'
 if fill=='#00000000':fill='none'
 stroke=a(e,'strokeColor','none')
 return f'<path d="{html.escape(a(e,"pathData",""))}" fill="{fill}" fill-opacity="{a(e,"fillAlpha","1")}" stroke="{stroke}" stroke-width="{a(e,"strokeWidth","0")}" stroke-linecap="{a(e,"strokeLineCap","butt")}" stroke-linejoin="{a(e,"strokeLineJoin","miter")}"/>'
asset=''.join(convert(e) for e in root)
backgrounds={}
for label,values in [('DAY','values'),('NIGHT','values-night')]:
 colors={e.attrib['name']:e.text for e in ET.parse(Path('res')/values/'icon.xml').getroot()}
 backgrounds[label]=colors['launcher_background']
 opacity=int(colors['launcher_shadow_bottom'][1:3],16)/255
 defs.append(f'<linearGradient id="bg{label}" gradientUnits="userSpaceOnUse" x1="0" y1="0" x2="0" y2="108"><stop offset="0" stop-color="#000000" stop-opacity="0"/><stop offset="0.53" stop-color="#000000" stop-opacity="0"/><stop offset="1" stop-color="#000000" stop-opacity="{opacity}"/></linearGradient>')
defs+=['<clipPath id="circle"><circle cx="54" cy="54" r="36"/></clipPath>','<clipPath id="square"><path d="M54 18 C85 18 90 23 90 54 C90 85 85 90 54 90 C23 90 18 85 18 54 C18 23 23 18 54 18Z"/></clipPath>']
svg='<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="740" height="432" viewBox="0 0 740 432"><rect width="740" height="432" fill="#101217"/><defs>'+''.join(defs)+'</defs>'
grain=Path('res/drawable-nodpi/launcher_grain.png')
grain_svg='' if not grain.exists() else f'<image xlink:href="data:image/png;base64,{base64.b64encode(grain.read_bytes()).decode()}" x="0" y="0" width="108" height="108" preserveAspectRatio="none"/>'
for row,mask in enumerate(['square','circle']):
 for col,label in enumerate(['DAY','NIGHT']):
  background='url(#bg'+label+')'
  x=115+col*375;y=18+row*207
  svg+=f'<g transform="translate({x} {y}) scale(2.25) translate(-18 -18)" clip-path="url(#{mask})"><rect width="108" height="108" fill="{backgrounds[label]}"/><rect width="108" height="108" fill="{background}"/>{grain_svg}{asset}</g>'
  svg+=f'<text x="{x+81}" y="{y+184}" font-family="sans-serif" font-size="14" text-anchor="middle" fill="#C4CBD7">{label} / {mask.upper()}</text>'
svg+='</svg>'
Path('out/preview/ClassBell-0.4.3-icon.svg').write_text(svg)
