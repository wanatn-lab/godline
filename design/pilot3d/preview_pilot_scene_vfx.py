#!/usr/bin/env python3
"""Render a static diagnostic snapshot of the prototype GLBs, not final game footage."""
import math
import os
import sys
import numpy as np
from PIL import Image, ImageDraw
from preview import load, acc, render


def geometry(path, t, tilt=0, shift=(0,0,0)):
    g, binary = load(path)
    pos = [np.array(n.get('translation', [0, 0, 0]), float) for n in g['nodes']]
    scale = [np.array(n.get('scale', [1, 1, 1]), float) for n in g['nodes']]
    for anim in g.get('animations', []):
        for ch in anim['channels']:
            sampler=anim['samplers'][ch['sampler']]
            ts=acc(g,binary,sampler['input'])[:,0]; values=acc(g,binary,sampler['output'])
            tt=min(max(t,ts[0]),ts[-1]); k=min(max(1,int(np.searchsorted(ts,tt))),len(ts)-1)
            f=0 if ts[k]==ts[k-1] else (tt-ts[k-1])/(ts[k]-ts[k-1])
            value=values[k-1]*(1-f)+values[k]*f
            if ch['target']['path']=='translation': pos[ch['target']['node']]=value
            if ch['target']['path']=='scale': scale[ch['target']['node']]=value
    c,s=math.cos(tilt),math.sin(tilt)
    rotation=np.array([[1,0,0],[0,c,-s],[0,s,c]])
    result=[]
    for i,node in enumerate(g['nodes']):
        if 'mesh' not in node: continue
        for pr in g['meshes'][node['mesh']]['primitives']:
            points=(acc(g,binary,pr['attributes']['POSITION'])*scale[i]+pos[i])@rotation.T+np.array(shift)
            indices=acc(g,binary,pr['indices']).reshape(-1,3)
            mat=g['materials'][pr['material']]
            result.append((points,indices,np.array(mat['pbrMetallicRoughness']['baseColorFactor'][:3]),
                           np.array(mat.get('emissiveFactor',[0,0,0]))))
    return result


root=sys.argv[1]; panels=[]
for filename,t,yaw,scale,tilt,shift,label in [
    ('arena_volcano_pilot.glb',0,0,40,.37,(0,.6,0),'ARENA - prototype'),
    ('vfx_main_01_pilot.glb',.35,math.pi/2,125,0,(0,1.4,-1.3),'MAIN FIRE - prototype'),
    ('vfx_crystal_02_pilot.glb',.38,math.pi/2,125,0,(0,1.4,-1.3),'CRYSTAL - prototype')]:
    im=render(geometry(os.path.join(root,filename),t,tilt,shift),yaw,size=(520,420),scale=scale)
    ImageDraw.Draw(im).text((12,12),label,fill=(25,25,25)); panels.append(im)
board=Image.new('RGB',(1560,420),(225,228,232))
for i,im in enumerate(panels): board.paste(im,(i*520,0))
target=os.path.join(root,'preview_prototype.png'); board.save(target); print(target)
