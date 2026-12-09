"""Create missing temporary noise animations, then install authored Blood PNGs unchanged.

Existing PNGs and animation metadata are preserved, including painted replacements.
"""
from pathlib import Path
import argparse
import math
import json
import shutil
from PIL import Image, ImageDraw

ROOT=Path(__file__).resolve().parents[1]
SOURCE=ROOT/'textures/Blood'
ASSETS=ROOT/'src/main/resources/assets/chickensrandomthings'
FRAMES=16

def noise(u,v,n,seed):
    x,y=u*n,v*n; ix,iy=math.floor(x),math.floor(y); fx,fy=x-ix,y-iy
    fx=fx*fx*(3-2*fx); fy=fy*fy*(3-2*fy)
    def at(a,b):
        z=((a%n)*374761393+(b%n)*668265263+seed*1274126177)&0xffffffff
        z=((z^(z>>13))*1274126177)&0xffffffff
        return ((z^(z>>16))&65535)/65535
    return (at(ix,iy)*(1-fx)+at(ix+1,iy)*fx)*(1-fy)+(at(ix,iy+1)*(1-fx)+at(ix+1,iy+1)*fx)*fy

def palette(t,gold):
    a,b=((130,58,8),(255,212,80)) if gold else ((54,3,11),(166,30,43))
    t=max(0,min(1,t)); return tuple(round(x+(y-x)*t) for x,y in zip(a,b))

def write_new(path,image):
    if not path.exists(): image.save(path)

def animation(base,gold,flow,regenerate=False):
    # Flow UVs sample half a frame: two 16-pixel tiles preserve the still sprite's density.
    size=32 if flow else 16; sheet=Image.new('RGBA',(size,size*FRAMES)); frames=[]
    for frame in range(FRAMES):
        t=frame/FRAMES; phase=t*math.tau; im=Image.new('RGBA',(size,size)); pixels=[]
        for y in range(size):
            for x in range(size):
                u,v=x/size,y/size
                if flow: u,v=u*2+.035*math.sin(phase),v*2-t
                else: u,v=u+.055*math.sin(phase),v+.055*math.cos(phase)
                value=.56*noise(u,v,4,7)+.3*noise(u+.08*math.cos(phase),v+.08*math.sin(phase),8,19)+.14*noise(u,v,16,31)
                shine=max(0,(value-.57)*4.5)**2
                pixels.append((*palette(.18+value*.73+shine*.12,gold),244))
        im.putdata(pixels); sheet.paste(im,(0,frame*size)); frames.append(im)
    name=f'{base}_{"flow" if flow else "still"}'; path=SOURCE/f'{name}.png'
    if regenerate:
        sheet.save(path); frames[0].save(SOURCE/f'{name}-frame.png')
    else:
        write_new(path,sheet); write_new(SOURCE/f'{name}-frame.png',frames[0])
    metadata=SOURCE/f'{name}.png.mcmeta'
    if regenerate or not metadata.exists(): metadata.write_text(json.dumps({'animation':{'frametime':3,'width':size,'height':size}},indent=2)+'\n')
    preview=SOURCE/f'{name}-preview.gif'
    if regenerate or not preview.exists(): frames[0].save(preview,save_all=True,append_images=frames[1:],duration=150,loop=0,disposal=2)

def coagulated(gold):
    """Opaque, tileable dried clots with small raised highlights, using the fluid palette."""
    im=Image.new('RGBA',(16,16))
    for y in range(16):
        for x in range(16):
            u,v=x/16,y/16
            grain=noise(u,v,8,59)
            mass=noise(u,v,4,71)
            ridge=1-abs(mass-.5)*2
            shade=.10+.44*mass+.18*grain
            if ridge>.94: shade-=.16
            if grain>.72: shade+=.18
            im.putpixel((x,y),(*palette(shade,gold),255))
    return im

