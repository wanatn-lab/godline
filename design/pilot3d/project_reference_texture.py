#!/usr/bin/env python3
"""Experimental single-view projection of the unmodified reference PNG onto a rigged pilot.

This is not reconstructed 3D geometry; rear/side texture placement is approximate.
Usage: python3 project_reference_texture.py INPUT.glb REFERENCE.png OUTPUT.glb
"""
import json
import struct
import sys
import numpy as np


def project(source, image, target):
    with open(source,'rb') as f: data=f.read()
    magic,version,total=struct.unpack_from('<III',data,0)
    if magic!=0x46546C67 or version!=2 or total!=len(data): raise ValueError('invalid GLB')
    jslen,jstype=struct.unpack_from('<II',data,12)
    doc=json.loads(data[20:20+jslen]); offset=20+jslen
    binlen,bintype=struct.unpack_from('<II',data,offset)
    if bintype!=0x004E4942: raise ValueError('missing BIN chunk')
    binary=bytearray(data[offset+8:offset+8+binlen])

    def add_view(chunk,target_kind=None):
        binary.extend(b'\0' * (-len(binary)%4)); off=len(binary); binary.extend(chunk)
        entry=dict(buffer=0,byteOffset=off,byteLength=len(chunk))
        if target_kind: entry['target']=target_kind
        doc['bufferViews'].append(entry); return len(doc['bufferViews'])-1

    with open(image,'rb') as f: image_bytes=f.read()
    imgview=add_view(image_bytes)
    doc['images']=[dict(name='Original_reference_unmodified',bufferView=imgview,mimeType='image/png')]
    doc['samplers']=[dict(magFilter=9729,minFilter=9987,wrapS=33071,wrapT=33071)]
    doc['textures']=[dict(source=0,sampler=0)]
    pos_arrays=[]
    for mesh in doc['meshes']:
        for pr in mesh['primitives']:
            a=doc['accessors'][pr['attributes']['POSITION']]; view=doc['bufferViews'][a['bufferView']]
            if a['componentType']!=5126 or a['type']!='VEC3' or view.get('byteStride',12)!=12: raise ValueError('unsupported positions')
            start=view.get('byteOffset',0)+a.get('byteOffset',0)
            pos_arrays.append((pr,np.frombuffer(binary,dtype='<f4',count=a['count']*3,offset=start).reshape(-1,3).copy()))
    allp=np.concatenate([x[1] for x in pos_arrays]); zmin,ymin=allp[:,2].min(),allp[:,1].min(); zmax,ymax=allp[:,2].max(),allp[:,1].max()
    for pr,p in pos_arrays:
        uv=np.column_stack(((p[:,2]-zmin)/(zmax-zmin),1-(p[:,1]-ymin)/(ymax-ymin))).astype('<f4')
        vi=add_view(uv.tobytes(),34962); doc['accessors'].append(dict(bufferView=vi,componentType=5126,count=len(uv),type='VEC2'))
        pr['attributes']['TEXCOORD_0']=len(doc['accessors'])-1
    for mat in doc['materials']:
        mat['pbrMetallicRoughness']['baseColorFactor']=[1,1,1,1]
        mat['pbrMetallicRoughness']['baseColorTexture']=dict(index=0)
    doc['extras']['note']='Experimental single-view projection using original reference PNG on rough procedural 3D mesh; not final sculpt.'
    doc['buffers'][0]['byteLength']=len(binary)
    js=json.dumps(doc,separators=(',',':')).encode();js+=b' '*(-len(js)%4);binary+=b'\0'*(-len(binary)%4)
    payload=struct.pack('<III',0x46546C67,2,12+8+len(js)+8+len(binary))+struct.pack('<II',len(js),0x4E4F534A)+js+struct.pack('<II',len(binary),0x004E4942)+binary
    with open(target,'xb') as f: f.write(payload)
    print(target, len(payload), 'bytes')


if __name__=='__main__': project(*sys.argv[1:])
