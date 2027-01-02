#!/usr/bin/env python3
"""Renders preview PNGs by reading the .glb back (poses sampled from its animations).
Usage: python3 preview.py file.glb out.png  (software painter's-algorithm render, no GPU)"""
import json, struct, sys, math
import numpy as np
from PIL import Image, ImageDraw
def load(p):
    d = open(p, 'rb').read(); jl = struct.unpack('<I', d[12:16])[0]
    g = json.loads(d[20:20 + jl]); bn = d[20 + jl + 8:]
    return g, bn
def acc(g, bn, i):
    a = g['accessors'][i]; v = g['bufferViews'][a['bufferView']]
    n = {'SCALAR': 1, 'VEC2': 2, 'VEC3': 3, 'VEC4': 4, 'MAT4': 16}[a['type']]
    dt = {5126: np.float32, 5121: np.uint8, 5123: np.uint16, 5125: np.uint32}[a['componentType']]
    return np.frombuffer(bn, dt, a['count'] * n, v['byteOffset']).reshape(a['count'], n)
def qm(q):
    x, y, z, w = q
    return np.array([[1-2*(y*y+z*z), 2*(x*y-z*w), 2*(x*z+y*w)], [2*(x*y+z*w), 1-2*(x*x+z*z), 2*(y*z-x*w)], [2*(x*z-y*w), 2*(y*z+x*w), 1-2*(x*x+y*y)]])
def slerp(a, b, t):
    d = float(a @ b)
    if d < 0: b = -b; d = -d
    if d > .9995: r = a + t * (b - a)
    else:
        th = math.acos(d); r = (math.sin((1-t)*th)*a + math.sin(t*th)*b) / math.sin(th)
    return r / np.linalg.norm(r)
def pose(g, bn, clip, t):
    nodes = g['nodes']; tr = [np.array(n.get('translation', [0, 0, 0]), float) for n in nodes]
    rt = [np.array(n.get('rotation', [0, 0, 0, 1]), float) for n in nodes]
    if clip:
        an = next(a for a in g['animations'] if a['name'] == clip)
        for c in an['channels']:
            s = an['samplers'][c['sampler']]; ts = acc(g, bn, s['input'])[:, 0]; vs = acc(g, bn, s['output'])
            tt = min(max(t, ts[0]), ts[-1]); k = max(1, np.searchsorted(ts, tt)); k = min(k, len(ts) - 1)
            f = 0 if ts[k] == ts[k-1] else (tt - ts[k-1]) / (ts[k] - ts[k-1]); f = min(max(f, 0), 1)
            n = c['target']['node']
            if c['target']['path'] == 'rotation': rt[n] = slerp(vs[k-1].astype(float), vs[k].astype(float), f)
            else: tr[n] = vs[k-1] + f * (vs[k] - vs[k-1])
    W = {}
    def walk(i, P):
        M = np.eye(4); M[:3, :3] = qm(rt[i]); M[:3, 3] = tr[i]; M = P @ M; W[i] = M
        for c in nodes[i].get('children', []): walk(c, M)
    for r in g['scenes'][0]['nodes']: walk(r, np.eye(4))
    return W
def mesh_at(g, bn, clip, t):
    W = pose(g, bn, clip, t); sk = g['skins'][0]
    ibm = acc(g, bn, sk['inverseBindMatrices']).reshape(-1, 4, 4).transpose(0, 2, 1)
    js = sk['joints']; out = []
    for pr in g['meshes'][0]['primitives']:
        P = acc(g, bn, pr['attributes']['POSITION']); Jn = acc(g, bn, pr['attributes']['JOINTS_0'])[:, 0]
        I = acc(g, bn, pr['indices']).reshape(-1, 3)
        Pw = np.zeros_like(P, dtype=float)
        for j in np.unique(Jn):
            m = Jn == j; M = W[js[j]] @ ibm[j]
            Pw[m] = P[m] @ M[:3, :3].T + M[:3, 3]
        col = np.array(g['materials'][pr['material']]['pbrMetallicRoughness']['baseColorFactor'][:3])
        em = np.array(g['materials'][pr['material']].get('emissiveFactor', [0, 0, 0]))
        out.append((Pw, I, col, em))
    return out
def render(meshes, yaw, size=(520, 560), scale=210, cy=1.1):
    img = Image.new('RGB', size, (225, 228, 232)); dr = ImageDraw.Draw(img)
    ca, sa = math.cos(yaw), math.sin(yaw); R = np.array([[ca, 0, sa], [0, 1, 0], [-sa, 0, ca]])
    L = unit = np.array([.4, .7, .6]); L = L / np.linalg.norm(L); tris = []
    for Pw, I, col, em in meshes:
        Q = Pw @ R.T; T = Q[I]
        n = np.cross(T[:, 1] - T[:, 0], T[:, 2] - T[:, 0]); nl = np.linalg.norm(n, axis=1) + 1e-12; n = n / nl[:, None]
        sh = np.clip(n @ L, 0, 1) * .65 + .35
        for k in range(len(I)):
            if n[k, 2] < -0.0:  # back-face (camera looks down -z; visible faces point +z)
                continue
            c = np.clip(col * sh[k] + em * .5, 0, 1); tris.append((T[k, :, 2].mean(), T[k], tuple((c * 255).astype(int))))
    tris.sort(key=lambda x: x[0])
    for z, T, c in tris:
        pts = [(size[0]/2 + p[0]*scale, size[1] - 40 - (p[1])*scale) for p in T]
        dr.polygon(pts, fill=c)
    dr.line([(0, size[1]-40), (size[0], size[1]-40)], fill=(140, 140, 140))
    return img
if __name__ == '__main__':
    g, bn = load(sys.argv[1]); atk = next(a['name'] for a in g['animations'] if a['name'].startswith('Attack'))
    views = [(None, 0, .0, 'rest 3/4', .6), ('Idle', 1.0, 1.57, 'Idle side', 0), (atk, .75, 1.57, atk + ' @0.75s', 0),
             ('Hit', .12, 1.57, 'Hit @0.12s', 0), ('Victory', 1.0, .5, 'Victory', 0), ('Defeat', 1.8, 1.57, 'Defeat end', 0)]
    sheet = Image.new('RGB', (520 * 3, 560 * 2), (255, 255, 255))
    for i, (clip, t, yaw, label, _) in enumerate(views):
        im = render(mesh_at(g, bn, clip, t), yaw if yaw else 0.6); ImageDraw.Draw(im).text((10, 8), label, fill=(0, 0, 0))
        sheet.paste(im, ((i % 3) * 520, (i // 3) * 560))
    sheet.save(sys.argv[2]); print('saved', sys.argv[2])
