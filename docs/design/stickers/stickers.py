"""Bộ hình dán (sticker) của HanPath, vẽ tay bằng hình khối, cùng nét với linh vật Bao.

Thay cho emoji của bàn phím: mỗi hình có viền mực, màu phẳng trong bảng màu của app và
một đường viền giấy bên ngoài (kiểu sticker bế), nên đặt trên nền sáng hay nền tối đều rõ.

Chạy:  python3 stickers.py <thư mục svg> <thư mục res/drawable>
Xuất ra SVG (để xem, đưa vào báo cáo) và VectorDrawable st_<tên>.xml (app dùng). Không sửa tay file sinh ra.
"""
import math, os, sys

INK = '#1A1A1A'; PAPER = '#FFFCF2'; WHITE = '#FFFFFF'; CREAM = '#F3EEE0'; GREY = '#CFC8B8'
YELLOW = '#FFD60A'; YELLOW_SH = '#E8B800'; ORANGE = '#FF5A1F'; ORANGE_SH = '#D9461A'
TEAL = '#23C9B6'; TEAL_SH = '#14A898'; RED = '#E8483C'; SKY = '#7CC8F2'; BROWN = '#B9783F'; PINK = '#FF9E8A'
# Bảng pastel của bản 1.6 (bộ Figma "Language Learning App UI Kit"): tím phát âm, đào thẻ từ, san hô, lime tiến độ.
PURPLE = '#A99AFF'; PURPLE_SH = '#8676F0'; PEACH = '#FFCEB8'; PEACH_SH = '#F5A98A'; CORAL = '#FF8C82'
LIME = '#D8FFB3'; LIME_SH = '#AEDD7E'
BRONZE = '#E8A974'; BRONZE_SH = '#C47F45'; SILVER = '#DDE2EA'; SILVER_SH = '#AAB3C0'
SW = 2.2      # nét viền mực
CUT = 4.6     # độ dày viền giấy bao ngoài (cộng thêm vào nét viền)
FIT = 0.86    # thu cả hình vào giữa để viền giấy không bị cắt ở mép khung 48×48


class Shape:
    def __init__(self, d, fill=None, stroke=None, sw=SW, alpha=1.0, rot=0, pivot=(24, 24), cut=None, xf=None):
        self.d, self.fill, self.stroke, self.sw, self.alpha, self.rot, self.pivot = d, fill, stroke, sw, alpha, rot, pivot
        # xf = (tỉ lệ, dịch x, dịch y): thu một hình có sẵn để ghép vào hình khác (vd. hình nhỏ trong huy chương).
        self.xf = xf
        # Hình có viền mực hoặc nét đậm thì được bế viền giấy; nét trang trí mảnh bên trong thì không.
        self.cut = cut if cut is not None else (stroke == INK and (fill is not None or sw >= 2.4))


def S(*a, **k): return Shape(*a, **k)


def ell(cx, cy, rx, ry=None):
    ry = rx if ry is None else ry
    return f"M{cx-rx:.2f},{cy:.2f} a{rx},{ry} 0 1,0 {2*rx},0 a{rx},{ry} 0 1,0 {-2*rx},0 Z"


def rrect(x, y, w, h, r):
    r = min(r, w / 2, h / 2)
    return (f"M{x+r:.2f},{y:.2f} H{x+w-r:.2f} Q{x+w:.2f},{y:.2f} {x+w:.2f},{y+r:.2f} V{y+h-r:.2f} "
            f"Q{x+w:.2f},{y+h:.2f} {x+w-r:.2f},{y+h:.2f} H{x+r:.2f} Q{x:.2f},{y+h:.2f} {x:.2f},{y+h-r:.2f} "
            f"V{y+r:.2f} Q{x:.2f},{y:.2f} {x+r:.2f},{y:.2f} Z")


def line(x1, y1, x2, y2): return f"M{x1},{y1} L{x2},{y2}"


def star(cx, cy, r, inner=0.48, n=5, rot=-90):
    pts = []
    for i in range(2 * n):
        rr = r if i % 2 == 0 else r * inner
        a = math.radians(rot + i * 180 / n)
        pts.append(f"{cx+rr*math.cos(a):.2f},{cy+rr*math.sin(a):.2f}")
    return "M" + " L".join(pts) + " Z"


def glint(d): return S(d, stroke=WHITE, sw=2.2, alpha=0.9)


# ---------------- kỹ năng ----------------
def listen():
    return [S("M10,30 V24 A14,14 0 0 1 38,24 V30", stroke=INK, sw=3.6),
            S(rrect(6, 23, 10, 17, 4.5), fill=ORANGE, stroke=INK), S(rrect(32, 23, 10, 17, 4.5), fill=ORANGE, stroke=INK),
            S(rrect(12.5, 26, 3.5, 11, 1.7), fill=ORANGE_SH), S(rrect(32, 26, 3.5, 11, 1.7), fill=ORANGE_SH),
            glint("M8.8,27 V31")]


def read():
    return [S("M3,13 V39 C11,37 18,37 24,41 C30,37 37,37 45,39 V13", fill=TEAL, stroke=INK),
            S("M24,13 C18,9 11,9 6,11 V35 C11,33 18,33 24,37 Z", fill=WHITE, stroke=INK),
            S("M24,13 C30,9 37,9 42,11 V35 C37,33 30,33 24,37 Z", fill=CREAM, stroke=INK),
            S("M10,17 C13,16 17,16 20,17.5", stroke=GREY, sw=1.8), S("M10,22 C13,21 17,21 20,22.5", stroke=GREY, sw=1.8),
            S("M10,27 C13,26 16,26 18,27", stroke=GREY, sw=1.8),
            S("M28,17.5 C31,16 35,16 38,17", stroke=GREY, sw=1.8), S("M28,22.5 C31,21 35,21 38,22", stroke=GREY, sw=1.8)]


