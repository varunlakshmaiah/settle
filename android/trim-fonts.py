"""Trims the bundled fonts: python trim-fonts.py <folder of the originals> app/src/main/res/font (needs fonttools).

Keeps Latin with its extensions and signs, and fixes every axis no theme sets where it stands, so nothing looks
different: ScreensTest compared 120 screens before and after. No font reserves its name (assets/licenses), so a
changed one may keep it. Other scripts fall back to the phone's own font.
"""
import sys,os
from fontTools.ttLib import TTFont
from fontTools.varLib import instancer
from fontTools import subset
src,dst=sys.argv[1:3]
# every axis a theme does not set is fixed where it stands today, so nothing looks different
keep={'archivo.ttf':{'wdth':(75,100)},}
pin={'bricolage_grotesque.ttf':{'opsz':96,'wdth':100},'dm_sans.ttf':{'opsz':9},'fraunces.ttf':{'opsz':9,'SOFT':0,'WONK':1},'inter.ttf':{'opsz':14}}
U=list(range(0x20,0x250))+list(range(0x2B0,0x370))+list(range(0x1E00,0x1F00))+list(range(0x2000,0x2070))+list(range(0x2070,0x20D0))+list(range(0x2100,0x2200))+list(range(0x2200,0x2300))+list(range(0x2460,0x2500))+list(range(0xFB00,0xFB07))+[0x25CC]
tot=[0,0]
for n in sorted(os.listdir(src)):
    f=TTFont(src+'/'+n)
    lim={**pin.get(n,{}),**keep.get(n,{})}
    if lim:
        import io
        b=io.BytesIO(); instancer.instantiateVariableFont(f,lim).save(b); b.seek(0); f=TTFont(b)
    o=subset.Options(); o.layout_features=['*']; o.name_IDs=['*']; o.notdef_outline=True; o.glyph_names=False; o.hinting=True; o.legacy_kern=True
    s=subset.Subsetter(o); s.populate(unicodes=U); s.subset(f); f.save(dst+'/'+n)
    a,b=os.path.getsize(src+'/'+n),os.path.getsize(dst+'/'+n); tot[0]+=a; tot[1]+=b
    print(f'{n:32s} {a//1024:4d} -> {b//1024:4d} KB')
print(tot[0]//1024,'->',tot[1]//1024,'KB')
