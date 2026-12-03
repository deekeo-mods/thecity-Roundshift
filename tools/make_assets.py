"""Roundshift 자산·데이터 생성 (0.1.0)
- 변형탄 46종 목록(변형탄-설계 확정표) → 아이템 모델·그림(16×16 실루엣 + 종류 색 띠)·한/영 이름·구경 데이터·Java 목록
- 그림은 전부 이 스크립트가 그림(외부 그림·AI 없음). 사용: python3 tools/make_assets.py
"""
import json, os
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..")
A = os.path.join(ROOT, "res", "assets", "roundshift")
D = os.path.join(ROOT, "res", "data", "roundshift")

# 구경: id, 영어 이름, 한국어 이름, 기본 TaCZ 탄 id(지금 팩 기준, 데이터 파일로 더 붙일 수 있음), 실루엣, 한 칸 개수, 변형 종류
CALIBERS = [
    ("9mm",    "9mm",       "9mm",       ["tacz:9mm"],         "pistol",  99, ["hp", "ap", "subsonic", "plusp", "bleed", "poison", "fear"]),
    ("45acp",  ".45 ACP",   ".45 ACP",   ["tacz:45acp"],       "pistol",  80, ["hp", "ap", "subsonic", "plusp", "bleed"]),
    ("magnum", "Magnum",    "매그넘",     ["tacz:50ae"],        "pistol",  40, ["hp", "shot"]),
    ("300blk", ".300 BLK",  ".300 BLK",  ["tacz:300blk"],      "rifle",   60, ["subsonic", "ap"]),
    ("57x28",  "5.7x28",    "5.7x28",    ["tacz:57x28"],       "pistol",  99, ["hp", "ap"]),
    ("46x30",  "4.6x30",    "4.6x30",    ["tacz:46x30"],       "pistol",  99, ["hp", "ap"]),
    ("556",    "5.56",      "5.56",      ["tacz:556x45"],      "rifle",   80, ["hp", "ap", "incendiary", "plusp", "tracer", "bleed", "poison", "corrosion"]),
    ("545",    "5.45",      "5.45",      ["tacz:545x39"],      "rifle",   80, ["hp", "ap"]),
    ("58",     "5.8",       "5.8",       ["tacz:58x42"],       "rifle",   80, ["hp", "ap"]),
    ("762x39", "7.62x39",   "7.62x39",   ["tacz:762x39"],      "rifle",   60, ["hp", "ap", "incendiary", "plusp", "tracer", "bleed", "corrosion"]),
    ("308",    ".308",      ".308",      ["tacz:308"],         "rifle",   40, ["hp", "ap", "incendiary", "tracer", "bleed", "poison", "corrosion"]),
    ("68x51",  "6.8x51",    "6.8x51",    ["tacz:68x51fury"],   "rifle",   40, ["hp", "ap"]),
    ("338",    ".338",      ".338",      ["tacz:338"],         "large",   20, ["ap", "incendiary", "corrosion"]),
    ("50bmg",  ".50 BMG",   ".50 BMG",   ["tacz:50bmg"],       "large",   20, ["ap", "incendiary", "he", "tracer", "corrosion"]),
    ("416",    ".416",      ".416",      ["tacz:416barrett"],  "large",   20, ["ap", "incendiary"]),
    ("12g",    "12 Gauge",  "12게이지",   ["tacz:12g"],         "shell",   30, ["slug", "flechette", "incendiary", "poison", "fear", "bind"]),
    ("40mm",   "40mm",      "40mm",      ["tacz:40mm"],        "grenade", 20, ["he", "buckshot", "incendiary", "tear_gas", "smoke", "decoy", "fear", "bind"]),
    ("arrow",  "Arrow",     "화살",       [],                   "arrow",   30, ["incendiary", "explosive", "bleed", "poison", "bind"]),
]