def write():
    # Bút lông: cán tre, khâu kim loại, ngòi mực; nét mực vung ra phía dưới.
    rot, pv = 40, (24, 22)
    return [S("M5,42 C12,36 18,44 26,40 S38,36 43,40", stroke=INK, sw=3),
            S(rrect(20.5, 2, 7, 25, 3.2), fill=YELLOW_SH, stroke=INK, rot=rot, pivot=pv),
            S(line(22.5, 9, 25.5, 9), stroke=BROWN, sw=1.6, rot=rot, pivot=pv),
            S(line(22.5, 15, 25.5, 15), stroke=BROWN, sw=1.6, rot=rot, pivot=pv),
            S(rrect(19.5, 26, 9, 5, 1.5), fill=ORANGE, stroke=INK, rot=rot, pivot=pv),
            S("M19.8,31 C19.8,36 22,41 24,44 C26,41 28.2,36 28.2,31 Z", fill=INK, stroke=INK, rot=rot, pivot=pv)]


def speak():
    return [S("M9,8 H39 Q44,8 44,13 V29 Q44,34 39,34 H23 L13,42 L14.5,34 H9 Q4,34 4,29 V13 Q4,8 9,8 Z", fill=TEAL, stroke=INK),
            S(ell(15, 21, 2.7), fill=WHITE), S(ell(24, 21, 2.7), fill=WHITE), S(ell(33, 21, 2.7), fill=WHITE)]


# ---------------- số liệu ----------------
def streak():
    return [S("M24,3 C27,11 38,16 38,28 C38,37 32,44 24,44 C16,44 10,37 10,29 C10,22 14,18 16.5,13 "
              "C18.5,18 20.5,20 22,20.5 C21.5,14 22,8 24,3 Z", fill=ORANGE, stroke=INK),
            S("M24,22 C26.5,27 31,29.5 31,34.5 C31,39 28,42 24,42 C20,42 17,39 17,35 C17,31 19.5,29 21,26 "
              "C22,28 23,28 24,22 Z", fill=YELLOW),
            glint("M14,27 C14,24 15.5,21.5 17,20")]


def words():
    # Chồng thẻ, thẻ trên cùng có chữ 中 vẽ bằng nét.
    return [S(rrect(9, 10, 26, 32, 4.5), fill=YELLOW, stroke=INK, rot=-12, pivot=(22, 26)),
            S(rrect(14, 7, 25, 33, 4.5), fill=WHITE, stroke=INK),
            S(rrect(19.5, 17, 14, 10, 2), stroke=INK, sw=2.6, cut=False),
            S(line(26.5, 12, 26.5, 34), stroke=INK, sw=2.6, cut=False)]


def reviewed():
    # Tờ lịch có dấu tích: số lượt ôn hôm nay.
    return [S(rrect(6, 9, 36, 33, 6), fill=WHITE, stroke=INK),
            S("M6,15 Q6,9 12,9 H36 Q42,9 42,15 V18 H6 Z", fill=ORANGE, stroke=INK),
            S(line(15, 5, 15, 12), stroke=INK, sw=3), S(line(33, 5, 33, 12), stroke=INK, sw=3),
            S("M15,29 L21,35 L33,23", stroke=TEAL, sw=4.2)]


def due():
    return [S(ell(12, 11, 6.5, 5.5), fill=ORANGE, stroke=INK, rot=-35, pivot=(12, 11)),
            S(ell(36, 11, 6.5, 5.5), fill=ORANGE, stroke=INK, rot=35, pivot=(36, 11)),
            S(line(13, 39, 10, 44), stroke=INK, sw=3), S(line(35, 39, 38, 44), stroke=INK, sw=3),
            S(ell(24, 27, 16), fill=YELLOW, stroke=INK), S(ell(24, 27, 11.5), fill=WHITE),
            S(line(24, 27, 24, 19.5), stroke=INK, sw=2.6), S(line(24, 27, 29.5, 30), stroke=INK, sw=2.6),
            S(ell(24, 27, 1.8), fill=INK)]


def accuracy():
    return [S(ell(22, 26, 17), fill=WHITE, stroke=INK), S(ell(22, 26, 12), fill=RED),
            S(ell(22, 26, 7.5), fill=WHITE), S(ell(22, 26, 3.5), fill=RED),
            S(line(22, 26, 40, 8), stroke=INK, sw=2.8),
            S("M40,8 L38.5,3 L35,6.5 Z", fill=ORANGE, stroke=INK, sw=1.6), S("M40,8 L45,9.5 L41.5,13 Z", fill=ORANGE, stroke=INK, sw=1.6)]


def answers():
    return [S("M20,6 H40 Q44,6 44,10 V22 Q44,26 40,26 H38 L39,31 L33,26 H20 Q16,26 16,22 V10 Q16,6 20,6 Z", fill=YELLOW, stroke=INK),
            S("M8,17 H28 Q32,17 32,21 V33 Q32,37 28,37 H16 L10,42 L11,37 H8 Q4,37 4,33 V21 Q4,17 8,17 Z", fill=WHITE, stroke=INK),
            S(line(10, 24.5, 26, 24.5), stroke=GREY, sw=2.2), S(line(10, 30, 21, 30), stroke=GREY, sw=2.2)]


def goal():
    return [S(ell(14, 43, 7, 2.6), fill=INK, alpha=0.18, cut=False),
            S("M15,7 H39 L33.5,14.5 L39,22 H15 Z", fill=ORANGE, stroke=INK),
            S(line(14, 5, 14, 43), stroke=INK, sw=3.2)]


def trophy():
    return [S("M15,12 C7,12 7,23 16,23", stroke=INK, sw=3), S("M33,12 C41,12 41,23 32,23", stroke=INK, sw=3),
            S("M13,6 H35 V16 C35,24 30,29 24,29 C18,29 13,24 13,16 Z", fill=YELLOW, stroke=INK),
            S(rrect(21, 29, 6, 6, 1), fill=YELLOW_SH, stroke=INK),
            S(rrect(14, 35, 20, 7, 2.5), fill=ORANGE, stroke=INK),
            S(star(24, 16, 5), fill=WHITE), glint("M17,10 V17")]


def lantern():
    return [S(line(24, 1, 24, 7), stroke=INK, sw=2.4),
            S(line(24, 39, 24, 46), stroke=ORANGE, sw=3, cut=True),
            S(ell(24, 24, 16, 13), fill=RED, stroke=INK),
            S(ell(24, 24, 7.5, 13), stroke=INK, sw=1.4, cut=False),
            S(line(24, 11, 24, 37), stroke=INK, sw=1.4, cut=False),
            S(rrect(17, 6, 14, 6, 2), fill=YELLOW, stroke=INK), S(rrect(17, 36, 14, 6, 2), fill=YELLOW, stroke=INK),
            glint("M12,20 C12.5,17 14,15 16,14")]


