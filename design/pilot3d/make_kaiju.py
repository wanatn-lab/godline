#!/usr/bin/env python3
"""God Line pilot: builds two simple low-poly kaiju as rigged GLB files.
Units: metres. Y up. Kaiju faces +Z. Root at ground between the feet.
Rigid skinning (each part follows one joint). No textures (flat colours).
Usage: python3 make_kaiju.py OUTDIR
"""
import json, math, struct, sys, os
import numpy as np

# ---------------------------------------------------------------- math
def qmul(a, b):
    x1, y1, z1, w1 = a; x2, y2, z2, w2 = b
    return (w1*x2 + x1*w2 + y1*z2 - z1*y2, w1*y2 - x1*z2 + y1*w2 + z1*x2,
            w1*z2 + x1*y2 - y1*x2 + z1*w2, w1*w2 - x1*x2 - y1*y2 - z1*z2)

def qaxis(ax, deg):
    h = math.radians(deg) / 2
    s, c = math.sin(h), math.cos(h)
    v = [0, 0, 0]; v[ax] = s
    return (v[0], v[1], v[2], c)

def qeuler(e):
    return qmul(qmul(qaxis(0, e[0]), qaxis(1, e[1])), qaxis(2, e[2]))

def qslerp(a, b, t):
    a = np.array(a, float); b = np.array(b, float)
    d = float(a @ b)
    if d < 0: b = -b; d = -d
    if d > 0.9995:
        r = a + t * (b - a)
    else:
        th = math.acos(d)
        r = (math.sin((1-t)*th) * a + math.sin(t*th) * b) / math.sin(th)
    return tuple(r / np.linalg.norm(r))

def qmat(q):
    x, y, z, w = q
    return np.array([[1-2*(y*y+z*z), 2*(x*y-z*w), 2*(x*z+y*w)],
                     [2*(x*y+z*w), 1-2*(x*x+z*z), 2*(y*z-x*w)],
                     [2*(x*z-y*w), 2*(y*z+x*w), 1-2*(x*x+y*y)]])

def unit(v):
    v = np.array(v, float); return v / np.linalg.norm(v)

def basis(axis):
    a = unit(axis)
    t = np.array([1, 0, 0]) if abs(a[0]) < 0.9 else np.array([0, 1, 0])
    u = unit(np.cross(a, t)); w = np.cross(a, u)
    return a, u, w

# ---------------------------------------------------------------- geometry
def flatten(P, N, I):
    tri0 = P[I]
    area = np.linalg.norm(np.cross(tri0[:, 1] - tri0[:, 0], tri0[:, 2] - tri0[:, 0]), axis=1)
    I = I[area > 1e-9]  # drop zero-area triangles (cone tips)
    P2 = P[I.reshape(-1)]
    tri = P2.reshape(-1, 3, 3)
    n = np.cross(tri[:, 1] - tri[:, 0], tri[:, 2] - tri[:, 0])
    n = n / np.maximum(np.linalg.norm(n, axis=1, keepdims=True), 1e-9)
    N2 = np.repeat(n, 3, axis=0)
    return P2, N2, np.arange(len(P2), dtype=np.int64).reshape(-1, 3)

def ellipsoid(c, r, nu=12, nv=8, flat=False):
    c = np.array(c, float); r = np.array(r, float)
    P = []; N = []
    for j in range(nv + 1):
        v = math.pi * j / nv
        for i in range(nu):
            u = 2 * math.pi * i / nu
            d = np.array([math.sin(v) * math.cos(u), math.cos(v), math.sin(v) * math.sin(u)])
            P.append(c + d * r)
            N.append(unit(d / np.maximum(r, 1e-6)))
    P = np.array(P); N = np.array(N); I = []
    for j in range(nv):
        for i in range(nu):
            a = j * nu + i; b = j * nu + (i + 1) % nu
            c2 = (j + 1) * nu + i; d2 = (j + 1) * nu + (i + 1) % nu
            if j > 0: I.append((a, c2, b))
            if j < nv - 1: I.append((b, c2, d2))
    I = np.array(I, dtype=np.int64)
    return flatten(P, N, I) if flat else (P, N, I)

