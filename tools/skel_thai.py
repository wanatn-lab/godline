"""Derive Thai stroke polylines from a looped Thai font skeleton -> tools/thai_strokes.json (unit box, y down).
   usage: python3 tools/skel_thai.py <font.ttf>"""
import sys, json, math
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from skimage.morphology import skeletonize
CH="กขฃคฅฆงจฉชซฌญฎฏฐฑฒณดตถทธนบปผฝพฟภมยรลวศษสหฬอฮ"
SP=dict(zip(CH,"ไก่ ไข่ ขวด ควาย คน ระฆัง งู จาน ฉิ่ง ช้าง โซ่ เฌอ หญิง ชฎา ปฏัก ฐาน มณโฑ ผู้เฒ่า เณร เด็ก เต่า ถุง ทหาร ธง หนู ใบไม้ ปลา ผึ้ง ฝา พาน ฟัน สำเภา ม้า ยักษ์ เรือ ลิง แหวน ศาลา ฤๅษี เสือ หีบ จุฬา อ่าง นกฮูก".split()))
S=700
from scipy import ndimage
LOW_HEAD=set('ฎฏ')   # sources say these start with the loop at the bottom
font=ImageFont.truetype(sys.argv[1],S)
NB=[(-1,-1),(-1,0),(-1,1),(0,-1),(0,1),(1,-1),(1,0),(1,1)]
def render(c):
    im=Image.new("L",(S*2,S*2),255);ImageDraw.Draw(im).text((S//2,S//4),c,font=font,fill=0)
    a=np.array(im)<128; ys,xs=np.where(a)
    return a[ys.min():ys.max()+1, xs.min():xs.max()+1], ys.min(), xs.min()
def deg(sk,y,x):
    return sum(1 for dy,dx in NB if 0<=y+dy<sk.shape[0] and 0<=x+dx<sk.shape[1] and sk[y+dy,x+dx])
def prune(sk,L):
    sk=sk.copy()
    for _ in range(2):
        ends=[(y,x) for y,x in zip(*np.where(sk)) if deg(sk,y,x)==1]
        for e in ends:
            path=[e];prev=None;cur=e
            while True:
                nb=[(cur[0]+dy,cur[1]+dx) for dy,dx in NB if 0<=cur[0]+dy<sk.shape[0] and 0<=cur[1]+dx<sk.shape[1] and sk[cur[0]+dy,cur[1]+dx] and (cur[0]+dy,cur[1]+dx) not in path]
                if len(nb)!=1: break
                cur=nb[0];path.append(cur)
                if len(path)>L: break
            if len(path)<=L and len(nb)>=2:      # short spur ending at a junction
                for p in path[:-1]: sk[p]=False
        sk=skeletonize(sk)
    return sk
def walk(sk, start, vis, left_first=False):
    path=[start];vis.add(start);cur=start
    while True:
        recent=path[-4:-1]
        cand=[]
        for dy,dx in NB:
            q=(cur[0]+dy,cur[1]+dx)
            if 0<=q[0]<sk.shape[0] and 0<=q[1]<sk.shape[1] and sk[q] and q not in vis:
                if any(max(abs(q[0]-r[0]),abs(q[1]-r[1]))<=1 for r in recent): continue
                cand.append(q)
        if not cand: break
        if left_first and len(path)==1:
            cand.sort(key=lambda q:q[1]-cur[1]); cand=cand[:1]   # head goes anticlockwise: leave the top point to the left
        if len(cand)>1 and len(path)>=10:
            d0=(cur[0]-path[-10][0],cur[1]-path[-10][1]); n0=math.hypot(*d0) or 1
            def sc(q):
                # look ahead along that branch to judge direction
                k=q;seen={cur,q};
                for _ in range(8):
                    nx=[(k[0]+dy,k[1]+dx) for dy,dx in NB if 0<=k[0]+dy<sk.shape[0] and 0<=k[1]+dx<sk.shape[1] and sk[k[0]+dy,k[1]+dx] and (k[0]+dy,k[1]+dx) not in seen and (k[0]+dy,k[1]+dx) not in vis]
                    if not nx: break
                    k=nx[0];seen.add(k)
                d=(k[0]-cur[0],k[1]-cur[1]);n=math.hypot(*d) or 1
                return (d0[0]*d[0]+d0[1]*d[1])/(n0*n)
            cand.sort(key=sc,reverse=True)
        nxt=cand[0]
        for c in cand[1:]:                    # mark siblings so parallel pixels are not re-entered later
            if max(abs(c[0]-nxt[0]),abs(c[1]-nxt[1]))<=1: vis.add(c)
        cur=nxt;path.append(cur);vis.add(cur)
    return path
def rdp(pts,eps):
    if len(pts)<3: return pts
    a=np.array(pts[0]);b=np.array(pts[-1]);ab=b-a;n=np.linalg.norm(ab)
    best=-1;bi=0
    for i in range(1,len(pts)-1):
        p=np.array(pts[i]); d=np.linalg.norm(p-a) if n==0 else abs(ab[0]*(p-a)[1]-ab[1]*(p-a)[0])/n
        if d>best: best=d;bi=i
    if best>eps: return rdp(pts[:bi+1],eps)[:-1]+rdp(pts[bi:],eps)
    return [pts[0],pts[-1]]
def smooth(p,k=7):
    a=np.array(p,float); o=a.copy(); h=k//2
    for i in range(1,len(a)-1):
        lo=max(0,i-h);hi=min(len(a),i+h+1);m=min(i-lo,hi-1-i);o[i]=a[i-m:i+m+1].mean(0)
    return o
res={};glyphs={}
for c in CH:
    g,oy,ox=render(c); glyphs[c]=g
# unified vertical frame so letters keep relative height; baseline = bottom of non-descender letters
H=max(g.shape[0] for g in glyphs.values())
for c in CH:
    g=glyphs[c]
    sk=prune(skeletonize(g),int(S*0.05))
    vis=set(); strokes=[]
    # head = the loop (hole): start at its top point, run anticlockwise; letters without a loop (ก ธ) fall back to top-left
    lab,n=ndimage.label(~g); border=set(lab[0,:])|set(lab[-1,:])|set(lab[:,0])|set(lab[:,-1])
    holes=[]
    for i in range(1,n+1):
        if i in border: continue
        ys,xs=np.where(lab==i)
        if len(ys)>int(S*S*0.0006): holes.append((ys.mean(),xs.mean(),np.sqrt(len(ys)/np.pi)))
    if holes:
        hy,hx,hr=(max(holes) if c in LOW_HEAD else min(holes))
        ring=[(y,x) for y,x in zip(*np.where(sk))]
        st=min(ring,key=lambda p:(p[0]-(hy-hr*1.4))**2+(p[1]-hx)**2)
        path=walk(sk,st,vis,left_first=True)
        if len(path)>=int(S*0.06): strokes.append(path)
    while True:
        rem=[(y,x) for y,x in zip(*np.where(sk)) if (y,x) not in vis]
        if len(rem)<int(S*0.06): break
        ends=[p for p in rem if deg(sk,*p)==1 and not any((p[0]+dy,p[1]+dx) in vis for dy,dx in NB)]
        pool=ends if ends else rem
        if strokes:   # continue from the drawn part: an undrawn pixel touching it, nearest to where the last stroke ended
            e=strokes[-1][-1]
            touch=[p for p in rem if any((p[0]+dy,p[1]+dx) in vis for dy,dx in NB+[(-2,0),(2,0),(0,-2),(0,2)])]
            pool=sorted(touch or ends or rem,key=lambda p:(p[0]-e[0])**2+(p[1]-e[1])**2)[:1]
        else:
            pool=[min(pool,key=lambda p:p[0]*1.0+p[1]*0.6)]   # top-left first
        path=walk(sk,pool[0],vis)
        if len(path)>=int(S*0.06): strokes.append(path)
    # normalise: vertical: glyph aligned to the bottom (baseline) of the unified frame; x centred
    h,w=g.shape; scale=0.92/H
    off_y=1.0-0.04-h*scale if True else 0
    # letters whose bottom is a descender/tail still sit on the same frame bottom -> fine for MVP
    off_x=0.5-w*scale/2
    out=[]
    for p in strokes:
        q=smooth([(x,y) for y,x in p]); q=rdp([tuple(v) for v in q],3.0)
        out.append([(round(off_x+x*scale,3),round(off_y+y*scale,3)) for x,y in q])
    res[c]=out
    print(c,[len(s) for s in out])
json.dump(res,open("tools/thai_strokes.json","w"),ensure_ascii=False)
# preview
W,Hh=150,200
im=Image.new("RGB",(11*(2*W+30),4*(Hh+30)),"white");d=ImageDraw.Draw(im)
fn=ImageFont.truetype(sys.argv[1],110)
for i,c in enumerate(CH):
    ox=(i%11)*(2*W+30)+10;oy=(i//11)*(Hh+30)+10
    for k,s in enumerate(res[c]):
        col=["red","blue","green","orange"][k%4]
        d.line([(ox+x*W+10,oy+y*Hh) for x,y in s],fill=col,width=5,joint="curve")
        x0,y0=s[0];d.ellipse([ox+x0*W+4,oy+y0*Hh-6,ox+x0*W+16,oy+y0*Hh+6],fill="black")
    d.text((ox+W+10,oy+30),c,font=fn,fill="black")
im.save("/tmp/preview2.png")