def hint():
    return [S("M24,4 C32.5,4 38,10 38,17.5 C38,24 33,27 31.5,31 H16.5 C15,27 10,24 10,17.5 C10,10 15.5,4 24,4 Z",
              fill=YELLOW, stroke=INK),
            S(rrect(16.5, 31, 15, 5.5, 2), fill=GREY, stroke=INK), S(rrect(18.5, 36.5, 11, 5, 2.2), fill=GREY, stroke=INK),
            glint("M15,15 C15.5,11 18,8.5 21.5,8")]


def correct():
    return [S(ell(24, 24, 19), fill=TEAL, stroke=INK), S("M14,24.5 L21,31.5 L34.5,17", stroke=WHITE, sw=4.6)]


def exam():
    # Tờ đề trắc nghiệm, thêm bút chì.
    return [S(rrect(9, 4, 28, 39, 4), fill=WHITE, stroke=INK),
            S(ell(16, 13, 3.2), fill=TEAL, stroke=INK, sw=1.6, cut=False), S(line(22, 13, 31, 13), stroke=GREY, sw=2.4),
            S(ell(16, 23, 3.2), fill=WHITE, stroke=INK, sw=1.6, cut=False), S(line(22, 23, 31, 23), stroke=GREY, sw=2.4),
            S(ell(16, 33, 3.2), fill=ORANGE, stroke=INK, sw=1.6, cut=False), S(line(22, 33, 28, 33), stroke=GREY, sw=2.4),
            S(rrect(36, 16, 6.5, 24, 2), fill=YELLOW, stroke=INK, rot=28, pivot=(39, 28)),
            S("M36,40 L39.25,46 L42.5,40 Z", fill=CREAM, stroke=INK, sw=1.8, rot=28, pivot=(39, 28))]


# ---------------- chủ đề bài học ----------------
def hello():
    fingers = [(14.5, 9, 14), (20, 6, 17), (25.5, 6.5, 16.5), (31, 9.5, 14)]
    out = [S("M4,12 C3,9 4,7 6,6", stroke=ORANGE, sw=2.4), S("M41,11 C44,13 44,16 43,18", stroke=ORANGE, sw=2.4)]
    out.append(S(rrect(8, 22, 6, 14, 3), fill=YELLOW, stroke=INK, rot=-38, pivot=(11, 32)))
    for x, y, h in fingers:
        out.append(S(rrect(x, y, 5.5, h + 10, 2.75), fill=YELLOW, stroke=INK))
    out.append(S("M13,20 H37 V31 C37,39 32,43 25,43 C18,43 13,39 13,31 Z", fill=YELLOW, stroke=INK))
    out.append(S("M20,33 C22,35.5 27,35.5 29,33", stroke=YELLOW_SH, sw=1.8))
    return out


def clock():
    ticks = []
    for i in range(12):
        a = math.radians(i * 30)
        r1, r2 = (13.5, 16) if i % 3 else (12, 16)
        ticks.append(S(line(round(24 + r1 * math.sin(a), 2), round(24 - r1 * math.cos(a), 2),
                            round(24 + r2 * math.sin(a), 2), round(24 - r2 * math.cos(a), 2)), stroke=INK, sw=1.6, cut=False))
    return ([S(ell(24, 24, 20), fill=SKY, stroke=INK), S(ell(24, 24, 17.5), fill=WHITE)] + ticks +
            [S(line(24, 24, 24, 13), stroke=INK, sw=2.8), S(line(24, 24, 32, 27), stroke=ORANGE, sw=2.8), S(ell(24, 24, 2), fill=INK)])


def shopping():
    return [S("M17,19 V13 C17,7 31,7 31,13 V19", stroke=INK, sw=2.8),
            S("M9,17 H39 L37,43 H11 Z", fill=ORANGE, stroke=INK),
            S("M10,23 H38", stroke=ORANGE_SH, sw=2.2),
            S(ell(17, 19.5, 1.8), fill=INK), S(ell(31, 19.5, 1.8), fill=INK),
            S(star(24, 33, 5.5), fill=YELLOW, stroke=INK, sw=1.6, cut=False)]


def palette():
    return [S("M24,5 C36,5 44,12 44,21 C44,27 39,29 34,28 C30,27.5 28,30 30,34 C32,38 29,43 22,43 "
              "C11,43 4,35 4,24 C4,13 12,5 24,5 Z", fill=CREAM, stroke=INK),
            S(ell(14, 20, 3.6), fill=RED, stroke=INK, sw=1.6, cut=False), S(ell(23, 13, 3.6), fill=YELLOW, stroke=INK, sw=1.6, cut=False),
            S(ell(33, 15, 3.6), fill=TEAL, stroke=INK, sw=1.6, cut=False), S(ell(13, 31, 3.6), fill=SKY, stroke=INK, sw=1.6, cut=False),
            S(ell(22, 34, 2.6), fill=WHITE, stroke=INK, sw=1.6, cut=False)]


def signpost():
    return [S(ell(24, 44, 9, 2.6), fill=INK, alpha=0.18, cut=False),
            S(rrect(21.5, 5, 5, 39, 1.8), fill=BROWN, stroke=INK),
            S("M7,9 H34 L40.5,15 L34,21 H7 Z", fill=ORANGE, stroke=INK),
            S("M41,24 H14 L7.5,30 L14,36 H41 Z", fill=TEAL, stroke=INK),
            S(line(12, 15, 28, 15), stroke=WHITE, sw=2, alpha=0.9), S(line(20, 30, 36, 30), stroke=WHITE, sw=2, alpha=0.9)]


def weather():
    rays = []
    for i in range(8):
        a = math.radians(i * 45)
        rays.append(S(line(round(17 + 11.5 * math.cos(a), 2), round(17 + 11.5 * math.sin(a), 2),
                           round(17 + 15 * math.cos(a), 2), round(17 + 15 * math.sin(a), 2)), stroke=INK, sw=2.6))
    return rays + [S(ell(17, 17, 8.5), fill=YELLOW, stroke=INK),
                   S("M15,41 H37 C41.5,41 44,38 44,34 C44,30 41,27.5 37.5,27.5 C36.5,22.5 32.5,19.5 27.5,19.5 "
                     "C22.5,19.5 19,22.5 18,26.5 C13.5,26.5 10.5,29.5 10.5,33.5 C10.5,38 12.5,41 15,41 Z", fill=WHITE, stroke=INK),
                   S("M20,32 C20.5,29.5 22.5,28 25,28", stroke=GREY, sw=1.8)]