# 종류: id → (영어, 한국어, 색 띠 묶음)
KINDS = {
    "hp":         ("Hollow Point", "할로포인트탄", "hp"),
    "ap":         ("Armor Piercing", "철갑탄", "ap"),
    "incendiary": ("Incendiary", "소이탄", "inc"),
    "subsonic":   ("Subsonic", "아음속탄", "sub"),
    "shot":       ("Shot Shell", "산탄", "spc"),
    "slug":       ("Slug", "슬러그탄", "spc"),
    "flechette":  ("Flechette", "플레셰트탄", "spc"),
    "buckshot":   ("Buckshot", "산탄", "spc"),
    "tear_gas":   ("Tear Gas", "최루탄", "spc"),
    "smoke":      ("Smoke", "연막탄", "spc"),
    "he":         ("High Explosive", "고폭탄", "he"),
    "explosive":  ("Explosive", "폭발", "he"),
    # 12-03 추가(변형탄-설계 15:23·15:29, D 확인 18:0x): 속성탄 5종 · +P · 예광 · 유인 유탄
    "bleed":      ("Bleeding", "출혈탄", "bleed"),
    "poison":     ("Venom", "맹독탄", "poison"),
    "corrosion":  ("Corrosive", "부식탄", "corrosion"),
    "fear":       ("Fear", "공포탄", "fear"),
    "bind":       ("Binding", "속박탄", "bind"),
    "plusp":      ("+P", "+P탄", "plusp"),
    "tracer":     ("Tracer", "예광탄", "tracer"),
    "decoy":      ("Decoy", "유인 유탄", "decoy"),
}
# 색 띠 6종(설계 확정): HP 노랑 · AP 검정 · 소이 빨강 · 아음속 하늘 · 특수 초록 · 고폭 주황
BAND = {"hp": (236, 200, 40), "ap": (40, 40, 44), "inc": (205, 45, 40), "sub": (110, 190, 235), "spc": (70, 170, 70), "he": (240, 130, 30),
        # 속성 5색 + +P 금색 · 예광 분홍 · 유인 갈색(설계 제안 색)
        "bleed": (140, 10, 40), "poison": (140, 60, 190), "corrosion": (120, 130, 40), "fear": (235, 235, 235), "bind": (30, 170, 160),
        "plusp": (250, 215, 90), "tracer": (255, 90, 190), "decoy": (120, 80, 45)}

BRASS = ((214, 170, 70), (170, 125, 45), (240, 205, 120))   # 기본, 그림자, 밝은 곳
COPPER = ((180, 95, 60), (130, 62, 38), (220, 140, 100))
STEEL = ((150, 155, 165), (105, 110, 120), (195, 200, 210))
OUT = (40, 30, 25)


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


import math

# 탄 모양: 축(왼쪽 아래 → 오른쪽 위)을 따라 [시작, 끝, 반지름(시작), 반지름(끝), 재질] 구간을 쌓음
SHAPES = {
    "pistol":  [(0.0, 0.6, 2.0, 2.0, "rim"), (0.6, 5.5, 1.8, 1.8, "case"), (5.5, 9.0, 1.8, 0.4, "tip")],
    "rifle":   [(0.0, 0.6, 1.9, 1.9, "rim"), (0.6, 7.0, 1.8, 1.8, "case"), (7.0, 8.0, 1.8, 1.2, "case"), (8.0, 8.6, 1.1, 1.1, "case"), (8.6, 12.5, 1.1, 0.3, "tip")],
    "large":   [(0.0, 0.7, 2.4, 2.4, "rim"), (0.7, 8.0, 2.3, 2.3, "case"), (8.0, 9.0, 2.3, 1.5, "case"), (9.0, 9.6, 1.4, 1.4, "case"), (9.6, 14.0, 1.4, 0.3, "tip")],
    "shell":   [(0.0, 0.8, 2.7, 2.7, "rim"), (0.8, 3.0, 2.5, 2.5, "case"), (3.0, 11.0, 2.5, 2.5, "hull"), (11.0, 11.8, 2.3, 2.0, "hull")],
    "grenade": [(0.0, 0.8, 3.2, 3.2, "rim"), (0.8, 4.5, 3.0, 3.0, "case"), (4.5, 7.5, 3.0, 2.8, "steel"), (7.5, 9.5, 2.8, 1.2, "steel")],
    "arrow":   [(0.0, 2.0, 1.4, 1.4, "fletch"), (2.0, 11.5, 0.6, 0.6, "shaft"), (11.5, 14.5, 1.4, 0.2, "tip_steel")],
}
MAT = {"rim": BRASS, "case": BRASS, "tip": COPPER, "hull": ((75, 85, 115), (52, 58, 82), (110, 122, 155)),
       "steel": STEEL, "tip_steel": STEEL, "shaft": ((150, 110, 60), (110, 80, 40), (185, 145, 90)),
       "fletch": ((230, 230, 225), (180, 180, 175), (250, 250, 248))}
# 띠 자리(축 위 구간): 탄두 끝쪽 / 산탄·40mm·화살은 따로
BAND_AT = {"pistol": (6.4, 8.3), "rifle": (9.5, 11.7), "large": (10.8, 13.3), "shell": (7.5, 10.0),
           "grenade": (4.9, 6.3), "arrow": (11.5, 14.5)}