def frustum(p0, p1, r0, r1, seg=8, flat=False):
    p0 = np.array(p0, float); p1 = np.array(p1, float)
    a, u, w = basis(p1 - p0)
    P = []; N = []
    for k, (p, r) in enumerate(((p0, r0), (p1, r1))):
        for i in range(seg):
            t = 2 * math.pi * i / seg
            d = math.cos(t) * u + math.sin(t) * w
            P.append(p + d * r); N.append(d)
    P.append(p0); N.append(-a); P.append(p1); N.append(a)
    I = []
    for i in range(seg):
        j = (i + 1) % seg
        I += [(i, j, seg + i), (j, seg + j, seg + i)]
        I.append((2 * seg, j, i))
        if r1 > 1e-6: I.append((2 * seg + 1, seg + i, seg + j))
    P = np.array(P); N = np.array(N); I = np.array(I, dtype=np.int64)
    return flatten(P, N, I) if flat else (P, N, I)

def cone(base, direction, length, radius, seg=6, flat=True):
    d = unit(direction)
    return frustum(base, np.array(base) + d * length, radius, 0.0, seg, flat)

# ---------------------------------------------------------------- rig data
def make_spec(kind):
    if kind == 'main':
        S = dict(W=1.0, A=1.0, hd=(0, 0, 0), spineSeg=4, spineDir=(0, .8, -.6), spineR=.10,
                 tail=[(0, .95, -.2), (0, .80, -.75), (0, .62, -1.25), (0, .50, -1.72)],
                 tailR=[.26, .20, .14, .05])
        S['spines'] = [('Chest', (0, 1.82, -.12), .30), ('Chest', (0, 1.68, -.22), .34),
                       ('Spine', (0, 1.50, -.30), .36), ('Spine', (0, 1.32, -.33), .32),
                       ('Hips', (0, 1.10, -.32), .30), ('Tail_1', (0, .98, -.48), .26),
                       ('Tail_2', (0, .85, -.95), .20), ('Tail_3', (0, .68, -1.4), .16)]
        S['body'] = (.30, .20, .14); S['belly'] = (.58, .42, .28)
        S['glow'] = (1.0, .55, .10); S['accent'] = (.22, .60, .55); S['claw'] = (.85, .70, .45)
    else:
        S = dict(W=1.2, A=.85, hd=(0, -.10, .14), spineSeg=6, spineDir=(0, .9, -.45), spineR=.13,
                 tail=[(0, .95, -.2), (0, .72, -.80), (0, .55, -1.35), (0, .80, -1.85)],
                 tailR=[.30, .24, .17, .05])
        S['spines'] = [('Chest', (0, 1.80, -.15), .45), ('Chest', (0, 1.66, -.25), .55),
                       ('Spine', (0, 1.48, -.33), .52), ('Spine', (0, 1.30, -.37), .46),
                       ('Hips', (0, 1.10, -.36), .40), ('Tail_1', (0, .98, -.52), .34),
                       ('Tail_2', (0, .82, -1.0), .26), ('Tail_3', (0, .66, -1.45), .22)]
        S['body'] = (.34, .24, .42); S['belly'] = (.52, .44, .56)
        S['glow'] = (.78, .30, 1.0); S['accent'] = (.70, .35, .95); S['claw'] = (.80, .75, .70)
    return S

def build_skeleton(S):
    W, A = S['W'], S['A']; hd = np.array(S['hd'], float)
    J = [('Root', None, (0, 0, 0)), ('Hips', 'Root', (0, .95, 0)), ('Spine', 'Hips', (0, 1.15, .03)),
         ('Chest', 'Spine', (0, 1.45, .06)), ('Neck', 'Chest', (0, 1.72, .12)),
         ('Head', 'Neck', tuple(np.array((0, 1.90, .27)) + hd)),
         ('Jaw', 'Head', tuple(np.array((0, 1.86, .42)) + hd))]
    for s, n in ((1, 'L'), (-1, 'R')):
        sh = np.array((.40 * W * s, 1.60, .06))
        el = sh + np.array((.15 * s, -.28 * A, .10))
        ha = el + np.array((.04 * s, -.26 * A, .18 * A))
        J += [('Shoulder_' + n, 'Chest', tuple(sh)), ('Elbow_' + n, 'Shoulder_' + n, tuple(el)),
              ('Hand_' + n, 'Elbow_' + n, tuple(ha))]
        J += [('Thigh_' + n, 'Hips', (.22 * W * s, .92, 0)), ('Shin_' + n, 'Thigh_' + n, (.25 * W * s, .52, .05)),
              ('Foot_' + n, 'Shin_' + n, (.26 * W * s, .12, .04))]
    t = S['tail']
    J += [('Tail_1', 'Hips', t[0]), ('Tail_2', 'Tail_1', t[1]), ('Tail_3', 'Tail_2', t[2]), ('Tail_4', 'Tail_3', t[3])]
    # helper empty nodes (not skinned)
    E = [('Mouth', 'Jaw', tuple(np.array((0, 1.84, .62)) + hd)), ('Hit_Chest', 'Chest', (0, 1.50, .40))]
    return J, E