def bowl():
    return [S(line(30, 4, 20, 25), stroke=INK, sw=3.6), S(line(30, 4, 20, 25), stroke=BROWN, sw=1.6, cut=False),
            S(line(37, 6, 25, 26), stroke=INK, sw=3.6), S(line(37, 6, 25, 26), stroke=BROWN, sw=1.6, cut=False),
            S("M5,24 H43 C43,35 35,42 24,42 C13,42 5,35 5,24 Z", fill=RED, stroke=INK),
            S(ell(24, 24, 19, 4.5), fill=CREAM, stroke=INK),
            S("M10,31 C13,29 15,33 18,31 S23,29 26,31 S31,33 34,31 S38,29 39,30", stroke=WHITE, sw=1.8, alpha=0.9)]


def suitcase():
    return [S("M18,15 V10 Q18,7 21,7 H27 Q30,7 30,10 V15", stroke=INK, sw=2.8),
            S(rrect(6, 14, 36, 27, 5.5), fill=TEAL, stroke=INK),
            S(line(15, 14, 15, 41), stroke=INK, sw=2, cut=False), S(line(33, 14, 33, 41), stroke=INK, sw=2, cut=False),
            S(ell(24, 29, 4.5), fill=YELLOW, stroke=INK, sw=1.6, cut=False),
            S(ell(11, 43, 2.2), fill=INK), S(ell(37, 43, 2.2), fill=INK)]


def house():
    return [S(rrect(10, 20, 28, 23, 2), fill=CREAM, stroke=INK),
            S("M3,23 Q9,22.5 13,17 L24,7 L35,17 Q39,22.5 45,23 Z", fill=ORANGE, stroke=INK),
            S(rrect(19.5, 29, 9, 14, 2.5), fill=BROWN, stroke=INK),
            S(rrect(13, 27, 5, 5, 1), fill=SKY, stroke=INK, sw=1.6, cut=False),
            S(rrect(30, 27, 5, 5, 1), fill=SKY, stroke=INK, sw=1.6, cut=False),
            S(ell(26.5, 36.5, 1.1), fill=INK)]


def book():
    return [S(rrect(9, 5, 30, 38, 4), fill=TEAL, stroke=INK), S(rrect(13, 5, 26, 34, 3), fill=WHITE, stroke=INK),
            S(line(18, 14, 34, 14), stroke=GREY, sw=2.2), S(line(18, 20, 30, 20), stroke=GREY, sw=2.2),
            S("M9,39 Q9,43 13,43 H39", stroke=INK, sw=SW, cut=False)]


# ---------------- huy hiệu cấp HSK (bản 1.4): một hình cho mỗi chặng của hành trình ----------------
def sprout():
    # HSK 1 · Mầm non: hai lá non mọc khỏi ụ đất.
    return [S("M6,40 C10,33 38,33 42,40 Q42,43 39,43 H9 Q6,43 6,40 Z", fill=BROWN, stroke=INK),
            S("M24,36 C24,29 24,23 24,17", stroke=INK, sw=3.2),
            S("M24,25 C16,25 9,20 8,12 C16,11 23,16 24,25 Z", fill=TEAL, stroke=INK),
            S("M24,19 C25,11 31,6 40,6 C40,14 33,19 24,19 Z", fill=TEAL, stroke=INK),
            S("M12,14.5 C16,16 19.5,19 22,22.5", stroke=TEAL_SH, sw=1.6),
            S("M37,9 C33,10.5 29.5,13 26.5,16.5", stroke=TEAL_SH, sw=1.6),
            S("M14,39 C16,37.5 19,37 21,37.2", stroke=WHITE, sw=1.8, alpha=0.6)]


def bamboo():
    # HSK 2 · Đốt tre: hai thân tre có đốt và lá.
    return [S("M20,16 C26,12 32,11 39,5 C37,13 30,17 20,16 Z", fill=TEAL, stroke=INK),
            S("M13,29 C8,27 5,23 3,16 C9,18 12,22 13,29 Z", fill=TEAL, stroke=INK),
            S(rrect(27, 11, 8, 33, 3), fill=TEAL_SH, stroke=INK),
            S(rrect(13, 4, 8, 40, 3), fill=TEAL, stroke=INK),
            S(line(13.5, 15, 20.5, 15), stroke=INK, sw=2.2, cut=False), S(line(13.5, 28, 20.5, 28), stroke=INK, sw=2.2, cut=False),
            S(line(27.5, 22, 34.5, 22), stroke=INK, sw=2.2, cut=False), S(line(27.5, 34, 34.5, 34), stroke=INK, sw=2.2, cut=False),
            glint("M16,7.5 V12"), glint("M16,18.5 V24")]


def kite():
    # HSK 3 · Cánh diều: diều bốn mảnh, đuôi có nơ.
    dia = "M24,3 L40,19 L24,35 L8,19 Z"
    return [S("M24,35 C19,38 29,41 24,45", stroke=INK, sw=2),
            S(dia, fill=ORANGE, stroke=INK),
            S("M24,3 L40,19 L24,19 Z", fill=YELLOW), S("M24,19 L24,35 L8,19 Z", fill=YELLOW),
            S(line(24, 3, 24, 35), stroke=INK, sw=1.8, cut=False), S(line(8, 19, 40, 19), stroke=INK, sw=1.8, cut=False),
            S(dia, stroke=INK, cut=False),
            S("M19.5,37.5 L23,39.5 L19.5,41.5 Z", fill=RED, stroke=INK, sw=1.6),
            S("M28.5,41 L25,43 L28.5,45 Z", fill=RED, stroke=INK, sw=1.6)]


def sailboat():
    # HSK 4 · Ra khơi: thuyền buồm trên sóng.
    return [S("M3,44 C7,41 11,47 15,44 S23,41 27,44 S35,47 39,44 S44,42 46,43.5", stroke=SKY, sw=3.2),
            S(line(24, 5, 24, 31), stroke=INK, sw=2.8),
            S("M26,6 C34,12 38.5,20 40,28 H26 Z", fill=WHITE, stroke=INK),
            S("M22,10 C17,15 12,22 9,28 H22 Z", fill=ORANGE, stroke=INK),
            S("M24,4 L31,6.5 L24,9 Z", fill=RED, stroke=INK, sw=1.6),
            S("M5,31 H43 L37,39.5 Q36,41 34,41 H14 Q12,41 11,39.5 Z", fill=BROWN, stroke=INK),
            S("M13,35 H35", stroke=YELLOW, sw=2, cut=False)]


