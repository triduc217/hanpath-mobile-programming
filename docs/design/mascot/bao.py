"""Linh vật Bao (gấu trúc) — mô tả hình khối một lần, xuất SVG và Android VectorDrawable."""
import math, os, sys

INK = '#1A1A1A'; WHITE = '#FFFFFF'; CREAM = '#F3EEE0'; SHADE = '#E3DCCB'
BLACK = '#222222'; BLACK_HI = '#454545'; PINK = '#FF9E8A'; ORANGE = '#FF5A1F'; ORANGE_SH = '#D9461A'
YELLOW = '#FFD60A'; YELLOW_SH = '#E8B800'; RED = '#C8433A'; TEAL = '#00C2A8'; SKY = '#7CC8F2'
SW = 4  # nét viền chính

def ell(cx, cy, rx, ry):
    return f"M{cx-rx:.2f},{cy:.2f} a{rx},{ry} 0 1,0 {2*rx},0 a{rx},{ry} 0 1,0 {-2*rx},0 Z"

def star(cx, cy, r, inner=0.45, n=5, rot=-90):
    pts = []
    for i in range(2*n):
        rr = r if i % 2 == 0 else r*inner
        a = math.radians(rot + i*180/n)
        pts.append(f"{cx+rr*math.cos(a):.2f},{cy+rr*math.sin(a):.2f}")
    return "M" + " L".join(pts) + " Z"

class Shape:
    def __init__(self, d, fill=None, stroke=None, sw=SW, alpha=1.0, rot=0, pivot=(100, 100)):
        self.d, self.fill, self.stroke, self.sw, self.alpha, self.rot, self.pivot = d, fill, stroke, sw, alpha, rot, pivot

def S(*a, **k): return Shape(*a, **k)

# ---------- các bộ phận dùng chung ----------
def crescent(cx, cy, rx, ry, a0, a1, inset=3, depth=0.18, n=24):
    """Mảng bóng hình lưỡi liềm bám sát mép trong của một elip (từ góc a0 đến a1, độ)."""
    rxi, ryi = rx - inset, ry - inset
    outer = [(cx + rxi*math.cos(math.radians(a0 + (a1-a0)*i/n)), cy + ryi*math.sin(math.radians(a0 + (a1-a0)*i/n))) for i in range(n+1)]
    inner = []
    for i in range(n, -1, -1):
        t = i/n; a = math.radians(a0 + (a1-a0)*t)
        k = 1 - depth*math.sin(math.pi*t)           # lõm vào nhiều nhất ở giữa cung
        inner.append((cx + rxi*k*math.cos(a), cy + ryi*k*math.sin(a)))
    pts = outer + inner
    return "M" + " L".join(f"{x:.2f},{y:.2f}" for x, y in pts) + " Z"

def ground(): return [S(ell(100, 188, 54, 7), fill=INK, alpha=0.14)]
def ears(): return [S(ell(56, 40, 17, 17), fill=BLACK, stroke=INK), S(ell(144, 40, 17, 17), fill=BLACK, stroke=INK),
                    S(ell(56, 41, 7, 7), fill=BLACK_HI), S(ell(144, 41, 7, 7), fill=BLACK_HI)]
def body():
    return [S(ell(100, 140, 50, 46), fill=WHITE, stroke=INK),
            S(crescent(100, 140, 50, 46, -40, 75), fill=SHADE),                   # bóng bên phải
            S(ell(100, 148, 28, 24), fill=CREAM)]
def feet():
    return [S(ell(72, 178, 19, 12), fill=BLACK, stroke=INK), S(ell(128, 178, 19, 12), fill=BLACK, stroke=INK),
            S(ell(72, 178, 8, 5), fill=BLACK_HI), S(ell(128, 178, 8, 5), fill=BLACK_HI)]
def scarf():
    return [S("M60,110 Q100,128 140,110 L143,124 Q100,144 57,124 Z", fill=ORANGE, stroke=INK, sw=3),
            S("M120,130 L134,158 L120,156 L112,134 Z", fill=ORANGE_SH, stroke=INK, sw=3)]
def head(rot=0):
    return [S(ell(100, 76, 54, 46), fill=WHITE, stroke=INK, rot=rot),
            S(crescent(100, 76, 54, 46, -10, 80, depth=0.16), fill=SHADE, rot=rot)]
def patches(rot=0):
    return [S(ell(80, 80, 13, 17), fill=BLACK, rot=rot + 28, pivot=(80, 80)),
            S(ell(120, 80, 13, 17), fill=BLACK, rot=rot - 28, pivot=(120, 80))]