def icon(sil, band_key):
    """16×16: 픽셀 가운데를 탄 축 좌표(u = 축 따라, v = 축에서 떨어진 거리)로 바꿔 어느 부분인지 정함"""
    segs = SHAPES[sil]
    length = segs[-1][1]
    start = (8 - length / 2 / math.sqrt(2), 8 + length / 2 / math.sqrt(2))   # 가운데 정렬
    ax = (1 / math.sqrt(2), -1 / math.sqrt(2))
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    filled = set()
    b0, b1 = BAND_AT[sil]
    for y in range(16):
        for x in range(16):
            px, py = x + 0.5 - start[0], y + 0.5 - start[1]
            u = px * ax[0] + py * ax[1]
            v = px * ax[1] - py * ax[0]          # +면 오른쪽 아래(그림자), −면 왼쪽 위(빛)
            for s0, s1, r0, r1, mat in segs:
                if s0 <= u < s1:
                    r = r0 + (r1 - r0) * (u - s0) / max(1e-6, s1 - s0)
                    if abs(v) <= r:
                        base, dark, light = MAT[mat]
                        if b0 <= u < b1 and mat not in ("rim",):
                            base = BAND[band_key]; dark = shade(base, 0.72); light = shade(base, 1.25)
                        c = light if v < -r * 0.35 else (dark if v > r * 0.45 else base)
                        if mat == "rim":
                            c = dark
                        img.putpixel((x, y), (*c, 255)); filled.add((x, y))
                    break
    out = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for (x, y) in filled:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, ny = x + dx, y + dy
            if 0 <= nx < 16 and 0 <= ny < 16 and (nx, ny) not in filled:
                out.putpixel((nx, ny), (*OUT, 255))
    out.alpha_composite(img)
    return out


def w(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)


def main():
    en, ko = {"itemGroup.roundshift": "Roundshift"}, {"itemGroup.roundshift": "Roundshift"}
    variants = []
    for cid, cen, cko, base, sil, stack, kinds in CALIBERS:
        vlist = []
        for k in kinds:
            item = f"{k}_{cid}"
            ken, kko, bk = KINDS[k]
            variants.append((item, cid, k, stack))
            vlist.append(f"roundshift:{item}")
            en[f"item.roundshift.{item}"] = f"{cen} {ken}"
            ko[f"item.roundshift.{item}"] = f"{cko} {kko}"
            icon(sil, bk).save(os.path.join(A, "textures", "item", f"{item}.png")) if os.makedirs(os.path.join(A, "textures", "item"), exist_ok=True) is None else None
            w(os.path.join(A, "models", "item", f"{item}.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": f"roundshift:item/{item}"}})
        en[f"roundshift.caliber.{cid}"] = cen
        ko[f"roundshift.caliber.{cid}"] = cko
        # 구경 데이터: 기본탄(TaCZ 탄 id) → 이 구경의 변형탄 목록. 수치(stats)는 5단계 밸런스에서 채움
        w(os.path.join(D, "roundshift_calibers", f"{cid}.json"), {"base": base, "variants": vlist})
    for k, (ken, kko, _) in KINDS.items():
        en[f"roundshift.kind.{k}"] = ken
        ko[f"roundshift.kind.{k}"] = kko
    en["tooltip.roundshift.caliber"] = "Caliber: %s"
    ko["tooltip.roundshift.caliber"] = "구경: %s"
    en["tooltip.roundshift.kind"] = "Type: %s"
    ko["tooltip.roundshift.kind"] = "종류: %s"
    w(os.path.join(A, "lang", "en_us.json"), en)
    w(os.path.join(A, "lang", "ko_kr.json"), ko)
    # Java 목록(손으로 고치지 말 것)
    lines = ",\n".join(f'        new V("{i}", "{c}", "{k}", {s})' for i, c, k, s in variants)
    java = f"""package roundshift;

/** 변형탄 목록 — tools/make_assets.py가 만듦(손으로 고치지 말 것). {len(variants)}종 */
public final class Variants {{
    public record V(String id, String caliber, String kind, int stack) {{}}

    public static final V[] ALL = {{
{lines}
    }};

    private Variants() {{}}
}}
"""
    open(os.path.join(ROOT, "src", "roundshift", "Variants.java"), "w", encoding="utf-8").write(java)
    # 미리보기 시트
    sheet = Image.new("RGBA", (16 * 10 * 4, 16 * 8 * 4), (139, 139, 139, 255))
    for n, (i, *_r) in enumerate(variants):
        im = Image.open(os.path.join(A, "textures", "item", f"{i}.png")).resize((64, 64), Image.NEAREST)
        sheet.alpha_composite(im, ((n % 10) * 64, (n // 10) * 64))
    sheet.save(os.path.join(ROOT, "tools", "preview_sheet.png"))
    print(len(variants), "variants")


if __name__ == "__main__":
    main()