def pagoda():
    # HSK 5 · Bảo tháp: tháp ba tầng mái cong.
    return [S(rrect(15, 32, 18, 11, 1.5), fill=RED, stroke=INK),
            S(rrect(21, 36, 6, 7, 2.5), fill=BROWN, stroke=INK, sw=1.6, cut=False),
            S(rrect(17.5, 21, 13, 9, 1), fill=RED, stroke=INK),
            S("M4,34 Q11,33 14.5,28 H33.5 Q37,33 44,34 Z", fill=ORANGE, stroke=INK),
            S(rrect(19.5, 11, 9, 8, 1), fill=RED, stroke=INK),
            S("M7.5,22.5 Q13.5,21.5 16.5,17 H31.5 Q34.5,21.5 40.5,22.5 Z", fill=ORANGE, stroke=INK),
            S("M11,12 Q17,11 20,6 H28 Q31,11 37,12 Z", fill=ORANGE, stroke=INK),
            S(line(24, 6, 24, 2), stroke=INK, sw=2.4),
            S(ell(24, 2.2, 1.6), fill=YELLOW, stroke=INK, sw=1.4, cut=False)]


def mountain():
    # HSK 6 · Đỉnh núi: hai ngọn núi, cờ cắm trên đỉnh.
    return [S("M20,42 L32,17 L46,42 Z", fill=CREAM, stroke=INK),
            S("M2,42 L18,12 L34,42 Z", fill=TEAL, stroke=INK),
            S("M13.3,21 L18,12 L22.7,21 L20.2,19.4 L18,22 L15.8,19.4 Z", fill=WHITE, stroke=INK, sw=1.6, cut=False),
            S(line(18, 12, 18, 3), stroke=INK, sw=2.4),
            S("M18,3 L27,5.5 L18,8 Z", fill=RED, stroke=INK, sw=1.8),
            S("M8,38 C10,35 12,33.5 14,33", stroke=WHITE, sw=1.8, alpha=0.6)]


def crown():
    # HSK 7–9 · Vương miện.
    return [S("M6,16 L15,27 L24,9 L33,27 L42,16 L38.5,37 H9.5 Z", fill=YELLOW, stroke=INK),
            S(rrect(9, 34, 30, 7, 2.5), fill=YELLOW_SH, stroke=INK),
            S(ell(24, 29, 2.8), fill=RED, stroke=INK, sw=1.6, cut=False),
            S(ell(15.5, 31, 1.9), fill=TEAL, stroke=INK, sw=1.4, cut=False),
            S(ell(32.5, 31, 1.9), fill=TEAL, stroke=INK, sw=1.4, cut=False),
            S(ell(6, 15, 2.8), fill=ORANGE, stroke=INK), S(ell(24, 7.5, 3), fill=ORANGE, stroke=INK),
            S(ell(42, 15, 2.8), fill=ORANGE, stroke=INK),
            ]


def star_on():
    return [S(star(24, 25.5, 20, inner=0.5), fill=YELLOW, stroke=INK), glint("M16,22 L19,21")]


def star_off():
    return [S(star(24, 25.5, 20, inner=0.5), fill=CREAM, stroke=INK)]


# ---------------- ảnh đại diện (bản 1.6): 8 con vật, chọn trong trang Hồ sơ ----------------
def _face_eyes(y=27, dx=6.5, r=2.4):
    return [S(ell(24 - dx, y, r), fill=INK), S(ell(24 + dx, y, r), fill=INK),
            S(ell(24 - dx + 0.8, y - 0.9, 0.8), fill=WHITE), S(ell(24 + dx + 0.8, y - 0.9, 0.8), fill=WHITE)]


def _blush(y=32, dx=11):
    return [S(ell(24 - dx, y, 2.6, 1.6), fill=PINK, alpha=0.8), S(ell(24 + dx, y, 2.6, 1.6), fill=PINK, alpha=0.8)]


def av_panda():
    return [S(ell(11, 12, 6.5), fill=INK, stroke=INK), S(ell(37, 12, 6.5), fill=INK, stroke=INK),
            S(ell(24, 27, 18, 16), fill=WHITE, stroke=INK),
            S(ell(16.5, 26, 4.6, 6), fill=INK, rot=-25, pivot=(16.5, 26)), S(ell(31.5, 26, 4.6, 6), fill=INK, rot=25, pivot=(31.5, 26)),
            S(ell(17.3, 25, 1.6), fill=WHITE), S(ell(30.7, 25, 1.6), fill=WHITE),
            S(ell(24, 33, 2.8, 2), fill=INK), S("M21,36.5 Q24,39 27,36.5", stroke=INK, sw=1.8)] + _blush(34, 12)


def av_cat():
    return [S("M8,24 L9,5 L21,14 Z", fill=PEACH, stroke=INK), S("M40,24 L39,5 L27,14 Z", fill=PEACH, stroke=INK),
            S("M11,17 L11.5,10 L17,14 Z", fill=CORAL), S("M37,17 L36.5,10 L31,14 Z", fill=CORAL),
            S(ell(24, 28, 18, 15), fill=PEACH, stroke=INK),
            S("M24,10 V17 M19,11.5 L20.5,17 M29,11.5 L27.5,17", stroke=PEACH_SH, sw=2),
            ] + _face_eyes(27) + [
            S("M22,32 H26 L24,34.5 Z", fill=CORAL, stroke=INK, sw=1.4, cut=False),
            S("M24,34.5 Q22,37 20,36 M24,34.5 Q26,37 28,36", stroke=INK, sw=1.6),
            S("M4,30 L13,31 M5,35 L13,33.5 M44,30 L35,31 M43,35 L35,33.5", stroke=INK, sw=1.4)]


