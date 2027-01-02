#!/usr/bin/env python3
"""Approximate side-view raster preview of the projected-texture 3D prototypes.

This diagnostic renderer uses a single color per triangle and is not a game renderer.
"""
import io
import math
import sys
import numpy as np
from PIL import Image, ImageDraw
from preview import load, acc, pose


def draw(path,label):
    g,b=load(path); world=pose(g,b,'Idle',0.0); skin=g['skins'][0]
    inv=acc(g,b,skin['inverseBindMatrices']).reshape(-1,4,4).transpose(0,2,1)
    view=g['bufferViews'][g['images'][0]['bufferView']]
    im=Image.open(io.BytesIO(b[view['byteOffset']:view['byteOffset']+view['byteLength']])).convert('RGBA')
    image=np.array(im); h,w=image.shape[:2]; triangles=[]
    rot=np.array([[0,0,1],[0,1,0],[-1,0,0]],float)
    light=np.array((.4,.7,.6));light/=np.linalg.norm(light)
    for pr in g['meshes'][0]['primitives']:
        p=acc(g,b,pr['attributes']['POSITION']);uv=acc(g,b,pr['attributes']['TEXCOORD_0'])
        j=acc(g,b,pr['attributes']['JOINTS_0'])[:,0];idx=acc(g,b,pr['indices']).reshape(-1,3)
        points=np.zeros_like(p,dtype=float)
        for joint in np.unique(j):
            mask=j==joint; mat=world[skin['joints'][joint]]@inv[joint]
            points[mask]=p[mask]@mat[:3,:3].T+mat[:3,3]
        q=points@rot.T; faces=q[idx]; uvface=uv[idx].mean(axis=1)
        normals=np.cross(faces[:,1]-faces[:,0],faces[:,2]-faces[:,0]); normals/=np.maximum(np.linalg.norm(normals,axis=1,keepdims=True),1e-10)
        shade=np.clip(normals@light,0,1)*.5+.5
        for k,face in enumerate(faces):
            if normals[k,2]<0: continue
            u,v=np.clip(uvface[k],0,1); rgb=image[min(h-1,int(v*(h-1))),min(w-1,int(u*(w-1))),:3]
            color=tuple(np.clip(rgb*shade[k],0,255).astype('uint8'))
            triangles.append((face[:,2].mean(),face,color))
    out=Image.new('RGB',(600,500),(220,224,229)); d=ImageDraw.Draw(out)
    for _,face,color in sorted(triangles,key=lambda t:t[0]):
        d.polygon([(330+float(x)*170,455-float(y)*170) for x,y,_ in face],fill=color)
    d.text((12,12),label,fill=(10,10,10));d.line((0,455,600,455),fill=(130,130,130))
    return out

out=Image.new('RGB',(1200,500))
for i,path in enumerate(sys.argv[1:3]):out.paste(draw(path,('MAIN' if i==0 else 'CRYSTAL')+' - projected prototype'),(i*600,0))
out.save(sys.argv[3]);print(sys.argv[3])