def build_parts(S):
    """returns list of (P,N,I,joint,material)"""
    W, A = S['W'], S['A']; hd = np.array(S['hd'], float)
    parts = []
    def add(g, joint, mat): parts.append((g[0], g[1], g[2], joint, mat))
    # materials: 0 body, 1 belly, 2 glow, 3 accent, 4 claw
    add(ellipsoid((0, .95, 0), (.34 * W, .30, .30), 12, 8), 'Hips', 0)
    add(ellipsoid((0, 1.33, .05), (.42 * W, .46, .32), 12, 8), 'Spine', 0)
    add(ellipsoid((0, 1.30, .18), (.30 * W, .38, .20), 12, 8), 'Spine', 1)
    add(ellipsoid((0, 1.56, .08), (.45 * W, .30, .34), 12, 8), 'Chest', 0)
    add(frustum((0, 1.66, .08), tuple((0, 1.90, .27) + hd), .17, .14, 8), 'Neck', 0)
    add(ellipsoid(tuple((0, 1.95, .30) + hd), (.20, .17, .22), 12, 8), 'Head', 0)
    add(ellipsoid(tuple((0, 1.90, .50) + hd), (.12, .09, .16), 10, 6), 'Head', 0)
    add(ellipsoid(tuple((0, 1.83, .50) + hd), (.10, .04, .15), 10, 6), 'Jaw', 1)
    for s in (1, -1):
        add(ellipsoid(tuple((.10 * s, 2.0, .45) + hd), (.035, .035, .035), 6, 4), 'Head', 2)
    if S['spineSeg'] == 4:  # fire kaiju: crest + side fins
        add(cone(tuple((0, 2.08, .32) + hd), (0, 1, -.5), .26, .07, 4), 'Head', 2)
        for s in (1, -1):
            add(cone(tuple((.19 * s, 2.0, .26) + hd), (s * 1, .5, -.5), .24, .06, 4), 'Head', 2)
    else:  # crystal kaiju: two curved-ish horns
        for s in (1, -1):
            add(cone(tuple((.09 * s, 2.06, .30) + hd), (s * .5, 1, -.35), .30, .05, 5), 'Head', 3)
    for s, n in ((1, 'L'), (-1, 'R')):
        sh = np.array((.40 * W * s, 1.60, .06))
        el = sh + np.array((.15 * s, -.28 * A, .10))
        ha = el + np.array((.04 * s, -.26 * A, .18 * A))
        add(frustum(sh, el, .13, .10, 8), 'Shoulder_' + n, 0)
        add(ellipsoid(sh + np.array((.03 * s, .10, 0)), (.18, .13, .20), 10, 6), 'Shoulder_' + n, 3 if True else 0)
        add(frustum(el, ha, .10, .08, 8), 'Elbow_' + n, 0)
        add(ellipsoid(ha + np.array((0, -.02, .04)), (.09, .10, .11), 8, 6), 'Hand_' + n, 0)
        for dx in (-.05, 0, .05):
            add(cone(ha + np.array((dx, -.04, .12)), (0, -.35, 1), .13, .03, 5), 'Hand_' + n, 4)
        hip = np.array((.22 * W * s, .92, 0)); kn = np.array((.25 * W * s, .52, .05)); an = np.array((.26 * W * s, .12, .04))
        add(frustum(hip, kn, .19, .14, 8), 'Thigh_' + n, 0)
        add(frustum(kn, an, .14, .10, 8), 'Shin_' + n, 0)
        add(ellipsoid(an + np.array((0, -.05, .12)), (.15, .07, .22), 10, 6), 'Foot_' + n, 0)
        for dx in (-.07, 0, .07):
            add(cone(an + np.array((dx, -.07, .32)), (0, -.1, 1), .12, .035, 5), 'Foot_' + n, 4)
    t = S['tail']; tr = S['tailR']
    for i, jn in enumerate(('Tail_1', 'Tail_2', 'Tail_3')):
        add(frustum(t[i], t[i + 1], tr[i], tr[i + 1], 8), jn, 0)
    add(cone(t[3], np.array(t[3]) - np.array(t[2]), .22, .05, 5), 'Tail_4', 2)
    for jn, base, h in S['spines']:
        add(cone(base, S['spineDir'], h, S['spineR'], S['spineSeg']), jn, 2)
    return parts

