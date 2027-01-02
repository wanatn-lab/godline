#!/usr/bin/env python3
"""Create disposable, texture-free 3D pilot arena and two test VFX as glTF 2 GLBs.

Requires numpy and the sibling make_kaiju.py. Outputs are not final character art.
Usage: python3 make_pilot_scene_vfx.py OUTPUT_DIRECTORY
"""
import json
import math
import os
import struct
import sys
import numpy as np

from make_kaiju import Buf, ellipsoid, frustum, cone


class Scene:
    def __init__(self):
        self.buf = Buf()
        self.nodes, self.meshes, self.materials, self.animations = [], [], [], []
        self.triangles = 0

    def material(self, name, rgba, emissive=(0, 0, 0)):
        self.materials.append(dict(name=name, pbrMetallicRoughness=dict(
            baseColorFactor=list(rgba), metallicFactor=0.0, roughnessFactor=0.9),
            emissiveFactor=list(emissive)))
        return len(self.materials) - 1

    def part(self, name, geometry, material, translation=None):
        p, n, i = geometry
        p, n = p.astype(np.float32), n.astype(np.float32)
        i = i.astype(np.uint16 if len(p) < 65536 else np.uint32).reshape(-1)
        primitive = dict(attributes=dict(
            POSITION=self.buf.accessor(p, 5126, 'VEC3', 34962, True),
            NORMAL=self.buf.accessor(n, 5126, 'VEC3', 34962)),
            indices=self.buf.accessor(i, 5123 if i.dtype == np.uint16 else 5125, 'SCALAR', 34963),
            material=material, mode=4)
        self.meshes.append(dict(name=name+'_mesh', primitives=[primitive]))
        node = dict(name=name, mesh=len(self.meshes)-1)
        if translation is not None: node['translation'] = list(translation)
        self.nodes.append(node)
        self.triangles += len(i)//3
        return len(self.nodes)-1

    def empty(self, name, xyz):
        self.nodes.append(dict(name=name, translation=list(xyz)))
        return len(self.nodes)-1

    def animate(self, name, channels):
        samples, targets = [], []
        for node, path, keys in channels:
            times = np.array([k[0] for k in keys], dtype=np.float32)
            values = np.array([k[1] for k in keys], dtype=np.float32)
            samples.append(dict(input=self.buf.accessor(times, 5126, 'SCALAR', minmax=True),
                                output=self.buf.accessor(values, 5126, 'VEC3'), interpolation='LINEAR'))
            targets.append(dict(sampler=len(samples)-1, target=dict(node=node, path=path)))
        self.animations.append(dict(name=name, samplers=samples, channels=targets))

    def save(self, path, notes, cameras=None):
        data = dict(asset=dict(version='2.0', generator='God Line 3D pilot — procedural placeholder'),
                    scene=0, scenes=[dict(nodes=list(range(len(self.nodes))))], nodes=self.nodes,
                    meshes=self.meshes, materials=self.materials, accessors=self.buf.acc,
                    bufferViews=self.buf.views, buffers=[dict(byteLength=len(self.buf.data))],
                    extras=dict(notes=notes, units='metre', up='Y'))
        if self.animations: data['animations'] = self.animations
        if cameras: data['cameras'] = cameras
        js = json.dumps(data, separators=(',', ':')).encode()
        js += b' ' * (-len(js) % 4)
        binary = bytes(self.buf.data); binary += b'\0' * (-len(binary) % 4)
        contents = struct.pack('<III', 0x46546C67, 2, 12+8+len(js)+8+len(binary))
        contents += struct.pack('<II', len(js), 0x4E4F534A)+js
        contents += struct.pack('<II', len(binary), 0x004E4942)+binary
        with open(path, 'xb') as f: f.write(contents)
        print(f'{path}: {self.triangles} triangles, {len(contents)} bytes')


