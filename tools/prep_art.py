"""Normalise art drafts into game assets (res/drawable-nodpi). usage: python3 -I tools/prep_art.py <drafts_dir> <res_dir> [<zombie_pack_dir>]
Zombies: 640x640 canvas, character height 636, feet at bottom, centred. Plant: 820x640 canvas, stem at 34% of width, bottom aligned.
Effects: cropped to content. Background: 1600x1000 JPEG."""
import sys, os
import numpy as np
from PIL import Image
src, dst = sys.argv[1], sys.argv[2]
def load(n): return Image.open(os.path.join(src, n)).convert("RGBA")
def bbox(im, t=40):
    a = np.array(im)[:, :, 3] > t
    ys, xs = np.where(a); return xs.min(), ys.min(), xs.max() + 1, ys.max() + 1
def save(im, n): im.save(os.path.join(dst, n), optimize=True)
def zombie(n, out, flip=False, base=None):
    im = load(n) if base is None else Image.open(os.path.join(base, n)).convert("RGBA")
    if flip: im = im.transpose(Image.FLIP_LEFT_RIGHT)
    x0, y0, x1, y1 = bbox(im); c = im.crop((x0, y0, x1, y1))
    s = min(636 / c.height, 640 / c.width); c = c.resize((max(1, round(c.width * s)), max(1, round(c.height * s))), Image.LANCZOS)
    cv = Image.new("RGBA", (640, 640), (0, 0, 0, 0)); cv.paste(c, ((640 - c.width) // 2, 640 - 2 - c.height), c); save(cv, out)
def plant(n, out):
    im = load(n); x0, y0, x1, y1 = bbox(im); c = im.crop((x0, y0, x1, y1))
    a = np.array(c)[:, :, 3] > 40; h = c.height
    rows = a[int(h * .50):int(h * .58)]; xs = np.where(rows.any(0))[0]; stem = xs.mean()   # stem x inside the crop
    s = 636 / h; c = c.resize((round(c.width * s), round(c.height * s)), Image.LANCZOS); stem *= s
    W = 820; cv = Image.new("RGBA", (W, 640), (0, 0, 0, 0)); cv.paste(c, (round(0.34 * W - stem), 640 - 2 - c.height), c); save(cv, out)
    print(out, "stem", round(stem), "crop w", c.width)
def crop(n, out, w):
    im = load(n); x0, y0, x1, y1 = bbox(im, 8); c = im.crop((x0, y0, x1, y1)); c = c.resize((w, round(c.height * w / c.width)), Image.LANCZOS); save(c, out)
for n, o in [("zombie_walk_1", "thai_zombie_walk1"), ("zombie_walk_2", "thai_zombie_walk2"), ("zombie_eat", "thai_zombie_eat"), ("zombie_hit", "thai_zombie_hit"),
             ("zombie_flag_walk_1", "thai_zflag_walk1"), ("zombie_flag_walk_2", "thai_zflag_walk2"), ("zombie_flag_hit", "thai_zflag_hit")]: zombie(n + ".png", o + ".png")
plant("plant_cheer.png", "thai_plant_cheer.png"); plant("plant_scared.png", "thai_plant_scared.png")
crop("fx_fire_master.png", "thai_fx_fire.png", 480); crop("fx_hit.png", "thai_fx_hit.png", 384); crop("fx_poof.png", "thai_fx_poof.png", 384)
Image.open(os.path.join(src, "bg_garden.png")).convert("RGB").resize((1600, 1000), Image.LANCZOS).save(os.path.join(dst, "thai_bg.jpg"), quality=88)

if len(sys.argv) > 3:   # extra zombie types + fields (all face left; the sprout is mirrored)
    pk = sys.argv[3]
    for n, flip in [("sprout", True), ("courier", False), ("brute", False), ("mummy", False), ("franken", False)]:
        zombie("zombie_%s.png" % n, "thai_z_%s.png" % n, flip, pk)
    for n in ("orchard", "twilight"):
        Image.open(os.path.join(pk, "bg_field_%s.png" % n)).convert("RGB").resize((1600, 1000), Image.LANCZOS).save(os.path.join(dst, "thai_bg_%s.jpg" % n), quality=88)