def bucket(gold):
    im=Image.new('RGBA',(16,16)); d=ImageDraw.Draw(im)
    d.polygon([(3,4),(12,4),(13,6),(11,14),(5,14),(2,6)],fill='#292b30')
    d.polygon([(3,5),(12,5),(10,13),(5,13)],fill='#8d949e')
    d.polygon([(4,6),(11,6),(10,12),(5,12)],fill='#b9c1cb')
    d.line([(3,4),(5,2),(10,2),(12,4)],fill='#656a75',width=1)
    for y in range(4,8):
        for x in range(4,12):
            if y!=7 or 5<=x<=10: im.putpixel((x,y),(*palette(.35+.5*noise(x/16,y/16,8,7),gold),255))
    d.line([(3,4),(4,3),(11,3),(12,4)],fill='#dce2e7')
    return im

def icon(addicted):
    im=Image.new('RGBA',(18,18)); d=ImageDraw.Draw(im)
    points=[(9,1),(15,8),(15,12),(11,16),(7,16),(3,12),(3,8)] if addicted else [(3,4),(6,3),(9,6),(12,3),(15,4),(15,9),(9,15),(3,9)]
    d.polygon(points,fill='#493013'); d.polygon([(x,y-1) for x,y in points],fill='#d69b30')
    if addicted: d.line([(10,3),(7,8),(11,10),(8,14)],fill='#6f4318',width=2)
    else: d.line([(5,6),(5,8),(8,11)],fill='#fff1a7',width=2)
    return im

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--regenerate-fluids',action='store_true',help='Replace ONLY still/flow noise sheets, metadata and animation previews; preserve buckets and all other painted art.')
    args=parser.parse_args()
    SOURCE.mkdir(parents=True,exist_ok=True)
    for base,gold in [('blood',False),('golden_blood',True)]:
        for flow in (False,True): animation(base,gold,flow,args.regenerate_fluids)
        write_new(SOURCE/f'{base}_bucket.png',bucket(gold))
        write_new(SOURCE/f'coagulated_{base}.png',coagulated(gold))
    write_new(SOURCE/'holy_regeneration.png',icon(False)); write_new(SOURCE/'holy_addiction.png',icon(True))
    overlay=Image.new('RGBA',(128,128))
    for y in range(128):
        for x in range(128):
            edge=min(x,y,127-x,127-y)/64; grain=noise(x/128,y/128,12,43)
            alpha=max(0,min(1,(.4+grain*.14-edge)/.48))**1.8
            overlay.putpixel((x,y),(*palette(.35+grain*.3,True),round(alpha*240)))
    write_new(SOURCE/'holy_addiction_overlay.png',overlay)
    mapping={**{f'{base}_{kind}':('block',f'{base}_{kind}') for base in ('blood','golden_blood') for kind in ('still','flow')},
             'blood_bucket':('item','blood_bucket'),'golden_blood_bucket':('item','golden_blood_bucket'),
             'coagulated_blood':('block','coagulated_blood'),'coagulated_golden_blood':('block','coagulated_golden_blood'),
             'holy_regeneration':('mob_effect','holy_regeneration'),'holy_addiction':('mob_effect','holy_addiction'),
             'holy_addiction_overlay':('misc','holy_addiction_overlay')}
    for name,(folder,target) in mapping.items():
        dest=ASSETS/'textures'/folder; dest.mkdir(parents=True,exist_ok=True)
        shutil.copyfile(SOURCE/f'{name}.png',dest/f'{target}.png')
        meta=SOURCE/f'{name}.png.mcmeta'
        if meta.exists(): shutil.copyfile(meta,dest/f'{target}.png.mcmeta')
    print('Installed Blood animations, coagulated blocks, buckets, effects and overlay.'
          + (' Regenerated fluid sheets and previews; all other source art was preserved.' if args.regenerate_fluids else ' Existing source art was preserved.'))

if __name__=='__main__': main()