def eyes_open(dx=0, dy=0, rot=0):
    out = []
    for cx in (82, 118):
        out += [S(ell(cx, 78, 6.2, 6.2), fill=WHITE, rot=rot), S(ell(cx + 1 + dx, 79 + dy, 3.6, 3.6), fill=INK, rot=rot),
                S(ell(cx + 2.4 + dx, 77 + dy, 1.4, 1.4), fill=WHITE, rot=rot)]
    return out
def eyes_happy(rot=0):
    return [S("M75,82 Q82,72 89,82", stroke=WHITE, sw=3.4, rot=rot), S("M111,82 Q118,72 125,82", stroke=WHITE, sw=3.4, rot=rot)]
def eyes_closed(rot=0):
    return [S("M75,79 Q82,86 89,79", stroke=WHITE, sw=3.2, rot=rot), S("M111,79 Q118,86 125,79", stroke=WHITE, sw=3.2, rot=rot)]
def nose(rot=0): return [S("M93,92 Q100,88 107,92 Q104,99 100,99 Q96,99 93,92 Z", fill=INK, rot=rot)]
def cheeks(rot=0): return [S(ell(66, 98, 8, 5), fill=PINK, alpha=0.75, rot=rot), S(ell(134, 98, 8, 5), fill=PINK, alpha=0.75, rot=rot)]
def smile(rot=0): return [S("M91,103 Q95.5,109 100,103 Q104.5,109 109,103", stroke=INK, sw=2.6, rot=rot)]
def arm(cx, cy, r, length=24):
    return [S(ell(cx, cy, 13, length), fill=BLACK, stroke=INK, rot=r, pivot=(cx, cy)),
            S(ell(cx, cy - length + 9, 6, 5), fill=BLACK_HI, rot=r, pivot=(cx, cy))]

# ---------- tư thế ----------
def pose_wave():
    return (ground() + ears() + body() + feet() + scarf() + arm(64, 146, 18, 22) + arm(160, 94, 36, 26) + head() + patches()
            + eyes_open() + nose() + cheeks() + smile()
            + [S("M184,40 Q192,50 190,62", stroke=ORANGE, sw=3.5), S("M192,26 Q199,36 198,50", stroke=ORANGE, sw=3)])

def pose_cheer():
    stars = [S(star(32, 52, 11), fill=YELLOW, stroke=INK, sw=2.5), S(star(170, 40, 9), fill=YELLOW, stroke=INK, sw=2.5),
             S(star(178, 118, 7), fill=YELLOW, stroke=INK, sw=2.2), S(star(22, 120, 6), fill=YELLOW, stroke=INK, sw=2)]
    return (ground() + ears() + body() + feet() + scarf() + arm(42, 94, -36, 26) + arm(158, 94, 36, 26) + head() + patches()
            + eyes_happy() + nose() + cheeks()
            + [S("M89,102 Q100,122 111,102 Z", fill=RED, stroke=INK, sw=2.6), S("M95,110 Q100,116 105,110 Q100,107 95,110 Z", fill=PINK)]
            + stars)

def pose_oops():
    t = -9
    return (ground() + ears() + body() + feet() + scarf() + arm(70, 140, 30, 22) + arm(130, 140, -30, 22)
            + [Shape(s.d, s.fill, s.stroke, s.sw, s.alpha, rot=t, pivot=(100, 110)) for s in head() + patches() + eyes_open(dx=-1.5, dy=1.5) + nose() + cheeks()]
            + [S("M70,62 L88,58", stroke=INK, sw=3, rot=t, pivot=(100, 110)), S("M112,58 L130,62", stroke=INK, sw=3, rot=t, pivot=(100, 110)),
               S(ell(100, 106, 4.5, 5), fill=RED, stroke=INK, sw=2.4, rot=t, pivot=(100, 110)),
               S("M160,44 Q168,58 160,64 Q152,58 160,44 Z", fill=SKY, stroke=INK, sw=2.5)])

def pose_sleep():
    z = [S("M166,22 L182,22 L166,38 L182,38", stroke=INK, sw=3.2), S("M184,4 L194,4 L184,14 L194,14", stroke=INK, sw=2.6)]
    t = 8
    return (ground() + ears() + body() + feet() + scarf() + arm(78, 146, 50, 22) + arm(122, 146, -50, 22)
            + [Shape(s.d, s.fill, s.stroke, s.sw, s.alpha, rot=t, pivot=(100, 110)) for s in head() + patches() + eyes_closed() + nose() + cheeks()]
            + [S("M96,104 Q100,107 104,104", stroke=INK, sw=2.4, rot=t, pivot=(100, 110))] + z)