def arena(path):
    s = Scene()
    rock = s.material('basalt', (.22,.19,.17,1))
    floor = s.material('arena_stone', (.36,.29,.24,1))
    lava = s.material('lava', (.95,.25,.025,1), (.8,.12,.01))
    distant = s.material('distant_rock', (.16,.14,.15,1))
    s.part('Arena_Floor', frustum((0,-.28,0),(0,0,0),5.4,5.4,seg=32,flat=True), floor)
    # Separate inlaid glow bands, with geometry kept below the walking surface.
    for i in range(8):
        a = i * math.pi/4
        x,z = 3.95*math.cos(a), 3.95*math.sin(a)
        s.part(f'Lava_{i+1:02}', ellipsoid((x,.006,z),(.62,.015,.08),nu=8,nv=4), lava)
    # Pillars and broken top stones behind the battle plane.
    for i,x in enumerate((-4.6,-3.1,3.1,4.6)):
        h = (2.6,3.3,2.9,2.4)[i]; z = -3.1
        s.part(f'Pillar_{i+1:02}', frustum((x,0,z),(x,h,z),.3,.24,seg=7,flat=True), rock)
        s.part(f'PillarTop_{i+1:02}', ellipsoid((x,h,z),(.48,.17,.40),nu=7,nv=4,flat=True), floor)
    s.part('Volcano', frustum((0,-.1,-7.8),(0,4,-7.8),4.5,.48,seg=16,flat=True), distant)
    s.part('Volcano_Glow', frustum((0,4,-7.8),(0,4.08,-7.8),.48,.45,seg=16), lava)
    s.empty('Spawn_Left',(-1.65,0,0)); s.empty('Spawn_Right',(1.65,0,0))
    # A basic perspective camera; final framing, lighting and shadows require device testing.
    angle = -math.atan2(1.5, 9.0)
    s.nodes.append(dict(name='Camera_Default', camera=0, translation=[0,2.5,9],
                        rotation=[math.sin(angle/2),0,0,math.cos(angle/2)]))
    cameras=[dict(name='Camera_Default', type='perspective',
                  perspective=dict(yfov=math.radians(50), znear=.1, zfar=80.0))]
    s.save(path,'Prototype geometry only; lights, shadows and final framing must be configured in the renderer.', cameras)


def fire(path):
    s=Scene(); orange=s.material('flame_orange',(1,.25,.015,1),(.8,.12,0)); core=s.material('flame_core',(1,.8,.12,1),(.8,.45,.02))
    body=s.part('Fire_Cone', frustum((0,0,0),(0,0,2.6),.07,.48,seg=12,flat=True),orange)
    inner=s.part('Fire_Core', frustum((0,0,.04),(0,0,2.5),.04,.20,seg=10,flat=True),core)
    keys=[(0,(.01,.01,.01)),(.15,(1,1,1)),(.48,(1,1,1)),(.85,(.01,.01,.01))]
    s.animate('VFX_Main_01',[(body,'scale',keys),(inner,'scale',keys)])
    s.save(path,'Prototype flame travels along local +Z; visibility/impact timing needs renderer testing.')


def crystal(path):
    s=Scene(); purple=s.material('crystal_violet',(.45,.12,.8,1),(.22,.02,.45)); channels=[]
    for i,x in enumerate((-.25,0,.25)):
        part=s.part(f'Crystal_{i+1:02}',ellipsoid((0,0,0),(.11,.22,.11),nu=4,nv=4,flat=True),purple)
        start=.06*i; hit=.53+.06*i; end=.86
        mid = (start+.01+hit)/2
        channels.append((part,'translation',[(0,(0,0,0)),(start+.01,(x,0,0)),
                                             (mid,(x,.38,1.4)),(hit,(x,0,2.8)),(end,(x,0,2.8))]))
        channels.append((part,'scale',[(0,(.01,.01,.01)),(start+.02,(.01,.01,.01)),
                                       (start+.08,(1,1,1)),(hit,(1,1,1)),(end,(.01,.01,.01))]))
    s.animate('VFX_Crystal_02',channels)
    s.save(path,'Three prototype crystal meshes move along local +Z; one attack, one damage event.')


if __name__ == '__main__':
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    arena(os.path.join(out,'arena_volcano_pilot.glb'))
    fire(os.path.join(out,'vfx_main_01_pilot.glb'))
    crystal(os.path.join(out,'vfx_crystal_02_pilot.glb'))