def av_fox():
    return [S("M6,22 L9,3 L21,13 Z", fill=ORANGE, stroke=INK), S("M42,22 L39,3 L27,13 Z", fill=ORANGE, stroke=INK),
            S("M10,16 L11,8 L17,13 Z", fill=INK, alpha=0.85), S("M38,16 L37,8 L31,13 Z", fill=INK, alpha=0.85),
            S("M5,22 C5,13 14,10 24,10 C34,10 43,13 43,22 C43,33 33,42 24,44 C15,42 5,33 5,22 Z", fill=ORANGE, stroke=INK),
            S("M8,26 C14,26 19,30 24,36 C29,30 34,26 40,26 C38,35 31,41 24,43 C17,41 10,35 8,26 Z", fill=WHITE),
            ] + _face_eyes(24, 7) + [S(ell(24, 37, 2.6, 2), fill=INK)]


def av_rabbit():
    return [S(rrect(12, 1, 9, 24, 4.5), fill=WHITE, stroke=INK, rot=-10, pivot=(16, 22)),
            S(rrect(27, 1, 9, 24, 4.5), fill=WHITE, stroke=INK, rot=10, pivot=(32, 22)),
            S(rrect(14.5, 5, 4, 15, 2), fill=PINK, rot=-10, pivot=(16, 22)), S(rrect(29.5, 5, 4, 15, 2), fill=PINK, rot=10, pivot=(32, 22)),
            S(ell(24, 31, 16, 13), fill=WHITE, stroke=INK)] + _face_eyes(30, 6) + _blush(35, 10) + [
            S("M22.2,34.5 H25.8 L24,36.5 Z", fill=PINK, stroke=INK, sw=1.4, cut=False),
            S("M24,36.5 V38.5 M21.5,39 Q24,40.5 26.5,39", stroke=INK, sw=1.5)]


def av_tiger():
    return [S(ell(10.5, 12, 5.5), fill=YELLOW_SH, stroke=INK), S(ell(37.5, 12, 5.5), fill=YELLOW_SH, stroke=INK),
            S(ell(10.5, 12, 2.6), fill=PINK), S(ell(37.5, 12, 2.6), fill=PINK),
            S(ell(24, 27, 18, 16), fill=YELLOW_SH, stroke=INK),
            S("M24,11.5 V17 M19,12.5 L20.5,17 M29,12.5 L27.5,17", stroke=INK, sw=2),
            S("M6.5,24 L12,25 M6.5,29 L11.5,28.5 M41.5,24 L36,25 M41.5,29 L36.5,28.5", stroke=INK, sw=2),
            S("M13,32 C16,29 20,29.5 24,31.5 C28,29.5 32,29 35,32 C33,39 28,42 24,42 C20,42 15,39 13,32 Z", fill=WHITE)
            ] + _face_eyes(25, 7) + [S("M21.5,31 H26.5 L24,34 Z", fill=INK), S("M24,34 V36 M21,37 Q24,38.5 27,37", stroke=INK, sw=1.6)]


def av_owl():
    return [S("M8,14 L13,4 L18,11 Z", fill=PURPLE_SH, stroke=INK), S("M40,14 L35,4 L30,11 Z", fill=PURPLE_SH, stroke=INK),
            S("M6,26 C6,13 13,8 24,8 C35,8 42,13 42,26 C42,37 34,44 24,44 C14,44 6,37 6,26 Z", fill=PURPLE, stroke=INK),
            S("M15,40 C17,36 20,35 24,35 C28,35 31,36 33,40", stroke=PURPLE_SH, sw=2),
            S(ell(16.5, 23, 7), fill=WHITE, stroke=INK), S(ell(31.5, 23, 7), fill=WHITE, stroke=INK),
            S(ell(16.5, 23.5, 3.3), fill=INK), S(ell(31.5, 23.5, 3.3), fill=INK),
            S(ell(17.6, 22.3, 1.1), fill=WHITE), S(ell(32.6, 22.3, 1.1), fill=WHITE),
            S("M21.5,29 H26.5 L24,34 Z", fill=YELLOW, stroke=INK, sw=1.6)]


def av_frog():
    return [S(ell(14, 14, 7.5), fill=LIME, stroke=INK), S(ell(34, 14, 7.5), fill=LIME, stroke=INK),
            S(ell(24, 30, 19, 13), fill=LIME, stroke=INK),
            S(ell(14, 14, 4.2), fill=WHITE), S(ell(34, 14, 4.2), fill=WHITE),
            S(ell(14.6, 14.5, 2.4), fill=INK), S(ell(34.6, 14.5, 2.4), fill=INK),
            S("M12,32 Q24,41 36,32", stroke=INK, sw=2.4),
            S(ell(20.5, 25.5, 1), fill=LIME_SH), S(ell(27.5, 25.5, 1), fill=LIME_SH)] + _blush(33, 14)


def av_koala():
    return [S(ell(9, 17, 8.5), fill=SILVER_SH, stroke=INK), S(ell(39, 17, 8.5), fill=SILVER_SH, stroke=INK),
            S(ell(9, 17, 4.5), fill=PINK), S(ell(39, 17, 4.5), fill=PINK),
            S(ell(24, 27, 16, 15.5), fill=SILVER, stroke=INK)] + _face_eyes(24, 6.5, 2.2) + [
            S(rrect(19.5, 27, 9, 11, 4.5), fill=INK), S("M22,41 Q24,42 26,41", stroke=INK, sw=1.6),
            S(ell(22.3, 29.5, 1, 1.6), fill=WHITE, alpha=0.7)]


# ---------------- huy chương thành tích (bản 1.6) ----------------
def _glyph(fn, scale=0.44, cx=24, cy=20.5):
    """Thu hình fn() vào giữa đĩa huy chương; bỏ viền giấy của hình con để không lem lên đĩa."""
    out = []
    for sh in fn():
        sh.cut = False
        sh.sw = sh.sw * 1.25
        sh.xf = (scale, cx - 24 * scale, cy - 24 * scale)
        out.append(sh)
    return out


def _medal(tier, fn):
    base, shade = {'bronze': (BRONZE, BRONZE_SH), 'silver': (SILVER, SILVER_SH), 'gold': (YELLOW, YELLOW_SH),
                   'purple': (PURPLE, PURPLE_SH)}[tier]
    return [S("M16,31 L11,45 L17.5,42.5 L20.5,47 L25,34 Z", fill=CORAL, stroke=INK),
            S("M32,31 L37,45 L30.5,42.5 L27.5,47 L23,34 Z", fill=PURPLE, stroke=INK),
            S(ell(24, 20.5, 16), fill=base, stroke=INK),
            S(ell(24, 20.5, 12.5), fill=WHITE, stroke=shade, sw=1.8, cut=False),
            S("M12.5,14 C14,10.5 16.5,8 20,6.8", stroke=WHITE, sw=2, alpha=0.9)] + _glyph(fn)


