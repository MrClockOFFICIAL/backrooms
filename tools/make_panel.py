"""The admin panel's fonts (sizes), icons and round corners. Icons: 64 x 64 white shapes, tinted by the game."""
import json, math, pathlib
from PIL import Image, ImageDraw
A = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/backrooms"
F, T = A / "font/panel", A / "textures/gui/panel"
SCALES = {"050": .5, "075": .75, "100": 1, "125": 1.25, "150": 1.5, "200": 2, "250": 2.5, "300": 3, "400": 4}
FONTS = {"text": ("panel_text", [11, 12, 13]), "bold": ("panel_bold", [11, 13, 14, 16, 18, 24, 30]), "mono": ("panel_mono", [11, 13])}

def fonts():
    F.mkdir(parents=True, exist_ok=True)
    for kind, (ttf, sizes) in FONTS.items():
        for s in sizes:
            for n, k in SCALES.items():
                (F / f"{kind}_{s}_{n}.json").write_text(json.dumps({"providers": [
                    {"type": "ttf", "file": f"backrooms:{ttf}.ttf", "size": s, "oversample": k},
                    {"type": "reference", "id": "minecraft:default"}]}))       # letters the font hasn't got

S = 256
def icon(name, draw):
    im = Image.new("L", (S, S), 0)
    draw(ImageDraw.Draw(im))
    a = im.resize((64, 64), Image.LANCZOS)
    out = Image.new("RGBA", (64, 64), (255, 255, 255, 0)); out.putalpha(a)
    out.save(T / f"{name}.png")
    (T / f"{name}.png.mcmeta").write_text('{"texture":{"blur":true,"clamp":true}}')

W = 20
def ln(d, *p, w=W, close=False):
    p = [tuple(x) for x in p] + ([tuple(p[0])] if close else [])
    d.line(p, fill=255, width=w, joint="curve")
    for x, y in p: d.ellipse((x - w / 2, y - w / 2, x + w / 2, y + w / 2), fill=255)
def box(d, x0, y0, x1, y1, r=24, w=W, fill=None): d.rounded_rectangle((x0, y0, x1, y1), r, outline=255, width=w, fill=fill)
def ring(d, x, y, r, w=W): d.ellipse((x - r, y - r, x + r, y + r), outline=255, width=w)
def dot(d, x, y, r): d.ellipse((x - r, y - r, x + r, y + r), fill=255)

def gear(d):
    for i in range(8):
        a = i * math.pi / 4; ln(d, (128 + 66 * math.cos(a), 128 + 66 * math.sin(a)), (128 + 96 * math.cos(a), 128 + 96 * math.sin(a)), w=34)
    ring(d, 128, 128, 72, 26); ring(d, 128, 128, 26, 16)
def star(d): d.polygon([(128 + (104 if i % 2 == 0 else 44) * math.sin(i * math.pi / 5), 134 - (104 if i % 2 == 0 else 44) * math.cos(i * math.pi / 5)) for i in range(10)], fill=255)
def person(d, x=128, k=1.0): ring(d, x, 128 - 44 * k, 40 * k); d.arc((x - 78 * k, 140, x + 78 * k, 140 + 156 * k), 180, 360, fill=255, width=W); ln(d, (x - 68 * k, 216), (x + 68 * k, 216))

