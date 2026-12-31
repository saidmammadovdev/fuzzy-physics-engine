"""README diaqramlarını yaradır (light və dark SVG). İşə salmaq: python docs/generate_charts.py

Rəqəmlər Paper 1.21.11 test serverində ölçülüb; yeni ölçmədən sonra SCALING və LOADS-u yeniləyin.
"""
from pathlib import Path

OUT = Path(__file__).parent
# Mob sayı, plugin sönülü, plugin aktiv (median tick vaxtı, ms)
SCALING = [(500, 2.83, 0.94), (1000, 5.43, 1.40), (2000, 9.52, 1.61), (4000, 19.01, 2.43)]
LOADS = [("1,910 zombies", "Dormant, 100 blocks", 9.49, 2.09),
         ("2,000 items", "Dormant, 100 blocks", 2.98, 1.46),
         ("2,000 flying arrows", "Fuzzy, 56–70 blocks", 6.93, 4.15)]

THEMES = {
    "light": dict(bg="#ffffff", ink="#191919", sub="#666666", grid="#e7e7e7", axis="#c2c2c2", on="#257de0", off="#f47230"),
    "dark": dict(bg="#191919", ink="#efefef", sub="#9c9c9c", grid="#303030", axis="#474747", on="#338ced", off="#e76624"),
}
W = 800


def text(x, y, s, fill, size=13, anchor="start", weight=400):
    return f'<text x="{x:.1f}" y="{y:.1f}" fill="{fill}" font-size="{size}" text-anchor="{anchor}" font-weight="{weight}">{s}</text>'


def line(x1, y1, x2, y2, color, width=1.0, extra=""):
    return f'<line x1="{x1:.1f}" y1="{y1:.1f}" x2="{x2:.1f}" y2="{y2:.1f}" stroke="{color}" stroke-width="{width}" {extra}/>'


def path(points, color):
    d = "M" + " L".join(f"{x:.1f},{y:.1f}" for x, y in points)
    return f'<path d="{d}" fill="none" stroke="{color}" stroke-width="2" stroke-linejoin="round" stroke-linecap="round"/>'


def legend(t, y):
    out, x = [], 40
    for color, name in ((t["off"], "Plugin off"), (t["on"], "Plugin on")):
        out += [f'<rect x="{x}" y="{y - 10}" width="12" height="12" rx="3" fill="{color}"/>', text(x + 18, y, name, t["sub"])]
        x += 110
    return out


def save(name, mode, height, title, subtitle, body):
    t = THEMES[mode]
    head = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {height}" role="img" aria-label="{title}" '
            'font-family="system-ui,-apple-system,\'Segoe UI\',sans-serif">',
            f'<rect width="{W}" height="{height}" rx="12" fill="{t["bg"]}"/>',
            text(40, 40, title, t["ink"], 18, weight=600), text(40, 62, subtitle, t["sub"])]
    (OUT / f"{name}-{mode}.svg").write_text("\n".join(head + body + ["</svg>"]), encoding="utf-8")


def scaling(mode):
    t = THEMES[mode]
    left, right, top, bottom = 80, 690, 120, 370
    px = lambda n: left + n / 4000 * (right - left)
    py = lambda ms: bottom - ms / 20 * (bottom - top)
    b = legend(t, 92)
    for ms in range(0, 21, 5):
        b += [line(left, py(ms), right, py(ms), t["axis"] if ms == 0 else t["grid"]), text(left - 10, py(ms) + 4, ms, t["sub"], 12, "end")]
    for n in (0, 1000, 2000, 3000, 4000):
        b.append(text(px(n), bottom + 22, f"{n:,}", t["sub"], 12, "middle"))
    b += [text((left + right) / 2, bottom + 46, "Zombies spawned 100 blocks from the player", t["sub"], 12, "middle"),
          text(left - 10, top - 10, "ms", t["sub"], 12, "end")]
    for i, color in ((1, t["off"]), (2, t["on"])):
        pts = [(px(r[0]), py(r[i])) for r in SCALING]
        b.append(path(pts, color))
        b += [f'<circle cx="{x:.1f}" cy="{y:.1f}" r="5" fill="{color}" stroke="{t["bg"]}" stroke-width="2"/>' for x, y in pts]
        b.append(text(pts[-1][0] + 12, pts[-1][1] + 5, f"{SCALING[-1][i]:.1f} ms", t["ink"], 14, weight=600))
    save("scaling", mode, 440, "Tick time as the mob count grows", "Median tick duration, lower is better", b)