def bd_first_word(): return _medal('purple', sprout)
def bd_words_100(): return _medal('bronze', words)
def bd_words_500(): return _medal('silver', read)
def bd_streak_3(): return _medal('bronze', streak)
def bd_streak_7(): return _medal('silver', streak)
def bd_streak_30(): return _medal('gold', streak)
def bd_reviews_500(): return _medal('silver', answers)
def bd_first_exam(): return _medal('purple', exam)
def bd_perfect(): return _medal('gold', star_on)
def bd_bookmarks(): return _medal('bronze', book)


def bd_locked():
    # Huy chương chưa mở: đĩa xám có ổ khoá.
    return [S("M16,31 L11,45 L17.5,42.5 L20.5,47 L25,34 Z", fill=GREY, stroke=INK),
            S("M32,31 L37,45 L30.5,42.5 L27.5,47 L23,34 Z", fill=GREY, stroke=INK),
            S(ell(24, 20.5, 16), fill=CREAM, stroke=INK),
            S("M19.5,19 V15.5 A4.5,4.5 0 0 1 28.5,15.5 V19", stroke=INK, sw=2.4),
            S(rrect(17, 18.5, 14, 11, 2.5), fill=GREY, stroke=INK),
            S(ell(24, 23, 1.6), fill=INK)]


# ---------------- cài đặt, trang trí (bản 1.6) ----------------
def bell():
    return [S("M24,4 V8", stroke=INK, sw=3), S(ell(24, 41, 4), fill=YELLOW_SH, stroke=INK),
            S("M10,36 C12,33 13,29 13,22 C13,14 18,8.5 24,8.5 C30,8.5 35,14 35,22 C35,29 36,33 38,36 Z", fill=YELLOW, stroke=INK),
            S(rrect(8, 34.5, 32, 5, 2.5), fill=YELLOW_SH, stroke=INK),
            glint("M17,24 C17,19 19,15.5 22,13.5"),
            S("M41,12 C43.5,14 44.5,17 44.5,20 M7,12 C4.5,14 3.5,17 3.5,20", stroke=INK, sw=2.2)]


def moon():
    return [S("M30,5 C21,6 14,14 14,24 C14,34 22,42 32,42 C36,42 39.5,41 42,39 C40,40 38,40 36,40 C26,40 19,32 19,23 C19,15 23.5,8.5 30,5 Z",
              fill=PURPLE, stroke=INK),
            S(star(36, 14, 5, inner=0.45), fill=YELLOW, stroke=INK, sw=1.6),
            S(star(41, 26, 3.4, inner=0.45), fill=YELLOW, stroke=INK, sw=1.4, cut=False),
            S("M18,29 C19,33 21.5,36 25,38", stroke=PURPLE_SH, sw=2)]


def gear():
    teeth = []
    for i in range(8):
        teeth.append(S(rrect(21, 2.5, 6, 9, 1.8), fill=SILVER, stroke=INK, rot=i * 45, pivot=(24, 24)))
    return teeth + [S(ell(24, 24, 14.5), fill=SILVER, stroke=INK), S(ell(24, 24, 6), fill=PURPLE, stroke=INK),
                    glint("M14,19 C15,16.5 17,14.5 19.5,13.5")]


def cloud():
    # Mây cát tường (祥云): hoạ tiết trang trí truyền thống, dùng ở góc thẻ.
    return [S("M6,32 C2,32 2,25 7,24.5 C6.5,19 12,16 16,19 C17,13 25,11 28.5,16 C31.5,12.5 39,13 39.5,19.5 "
              "C45,19.5 46,27.5 41,29 C42,33 38,35.5 35,33.5 C33,36 27.5,36 26,33 L6,32 Z", fill=WHITE, stroke=INK),
            S("M16,25 C16,22 19.5,21 21,23 C22,25 19.5,26.5 18.5,25", stroke=PURPLE_SH, sw=2),
            S("M28.5,22.5 C28.5,19.5 32.5,19 33.5,21.5 C34,23.5 31.5,24.5 31,23", stroke=PURPLE_SH, sw=2),
            S("M8,38 C14,36 20,40 26,38", stroke=PURPLE, sw=2.6), S("M24,43 C29,41 34,44 40,42", stroke=PURPLE, sw=2.6)]


def sparkle():
    return [S(star(20, 26, 16, inner=0.28, n=4, rot=0), fill=YELLOW, stroke=INK),
            S(star(37, 11, 7, inner=0.3, n=4, rot=0), fill=PURPLE, stroke=INK),
            S(star(38, 36, 4.5, inner=0.3, n=4, rot=0), fill=TEAL, stroke=INK, sw=1.8)]