ICONS = {
 "overview": lambda d: [box(d, *b, 18) for b in ((36, 36, 116, 136), (140, 36, 220, 96), (36, 160, 116, 220), (140, 120, 220, 220))],
 "map": lambda d: (ln(d, (36, 64), (98, 40), (158, 64), (220, 40), (220, 192), (158, 216), (98, 192), (36, 216), close=True), ln(d, (98, 40), (98, 192)), ln(d, (158, 64), (158, 216))),
 "players": lambda d: person(d),
 "creatures": lambda d: (d.arc((48, 32, 208, 200), 180, 360, fill=255, width=W), ln(d, (58, 116), (58, 216), (90, 190), (128, 216), (166, 190), (198, 216), (198, 116)), dot(d, 100, 116, 15), dot(d, 156, 116, 15)),
 "events": lambda d: d.polygon([(146, 24), (52, 142), (118, 142), (104, 232), (204, 108), (136, 108)], fill=255),
 "items": lambda d: (ln(d, (128, 32), (214, 80), (214, 176), (128, 224), (42, 176), (42, 80), close=True), ln(d, (42, 80), (128, 128), (214, 80)), ln(d, (128, 128), (128, 224))),
 "sounds": lambda d: (d.polygon([(32, 98), (74, 98), (128, 50), (128, 206), (74, 158), (32, 158)], fill=255), d.arc((112, 84, 184, 172), 300, 60, fill=255, width=W), d.arc((104, 48, 224, 208), 300, 60, fill=255, width=W)),
 "settings": gear,
 "log": lambda d: (box(d, 48, 32, 208, 224), ln(d, (88, 88), (168, 88), w=16), ln(d, (88, 128), (168, 128), w=16), ln(d, (88, 168), (136, 168), w=16)),
 "close": lambda d: (ln(d, (60, 60), (196, 196), w=24), ln(d, (196, 60), (60, 196), w=24)),
 "leave": lambda d: (ln(d, (118, 40), (48, 40), (48, 216), (118, 216)), ln(d, (104, 128), (216, 128)), ln(d, (170, 80), (218, 128), (170, 176))),
 "search": lambda d: (ring(d, 110, 110, 72, 22), ln(d, (164, 164), (218, 218), w=26)),
 "lock": lambda d: (box(d, 56, 112, 200, 220), d.arc((80, 36, 176, 160), 180, 360, fill=255, width=W), dot(d, 128, 164, 14)),
 "up": lambda d: ln(d, (60, 156), (128, 92), (196, 156), w=26), "down": lambda d: ln(d, (60, 100), (128, 164), (196, 100), w=26),
 "left": lambda d: ln(d, (156, 60), (92, 128), (156, 196), w=26), "right": lambda d: ln(d, (100, 60), (164, 128), (100, 196), w=26),
 "exit": lambda d: (box(d, 72, 32, 184, 224, 10), dot(d, 156, 132, 13)),
 "door": lambda d: (box(d, 60, 28, 196, 228, 10), box(d, 92, 60, 164, 116, 6, 12), dot(d, 168, 146, 13)),
 "link": lambda d: (d.arc((28, 84, 124, 172), 60, 300, fill=255, width=W), d.arc((132, 84, 228, 172), 240, 120, fill=255, width=W), ln(d, (92, 128), (164, 128))),
 "bolt": lambda d: d.polygon([(146, 24), (52, 142), (118, 142), (104, 232), (204, 108), (136, 108)], fill=255),
 "stairs": lambda d: ln(d, (36, 212), (36, 168), (92, 168), (92, 124), (148, 124), (148, 80), (212, 80)),
 "place": lambda d: (d.arc((60, 32, 196, 168), 150, 390, fill=255, width=W), ln(d, (70, 134), (128, 224), (186, 134)), dot(d, 128, 100, 20)),
 "skull": lambda d: (d.pieslice((44, 32, 212, 196), 0, 360, fill=255), d.rectangle((92, 176, 164, 222), fill=255), d.ellipse((76, 92, 116, 132), fill=0), d.ellipse((140, 92, 180, 132), fill=0)),
 "bed": lambda d: (ln(d, (36, 72), (36, 208)), ln(d, (36, 172), (220, 172), (220, 208)), box(d, 60, 108, 220, 172, 20)),
 "warn": lambda d: (ln(d, (128, 44), (224, 208), (32, 208), close=True), ln(d, (128, 100), (128, 148)), dot(d, 128, 180, 12)),
 "tick": lambda d: ln(d, (48, 134), (106, 188), (208, 76), w=30),
 "plus": lambda d: (ln(d, (128, 52), (128, 204), w=24), ln(d, (52, 128), (204, 128), w=24)), "minus": lambda d: ln(d, (52, 128), (204, 128), w=24),
 "follow": lambda d: (ring(d, 128, 128, 66), *[ln(d, (128 + 66 * x, 128 + 66 * y), (128 + 100 * x, 128 + 100 * y)) for x, y in ((0, 1), (1, 0), (0, -1), (-1, 0))], dot(d, 128, 128, 16)),
 "undo": lambda d: (d.arc((56, 76, 212, 220), 200, 90, fill=255, width=W), ln(d, (48, 60), (56, 124), (120, 116))),
 "play": lambda d: d.polygon([(80, 44), (208, 128), (80, 212)], fill=255), "stop": lambda d: d.rounded_rectangle((60, 60, 196, 196), 20, fill=255),
 "star": star, "eye": lambda d: (d.arc((24, 70, 232, 262), 205, 335, fill=255, width=W), d.arc((24, -6, 232, 186), 25, 155, fill=255, width=W), dot(d, 128, 128, 28)),
 "arrow": lambda d: d.polygon([(128, 20), (206, 228), (128, 180), (50, 228)], fill=255),
 "bag": lambda d: (box(d, 48, 88, 208, 224), d.arc((84, 32, 172, 140), 180, 360, fill=255, width=W)),
 "paper": lambda d: (ln(d, (60, 32), (148, 32), (196, 80), (196, 224), (60, 224), close=True), ln(d, (148, 32), (148, 80), (196, 80))),
 "tape": lambda d: (box(d, 28, 60, 228, 196), ring(d, 88, 124, 24, 14), ring(d, 168, 124, 24, 14), ln(d, (88, 170), (168, 170), w=14)),
 "graph": lambda d: (ln(d, (128, 64), (60, 188), (196, 188), close=True, w=14), dot(d, 128, 64, 32), dot(d, 60, 188, 32), dot(d, 196, 188, 32)),
 "side": lambda d: [box(d, 36, y, 220, y + 44, 12, 16) for y in (36, 106, 176)],
 "round": lambda d: d.ellipse((0, 0, 255, 255), fill=255), "hoop": lambda d: d.ellipse((4, 4, 251, 251), outline=255, width=28),
}

LANG = {"key.backrooms.panel": "Admin Panel (operators)", "key.category.backrooms.backrooms": "Backrooms", "panel.backrooms.title": "Backrooms Control"}

if __name__ == "__main__":
    T.mkdir(parents=True, exist_ok=True)
    fonts()
    for n, f in ICONS.items(): icon(n, f)
    p = A / "lang/en_us.json"; l = json.loads(p.read_text()); l.update(LANG)
    p.write_text(json.dumps(l, indent=2 if p.read_text()[1:4] == "\n  " else 1, ensure_ascii=False) + ("\n" if p.read_text().endswith("\n") else ""))
    print("panel:", len(ICONS), "icons,", len(list(F.glob("*.json"))), "font sizes")
    if __import__("sys").argv[1:]:
        im = Image.new("RGB", (64 * 10, 64 * 5), (26, 29, 36))
        for i, n in enumerate(ICONS): q = Image.open(T / f"{n}.png"); im.paste((217, 195, 90), (i % 10 * 64, i // 10 * 64), q.getchannel("A"))
        im.save(__import__("sys").argv[1])