MATS = ['body', 'belly', 'glow', 'accent', 'claw']

# ---------------------------------------------------------------- animations
def A_(dur, rot=None, pos=None, loop=False, events=None):
    return dict(dur=dur, rot=rot or {}, pos=pos or {}, loop=loop, events=events or {})

def make_anims(kind):
    z = (0, 0, 0)
    X = lambda v: (v, 0, 0)
    both = lambda d: {'Shoulder_L': d, 'Shoulder_R': d}
    an = {}
    an['Idle'] = A_(2.0, loop=True,
        rot={'Chest': [(0, X(0)), (1.0, X(2.5)), (2.0, X(0))], 'Head': [(0, X(0)), (1.0, X(-3)), (2.0, X(0))],
             'Tail_1': [(0, z), (1.0, (0, 6, 0)), (2.0, z)], 'Tail_2': [(0, z), (1.0, (0, 10, 0)), (2.0, z)],
             'Tail_3': [(0, z), (1.0, (0, 14, 0)), (2.0, z)],
             'Shoulder_L': [(0, X(0)), (1.0, X(4)), (2.0, X(0))], 'Shoulder_R': [(0, X(0)), (1.0, X(4)), (2.0, X(0))]},
        pos={'Hips': [(0, z), (1.0, (0, .015, 0)), (2.0, z)]})
    if kind == 'main':
        an['Attack_01'] = A_(1.6,
            rot={'Spine': [(0, X(0)), (.5, X(-12)), (.7, X(10)), (1.1, X(8)), (1.6, X(0))],
                 'Neck': [(0, X(0)), (.5, X(-10)), (.7, X(8)), (1.1, X(8)), (1.6, X(0))],
                 'Head': [(0, X(0)), (.5, X(-20)), (.7, X(5)), (1.1, X(5)), (1.6, X(0))],
                 'Jaw': [(0, X(0)), (.5, X(5)), (.65, X(35)), (1.1, X(35)), (1.3, X(0)), (1.6, X(0))],
                 'Tail_1': [(0, X(0)), (.5, X(-8)), (.7, X(6)), (1.6, X(0))],
                 **both([(0, X(0)), (.5, X(25)), (.7, X(-35)), (1.1, X(-30)), (1.6, X(0))])},
            pos={'Hips': [(0, z), (.5, (0, 0, -.06)), (.7, (0, 0, .10)), (1.1, (0, 0, .10)), (1.6, z)]},
            events={'vfx_start': .60, 'release': .68, 'impact': 1.05, 'return_idle': 1.45})
    else:
        an['Attack_02'] = A_(1.5,
            rot={'Spine': [(0, X(0)), (.5, X(-8)), (.7, X(6)), (1.5, X(0))],
                 'Head': [(0, X(0)), (.5, X(-15)), (.7, X(5)), (1.5, X(0))],
                 **both([(0, X(0)), (.5, X(-150)), (.65, X(-40)), (1.0, X(-30)), (1.5, X(0))]),
                 'Elbow_L': [(0, X(0)), (.5, X(-30)), (.65, X(-5)), (1.5, X(0))],
                 'Elbow_R': [(0, X(0)), (.5, X(-30)), (.65, X(-5)), (1.5, X(0))]},
            pos={'Hips': [(0, z), (.5, (0, 0, -.05)), (.7, (0, 0, .06)), (1.5, z)]},
            events={'vfx_start': .55, 'release': .66, 'impact': 1.10, 'return_idle': 1.40})
    an['Hit'] = A_(.7,
        rot={'Spine': [(0, X(0)), (.12, X(-14)), (.7, X(0))], 'Head': [(0, X(0)), (.12, X(-12)), (.7, X(0))],
             'Tail_1': [(0, X(0)), (.12, X(10)), (.7, X(0))], **both([(0, X(0)), (.12, X(25)), (.7, X(0))])},
        pos={'Hips': [(0, z), (.12, (0, 0, -.14)), (.7, z)]}, events={'recoil_peak': .12})
    up = (-160, 0, 0)
    an['Victory'] = A_(1.6,
        rot={'Shoulder_L': [(0, X(0)), (.4, (-160, 0, 12)), (1.6, (-160, 0, 12))],
             'Shoulder_R': [(0, X(0)), (.4, (-160, 0, -12)), (1.6, (-160, 0, -12))],
             'Head': [(0, X(0)), (.4, X(-10)), (1.6, X(-10))], 'Jaw': [(0, X(0)), (.4, X(25)), (1.6, X(25))],
             'Tail_2': [(0, z), (.6, (0, 15, 0)), (1.1, (0, -15, 0)), (1.6, z)]},
        pos={'Hips': [(0, z), (.5, z), (.65, (0, .15, 0)), (.8, z), (1.0, z), (1.15, (0, .15, 0)), (1.3, z), (1.6, z)]},
        events={'hold_pose': .4})
    an['Defeat'] = A_(1.8,
        rot={'Spine': [(0, X(0)), (.9, X(25)), (1.8, X(25))], 'Head': [(0, X(0)), (.9, X(25)), (1.8, X(25))],
             **both([(0, X(0)), (.9, X(15)), (1.8, X(15))]),
             'Thigh_L': [(0, X(0)), (.9, X(-35)), (1.8, X(-35))], 'Thigh_R': [(0, X(0)), (.9, X(-35)), (1.8, X(-35))],
             'Shin_L': [(0, X(0)), (.9, X(60)), (1.8, X(60))], 'Shin_R': [(0, X(0)), (.9, X(60)), (1.8, X(60))],
             'Foot_L': [(0, X(0)), (.9, X(-25)), (1.8, X(-25))], 'Foot_R': [(0, X(0)), (.9, X(-25)), (1.8, X(-25))],
             'Tail_1': [(0, X(0)), (.9, X(-10)), (1.8, X(-10))]},
        pos={'Hips': [(0, z), (.9, (0, -.14, -.1)), (1.8, (0, -.14, -.1))]}, events={'hold_pose': .9})
    return an