def pose_read():
    y = -8
    book = [S(f"M42,{132+y} Q76,{120+y} 100,{134+y} Q124,{120+y} 158,{132+y} L158,{174+y} Q124,{164+y} 100,{178+y} Q76,{164+y} 42,{174+y} Z", fill=YELLOW, stroke=INK, sw=3),
            S(f"M50,{128+y} Q76,{118+y} 100,{130+y} L100,{170+y} Q76,{158+y} 50,{166+y} Z", fill=WHITE, stroke=INK, sw=3),
            S(f"M150,{128+y} Q124,{118+y} 100,{130+y} L100,{170+y} Q124,{158+y} 150,{166+y} Z", fill=WHITE, stroke=INK, sw=3),
            S(f"M60,{138+y} Q76,{132+y} 90,{139+y}", stroke=SHADE, sw=3), S(f"M60,{148+y} Q76,{142+y} 90,{149+y}", stroke=SHADE, sw=3),
            S(f"M110,{139+y} Q124,{132+y} 140,{138+y}", stroke=SHADE, sw=3), S(f"M110,{149+y} Q124,{142+y} 140,{148+y}", stroke=SHADE, sw=3)]
    return (ground() + ears() + body() + feet() + scarf() + head() + patches() + eyes_open(dy=3) + nose() + cheeks() + smile()
            + book + arm(48, 142, -24, 18) + arm(152, 142, 24, 18))

POSES = {'wave': pose_wave, 'cheer': pose_cheer, 'oops': pose_oops, 'sleep': pose_sleep, 'read': pose_read}

def to_svg(shapes, label):
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 200" width="200" height="200" role="img" aria-label="{label}">']
    for s in shapes:
        attrs = [f'd="{s.d}"']
        attrs.append(f'fill="{s.fill}"' if s.fill else 'fill="none"')
        if s.stroke: attrs += [f'stroke="{s.stroke}"', f'stroke-width="{s.sw}"', 'stroke-linecap="round"', 'stroke-linejoin="round"']
        if s.alpha < 1: attrs.append(f'opacity="{s.alpha}"')
        p = f'<path {" ".join(attrs)}/>'
        if s.rot: p = f'<g transform="rotate({s.rot} {s.pivot[0]} {s.pivot[1]})">{p}</g>'
        out.append(p)
    out.append('</svg>')
    return '\n'.join(out)

def to_vector(shapes, label):
    out = ['<?xml version="1.0" encoding="utf-8"?>',
           f'<!-- Linh vật Bao: {label}. Sinh từ docs/design/mascot/bao.py, không sửa tay. -->',
           '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
           '    android:width="200dp" android:height="200dp"',
           '    android:viewportWidth="200" android:viewportHeight="200">']
    for s in shapes:
        a = [f'android:pathData="{s.d}"']
        if s.fill: a.append(f'android:fillColor="{s.fill}"')
        if s.stroke:
            a += [f'android:strokeColor="{s.stroke}"', f'android:strokeWidth="{s.sw}"', 'android:strokeLineCap="round"', 'android:strokeLineJoin="round"']
        if s.alpha < 1: a.append(f'android:fillAlpha="{s.alpha}"')
        p = '    <path ' + '\n        '.join(a) + ' />'
        if s.rot:
            p = f'    <group android:rotation="{s.rot}" android:pivotX="{s.pivot[0]}" android:pivotY="{s.pivot[1]}">\n    {p}\n    </group>'
        out.append(p)
    out.append('</vector>\n')
    return '\n'.join(out)

LABELS = {'wave': 'Bao vẫy tay chào', 'cheer': 'Bao reo mừng', 'oops': 'Bao bối rối', 'sleep': 'Bao đang ngủ', 'read': 'Bao đọc sách'}
if __name__ == '__main__':
    svg_dir, xml_dir = sys.argv[1], sys.argv[2]
    os.makedirs(svg_dir, exist_ok=True); os.makedirs(xml_dir, exist_ok=True)
    for name, fn in POSES.items():
        shapes = fn()
        open(f'{svg_dir}/bao_{name}.svg', 'w').write(to_svg(shapes, LABELS[name]))
        open(f'{xml_dir}/bao_{name}.xml', 'w').write(to_vector(shapes, LABELS[name]))
    print('ok', list(POSES))
