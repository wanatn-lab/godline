#!/usr/bin/env python3
"""Create more detailed *prototype* kaiju, retaining the pilot rig and clips.

Procedural armor is not a faithful sculpt or a substitute for artist-authored models.
Requires numpy and the sibling make_kaiju.py. Usage: python3 make_detail_kaiju.py OUTDIR
"""
import math
import os
import sys
import numpy as np
import make_kaiju as base

original_spec = base.make_spec
original_parts = base.build_parts


def spec(kind):
    s = original_spec(kind)
    if kind == 'main':
        s.update(body=(.13,.12,.105), belly=(.30,.24,.18), glow=(1,.42,.035),
                 accent=(.18,.30,.27))
    else:
        s.update(body=(.17,.11,.22), belly=(.29,.23,.31), glow=(.68,.18,.93),
                 accent=(.37,.21,.45))
    return s


def diamond(center, normal, width, height, depth):
    """A raised, faceted armor plate, oriented to the body's surface."""
    c = np.asarray(center,float); n = base.unit(normal)
    u = np.cross((0,1,0),n)
    if np.linalg.norm(u)<1e-6: u=np.array((1,0,0),float)
    u=base.unit(u); v=base.unit(np.cross(n,u))
    points=np.array([c+v*height,c+u*width,c-v*height,c-u*width,c+n*depth])
    faces=np.array([(0,1,4),(1,2,4),(2,3,4),(3,0,4)],dtype=np.int64)
    if np.dot(np.cross(points[1]-points[0],points[4]-points[0]),n)<0:
        faces=faces[:,[0,2,1]]
    return base.flatten(points,None,faces)


def dorsal_plate(center, height, is_crystal, width_factor=1.0):
    """A broad dorsal plate rather than the single narrow cone of the first pilot."""
    x,y,z = center
    half=.033*width_factor; length=height*(.64 if is_crystal else .75)
    # Thin, raised polygon; asymmetry/swept tip approximate the existing silhouette.
    yz=[(y-.05,z+.12),(y+.05,z+.12),(y+height*.65,z-.08),
        (y+height,z-length),(y+height*.36,z-length*.82),(y-.08,z-.18)]
    vertices=np.array([(sx,yv,zv) for sx in (x-half,x+half) for yv,zv in yz],float)
    faces=[]
    for i in range(1,len(yz)-1): faces.extend([(0,i+1,i),(6,6+i,6+i+1)])
    for i in range(len(yz)):
        j=(i+1)%len(yz); faces.extend([(i,j,6+i),(j,6+j,6+i)])
    return base.flatten(vertices,None,np.asarray(faces,dtype=np.int64))


def parts(s):
    old=original_parts(s)
    # Replace five narrow cone spines with wider silhouette plates, leaving original animation rig untouched.
    old=old[:-len(s['spines'])]
    out=[(p,n,i,j,1 if m==4 else m) for p,n,i,j,m in old]  # use four materials total
    def add(g,joint,mat): out.append((g[0],g[1],g[2],joint,mat))
    crystal=s['spineSeg']==6
    for joint, center, h in s['spines']:
        add(dorsal_plate(center,h*1.18,crystal),joint,2)
        # Small dark base makes the luminous plate read as armor rather than a simple spike.
        c=np.asarray(center,float)+np.array((0,-.03,.025))
        add(dorsal_plate(c,h*.58,crystal,1.9),joint,0)
    # Staggered rocky armor over the torso. The plate surfaces follow the existing ellipsoid.
    for row in range(9):
        v=-.74+row*.185
        radius=math.sqrt(max(0,1-v*v))
        for k in range(14):
            phi=2*math.pi*(k+(row%2)*.5)/14
            x=.425*s['W']*radius*math.cos(phi); z=.325*radius*math.sin(phi)
            y=1.33+.46*v
            center=np.array((x,y,z+.05))
            normal=(x/(.425*s['W'])**2,(y-1.33)/.46**2,z/.325**2)
            add(diamond(center,normal,.06,.065,.024),'Spine',0 if (k+row)%4 else 3)
    # Overlapping smaller plates at both shoulders and thighs.
    for side,name in ((1,'L'),(-1,'R')):
        for row in range(3):
            for k in range(5):
                phi=2*math.pi*(k+.5*(row%2))/5
                center=(side*(.4*s['W']+.12*math.cos(phi)),1.60+.07*(row-1),.06+.15*math.sin(phi))
                add(diamond(center,(side*math.cos(phi),.20,math.sin(phi)),.05,.06,.02),'Shoulder_'+name,0 if k%3 else 3)
        for row in range(4):
            for k in range(6):
                phi=2*math.pi*(k+.5*(row%2))/6
                center=(side*.24*s['W']+.14*math.cos(phi),.82-row*.09,.025+.13*math.sin(phi))
                add(diamond(center,(math.cos(phi),.15,math.sin(phi)),.047,.055,.02),'Thigh_'+name,0 if k%3 else 3)
    return out


if __name__=='__main__':
    base.make_spec=spec; base.build_parts=parts; base.MATS=['body','belly','glow','accent']
    out=sys.argv[1]; os.makedirs(out,exist_ok=True)
    for kind in ('main','crystal'):
        p,t,sz,nj,clips=base.build(kind,f'kaiju_{kind}_detail_pilot',out)
        print(f'{p}: {t} triangles, {sz} bytes, {nj} joints, clips={clips}')