def loads(mode):
    t = THEMES[mode]
    left, right = 230, 730
    px = lambda ms: left + ms / 10 * (right - left)
    b = legend(t, 92)
    for ms in range(0, 11, 2):
        b += [line(px(ms), 112, px(ms), 330, t["axis"] if ms == 0 else t["grid"]), text(px(ms), 350, ms, t["sub"], 12, "middle")]
    b.append(text((left + right) / 2, 374, "Milliseconds per tick", t["sub"], 12, "middle"))
    for i, (name, where, off, on) in enumerate(LOADS):
        y = 126 + i * 70
        b += [text(left - 14, y + 18, name, t["ink"], 14, "end", 600), text(left - 14, y + 36, where, t["sub"], 12, "end")]
        for dy, v, color in ((0, off, t["off"]), (24, on, t["on"])):
            x = px(v)
            b.append(f'<path d="M{left},{y + dy} H{x - 4:.1f} q4,0 4,4 V{y + dy + 18} q0,4 -4,4 H{left} Z" fill="{color}"/>')
            b.append(text(x + 8, y + dy + 16, f"{v:.2f}", t["ink"], 13, weight=600))
    save("loads", mode, 396, "Tick time by workload", "Zombies and items: median. Arrows: average of 4 runs. Lower is better", b)


def score(d):
    if d <= 32: return 1.0
    if d >= 80: return 0.0
    u = (d - 32) / 48
    return 0.9 - 0.7 * u * u * (3 - 2 * u)


def attention(mode):
    t = THEMES[mode]
    left, right, top, bottom = 80, 740, 130, 350
    px = lambda d: left + d / 100 * (right - left)
    py = lambda w: bottom - w * (bottom - top)
    b = []
    for w in (0, 0.2, 0.4, 0.6, 0.8, 1.0):
        b += [line(left, py(w), right, py(w), t["axis"] if w == 0 else t["grid"]), text(left - 10, py(w) + 4, f"{w:.1f}", t["sub"], 12, "end")]
    for d in (32, 80):
        b.append(line(px(d), top - 34, px(d), bottom, t["axis"]))
    for d in (0, 32, 56, 80, 100):
        b.append(text(px(d), bottom + 22, d, t["sub"], 12, "middle"))
    for d0, d1, name, what in ((0, 32, "Sharp", "every tick"), (32, 80, "Fuzzy", "projectiles predicted, up to 7 of 8 ticks"), (80, 100, "Dormant", "ticking stops")):
        c = (px(d0) + px(d1)) / 2
        b += [text(c, top - 30, name, t["ink"], 14, "middle", 600), text(c, top - 13, what, t["sub"], 12, "middle")]
    # w 32 və 80-də sıçrayır, ona görə üç ayrı parça çəkilir.
    for pts in ([(0, 1), (32, 1)], [(32 + i * 0.5, score(32.0001 if i == 0 else min(79.9999, 32 + i * 0.5))) for i in range(97)], [(80, 0), (100, 0)]):
        b.append(path([(px(d), py(w)) for d, w in pts], t["on"]))
    b.append(text((left + right) / 2, bottom + 46, "Distance to the nearest player (blocks)", t["sub"], 12, "middle"))
    save("attention", mode, 416, "Fuzzy attention score w", "How much simulation an entity deserves, by distance", b)


for m in THEMES:
    scaling(m)
    loads(m)
    attention(m)