# ---------------------------------------------------------------- GLB writer
class Buf:
    def __init__(self): self.data = bytearray(); self.views = []; self.acc = []
    def view(self, arr, target=None):
        while len(self.data) % 4: self.data.append(0)
        b = arr.tobytes(); off = len(self.data); self.data += b
        v = dict(buffer=0, byteOffset=off, byteLength=len(b))
        if target: v['target'] = target
        self.views.append(v); return len(self.views) - 1
    def accessor(self, arr, ctype, typ, target=None, minmax=False):
        vi = self.view(arr, target)
        a = dict(bufferView=vi, componentType=ctype, count=int(arr.shape[0]), type=typ)
        if minmax: a['min'] = arr.min(axis=0).tolist() if arr.ndim > 1 else [float(arr.min())]; a['max'] = arr.max(axis=0).tolist() if arr.ndim > 1 else [float(arr.max())]
        self.acc.append(a); return len(self.acc) - 1

def build(kind, name, outdir):
    S = make_spec(kind); J, E = build_skeleton(S); parts = build_parts(S); anims = make_anims(kind)
    names = [j[0] for j in J]; wp = {j[0]: np.array(j[2], float) for j in J}; par = {j[0]: j[1] for j in J}
    jidx = {n: i for i, n in enumerate(names)}
    # merge geometry per material
    B = Buf(); prims = []
    tris = 0
    for m in range(len(MATS)):
        ps = [p for p in parts if p[4] == m]
        if not ps: continue
        P = np.concatenate([p[0] for p in ps]).astype(np.float32)
        N = np.concatenate([p[1] for p in ps]).astype(np.float32)
        off = 0; I = []
        for p in ps: I.append(p[2] + off); off += len(p[0])
        I = np.concatenate(I).astype(np.uint16 if off < 65535 else np.uint32).reshape(-1)
        Jt = np.concatenate([np.full((len(p[0]), 4), 0, np.uint8) + np.array([jidx[p[3]], 0, 0, 0], np.uint8) for p in ps])
        Wt = np.tile(np.array([1, 0, 0, 0], np.float32), (len(P), 1))
        prims.append(dict(attributes=dict(
            POSITION=B.accessor(P, 5126, 'VEC3', 34962, True), NORMAL=B.accessor(N, 5126, 'VEC3', 34962),
            JOINTS_0=B.accessor(Jt, 5121, 'VEC4', 34962), WEIGHTS_0=B.accessor(Wt, 5126, 'VEC4', 34962)),
            indices=B.accessor(I, 5123 if I.dtype == np.uint16 else 5125, 'SCALAR', 34963), material=m, mode=4))
        tris += len(I) // 3
    ibm = np.zeros((len(J), 16), np.float32)
    for n in names:
        mtx = np.eye(4); mtx[:3, 3] = -wp[n]; ibm[jidx[n]] = mtx.T.reshape(-1)
    ibm_acc = B.accessor(ibm, 5126, 'MAT4')
    # nodes
    nodes = []; nid = {}
    for n, p, w in J:
        nid[n] = len(nodes)
        loc = wp[n] - (wp[p] if p else 0)
        nodes.append(dict(name=n, translation=[float(x) for x in loc]))
    for n, p, w in E:
        nid[n] = len(nodes)
        nodes.append(dict(name=n, translation=[float(x) for x in (np.array(w) - wp[p])]))
        par[n] = p
    for n, p in par.items():
        if p: nodes[nid[p]].setdefault('children', []).append(nid[n])
    arm = len(nodes); nodes.append(dict(name='Armature', children=[nid['Root']]))
    mesh_node = len(nodes); nodes.append(dict(name=name, mesh=0, skin=0))
    skin = dict(joints=[nid[n] for n in names], skeleton=nid['Root'], inverseBindMatrices=ibm_acc)
    # animations
    ganims = []
    for an_name, a in anims.items():
        samplers = []; channels = []
        def chan(joint, path, keys):
            ts = np.array([k[0] for k in keys], np.float32)
            if path == 'rotation': out = np.array([qeuler(k[1]) for k in keys], np.float32); typ = 'VEC4'
            else:
                base = nodes[nid[joint]]['translation']
                out = np.array([np.array(base) + np.array(k[1]) for k in keys], np.float32); typ = 'VEC3'
            si = len(samplers)
            samplers.append(dict(input=B.accessor(ts, 5126, 'SCALAR', None, True), output=B.accessor(out, 5126, typ), interpolation='LINEAR'))
            channels.append(dict(sampler=si, target=dict(node=nid[joint], path=path)))
        for j, k in a['rot'].items(): chan(j, 'rotation', k)
        for j, k in a['pos'].items(): chan(j, 'translation', k)
        ganims.append(dict(name=an_name, samplers=samplers, channels=channels,
                           extras=dict(duration=a['dur'], loop=a['loop'], events=a['events'])))
    mats = []
    for i, m in enumerate(MATS):
        col = S[m] if m in S else S['body']
        mm = dict(name=m, pbrMetallicRoughness=dict(baseColorFactor=[*[float(c) for c in col], 1.0], metallicFactor=0.0, roughnessFactor=0.85), doubleSided=False)
        if m == 'glow': mm['emissiveFactor'] = [float(c) * .8 for c in col]
        mats.append(mm)
    gltf = dict(asset=dict(version='2.0', generator='God Line pilot script (procedural, rigid skin)'),
                scene=0, scenes=[dict(nodes=[arm, mesh_node])], nodes=nodes, skins=[skin],
                meshes=[dict(name=name, primitives=prims)], materials=mats, animations=ganims,
                accessors=B.acc, bufferViews=B.views, buffers=[dict(byteLength=len(B.data))],
                extras=dict(units='metre', up='Y', forward='+Z', root='ground between feet',
                            note='Pilot placeholder. Flat colours, rigid skinning, no textures.'))
    js = json.dumps(gltf, separators=(',', ':')).encode()
    while len(js) % 4: js += b' '
    bn = bytes(B.data)
    while len(bn) % 4: bn += b'\0'
    glb = struct.pack('<III', 0x46546C67, 2, 12 + 8 + len(js) + 8 + len(bn)) + struct.pack('<II', len(js), 0x4E4F534A) + js + struct.pack('<II', len(bn), 0x004E4942) + bn
    path = os.path.join(outdir, f'{name}.glb'); open(path, 'wb').write(glb)
    verts = sum(a['count'] for a in B.acc if a.get('type') == 'VEC3' and a.get('min') and len(a['min']) == 3 and a['bufferView'] in [])  # unused
    return path, tris, len(glb), len(J), [a for a in anims]

if __name__ == '__main__':
    out = sys.argv[1] if len(sys.argv) > 1 else '.'
    os.makedirs(out, exist_ok=True)
    for kind, name in (('main', 'kaiju_main_pilot'), ('crystal', 'kaiju_crystal_pilot')):
        p, t, sz, nj, an = build(kind, name, out)
        print(f'{p}: {t} triangles, {sz/1024:.0f} KB, {nj} joints, clips={an}')