STICKERS = {
    'listen': (listen, 'Nghe'), 'read': (read, 'Đọc'), 'write': (write, 'Viết'), 'speak': (speak, 'Nói'),
    'streak': (streak, 'Ngọn lửa chuỗi ngày'), 'words': (words, 'Chồng thẻ từ'), 'reviewed': (reviewed, 'Lịch có dấu tích'),
    'due': (due, 'Đồng hồ báo thức'), 'accuracy': (accuracy, 'Bia và mũi tên'), 'answers': (answers, 'Hai bong bóng thoại'),
    'goal': (goal, 'Lá cờ mục tiêu'), 'trophy': (trophy, 'Cúp'), 'lantern': (lantern, 'Đèn lồng'), 'hint': (hint, 'Bóng đèn'),
    'correct': (correct, 'Dấu tích'), 'exam': (exam, 'Tờ đề'), 'book': (book, 'Sách'),
    'hello': (hello, 'Bàn tay vẫy chào'), 'clock': (clock, 'Đồng hồ'), 'shopping': (shopping, 'Túi mua sắm'),
    'palette': (palette, 'Bảng màu'), 'signpost': (signpost, 'Biển chỉ đường'), 'weather': (weather, 'Nắng và mây'),
    'bowl': (bowl, 'Bát và đũa'), 'suitcase': (suitcase, 'Va li'), 'house': (house, 'Ngôi nhà'),
    'lv1_sprout': (sprout, 'HSK 1: mầm non'), 'lv2_bamboo': (bamboo, 'HSK 2: đốt tre'), 'lv3_kite': (kite, 'HSK 3: cánh diều'),
    'lv4_sailboat': (sailboat, 'HSK 4: thuyền ra khơi'), 'lv5_pagoda': (pagoda, 'HSK 5: bảo tháp'),
    'lv6_mountain': (mountain, 'HSK 6: đỉnh núi'), 'lv7_crown': (crown, 'HSK 7–9: vương miện'),
    'star_on': (star_on, 'Sao đã đạt'), 'star_off': (star_off, 'Sao chưa đạt'),
    'av_panda': (av_panda, 'Ảnh đại diện: gấu trúc'), 'av_cat': (av_cat, 'Ảnh đại diện: mèo'), 'av_fox': (av_fox, 'Ảnh đại diện: cáo'),
    'av_rabbit': (av_rabbit, 'Ảnh đại diện: thỏ'), 'av_tiger': (av_tiger, 'Ảnh đại diện: hổ'), 'av_owl': (av_owl, 'Ảnh đại diện: cú'),
    'av_frog': (av_frog, 'Ảnh đại diện: ếch'), 'av_koala': (av_koala, 'Ảnh đại diện: gấu koala'),
    'bd_first_word': (bd_first_word, 'Huy chương: từ đầu tiên'), 'bd_words_100': (bd_words_100, 'Huy chương: 100 từ'),
    'bd_words_500': (bd_words_500, 'Huy chương: 500 từ'), 'bd_streak_3': (bd_streak_3, 'Huy chương: 3 ngày liên tiếp'),
    'bd_streak_7': (bd_streak_7, 'Huy chương: 7 ngày liên tiếp'), 'bd_streak_30': (bd_streak_30, 'Huy chương: 30 ngày liên tiếp'),
    'bd_reviews_500': (bd_reviews_500, 'Huy chương: 500 lượt trả lời'), 'bd_first_exam': (bd_first_exam, 'Huy chương: đề đầu tiên'),
    'bd_perfect': (bd_perfect, 'Huy chương: đề điểm tuyệt đối'), 'bd_bookmarks': (bd_bookmarks, 'Huy chương: 10 từ trong sổ tay'),
    'bd_locked': (bd_locked, 'Huy chương chưa mở'),
    'bell': (bell, 'Chuông nhắc học'), 'moon': (moon, 'Trăng: giao diện'), 'gear': (gear, 'Bánh răng: cài đặt'),
    'cloud': (cloud, 'Mây cát tường'), 'sparkle': (sparkle, 'Lấp lánh'),
}


def layers(shapes):
    """Lớp viền giấy (bế) vẽ trước, rồi đến hình thật."""
    cut = [Shape(s.d, fill=PAPER if s.fill else None, stroke=PAPER, sw=s.sw + CUT, rot=s.rot, pivot=s.pivot, cut=False, xf=s.xf)
           for s in shapes if s.cut]
    return cut + shapes


def to_svg(shapes, label):
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 48 48" width="96" height="96" role="img" aria-label="{label}">']
    out.append(f'<g transform="translate(24 24) scale({FIT}) translate(-24 -24)">')
    for s in layers(shapes):
        a = [f'd="{s.d}"', f'fill="{s.fill}"' if s.fill else 'fill="none"']
        if s.stroke:
            a += [f'stroke="{s.stroke}"', f'stroke-width="{s.sw}"', 'stroke-linecap="round"', 'stroke-linejoin="round"']
        if s.alpha < 1: a.append(f'opacity="{s.alpha}"')
        p = f'<path {" ".join(a)}/>'
        if s.rot: p = f'<g transform="rotate({s.rot} {s.pivot[0]} {s.pivot[1]})">{p}</g>'
        if s.xf: p = f'<g transform="translate({s.xf[1]:.2f} {s.xf[2]:.2f}) scale({s.xf[0]})">{p}</g>'
        out.append(p)
    out.append('</g>')
    out.append('</svg>')
    return '\n'.join(out)


def to_vector(shapes, label):
    out = ['<?xml version="1.0" encoding="utf-8"?>',
           f'<!-- Hình dán HanPath: {label}. Sinh từ docs/design/stickers/stickers.py, không sửa tay. -->',
           '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
           '    android:width="48dp" android:height="48dp"',
           '    android:viewportWidth="48" android:viewportHeight="48">',
           f'    <group android:scaleX="{FIT}" android:scaleY="{FIT}" android:pivotX="24" android:pivotY="24">']
    for s in layers(shapes):
        a = [f'android:pathData="{s.d}"']
        if s.fill: a.append(f'android:fillColor="{s.fill}"')
        if s.stroke:
            a += [f'android:strokeColor="{s.stroke}"', f'android:strokeWidth="{s.sw}"',
                  'android:strokeLineCap="round"', 'android:strokeLineJoin="round"']
        if s.alpha < 1:
            if s.fill: a.append(f'android:fillAlpha="{s.alpha}"')
            if s.stroke: a.append(f'android:strokeAlpha="{s.alpha}"')
        p = '    <path ' + '\n        '.join(a) + ' />'
        if s.rot:
            p = f'    <group android:rotation="{s.rot}" android:pivotX="{s.pivot[0]}" android:pivotY="{s.pivot[1]}">\n    {p}\n    </group>'
        if s.xf:
            p = (f'    <group android:scaleX="{s.xf[0]}" android:scaleY="{s.xf[0]}" '
                 f'android:translateX="{s.xf[1]:.2f}" android:translateY="{s.xf[2]:.2f}">\n    {p}\n    </group>')
        out.append(p)
    out.append('    </group>')
    out.append('</vector>\n')
    return '\n'.join(out)


if __name__ == '__main__':
    svg_dir, xml_dir = sys.argv[1], sys.argv[2]
    os.makedirs(svg_dir, exist_ok=True); os.makedirs(xml_dir, exist_ok=True)
    for name, (fn, label) in STICKERS.items():
        shapes = fn()
        open(f'{svg_dir}/st_{name}.svg', 'w').write(to_svg(shapes, label))
        open(f'{xml_dir}/st_{name}.xml', 'w').write(to_vector(shapes, label))
    print('ok', len(STICKERS))
