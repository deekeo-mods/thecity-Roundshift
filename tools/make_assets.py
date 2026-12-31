"""Roundshift 자산·데이터 생성 (0.1.0)
- 변형탄 77종 목록(변형탄-설계 확정표) → 아이템 모델·그림(32×32 세운 탄 + 이름표)·한/영 이름·구경 데이터·Java 목록
- 그림은 전부 이 스크립트가 그림(외부 그림·AI 없음). 사용: python3 tools/make_assets.py
"""
import json, os
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..")
MOD_VERSION = "0.7.8"   # gunpack_info.json에 씀 — neoforge.mods.toml 버전과 같이 올릴 것
A = os.path.join(ROOT, "res", "assets", "roundshift")
D = os.path.join(ROOT, "res", "data", "roundshift")

# 구경: id, 영어 이름, 한국어 이름, 기본 TaCZ 탄 id(지금 팩 기준, 데이터 파일로 더 붙일 수 있음), 실루엣, 한 칸 개수, 변형 종류
CALIBERS = [
    ("9mm",    "9mm",       "9mm",       ["tacz:9mm"],         "pistol",  99, ["hp", "ap", "frag", "plusp", "bleed", "venom", "slow", "shock"]),
    ("45acp",  ".45 ACP",   ".45 ACP",   ["tacz:45acp"],       "pistol",  80, ["hp", "ap", "frag", "plusp", "bleed", "slow", "shock", "vuln"]),   # 0.5.2(D 12-12): 취약 .22 → .45
    ("magnum", ".50 AE",    ".50 AE",     ["tacz:50ae"],        "pistol",  40, ["hp", "ap", "plusp", "hardcast", "overload", "execute"]),   # 0.3.8(D 12-10): 산탄 빼고 스네이크샷은 .357·.500으로
    ("300blk", ".300 BLK",  ".300 BLK",  ["tacz:300blk"],      "rifle",   60, ["hp", "api", "frag", "match", "bleed", "venom"]),
    ("57x28",  "5.7x28",    "5.7x28",    ["tacz:57x28"],       "pistol",  99, ["hp", "frag", "stacking", "swift"]),
    ("46x30",  "4.6x30",    "4.6x30",    ["tacz:46x30"],       "pistol",  99, ["hp", "frag", "light", "penetrator"]),
    ("556",    "5.56",      "5.56",      ["tacz:556x45"],      "rifle",   80, ["hp", "ap", "plusp", "duplex", "incendiary", "bleed", "venom", "vuln", "slow"]),
    ("545",    "5.45",      "5.45",      ["tacz:545x39"],      "rifle",   80, ["hp", "ap", "frag", "duplex", "bleed"]),
    ("58",     "5.8",       "5.8",       ["tacz:58x42"],       "rifle",   80, ["hp", "ap", "plusp", "duplex", "match"]),
    ("762x39", "7.62x39",   "7.62x39",   ["tacz:762x39"],      "rifle",   60, ["hp", "api", "plusp", "duplex", "bleed", "venom", "vuln"]),
    ("308",    ".308",      ".308",      ["tacz:308"],         "rifle",   40, ["hp", "api", "smart", "match", "du", "overload", "bleed", "venom", "vuln"]),   # 0.7.6: 열화우라늄(du)
    ("68x51",  "6.8x51",    "6.8x51",    ["tacz:68x51fury"],   "rifle",   40, ["hp", "api", "plusp", "match", "smart", "overload"]),
    ("338",    ".338",      ".338",      ["tacz:338"],         "large",   20, ["ap", "api", "match", "du", "vuln", "execute"]),
    ("50bmg",  ".50 BMG",   ".50 BMG",   ["tacz:50bmg"],       "large",   20, ["ap", "smart", "api", "du", "multi", "overload", "vuln"]),
    ("416",    ".416",      ".416",      ["tacz:416barrett"],  "large",   20, ["ap", "api", "match", "du", "execute"]),
    # 0.3.2(D 12-09): TaCZ 기본 총기팩의 나머지 구경 8개(우리 팩은 꺼 두지만 다른 팩은 씀)
    ("357mag", ".357 Magnum", ".357 매그넘", ["tacz:357mag"], "pistol", 48, ["hp", "ap", "frag", "plusp", "snake", "hardcast", "bleed", "slow"]),
    ("500mag", ".500 Magnum", ".500 매그넘", ["tacz:500mag"], "pistol", 42, ["hp", "ap", "plusp", "snake", "hardcast", "explosive", "bleed", "execute"]),
    ("762x25", "7.62x25",   "7.62x25",   ["tacz:762x25"],      "pistol",  60, ["hp", "ap", "frag", "plusp", "swift", "bleed"]),
    ("22wmr",  ".22 WMR",   ".22 WMR",   ["tacz:22wmr"],       "pistol",  64, ["hp", "frag", "bleed", "venom", "slow"]),
    ("3006",   ".30-06",    ".30-06",    ["tacz:30_06"],       "rifle",   36, ["hp", "api", "plusp", "match", "smart", "vuln"]),
    ("4570",   ".45-70",    ".45-70",    ["tacz:45_70"],       "rifle",   48, ["hp", "api", "hardcast", "overload", "bleed", "execute"]),
    ("762x54", "7.62x54R",  "7.62x54R",  ["tacz:762x54"],      "rifle",   60, ["hp", "api", "frag", "plusp", "duplex", "du", "bleed", "vuln"]),
    ("792x57", "7.92x57",   "7.92x57",   ["tacz:792x57"],      "rifle",   36, ["hp", "api", "frag", "match", "venom", "slow"]),
    ("12g",    "12 Gauge",  "12게이지",   ["tacz:12g"],         "shell",   30, ["slug", "flechette", "incendiary", "hardcast", "explosive", "venom", "slow"]),
    ("40mm",   "40mm",      "40mm",      ["tacz:40mm"],        "grenade", 20, ["he", "incendiary", "tear_gas", "smoke", "decoy", "flare", "airburst", "slow"]),
    # 0.3.7(D 12-10): Applied Armorer(AE2 총기팩) 탄 — 그 총기팩이 없으면 숨김
    ("aa_etched",   "Etched Quartz",   "식각 석영탄",     ["applied_armorer:etched_quartz_bullet"],    "pistol",  60, ["hp", "ap", "frag", "plusp", "incendiary"]),
    ("aa_hardcore", "Hard Core Quartz", "하드코어 석영탄", ["applied_armorer:hard_core_quartz_bullet"], "rifle",   24, ["ap", "incendiary", "duplex"]),
    ("aa_cluster",  "Cluster Quartz",  "클러스터 석영탄", ["applied_armorer:cluster_quartz_bullet"],   "shell",   24, ["slug", "flechette", "incendiary", "hardcast", "explosive"]),
    ("aa_grenade",  "Fluix Grenade",   "플럭스 유탄",     ["applied_armorer:fluix_infused_grenade"],   "grenade", 24, ["incendiary", "tear_gas", "smoke", "slow"]),
    ("aa_battery",  "Fluix Battery",   "플럭스 배터리",   ["applied_armorer:fluix_battery"],           "grenade", 20, ["plusp"]),
    # 0.7.0(D 12-14 설계방 01.E): 새 구경 3종 — 기본 탄도 Roundshift가 넣음(EXTRA_AMMO). 쓰는 총이 없으면 숨김(설정 extra_calibers)
    ("10mm",   "10mm Auto",  "10mm 오토",       ["roundshift:10mm"],        "pistol",  70, ["hp", "ap", "frag", "plusp", "hardcast", "bleed", "slow"]),
    ("9x39",   "9x39",       "9x39",            ["roundshift:9x39"],        "rifle",   60, ["hp", "ap", "match", "penetrator", "bleed", "venom"]),
    ("65cm",   "6.5 Creedmoor", "6.5 크리드무어", ["roundshift:65creedmoor"], "rifle",   40, ["hp", "api", "plusp", "match", "smart", "bleed", "vuln"]),
]
# 0.7.0: Roundshift가 직접 넣는 TaCZ 기본 탄(구경 id → 탄 id, 3D 모델·탄피를 빌려 쓸 TaCZ 기본 탄, 한 칸 개수, 정렬, 예광 색)
#   3D 모델은 TaCZ 기본 팩 것을 이름으로만 가리킴(파일은 안 넣음). 인벤토리 그림은 우리 그림(textures/ammo/slot)
EXTRA_AMMO = {"10mm": ("10mm", "45acp", 60, 1, "#FF8888"),
              "9x39": ("9x39", "762x39", 60, 3, "#FF8888"),
              "65cm": ("65creedmoor", "308", 48, 4, "#FF8888")}

# 0.3.8(D 12-10): 창작 탭·작업대·JEI에 나오는 순서 = 권총 → PDW → 소총(+ 플럭스 배터리) → 대구경 → 산탄 → 유탄(작은 것부터), 구경 안에서는 KIND_ORDER
CAL_ORDER = ["9mm", "45acp", "10mm", "762x25", "22wmr", "357mag", "magnum", "500mag", "57x28", "46x30", "aa_etched",
             "556", "545", "58", "300blk", "762x39", "9x39", "68x51", "65cm", "308", "762x54", "792x57", "3006", "4570", "aa_hardcore", "aa_battery",
             "338", "416", "50bmg",
             "12g", "aa_cluster", "40mm", "aa_grenade"]
# 0.4.0(D 12-11, 02.B.1): HP → AP → 철갑소이 → 분열 → +P → 매치 → 하드캐스트 → 경량 → 침투 → 누적 → 기동 → 예광 → 소이 → 특수
#   → 고폭·다목적·폭발 → 최루·연막·유인·조명·공중폭발 → 과부하 → 2페이지(출혈·맹독·취약·둔화·전격·처형)
KIND_ORDER = ["hp", "ap", "api", "frag", "plusp", "match", "hardcast", "light", "penetrator", "du", "stacking", "swift", "duplex", "smart",
              "incendiary", "snake", "slug", "flechette", "he", "multi", "explosive", "tear_gas", "smoke", "decoy", "flare", "airburst",
              "overload", "bleed", "venom", "vuln", "slow", "shock", "execute"]
# 0.3.8(D 12-10): 해금 랭크(우리 팩 전용 — 설정 unlock_prefix가 비어 있으면 안 씀 = 전부 열림)
#   0 = 퍽 없이(권총·PDW·12게이지) · 1 = 소총 · 2 = 대구경 · 3 = 폭발(40mm·플럭스 유탄 전부 + .50 BMG 고폭)
UNLOCK_BY_TAB = {"pistol": 0, "rifle": 1, "large": 2}
UNLOCK = {"12g": 0, "aa_cluster": 0, "40mm": 3, "aa_grenade": 3, "aa_battery": 1}
# 0.4.0(D 12-11): 랭크 3 = 폭발 묶음 + 과부하 5종 + 폭발탄(.500·12게이지·AE 클러스터) + .50 다목적
UNLOCK_ITEM = {"multi_50bmg": 3, **{f"overload_{c}": 3 for c in ("magnum", "68x51", "308", "50bmg", "4570")},
               **{f"explosive_{c}": 3 for c in ("500mag", "12g", "aa_cluster")}}

# 0.3.8(D 12-10): 아이템 이름 = TaCZ(총기팩) 기본 탄 이름을 따름: "<색><구경 이름> <종류> <꼬리>" (예: §e5.56x45mm 소이 탄약 / §e5.56x45mm Incendiary Bullet)
# 구경: (한국어 구경, 한국어 꼬리, 한국어 색, 영어 구경, 영어 꼬리, 영어 색) — TaCZ 기본 팩 lang, .416 = CCRP(classicr), Applied Armorer = 그 팩 영어(한국어는 우리가 옮김)
NAMES = {
    "9mm": ("9mm", "탄약", "§a", "9mm", "Bullet", "§a"),
    "45acp": (".45 ACP", "탄약", "§a", ".45 ACP", "Bullet", "§a"),
    "762x25": ("7.62x25mm 토카레프", "탄약", "§a", "7.62x25mm Tokarev", "Bullet", "§a"),
    "22wmr": (".22 윈체스터 매그넘", "", "§a", ".22 Winchester Magnum", "", "§a"),
    "357mag": (".357 매그넘", "탄약", "§c", ".357 Magnum", "", "§c"),
    "magnum": (".50 AE", "탄약", "§c", ".50 AE", "", "§c"),
    "500mag": (".500 매그넘", "", "§c", ".500 Magnum", "", "§c"),
    "57x28": ("5.7x28mm", "탄약", "§6", "5.7x28mm", "Bullet", "§6"),
    "46x30": ("4.6mm", "탄약", "§6", "4.6mm", "Bullet", "§6"),
    "aa_etched": ("식각 석영", "탄약", "", "Etched Quartz", "Bullet", ""),
    "556": ("5.56x45mm", "탄약", "§e", "5.56x45mm", "Bullet", "§e"),
    "545": ("5.45x39mm", "탄약", "§e", "5.45x39mm", "Bullet", "§e"),
    "58": ("5.8mm DBP87", "탄약", "§e", "5.8mm DBP87", "Bullet", "§e"),
    "300blk": (".300 블랙아웃", "탄약", "§e", ".300BLK", "Bullet", "§e"),
    "762x39": ("7.62x39mm", "탄약", "§e", "7.62x39mm", "Bullet", "§e"),
    "68x51": ("6.8x51mm 퓨리", "탄약", "§b", "6.8×51mm Fury", "Bullet", "§b"),
    "308": (".308 윈체스터", "탄약", "§b", ".308 Winchester", "Bullet", "§b"),
    "762x54": ("7.62x54mm", "탄약", "§b", "7.62x54mm", "Bullet", "§b"),
    "792x57": ("8mm 마우저", "탄약", "§b", "8mm Mauser", "Bullet", "§b"),
    "3006": (".30-06 스프링필드", "탄약", "§c", ".30-06 Springfield", "Bullet", "§c"),
    "4570": ("45-70", "탄약", "§e", ".45-70", "Bullet", "§c"),
    "aa_hardcore": ("하드코어 석영", "탄약", "§b", "Hard Core Quartz", "Bullet", "§b"),
    "338": (".338 라푸아 매그넘", "탄약", "§c", ".338 Lapua", "Bullet", "§c"),
    "416": (".416 Barrett", "", "§6", ".416 Barrett", "", "§6"),
    "50bmg": (".50 BMG", "탄약", "§c", ".50 BMG", "", "§c"),
    "12g": ("12 게이지", "산탄", "§9", "12 Gauge", "Bullet", "§9"),
    "aa_cluster": ("클러스터 석영", "탄약", "", "Cluster Quartz", "Bullet", ""),
    "40mm": ("40mm", "유탄", "§d", "40mm", "Grenade", "§d"),
    "aa_grenade": ("플럭스 주입", "유탄", "§b", "Fluix Infused", "Grenade", "§b"),
    "aa_battery": ("플럭스 배터리", "", "§b", "Fluix Battery", "", "§b"),
    "10mm": ("10mm 오토", "탄약", "§a", "10mm Auto", "Bullet", "§a"),
    "9x39": ("9x39mm", "탄약", "§e", "9x39mm", "Bullet", "§e"),
    "65cm": ("6.5 크리드무어", "탄약", "§b", "6.5 Creedmoor", "Bullet", "§b"),
}
# 이름 안에 들어가는 종류 낱말(한국어, 영어)
KIND_WORD = {"hp": ("할로포인트", "Hollow Point"), "ap": ("철갑", "AP"), "api": ("철갑소이", "API"), "frag": ("분열", "Fragmenting"),
             "plusp": ("+P", "+P"), "match": ("매치", "Match"), "hardcast": ("하드캐스트", "Hard Cast"), "light": ("경량", "Lightweight"),
             "penetrator": ("침투", "Penetrator"), "du": ("열화우라늄", "Depleted Uranium"), "stacking": ("누적", "Stacking"), "swift": ("기동", "Swift"),
             "duplex": ("이중", "Duplex"), "smart": ("스마트", "Smart"), "incendiary": ("소이", "Incendiary"), "snake": ("스네이크샷", "Snake Shot"),
             "slug": ("슬러그", "Slug"), "flechette": ("플레셰트", "Flechette"), "he": ("고폭", "HE"), "multi": ("다목적", "Multipurpose"),
             "explosive": ("폭발", "Explosive"), "tear_gas": ("최루", "Tear Gas"), "smoke": ("연막", "Smoke"), "decoy": ("유인", "Decoy"),
             "flare": ("조명", "Illumination"), "airburst": ("공중폭발", "Airburst"), "overload": ("과부하", "Overload"),
             "bleed": ("출혈", "Bleeding"), "venom": ("맹독", "Venom"), "vuln": ("취약", "Exposing"), "slow": ("둔화", "Slowing"),
             "shock": ("전격", "Shock"), "execute": ("처형", "Execution")}


def item_names(cid, k):
    kp, ks, kc, ep, es, ec = NAMES[cid]
    kk, ek = KIND_WORD[k]
    return (ec + " ".join(x for x in (ep, ek, es) if x)), (kc + " ".join(x for x in (kp, kk, ks) if x))


# 종류: id → (영어, 한국어, 색 띠 묶음)
KINDS = {
    "hp":         ("Hollow Point", "할로포인트탄", "hp"),
    "ap":         ("Armor Piercing", "철갑탄", "ap"),
    # 0.4.0(D 12-11): 5탄보다 큰 소총·대구경은 AP+소이를 이 한 칸으로
    "api":        ("Armor Piercing Incendiary", "철갑소이탄", "api"),
    "incendiary": ("Incendiary", "소이탄", "inc"),
    "frag":       ("Fragmenting", "분열탄", "frag"),
    "snake":      ("Snake Shot", "스네이크샷", "spc"),
    "slug":       ("Slug", "슬러그탄", "slug"),
    "flechette":  ("Flechette", "플레셰트탄", "flec"),
    "tear_gas":   ("Tear Gas", "최루탄", "gas"),
    "smoke":      ("Smoke", "연막탄", "smoke"),
    "he":         ("High Explosive", "고폭탄", "he"),
    "plusp":      ("+P", "+P탄", "plusp"),
    # 0.6.0(D 12-13 설계방): 예광 → 이중탄(5탄·7.62x39·7.62x54R·AE 하드코어) · 스마트탄(6.8·.308·.30-06·.50 BMG)
    "duplex":     ("Duplex", "이중탄", "duplex"),
    "smart":      ("Smart", "스마트탄", "smart"),
    "decoy":      ("Decoy", "유인 유탄", "decoy"),
    # 0.4.0(D 12-11) 새 종류
    "match":      ("Match", "매치탄", "match"),
    "hardcast":   ("Hard Cast", "하드캐스트탄", "hardcast"),
    "light":      ("Lightweight", "경량탄", "light"),
    "penetrator": ("Penetrator", "침투탄", "pen"),
    "du":         ("Depleted Uranium", "열화우라늄탄", "du"),   # 0.7.6(D 12-25)
    "stacking":   ("Stacking", "누적탄", "stack"),
    "swift":      ("Swift", "기동탄", "swift"),
    "multi":      ("Multipurpose", "다목적탄", "multi"),
    "explosive":  ("Explosive", "폭발탄", "explo"),
    "flare":      ("Illumination", "조명탄", "flare"),
    "airburst":   ("Airburst", "공중폭발탄", "airburst"),
    "overload":   ("Overload", "과부하탄", "overload"),
    # 2페이지 "특수" 6칸(0.4.0: 맹독+시듦 → 맹독, 부식 → 취약, 쇠약 → 둔화, 속박 → 전격, 공포 뺌)
    "bleed":      ("Bleeding", "출혈탄", "bleed"),
    "venom":      ("Venom", "맹독탄", "poison"),
    "vuln":       ("Exposing", "취약탄", "corrosion"),
    "slow":       ("Slowing", "둔화탄", "weak"),
    "shock":      ("Shock", "전격탄", "bind"),
    "execute":    ("Execution", "처형탄", "execute"),
}
# 색 띠 6종(설계 확정): HP 노랑 · AP 검정 · 소이 빨강 · 분열 하늘(0.3.0, 옛 아음속 색) · 특수 초록 · 고폭 주황
BAND = {"hp": (236, 200, 40), "ap": (40, 40, 44), "inc": (205, 45, 40), "frag": (110, 190, 235), "spc": (70, 170, 70), "he": (240, 130, 30),
        # 속성 5색 + +P 금색 · 예광 분홍 · 유인 갈색(설계 제안 색)
        "bleed": (140, 10, 40), "poison": (140, 60, 190), "corrosion": (120, 130, 40), "fear": (235, 235, 235), "bind": (30, 170, 160),
        "plusp": (250, 215, 90), "decoy": (120, 80, 45),
        "duplex": (150, 95, 50), "smart": (150, 185, 215),   # 0.6.0: 이중 갈색 · 스마트 은청색
        # 0.2.2(D 12-03 19:53): 특수탄끼리 구분 — 슬러그 남색 · 플레셰트 연두 · 40mm 산탄 남색 · 최루 초록 · 연막 회색
        "slug": (45, 65, 170), "flec": (190, 230, 40), "buck": (45, 65, 170), "gas": (60, 190, 60), "smoke": (115, 115, 120),
        "weak": (190, 150, 240),
        # 0.4.0 새 종류 색
        "api": (150, 30, 30), "match": (60, 110, 200), "hardcast": (95, 95, 100), "light": (250, 170, 200), "pen": (60, 60, 160), "du": (190, 215, 50),
        "stack": (255, 140, 60), "swift": (170, 230, 90), "multi": (40, 120, 60), "explo": (220, 70, 20), "flare": (255, 240, 150),
        "airburst": (100, 160, 220), "overload": (255, 180, 0), "execute": (225, 215, 180),   # 0.3.1(D 12-09): 속박 청록과 헷갈려서 회청색 → 연보라
        # 0.3.0: 기본탄 그림(TaCZ 기본 탄 아이콘 대신, 설정 base_ammo_icons) — 종류 색 없이 이름표 아래 줄만 회색
        "base": (105, 105, 112)}

BRASS = ((214, 170, 70), (170, 125, 45), (240, 205, 120))   # 기본, 그림자, 밝은 곳
COPPER = ((180, 95, 60), (130, 62, 38), (220, 140, 100))
STEEL = ((150, 155, 165), (105, 110, 120), (195, 200, 210))
OUT = (40, 30, 25)


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


import math

# ── 그림 (0.1.0, D 12-03 18:09: "탄 몇 발이 세워진 채 + 이름표 하나") ──
# 32×32. 탄 여러 발을 나란히 세우고 아래쪽에 이름표(구경 + 종류 글자, 아래 줄 = 종류 색)를 그음.
# 전부 이 스크립트가 직접 그림(TaCZ 그림 파일은 안 씀).
# 탄 옆모습: 바닥에서 위로 [높이(시작), 높이(끝), 반폭(시작), 반폭(끝), 재질]
PROFILE = {
    "pistol":  [(0, 1, 3.0, 3.0, "rim"), (1, 16, 2.8, 2.8, "case"), (16, 25, 2.8, 0.6, "tip")],
    "rifle":   [(0, 1, 2.6, 2.6, "rim"), (1, 17, 2.5, 2.5, "case"), (17, 19, 2.5, 1.5, "case"), (19, 21, 1.5, 1.5, "case"), (21, 30, 1.5, 0.4, "tip")],
    "large":   [(0, 1, 3.5, 3.5, "rim"), (1, 17, 3.4, 3.4, "case"), (17, 19, 3.4, 2.0, "case"), (19, 21, 2.0, 2.0, "case"), (21, 31, 2.0, 0.5, "tip")],
    "shell":   [(0, 1, 4.6, 4.6, "rim"), (1, 6, 4.3, 4.3, "case"), (6, 26, 4.3, 4.3, "hull"), (26, 27, 4.0, 3.4, "hull")],
    "grenade": [(0, 1, 6.5, 6.5, "rim"), (1, 12, 6.2, 6.2, "case"), (12, 21, 6.2, 5.8, "steel"), (21, 27, 5.8, 2.0, "steel")],
    "arrow":   [(0, 6, 2.0, 2.0, "fletch"), (6, 25, 0.6, 0.6, "shaft"), (25, 31, 2.0, 0.3, "tip_steel")],
}
# 0.2.1(D 12-03 19:34): 구경마다 모양을 다르게 — 9mm 짧고 뭉툭, .45 더 굵고 짧음, 5.56 가늘고 길고 뾰족, 5.45 더 가늘고 탄두가 김,
# 5.8 탄두 끝이 둥긂, 7.62x39 굵고 짧고 몸통이 좁아짐(테이퍼), .50 가장 굵음 …  [높이 시작, 끝, 반폭 시작, 끝, 재질], 바닥 = 이름표 뒤
def _rifle(rim, case0, case1, case_h, sh_h, neck, neck_h, tip_h, tip_end):
    return [(0, 1, rim, rim, "rim"), (1, case_h, case0, case1, "case"), (case_h, case_h + sh_h, case1, neck, "case"),
            (case_h + sh_h, case_h + sh_h + neck_h, neck, neck, "case"), (case_h + sh_h + neck_h, tip_h, neck, tip_end, "tip")]
# 0.2.3(D 12-03 20:09): 5.56·5.45·5.8·7.62x39는 모양만으로 구분이 어려워서 실제처럼 탄피 색을 다르게
# 5.56 = 황동(노란 금색), 5.45 = 칠한 강철(올리브 녹색), 5.8 = 칠한 강철(갈색), 7.62x39 = 칠한 강철(회색)
CASE_COLOR = {"545": ((112, 128, 78), (80, 92, 55), (150, 166, 110)),
              "58": ((150, 100, 60), (108, 70, 40), (190, 140, 95)),
              "762x39": ((145, 145, 138), (100, 100, 95), (190, 190, 182)),
              # 0.2.4: 나머지도 — .45 니켈 도금(은색), 4.6 구리 도금 강철, .416 짙은 황동, 40mm 알루미늄 탄피
              "45acp": ((196, 198, 204), (140, 142, 150), (232, 234, 240)),
              "46x30": ((190, 112, 72), (140, 78, 48), (228, 150, 110)),
              "416": ((178, 135, 55), (130, 95, 35), (215, 175, 95)),
              "40mm": ((172, 176, 182), (120, 124, 130), (215, 218, 222)),
              # 0.3.2: .500 니켈 도금, 7.62x54R 칠한 강철(회녹색)
              "500mag": ((196, 198, 204), (140, 142, 150), (232, 234, 240)),
              "762x54": ((128, 136, 112), (90, 96, 78), (170, 178, 150)),
              # 0.3.7 Applied Armorer: 석영탄 탄피 = 밝은 청회색 강철 / 짙은 강철, 플럭스 = 보라
              "aa_etched": ((176, 186, 200), (126, 134, 148), (214, 222, 234)),
              "aa_hardcore": ((100, 106, 118), (70, 74, 84), (140, 146, 160)),
              "aa_grenade": ((128, 78, 178), (88, 50, 130), (170, 120, 220)),
              "aa_battery": ((120, 70, 175), (82, 44, 128), (162, 112, 216)),
              # 0.7.0: 9x39 = 칠한 강철(짙은 녹색 — 7.62x39 회색과 구분)
              "9x39": ((104, 120, 92), (72, 84, 62), (146, 162, 130))}
# 6.8x51(실제 하이브리드 탄피): 아랫부분 강철 + 윗부분 황동
TWO_TONE = {"68x51": (9, ((150, 155, 162), (105, 110, 118), (195, 200, 208)))}
# ── 0.2.6(D 12-03 20:29): 실제 크기 맞추기 ──
# 실제 치수(mm): 전체 길이, 탄피 길이, 림 지름, 몸통 지름(아래→어깨), 어깨 시작·끝, 목 지름, 탄두 지름, 탄두 모양
# 한 그림(32칸)에 다 넣을 수 없어서 묶음마다 같은 배율 — 같은 묶음끼리는 실제 비율 그대로
#   권총·PDW 묶음(9mm·.45·.50AE·5.7·4.6): 0.489칸/mm, 이름표 위에 섬   (가장 긴 .50AE 40.9mm = 20칸)
#   소총 묶음(.300·5.56·5.45·5.8·7.62x39·.308·6.8): 0.366칸/mm          (가장 긴 .308 71.1mm = 26칸)
#   대구경 묶음(.338·.416·.50): 0.188칸/mm                              (가장 긴 .50 BMG 138mm = 26칸)
# 굵기는 점 그림에서 보이게 묶음마다 조금 키움(권총 ×1.15, 소총 ×1.35, 대구경 ×1.6) — 묶음 안 비율은 그대로
REAL = {  # oal, case, rim, body0, body1, sh0, sh1, neck, bullet, nose
    "9mm":    (29.7, 19.15, 9.96, 9.93, 9.65, None, None, None, 9.01, "round"),
    "45acp":  (32.4, 22.8, 12.2, 12.0, 12.0, None, None, None, 11.5, "blunt"),
    "magnum": (40.9, 32.6, 13.97, 13.9, 13.8, None, None, None, 12.7, "flat"),
    "57x28":  (40.5, 28.9, 7.8, 7.95, 7.5, 22.3, 24.5, 6.4, 5.7, "sharp"),
    "46x30":  (38.5, 30.5, 8.0, 8.0, 7.5, 24.0, 26.0, 5.4, 4.65, "sharp"),
    "300blk": (54.0, 34.7, 9.6, 9.6, 9.4, 30.5, 31.7, 8.4, 7.82, "ogive"),
    "556":    (57.4, 44.7, 9.6, 9.58, 9.0, 36.5, 39.5, 6.43, 5.7, "sharp"),
    "545":    (57.0, 39.8, 10.0, 10.0, 9.25, 31.5, 33.5, 6.3, 5.6, "sharp"),
    "58":     (58.0, 42.0, 10.4, 10.4, 9.5, 33.0, 35.0, 6.6, 6.0, "ogive"),
    "762x39": (56.0, 38.7, 11.35, 11.35, 10.07, 30.5, 33.0, 8.6, 7.9, "ogive"),
    "308":    (71.1, 51.2, 11.9, 11.9, 11.5, 39.6, 43.5, 8.7, 7.82, "ogive"),
    "68x51":  (71.1, 51.2, 12.0, 11.9, 11.4, 40.0, 43.0, 7.9, 7.04, "sharp"),
    "338":    (93.5, 69.2, 14.93, 14.91, 13.82, 54.6, 60.0, 9.4, 8.6, "sharp"),
    "416":    (116.0, 83.3, 20.4, 20.4, 18.9, 66.0, 72.0, 11.6, 10.6, "sharp"),
    "50bmg":  (138.0, 99.3, 20.4, 20.4, 18.9, 78.0, 85.0, 14.2, 13.0, "ogive"),
    # 0.3.2: 추가 8구경
    "357mag": (40.0, 33.0, 11.2, 9.6, 9.6, None, None, None, 9.1, "flat"),
    "500mag": (57.2, 41.3, 14.2, 13.4, 13.4, None, None, None, 12.7, "flat"),
    "762x25": (34.9, 25.1, 9.98, 9.8, 9.5, 20.0, 22.0, 8.5, 7.85, "round"),
    "22wmr":  (34.0, 26.8, 7.5, 6.1, 6.1, None, None, None, 5.7, "round"),
    "3006":   (84.8, 63.3, 12.0, 11.95, 11.2, 49.5, 53.6, 8.6, 7.82, "ogive"),
    "4570":   (64.8, 53.5, 15.2, 12.7, 12.2, None, None, None, 11.6, "flat"),
    "762x54": (77.2, 53.6, 14.5, 12.4, 11.6, 45.0, 48.0, 8.5, 7.92, "sharp"),
    "792x57": (82.0, 57.0, 12.0, 11.95, 11.1, 45.5, 49.5, 9.1, 8.2, "ogive"),
    # 0.3.7: Applied Armorer 석영탄(가상의 탄 — 우리가 정한 치수)
    "aa_etched":   (32.0, 20.0, 10.2, 10.0, 9.8, None, None, None, 9.2, "round"),
    "aa_hardcore": (62.0, 45.0, 11.5, 11.0, 10.4, 36.0, 39.0, 7.8, 7.4, "sharp"),
    # 0.7.0: 새 구경 3종
    "10mm":   (32.0, 25.2, 10.8, 10.8, 10.7, None, None, None, 10.17, "blunt"),
    "9x39":   (56.0, 38.7, 11.35, 11.35, 10.07, 30.5, 33.0, 9.9, 9.25, "ogive"),
    "65cm":   (71.8, 48.8, 11.95, 11.95, 11.7, 39.2, 41.9, 7.5, 6.72, "sharp"),
}
GROUP = {**{c: (0.489, 1.15, 21) for c in ("9mm", "45acp", "magnum", "57x28", "46x30")},
         **{c: (0.366, 1.35, 26) for c in ("300blk", "556", "545", "58", "762x39", "308", "68x51")},
         "416": (0.188, 1.6, 26), "338": (0.25, 1.5, 26),   # 0.3.6: .338은 너무 작아서 키움
         "50bmg": (0.196, 2.0, 28),   # 0.3.8(D): 대구경 3종이 비슷해 보여서 .50은 크게 1발
         # 0.3.2: 추가 구경 — 권총 묶음 배율, 긴 것은 32칸에 들어가게 따로 줄임
         **{c: (0.489, 1.15, 21) for c in ("357mag", "762x25", "22wmr")}, "500mag": (0.37, 1.15, 21),
         "4570": (0.366, 1.35, 26), "762x54": (0.33, 1.35, 26), "3006": (0.30, 1.4, 26), "792x57": (0.31, 1.4, 26),
         "aa_etched": (0.489, 1.15, 21), "aa_hardcore": (0.366, 1.35, 26),
         "10mm": (0.489, 1.15, 21), "9x39": (0.366, 1.35, 26), "65cm": (0.366, 1.35, 26)}
STAND_OF = {"9mm": [7, 16, 25], "45acp": [6, 16, 26], "magnum": [6, 16, 26], "57x28": [8, 16, 24], "46x30": [8, 16, 24],
            "50bmg": [10, 22], "416": [10, 22], "338": [7, 16, 25],
            "357mag": [6, 16, 26], "500mag": [6.5, 16, 25.5], "762x25": [7, 16, 25], "22wmr": [8, 16, 24], "4570": [6.5, 16, 25.5], "10mm": [6, 16, 26]}


def real_profile(cid):
    oal, case, rim, b0, b1, sh0, sh1, neck, bul, nose = REAL[cid]
    k, wf, base = GROUP[cid]
    R = lambda d: d / 2 * k * wf
    segs = [(0, 1, R(rim), R(rim), "rim")]
    if sh0 is None:   # 곧은 권총 탄피
        segs.append((1, case * k, R(b0), R(b1), "case"))
    else:
        segs += [(1, sh0 * k, R(b0), R(b1), "case"), (sh0 * k, sh1 * k, R(b1), R(neck), "case"), (sh1 * k, case * k, R(neck), R(neck), "case")]
    # 탄두: 탄피 끝에서 전체 길이까지, 모양별 곡선을 잘게 나눔
    L = (oal - case) * k
    n = max(4, int(L * 2))
    end = {"round": 0.35, "blunt": 0.5, "flat": 0.62, "ogive": 0.12, "sharp": 0.04}[nose]
    p = {"round": 2.0, "blunt": 2.6, "flat": 3.2, "ogive": 1.7, "sharp": 1.3}[nose]
    rb = R(bul)
    for i in range(n):
        x0, x1 = i / n, (i + 1) / n
        f = lambda x: max(end, (1 - x ** p)) ** (0.5 if nose in ("round", "blunt", "flat") else 0.75)
        segs.append((case * k + x0 * L, case * k + x1 * L, rb * f(x0), rb * f(x1), "tip"))
    return segs, STAND_OF.get(cid, [8, 16, 24]), base


CAL_SHAPE = {c: real_profile(c) for c in REAL}
# 12게이지(70mm, 림 22.8mm): 빨간 쉘 + 바닥 황동 — 0.2.5(D)
CAL_SHAPE["12g"] = ([(0, 1, 4.6, 4.6, "rim"), (1, 9, 4.3, 4.3, "case"), (9, 22, 4.2, 4.2, "hull"), (22, 23, 3.9, 3.1, "hull")], [10, 22], 23)
# 40x46mm 유탄(지름 40, 전체 약 100mm → 길이 2.5배): 알루미늄 탄피 + 둥근 탄두
# 0.3.7 Applied Armorer: 클러스터 석영탄 = 산탄 모양(흰 석영 몸통), 플럭스 유탄 = 40mm 모양(보라), 플럭스 배터리 = 원통 전지
CAL_SHAPE["aa_cluster"] = CAL_SHAPE["12g"]
CAL_SHAPE["aa_battery"] = ([(0, 1, 5.6, 5.6, "rim"), (1, 2, 4.8, 4.8, "steel"), (2, 19, 5.6, 5.6, "case"), (19, 20, 4.8, 4.8, "steel"),
                            (20, 22, 2.4, 2.4, "steel")], [16], 24)
CAL_SHAPE["40mm"] = ([(0, 1, 5.0, 5.0, "rim"), (1, 11, 4.9, 4.9, "case"), (11, 17, 4.9, 4.8, "steel")]
                     + [(17 + i, 18 + i, 4.8 * max(0.2, 1 - (i / 7) ** 2) ** 0.5, 4.8 * max(0.2, 1 - ((i + 1) / 7) ** 2) ** 0.5, "steel") for i in range(7)], [16], 26)
CAL_SHAPE["aa_grenade"] = CAL_SHAPE["40mm"]
# 0.5.0(D 12-11): .50 BMG AP = 사보(APDS) 모양 — 탄피 위 플라스틱 사보(꽃잎 줄) + 가는 텅스텐 관통자(끝 1/4만 AP 칠)
def _sabot_50():
    oal, case, rim, b0, b1, sh0, sh1, neck, bul, nose = REAL["50bmg"]
    k, wf, base = GROUP["50bmg"]
    segs = [sg for sg in CAL_SHAPE["50bmg"][0] if sg[4] != "tip"]
    ce, top, rb = case * k, oal * k, bul / 2 * k * wf
    sab = ce + (top - ce) * 0.42
    segs.append((ce, sab, rb * 1.02, rb * 0.9, "sabot"))
    rp, n = rb * 0.4, 8
    L = top - sab
    for i in range(n):
        x0, x1 = i / n, (i + 1) / n
        f = lambda x: 1.0 if x < 0.45 else max(0.05, 1 - ((x - 0.45) / 0.55) ** 1.4) ** 0.8
        segs.append((sab + x0 * L, sab + x1 * L, rp * f(x0), rp * f(x1), "tip"))
    return segs, CAL_SHAPE["50bmg"][1], CAL_SHAPE["50bmg"][2]


SABOT_50 = _sabot_50()
# 몇 발을 어디에 세우나(가운데 x)
STAND = {"pistol": [6.5, 16, 25.5], "rifle": [8, 16, 24], "large": [10.5, 21.5], "shell": [10, 22],
         "grenade": [16], "arrow": [9, 16, 23]}
MAT = {"rim": BRASS, "case": BRASS, "tip": COPPER, "sabot": ((196, 192, 172), (150, 146, 130), (225, 222, 205)), "hull": ((185, 38, 34), (130, 24, 22), (225, 80, 70)),
       "steel": STEEL, "tip_steel": STEEL, "shaft": ((150, 110, 60), (110, 80, 40), (185, 145, 90)),
       "fletch": ((230, 230, 225), (180, 180, 175), (250, 250, 248))}
# 종류 색이 들어가는 재질(탄두 끝 / 산탄 몸통 띠 / 유탄 머리 / 화살 깃)
BAND_MAT = {"pistol": "tip", "rifle": "tip", "large": "tip", "shell": None, "grenade": "steel", "arrow": "fletch"}
TAG_BG, TAG_TXT = (58, 60, 68), (245, 245, 245)
TAG_Y0, TAG_Y1 = 21, 28          # 이름표 줄(포함)

# 이름표 글자(3×5, 직접 만든 글꼴)
FONT = {
    "0": ["###", "#.#", "#.#", "#.#", "###"], "1": [".#.", "##.", ".#.", ".#.", "###"], "2": ["##.", "..#", ".#.", "#..", "###"],
    "3": ["##.", "..#", ".#.", "..#", "##."], "4": ["#.#", "#.#", "###", "..#", "..#"], "5": ["###", "#..", "##.", "..#", "##."],
    "6": [".##", "#..", "###", "#.#", "###"], "7": ["###", "..#", ".#.", ".#.", ".#."], "8": ["###", "#.#", "###", "#.#", "###"],
    "9": ["###", "#.#", "###", "..#", "##."], ".": [".", ".", ".", ".", "#"],
    "A": [".#.", "#.#", "###", "#.#", "#.#"], "B": ["##.", "#.#", "##.", "#.#", "##."], "C": [".##", "#..", "#..", "#..", ".##"],
    "D": ["##.", "#.#", "#.#", "#.#", "##."], "E": ["###", "#..", "##.", "#..", "###"], "F": ["###", "#..", "##.", "#..", "#.."],
    "G": [".##", "#..", "#.#", "#.#", ".##"], "H": ["#.#", "#.#", "###", "#.#", "#.#"], "I": ["###", ".#.", ".#.", ".#.", "###"],
    "K": ["#.#", "#.#", "##.", "#.#", "#.#"], "L": ["#..", "#..", "#..", "#..", "###"], "M": ["#...#", "##.##", "#.#.#", "#...#", "#...#"],
    "N": ["##.", "#.#", "#.#", "#.#", "#.#"], "O": [".#.", "#.#", "#.#", "#.#", ".#."], "P": ["##.", "#.#", "##.", "#..", "#.."],
    "R": ["##.", "#.#", "##.", "#.#", "#.#"], "S": [".##", "#..", ".#.", "..#", "##."], "T": ["###", ".#.", ".#.", ".#.", ".#."],
    "U": ["#.#", "#.#", "#.#", "#.#", "###"], "V": ["#.#", "#.#", "#.#", "#.#", ".#."], "W": ["#...#", "#...#", "#.#.#", "##.##", "#...#"],
    "X": ["#.#", "#.#", ".#.", "#.#", "#.#"], "Y": ["#.#", "#.#", ".#.", ".#.", ".#."], "+": ["...", ".#.", "###", ".#.", "..."], "-": ["..", "..", "##", "..", ".."], " ": [".", ".", ".", ".", "."],
}
CAL_TAG = {"9mm": "9MM", "45acp": ".45", "magnum": ".50AE", "300blk": ".300", "57x28": "5.7", "46x30": "4.6", "556": "5.56",
           "545": "5.45", "58": "5.8", "762x39": "7.62", "308": ".308", "68x51": "6.8", "338": ".338", "50bmg": ".50",
           "416": ".416", "12g": "12G", "40mm": "40MM", "arrow": "ARW",
           "357mag": ".357", "500mag": ".500", "762x25": "7.62T", "22wmr": ".22", "3006": "30-06", "4570": "45-70",
           "762x54": "7.62R", "792x57": "8MM",   # 0.5.0(D 12-12): TaCZ 기본 이름 "8mm 마우저"로 통일
           "aa_etched": "ETCH", "aa_hardcore": "HCORE", "aa_cluster": "CLUST", "aa_grenade": "FLUIX", "aa_battery": "BATT",
           "10mm": "10MM", "9x39": "9X39", "65cm": "6.5CM"}
CAL_SHORT = {"9mm": "9", "40mm": "40", "magnum": "AE", "12g": "12", "762x25": "TT", "3006": "3006", "4570": "4570", "762x54": "54R", "357mag": "357", "500mag": "500", "10mm": "10", "9x39": "939", "65cm": "6.5"}   # 이름표가 넘칠 때 줄인 구경
KIND_TAG = {"hp": "HP", "ap": "AP", "api": "API", "incendiary": "INC", "frag": "FRAG", "snake": "SNAKE", "slug": "SLUG", "flechette": "FLEC",
            "tear_gas": "GAS", "smoke": "SMK", "he": "HE", "explosive": "EXP", "multi": "MP", "plusp": "+P", "duplex": "DPX", "smart": "SMART", "decoy": "DCY",
            "match": "MATCH", "hardcast": "HC", "light": "LT", "penetrator": "PEN", "du": "DU", "stacking": "STK", "swift": "SWF",
            "flare": "ILLUM", "airburst": "AB", "overload": "OVR",
            "bleed": "BLD", "venom": "VEN", "vuln": "VUL", "slow": "SLW", "shock": "SHK", "execute": "EXE", "base": ""}


# ── 종류 데이터(0.2.0): 사격 수치 = TaCZ 부착물 수치 형식. 숫자는 전부 임시(5단계 밸런스에서 정함) ──
# 0.4.0(D 12-11): MPE 안 씀 — 꼭 필요한 모드는 TaCZ 하나. 2페이지 효과(출혈 중첩·맹독·취약·둔화·전격·처형)는 0.5에서 자체 효과로 바꿈.
#   0.4에서는 바닐라 효과로 임시(출혈·맹독 = 시듦, 둔화 = 느림, 전격 = 아주 센 느림 짧게), 취약·처형·누적·기동·조명·공중폭발의 진짜 동작은 0.5
#   0.6.0: 예광 없앰(D 12-13) → 이중탄·스마트탄
LARGE = ("338", "50bmg", "416")
KIND_DATA = {
    "hp":         {"modifiers": {"damage": {"multiplier": 1.1}, "armor_ignore": {"multiplier": 0.5}, "pierce": {"function": "y = 1"}, "knockback": {"addend": 0.25}}},
    "ap":         {"modifiers": {"damage": {"multiplier": 1.08}, "armor_ignore": {"addend": 0.3}, "pierce": {"addend": 1}},
                   "caliber_modifiers": {c: {"pierce": {"addend": 2}} for c in LARGE}, "pierce_falloff": 0.7},
    "api":        {"modifiers": {"damage": {"multiplier": 1.04}, "armor_ignore": {"addend": 0.22}, "pierce": {"addend": 1}, "ignite": {"entity": True, "block": False}},
                   "caliber_modifiers": {c: {"pierce": {"addend": 2}} for c in LARGE}, "pierce_falloff": 0.7, "fire_seconds": 4},
    "incendiary": {"modifiers": {"damage": {"multiplier": 0.9}, "ignite": {"entity": True, "block": False}}, "fire_seconds": 6,
                   # 0.7.2(설계방 12-23): 40mm만 직격 ×1.0 + 불장판(진짜 불 블록 아님, AreaZones "fire"). 초당 per_second + 최대 체력 × max_health, 상한 cap
                   "caliber_modifiers": {"40mm": {"damage": {"multiplier": 1.0}}},
                   "caliber_area": {"40mm": {"type": "burst", "radius": 4, "fire_zone": {"seconds": 8, "per_second": 2, "max_health": 0.01, "cap": 20}}, "aa_grenade": {"type": "burst", "radius": 4}}},
    # 0.4.0(D 12-11): 분열 역할 = 피해 → 파편 피해 0.35 → 0.5, 줄 6 → 7
    "frag":       {"modifiers": {"damage": {"multiplier": 0.9}, "pierce": {"function": "y = 1"}},
                   "fragment": {"count": 7, "range": 4.0, "cone": 35, "damage": 0.5}},
    "plusp":      {"modifiers": {"damage": {"multiplier": 1.25}, "ammo_speed": {"multiplier": 1.1}}, "shot_noise": "explode"},
    "match":      {"modifiers": {"head_shot": {"multiplier": 1.5}, "armor_ignore": {"addend": 0.15}, "inaccuracy": {"multiplier": 0.6},
                                 "aim_inaccuracy": {"multiplier": 0.5}, "ammo_speed": {"multiplier": 1.1}}},
    # 하드캐스트: 크게 밀쳐냄 + 관통 조금(보스 밀기·1초 제한은 0.5)
    # 0.4.1(D 12-12): 철골램 등 넉백 저항 있는 몹도 밀림(push), 보스는 반만·1초에 한 번
    "hardcast":   {"modifiers": {"damage": {"multiplier": 1.05}, "knockback": {"addend": 1.5}, "pierce": {"addend": 1}},
                   "push": {"strength": 0.9, "boss_scale": 0.5, "boss_cooldown": 1.0}},
    "light":      {"modifiers": {"damage": {"multiplier": 0.9}, "recoil": {"pitch": {"multiplier": 0.5}, "yaw": {"multiplier": 0.5}}}},
    "penetrator": {"modifiers": {"damage": {"multiplier": 0.85}, "pierce": {"addend": 3}}, "pierce_falloff": 1.0},
    # 0.7.6(D 12-25): 열화우라늄 = 초고관통·낮은 피해. 방어구를 거의 무시하고 줄 선 약한 몹 5마리쯤을 피해 안 줄고 뚫음(.308 관통 2 + 3)
    "du":         {"modifiers": {"damage": {"multiplier": 0.7}, "armor_ignore": {"addend": 0.45}, "pierce": {"addend": 3}}, "pierce_falloff": 1.0},
    "stacking":   {"modifiers": {"damage": {"multiplier": 0.95}}, "stack": {"per_hit": 0.1, "max": 0.5, "reset_seconds": 1}},
    "swift":      {"modifiers": {}, "kill_speed": {"seconds": 2, "amplifier": 1}},
    # 0.6.0(D 12-13): 이중탄 = 한 발에 탄두 2개, 살짝 퍼짐. TaCZ는 한 번 쏠 때 전체 피해를 탄두 수로 나눔 → ×1.2 = 탄두 하나 ×0.6(임시)
    "duplex":     {"modifiers": {"damage": {"multiplier": 1.2}, "inaccuracy": {"addend": 0.8}, "aim_inaccuracy": {"addend": 0.6}}, "bullet_amount": 2},
    # 0.6.0(D 12-13): 스마트탄 = 날아가며 앞쪽 원뿔 안 가장 가까운 몹 머리 쪽으로 조금씩 휨(BulletMixin). 피해·헤드샷 조금 낮춤(매치 자리 지키기, 임시)
    "smart":      {"modifiers": {"damage": {"multiplier": 0.9}, "head_shot": {"multiplier": 0.85}},
                   "homing": {"cone": 10, "turn": 3.0, "range": 64}},
    "snake":      {"modifiers": {"damage": {"multiplier": 1.2}, "inaccuracy": {"multiplier": 3.0}, "aim_inaccuracy": {"multiplier": 6.0}}, "bullet_amount": 6},
    "slug":       {"modifiers": {"damage": {"multiplier": 1.15}, "inaccuracy": {"multiplier": 0.3}, "aim_inaccuracy": {"multiplier": 0.2}}, "bullet_amount": 1},
    "flechette":  {"modifiers": {"damage": {"multiplier": 0.8}, "armor_ignore": {"addend": 0.3}, "pierce": {"addend": 1}}},
    # 0.5.2(D 12-12): 기본 유탄도 폭발이 같아서 고폭이 의미 없었음 → 폭발 피해 ×1.5 · 반경 ×1.2
    "he":         {"modifiers": {"damage": {"multiplier": 1.3}, "explosion": {"explode": True, "damage": {"multiplier": 1.5}, "radius": {"multiplier": 1.2}}}},
    # 다목적(Raufoss식): 뚫고 + 불 + 작은 폭발
    "multi":      {"modifiers": {"damage": {"multiplier": 1.1}, "armor_ignore": {"addend": 0.3}, "pierce": {"addend": 1}, "ignite": {"entity": True, "block": False},
                                 "explosion": {"explode": True, "radius": {"function": "y = 2"}, "damage": {"function": "y = 15"}}},
                   "fire_seconds": 4, "pierce_falloff": 0.7},
    # 폭발(.500·12게이지 FRAG-12·AE 클러스터): 맞은 곳 작은 폭발, 산탄은 한 발
    # 0.4.1(D 12-12): 산탄(12게이지·AE 클러스터)은 직격 약하게(×0.15) · 폭발 35
    "explosive":  {"modifiers": {"damage": {"multiplier": 1.0}, "explosion": {"explode": True, "radius": {"function": "y = 2"}, "damage": {"function": "y = 12"}}},
                   "caliber_modifiers": {c: {"damage": {"multiplier": 0.15},
                                             "explosion": {"explode": True, "radius": {"function": "y = 2"}, "damage": {"function": "y = 35"}}}
                                         for c in ("12g", "aa_cluster")},
                   "bullet_amount": 1},
    "tear_gas":   {"modifiers": {"damage": {"function": "y = 1"}, "explosion": {"explode": False}},
                   "effects": [{"id": "minecraft:slowness", "seconds": 3, "amplifier": 1}, {"id": "minecraft:blindness", "seconds": 3}, {"id": "minecraft:weakness", "seconds": 3}],
                   "area": {"type": "cloud", "radius": 4.5, "seconds": 12, "players": True}},
    "smoke":      {"modifiers": {"damage": {"function": "y = 1"}, "explosion": {"explode": False}},
                   "effects": [{"id": "minecraft:blindness", "seconds": 2}],
                   "area": {"type": "smoke", "radius": 6, "seconds": 20}},
    "decoy":      {"modifiers": {"damage": {"function": "y = 1"}, "explosion": {"explode": False}},
                   "area": {"type": "lure", "radius": 1, "seconds": 30, "lure_radius": 48}},
    # 조명: 0.4는 떨어진 곳 둘레 몹 발광(하늘에 뜨는 빛은 0.5)
    # 0.5.5(D 12-12): 최루·연막·유인·조명 직격 = 1 고정 · 0.5.1: 발광 뺌 · 하늘로 쏘면 꼭대기에서 터짐(air_fuse) · 빛 = 터진 곳 아래 땅을 반경 15칸, 5칸 간격으로 밝힘
    "flare":      {"modifiers": {"damage": {"function": "y = 1"}, "explosion": {"explode": False}},
                   "area": {"type": "burst", "radius": 4, "seconds": 30},
                   "air_fuse": {"arm_ticks": 3, "max_ticks": 40, "max_dist": 15},   # 0.5.5(D 12-12): 머리 위로 쏘면 15칸쯤에서 터짐
                   "flare": {"radius": 15, "spacing": 5, "lift": 3, "seconds": 30}},
    # 공중폭발: 폭발 = 기본 유탄과 같음(0.7.2, 전에는 ×0.8)
    # 0.4.1: 근접 신관 — 쏜 곳에서 arm칸 넘게 날아간 뒤 몹이 radius칸 안에 들어오면 공중에서 터짐
    "airburst":   {"modifiers": {"damage": {"multiplier": 0.9}, "explosion": {"explode": True, "radius": {"multiplier": 1.2}, "damage": {"multiplier": 1.0}}},
                   "fuse": {"radius": 3, "arm": 4}},   # 0.5.5(D): 감지 3칸
    "overload":   {"modifiers": {"damage": {"multiplier": 1.6}, "armor_ignore": {"addend": 0.2}, "pierce": {"addend": 2}, "ammo_speed": {"multiplier": 1.3},
                                 "recoil": {"pitch": {"multiplier": 2.0}, "yaw": {"multiplier": 2.0}}}, "shot_noise": "explode", "pierce_falloff": 0.85},
    # 0.5.0: 자체 효과. dot.per_tick = 효과가 한 번 돌 때 단계마다 피해(총알 피해와 상관없는 고정값)
    # 0.5.1(D 12-12): 출혈 = 약한 지속 피해(0.5초마다)가 맞을 때마다 쌓이다가 burst_at 단계가 되면 팍 터짐(burst_damage 한 번, 출혈 지움)
    #   맹독과 겹치지 않게: 맹독 = 길고 꾸준한 피해 / 출혈 = 계속 맞혀서 터뜨리는 피해
    # 0.7.2(설계방 12-23): 터짐·맹독 = 고정 피해 + 맞은 몹 최대 체력의 일부(burst_max_health·max_health), 상한 burst_cap·cap. 보스는 % 몫 × boss_effect_scale
    "bleed":      {"modifiers": {"damage": {"multiplier": 0.9}}, "property": True,
                   "effects": [{"id": "roundshift:bleed", "seconds": 8}],
                   "dot": {"per_tick": 0.4, "max_level": 5, "burst_at": 5, "burst_damage": 10, "burst_max_health": 0.03, "burst_cap": 70, "burst_radius": 2.5, "burst_splash": 0.3}},
    "venom":      {"modifiers": {"damage": {"multiplier": 0.9}}, "property": True,
                   "effects": [{"id": "roundshift:venom", "seconds": 8}], "dot": {"per_tick": 1.5, "max_health": 0.015, "cap": 30}},
    "vuln":       {"modifiers": {"damage": {"multiplier": 0.9}}, "property": True, "vulnerable": {"bonus": 0.3, "seconds": 20}},
    "slow":       {"modifiers": {"damage": {"multiplier": 0.9}}, "property": True,
                   "effects": [{"id": "roundshift:slowed", "seconds": 8}],
                   # 0.5.2(D 12-12): 둔화 유탄은 피해 낮게(그래도 유탄이니 직격 5 · 폭발 5 · 반경 3)
                   "caliber_modifiers": {c: {"damage": {"multiplier": 0.5}, "explosion": {"explode": True, "damage": {"function": "y = 5"}, "radius": {"function": "y = 3"}}}
                                         for c in ("40mm", "aa_grenade")},
                   "caliber_area": {"40mm": {"type": "burst", "radius": 4}, "aa_grenade": {"type": "burst", "radius": 4}}},
    # 0.5.0: 전격 = 맞은 몹 묶음 + 번개가 targets-1마리로 튐(튄 몹은 damage만큼 작은 피해 + 묶임)
    "shock":      {"modifiers": {"damage": {"multiplier": 0.8}}, "property": True,
                   "chain": {"targets": 5, "range": 6, "damage": 1.0, "bind_seconds": 7, "immune_seconds": 3, "miniboss_seconds": 2}},
    "execute":    {"modifiers": {"damage": {"multiplier": 0.95}}, "property": True, "execute": {"below": 0.25, "bonus": 1.5}},
}

UI_LANG = {
    "key.categories.roundshift": ("Roundshift", "Roundshift"),
    "key.roundshift.wheel_hold": ("Ammo wheel (hold)", "탄 휠 열기 (꾹 누르기)"),
    "key.roundshift.wheel_press": ("Ammo wheel (press)", "탄 휠 열기 (바로 누르기)"),
    "message.roundshift.other_ammo_press": ("Out of selected ammo: %s · Press [%s] to pick %s", "고른 탄 없음: %s · [%s] 키를 눌러 %s 고르기"),
    "message.roundshift.use_magazine": ("This gun's ammo comes from its magazine · Hold [%s] to pick a magazine", "이 총은 탄창으로 탄을 바꿔요 · [%s] 키를 꾹 눌러 탄창 고르기"),
    "screen.roundshift.press_again": ("%s / click", "%s 다시 누르기/클릭"),
    "message.roundshift.other_ammo": ("Out of selected ammo: %s · Hold [%s] to pick %s", "고른 탄 없음: %s · [%s] 키를 꾹 눌러 %s 고르기"),
    "screen.roundshift.wheel": ("Ammo", "탄 선택"),
    "screen.roundshift.property": ("Special", "특수"),
    "screen.roundshift.property_page": ("Special rounds", "특수탄"),
    "screen.roundshift.pick_property": ("Click to pick a special round", "클릭해서 특수탄 고르기"),
    "screen.roundshift.in_use": ("In use", "사용 중"),
    "screen.roundshift.release": ("Release %s / click", "%s 떼기/클릭"),
    "screen.roundshift.click_more": ("Click: change special", "클릭: 특수 바꾸기"),
    "screen.roundshift.damage": ("Damage", "피해"),
    "screen.roundshift.armor": ("Armor pierce", "방어 무시"),
    "screen.roundshift.pierce": ("Pierce", "관통"),
    "screen.roundshift.head": ("Headshot", "헤드샷"),
    "screen.roundshift.blast": ("Blast / radius", "폭발 / 범위"),
    # 0.3.1 JEI: 변형탄 → 쓸 수 있는 총
    "jei.roundshift.variant_guns": ("Guns for this round", "이 탄을 쓰는 총"),
    "jei.roundshift.guns_count": ("%s guns", "총 %s정"),
    "jei.roundshift.page": ("Page %s/%s", "%s/%s쪽"),
    # 0.3.0 분열탄 파편 피해(damage_type roundshift:fragment)
    "death.attack.roundshift.fragment": ("%1$s was shredded by fragments", "%1$s이(가) 파편에 맞아 죽었습니다"),
    "death.attack.roundshift.fragment.player": ("%1$s was shredded by fragments from %2$s", "%1$s이(가) %2$s의 파편에 맞아 죽었습니다"),
    # 0.5.0 자체 효과
    "effect.roundshift.bleed": ("Bleeding", "출혈"),
    "effect.roundshift.venom": ("Venom", "맹독"),
    "effect.roundshift.vulnerable": ("Vulnerable", "취약"),
    "effect.roundshift.slowed": ("Slowed", "둔화"),
    "effect.roundshift.shocked": ("Shocked", "감전"),
    "death.attack.roundshift.bleed": ("%1$s bled out", "%1$s이(가) 피를 흘리다 죽었습니다"),
    "death.attack.roundshift.bleed.player": ("%1$s bled out from %2$s's round", "%1$s이(가) %2$s의 탄에 피를 흘리다 죽었습니다"),
    "death.attack.roundshift.venom": ("%1$s succumbed to venom", "%1$s이(가) 맹독으로 죽었습니다"),
    "death.attack.roundshift.venom.player": ("%1$s succumbed to %2$s's venom", "%1$s이(가) %2$s의 맹독으로 죽었습니다"),
    "death.attack.roundshift.fire_zone": ("%1$s was burned to ashes", "%1$s이(가) 불바다에서 타 죽었습니다"),
    "death.attack.roundshift.fire_zone.player": ("%1$s was burned to ashes by %2$s", "%1$s이(가) %2$s이(가) 낸 불바다에서 타 죽었습니다"),
    "death.attack.roundshift.execute": ("%1$s was executed", "%1$s이(가) 처형당했습니다"),
    "death.attack.roundshift.execute.player": ("%1$s was executed by %2$s", "%1$s이(가) %2$s에게 처형당했습니다"),
    "death.attack.roundshift.shock": ("%1$s was electrocuted", "%1$s이(가) 감전되어 죽었습니다"),
    "death.attack.roundshift.shock.player": ("%1$s was electrocuted by %2$s", "%1$s이(가) %2$s에게 감전되어 죽었습니다"),
}


def text_width(t):
    return sum(len(FONT[c][0]) + 1 for c in t) - 1


def draw_text(img, t, x, y, col):
    for c in t:
        g = FONT[c]
        for gy, row in enumerate(g):
            for gx, ch in enumerate(row):
                if ch == "#":
                    img.putpixel((x + gx, y + gy), (*col, 255))
        x += len(g[0]) + 1


def icon(sil, band_key, cal_id, kind_id):
    N = 32
    img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    filled = set()
    bcol = BAND[band_key]
    shape = CAL_SHAPE.get(cal_id, (PROFILE[sil], STAND[sil]))
    prof, stand = shape[0], shape[1]
    base_y = shape[2] if len(shape) > 2 else 26   # 권총탄은 이름표 위에 서 있게
    for cx in stand:
        for y in range(N):
            h = base_y - y + 0.5
            for s0, s1, r0, r1, mat in prof:
                if s0 <= h < s1:
                    r = r0 + (r1 - r0) * (h - s0) / max(1e-6, s1 - s0)
                    for x in range(N):
                        t = (x + 0.5 - cx)
                        if abs(t) <= r:
                            base, dark, light = MAT[mat]
                            if mat in ("case", "rim") and cal_id in CASE_COLOR:
                                base, dark, light = CASE_COLOR[cal_id]
                            if mat in ("case", "rim") and cal_id in TWO_TONE and h < TWO_TONE[cal_id][0]:
                                base, dark, light = TWO_TONE[cal_id][1]
                            if mat == BAND_MAT[sil] or (sil == "shell" and 14 <= h < 18):
                                base = bcol; dark = shade(bcol, 0.72); light = shade(bcol, 1.25)
                                if band_key == "ap":
                                    light = (85, 85, 92)
                            if sil == "shell" and h // 1 in (13, 18) and mat == "hull":
                                base = dark = light = (60, 14, 12)   # 띠 위아래 어두운 줄(빨간 쉘에서도 띠가 보이게)
                            if sil == "shell" and band_key == "inc" and 14 <= h < 18:
                                base, dark, light = (255, 150, 40), (200, 100, 20), (255, 200, 110)   # 빨간 쉘 위 소이 띠는 주황
                            k = t / max(r, 0.5)
                            c = light if k < -0.3 else (dark if k > 0.45 else base)
                            if mat == "rim":
                                c = dark
                            img.putpixel((x, y), (*c, 255)); filled.add((x, y))
                    break
    out = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    for (x, y) in filled:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, ny = x + dx, y + dy
            if 0 <= nx < N and 0 <= ny < N and (nx, ny) not in filled:
                out.putpixel((nx, ny), (*OUT, 255))
    out.alpha_composite(img)
    # 이름표: 어두운 판 + 흰 글자 + 맨 아래 2줄 = 종류 색
    label = (CAL_TAG[cal_id] + " " + KIND_TAG[kind_id]).strip()
    if text_width(label) > N - 2 and cal_id in CAL_SHORT:
        label = CAL_SHORT[cal_id] + " " + KIND_TAG[kind_id]
    if text_width(label) > N - 2:
        label = KIND_TAG[kind_id]
    for y in range(TAG_Y0, TAG_Y1 + 1):
        for x in range(0, N):
            c = bcol if y >= TAG_Y1 - 1 else TAG_BG
            if band_key == "ap" and y >= TAG_Y1 - 1:
                c = (18, 18, 20)
            out.putpixel((x, y), (*c, 255))
    for x in range(N):
        out.putpixel((x, TAG_Y0 - 1), (*OUT, 255))
        out.putpixel((x, TAG_Y1 + 1), (*OUT, 255)) if TAG_Y1 + 1 < N else None
    draw_text(out, label, (N - text_width(label)) // 2, TAG_Y0 + 1, TAG_TXT)
    return out


# ── 0.2.13(D 12-05): 256×256 고화질 그림 ──
# 위 icon()과 같은 모양·색 규칙(32칸 좌표 그대로)을 매끈하게 다시 그림: 512로 그려서 256으로 줄임(계단 없음),
# 탄은 둥근 명암(왼쪽 밝게 → 오른쪽 어둡게 + 하이라이트 줄), 테두리, 이름표 글자는 DejaVu Sans Condensed Bold.
HD_N = 256
HD_SS = 2
HD_FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSansCondensed-Bold.ttf"


def icon_hd(sil, band_key, cal_id, kind_id, N=HD_N):
    import numpy as np
    from PIL import ImageDraw, ImageFont
    from scipy import ndimage
    R = N * HD_SS
    S = R / 32.0                       # 32칸 1칸 = S픽셀
    rgb = np.zeros((R, R, 3), np.float32)
    mask = np.zeros((R, R), bool)
    bcol = BAND[band_key]
    shape = CAL_SHAPE.get(cal_id, (PROFILE[sil], STAND[sil]))
    prof, stand = shape[0], shape[1]
    base_y = shape[2] if len(shape) > 2 else 26
    xc = (np.arange(R) + 0.5) / S
    def smooth(a, b, x):
        t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)
    for cx in stand:
        t = xc - cx
        for Y in range(R):
            h = base_y + 1 - (Y + 0.5) / S
            for s0, s1, r0, r1, mat in prof:
                if not (s0 <= h < s1):
                    continue
                r = r0 + (r1 - r0) * (h - s0) / max(1e-6, s1 - s0)
                inside = np.abs(t) <= r
                if not inside.any():
                    break
                base, dark, light = MAT[mat]
                if mat in ("case", "rim") and cal_id in CASE_COLOR:
                    base, dark, light = CASE_COLOR[cal_id]
                if mat in ("case", "rim") and cal_id in TWO_TONE and h < TWO_TONE[cal_id][0]:
                    base, dark, light = TWO_TONE[cal_id][1]
                if band_key != "base" and (mat == BAND_MAT[sil] or (sil == "shell" and 14 <= h < 18)):
                    base = bcol; dark = shade(bcol, 0.72); light = shade(bcol, 1.25)
                    if band_key == "ap":
                        light = (85, 85, 92)
                if band_key != "base" and sil == "shell" and mat == "hull" and (13 <= h < 13.7 or 18 <= h < 18.7):
                    base = dark = light = (60, 14, 12)
                if sil == "shell" and band_key == "inc" and 14 <= h < 18:
                    base, dark, light = (255, 150, 40), (200, 100, 20), (255, 200, 110)
                if mat == "rim":
                    base = light = dark
                k = t / max(r, 0.3)
                B, D, L = (np.array(c, np.float32) for c in (base, dark, light))
                col = B + (L - B)[None, :] * smooth(0.0, 0.75, -k)[:, None] + (D - B)[None, :] * smooth(0.15, 1.0, k)[:, None]
                hl = np.exp(-((k + 0.42) / 0.12) ** 2)[:, None] * 0.35          # 하이라이트 줄
                col = col + (255 - col) * hl
                rgb[Y, inside] = col[inside]
                mask[Y, inside] = True
                break
    # 테두리(바깥으로 약 0.9칸)
    rad = max(1, int(round(S * 0.9)))
    yy, xx = np.ogrid[-rad:rad + 1, -rad:rad + 1]
    ring = ndimage.binary_dilation(mask, structure=(xx * xx + yy * yy) <= rad * rad) & ~mask
    img = np.zeros((R, R, 4), np.uint8)
    img[ring, :3] = OUT; img[ring, 3] = 255
    img[mask, :3] = np.clip(rgb[mask], 0, 255).astype(np.uint8); img[mask, 3] = 255
    out = Image.fromarray(img, "RGBA")
    d = ImageDraw.Draw(out)
    # 이름표: 테두리 줄 → 어두운 판 → 맨 아래 2칸 종류 색
    y0, y1 = TAG_Y0 * S, (TAG_Y1 + 1) * S
    d.rectangle([0, (TAG_Y0 - 1) * S, R - 1, y1 + S - 1], fill=(*OUT, 255))
    d.rectangle([0, y0, R - 1, y1 - 1], fill=(*TAG_BG, 255))
    bc = (18, 18, 20) if band_key == "ap" else bcol
    d.rectangle([0, (TAG_Y1 - 1) * S, R - 1, y1 - 1], fill=(*bc, 255))
    d.rectangle([0, y0, R - 1, y0 + S * 0.45], fill=(78, 80, 90, 255))          # 판 위쪽 밝은 선
    # 글자: 구경 + 종류, 판(위 6칸)에 맞게. 넘치면 줄인 구경 → 종류만
    label = (CAL_TAG[cal_id] + " " + KIND_TAG[kind_id]).strip()
    box_w, box_h = R - 2 * S, (TAG_Y1 - 1 - TAG_Y0) * S
    def fit(txt):
        for px in range(int(box_h * 1.05), 4, -1):
            f = ImageFont.truetype(HD_FONT, px)
            bb = d.textbbox((0, 0), txt, font=f)
            if bb[2] - bb[0] <= box_w and bb[3] - bb[1] <= box_h * 0.86:
                return f, bb
        return None, None
    f, bb = fit(label)
    if f is None or (bb[3] - bb[1]) < box_h * 0.62:
        for alt in [a for a in ((CAL_SHORT.get(cal_id, CAL_TAG[cal_id]) + " " + KIND_TAG[kind_id]).strip(), KIND_TAG[kind_id]) if a]:
            f2, bb2 = fit(alt)
            if f2 is not None and (bb2[3] - bb2[1]) > (0 if f is None else bb[3] - bb[1]):
                label, f, bb = alt, f2, bb2
                if (bb[3] - bb[1]) >= box_h * 0.62:
                    break
    tw, th = bb[2] - bb[0], bb[3] - bb[1]
    tx = (R - tw) / 2 - bb[0]
    ty = y0 + (box_h - th) / 2 - bb[1]
    d.text((tx + S * 0.25, ty + S * 0.25), label, font=f, fill=(15, 15, 18, 255))
    d.text((tx, ty), label, font=f, fill=(*TAG_TXT, 255))
    return out.resize((N, N), Image.LANCZOS)


# ── 0.3.3(D 12-09): 256 사실풍 — 32칸 그림과 같은 모양·색 규칙, 얇은 윤곽선·금속 반사·추출 홈·탄두 끝만 종류 색 ──
def icon_real(sil, band_key, cal_id, kind_id, N=HD_N):
    import numpy as np
    from PIL import ImageDraw, ImageFont
    from scipy import ndimage
    R = N * HD_SS
    S = R / 32.0                       # 32칸 1칸 = S픽셀
    rgb = np.zeros((R, R, 3), np.float32)
    mask = np.zeros((R, R), bool)
    bcol = BAND[band_key]
    shape = CAL_SHAPE.get(cal_id, (PROFILE[sil], STAND[sil]))
    prof, stand = shape[0], shape[1]
    base_y = shape[2] if len(shape) > 2 else 26
    wide = 1.0 if sil in ("shell", "grenade") else PX_WIDE
    tip0, tip1 = _tip_start(prof), _tip_end(prof)
    xc = (np.arange(R) + 0.5) / S
    def smooth(a, b, x):
        t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)
    for cx in stand:
        t = xc - cx
        for Y in range(R):
            h = base_y + 1 - (Y + 0.5) / S
            for s0, s1, r0, r1, mat in prof:
                if not (s0 <= h < s1):
                    continue
                r = (r0 + (r1 - r0) * (h - s0) / max(1e-6, s1 - s0)) * wide
                inside = np.abs(t) <= r
                if not inside.any():
                    break
                base, dark, light = MAT[mat]
                if mat in ("case", "rim") and cal_id in CASE_COLOR:
                    base, dark, light = CASE_COLOR[cal_id]
                if mat in ("case", "rim") and cal_id in TWO_TONE and h < TWO_TONE[cal_id][0]:
                    base, dark, light = TWO_TONE[cal_id][1]
                tipzone = mat == BAND_MAT[sil] and (sil == "grenade" or h >= tip0 + (tip1 - tip0) * 0.5)
                if band_key != "base" and (tipzone or (sil == "shell" and 14 <= h < 18)):
                    base = bcol; dark = shade(bcol, 0.72); light = shade(bcol, 1.25)
                    if band_key == "ap":
                        light = (85, 85, 92)
                if band_key != "base" and sil == "shell" and mat == "hull" and (13 <= h < 13.7 or 18 <= h < 18.7):
                    base = dark = light = (60, 14, 12)
                if sil == "shell" and band_key == "inc" and 14 <= h < 18:
                    base, dark, light = (255, 150, 40), (200, 100, 20), (255, 200, 110)
                if mat == "rim":
                    base = light = dark
                k = t / max(r, 0.3)
                B, D, L = (np.array(c, np.float32) for c in (base, dark, light))
                col = B + (L - B)[None, :] * smooth(0.0, 0.75, -k)[:, None] + (D - B)[None, :] * smooth(0.15, 1.0, k)[:, None]
                metal = mat in ("case", "rim", "tip", "steel", "tip_steel")
                hl = np.exp(-((k + 0.45) / 0.07) ** 2)[:, None] * (0.6 if metal else 0.25)       # 가는 반사 줄
                soft = np.exp(-((k + 0.2) / 0.3) ** 2)[:, None] * (0.12 if metal else 0.05)     # 넓은 은은한 반사
                rimlt = smooth(0.78, 0.98, k)[:, None] * (0.18 if metal else 0.06)              # 오른쪽 가장자리 반사광
                col = col * (1 - 0.25 * smooth(0.55, 1.0, k))[:, None]                          # 오른쪽으로 더 어둡게
                col = col + (255 - col) * (hl + soft) + (np.array(light, np.float32) - col) * rimlt
                if mat == "case" and sil in ("rifle", "pistol", "large") and 1.0 <= h < 1.55:
                    col = col * 0.55                                                           # 추출 홈
                if mat == "case" and h < s1 and s1 - h < 0.35 and s1 >= tip0 - 0.01 and tip0 > 0:
                    col = col * 0.8                                                            # 탄피 입구(크림프) 줄
                rgb[Y, inside] = col[inside]
                mask[Y, inside] = True
                break
    # 테두리(0.3.3: 얇게 — 두꺼운 검은 선이 애니풍으로 보였음)
    rad = max(1, int(round(S * 0.3)))
    yy, xx = np.ogrid[-rad:rad + 1, -rad:rad + 1]
    ring = ndimage.binary_dilation(mask, structure=(xx * xx + yy * yy) <= rad * rad) & ~mask
    img = np.zeros((R, R, 4), np.uint8)
    img[ring, :3] = (28, 24, 22); img[ring, 3] = 235
    img[mask, :3] = np.clip(rgb[mask], 0, 255).astype(np.uint8); img[mask, 3] = 255
    out = Image.fromarray(img, "RGBA")
    d = ImageDraw.Draw(out)
    # 이름표: 테두리 줄 → 어두운 판 → 맨 아래 2칸 종류 색
    y0, y1 = TAG_Y0 * S, (TAG_Y1 + 1) * S
    d.rectangle([0, (TAG_Y0 - 1) * S, R - 1, y1 + S - 1], fill=(*OUT, 255))
    d.rectangle([0, y0, R - 1, y1 - 1], fill=(*TAG_BG, 255))
    bc = (18, 18, 20) if band_key == "ap" else bcol
    d.rectangle([0, (TAG_Y1 - 1) * S, R - 1, y1 - 1], fill=(*bc, 255))
    d.rectangle([0, y0, R - 1, y0 + S * 0.45], fill=(78, 80, 90, 255))          # 판 위쪽 밝은 선
    # 글자: 구경 + 종류, 판(위 6칸)에 맞게. 넘치면 줄인 구경 → 종류만
    label = (CAL_TAG[cal_id] + " " + KIND_TAG[kind_id]).strip()
    box_w, box_h = R - 2 * S, (TAG_Y1 - 1 - TAG_Y0) * S
    def fit(txt):
        for px in range(int(box_h * 1.05), 4, -1):
            f = ImageFont.truetype(HD_FONT, px)
            bb = d.textbbox((0, 0), txt, font=f)
            if bb[2] - bb[0] <= box_w and bb[3] - bb[1] <= box_h * 0.86:
                return f, bb
        return None, None
    f, bb = fit(label)
    if f is None or (bb[3] - bb[1]) < box_h * 0.62:
        for alt in [a for a in ((CAL_SHORT.get(cal_id, CAL_TAG[cal_id]) + " " + KIND_TAG[kind_id]).strip(), KIND_TAG[kind_id]) if a]:
            f2, bb2 = fit(alt)
            if f2 is not None and (bb2[3] - bb2[1]) > (0 if f is None else bb[3] - bb[1]):
                label, f, bb = alt, f2, bb2
                if (bb[3] - bb[1]) >= box_h * 0.62:
                    break
    tw, th = bb[2] - bb[0], bb[3] - bb[1]
    tx = (R - tw) / 2 - bb[0]
    ty = y0 + (box_h - th) / 2 - bb[1]
    d.text((tx + S * 0.25, ty + S * 0.25), label, font=f, fill=(15, 15, 18, 255))
    d.text((tx, ty), label, font=f, fill=(*TAG_TXT, 255))
    return out.resize((N, N), Image.LANCZOS)


# ── 0.3.0(D 12-09): 탄약 작업대 제작법 ──
# 변형탄 = 그 구경 TaCZ 기본 탄 제작법(구리 탄피 + 화약 + …)을 그대로 쓰고 종류 재료를 더함. 나오는 개수도 기본 탄과 같음.
# 숫자는 베타용 임시(5단계 밸런스에서 팩 숫자와 같이 정함). 재료는 전부 바닐라·공통 태그라 다른 팩에서도 만들 수 있음.
CU, GP, LAPIS, FE_NUG, FE = "#c:ingots/copper", "#c:gunpowders", "#c:gems/lapis", "#c:nuggets/iron", "#c:ingots/iron"
# 구경: (기본 탄 재료 [(재료, 개수)], 나오는 개수, 작업대 탭) — TaCZ 1.2.0 기본 탄 제작법과 같음(.416은 TaCZ에 없어서 .338 기준)
CAL_RECIPE = {
    "9mm":    ([(CU, 10), (GP, 2)], 50, "pistol"),
    "45acp":  ([(CU, 10), (GP, 2)], 30, "pistol"),
    "magnum": ([(CU, 30), (GP, 7), (LAPIS, 5)], 36, "pistol"),
    "57x28":  ([(CU, 15), (LAPIS, 5), (GP, 2)], 48, "pistol"),
    "46x30":  ([(CU, 12), (GP, 2)], 48, "pistol"),
    "300blk": ([(CU, 15), (GP, 3)], 45, "rifle"),
    "556":    ([(CU, 15), (GP, 3)], 45, "rifle"),
    "545":    ([(CU, 13), (GP, 3)], 45, "rifle"),
    "58":     ([(CU, 15), (GP, 3)], 40, "rifle"),
    "762x39": ([(CU, 15), (GP, 3)], 35, "rifle"),
    "308":    ([(CU, 30), (GP, 10), (LAPIS, 1)], 60, "rifle"),
    "68x51":  ([(CU, 15), (GP, 5)], 40, "rifle"),
    "338":    ([(CU, 25), (GP, 8), (LAPIS, 4)], 18, "large"),
    "50bmg":  ([(CU, 110), (GP, 20), (LAPIS, 12), ("#c:rods/blaze", 1)], 24, "large"),
    "416":    ([(CU, 25), (GP, 8), (LAPIS, 4)], 18, "large"),
    "357mag": ([(CU, 25), (GP, 6)], 48, "pistol"),
    "500mag": ([(CU, 40), (GP, 10), (LAPIS, 5)], 32, "pistol"),
    "762x25": ([(CU, 10), (GP, 2)], 45, "pistol"),
    "22wmr":  ([(CU, 10), (GP, 2)], 100, "pistol"),
    "3006":   ([(CU, 20), (GP, 6)], 32, "rifle"),
    "4570":   ([(CU, 30), (GP, 7), (LAPIS, 5)], 36, "rifle"),
    "762x54": ([(CU, 25), (GP, 8)], 60, "rifle"),
    "792x57": ([(CU, 20), (GP, 6)], 48, "rifle"),
    "aa_etched":   ([(CU, 8), (LAPIS, 2), (GP, 2)], 60, "pistol"),
    "aa_hardcore": ([(CU, 12), (LAPIS, 4), (GP, 4)], 24, "rifle"),
    "aa_cluster":  ([(CU, 12), (LAPIS, 2), (GP, 4)], 24, "special"),
    "aa_grenade":  ([(CU, 8), (LAPIS, 4), ("#c:dusts/redstone", 6), (GP, 6)], 12, "grenade"),
    "aa_battery":  ([(FE, 4), ("#c:dusts/redstone", 16)], 4, "rifle"),
    # 0.7.0: 새 구경 3종(기본 탄 제작법도 이 값) — .45·7.62x39·.308 기준으로 조금씩 많게
    "10mm":   ([(CU, 12), (GP, 3)], 30, "pistol"),
    "9x39":   ([(CU, 15), (GP, 4)], 30, "rifle"),
    "65cm":   ([(CU, 25), (GP, 8), (LAPIS, 1)], 40, "rifle"),   # 0.3.8: 산탄 탭 → 소총 탭(유탄 탭을 나누면서)
    "12g":    ([(CU, 15), (GP, 6), (FE_NUG, 18)], 18, "special"),
    "40mm":   ([(FE, 3), (CU, 9), (GP, 9)], 6, "grenade"),
}
# 종류마다 더하는 재료(같은 재료가 기본에 있으면 개수를 더함)
KIND_RECIPE = {
    "hp":         [(CU, 3)],                                              # 무른 구리 탄두
    "ap":         [(FE, 4)],                                              # 철심
    "api":        [(FE, 4), ("minecraft:blaze_powder", 1)],
    "frag":       [(FE_NUG, 9), (GP, 1)],                                 # 파편이 될 철 조각
    "plusp":      [(GP, 3), ("#c:dusts/redstone", 2)],                    # 화약 더 많이
    "match":      [("#c:nuggets/gold", 3), (GP, 1)],
    "hardcast":   [(FE_NUG, 6), (CU, 2)],
    "light":      [("#c:feathers", 2), (CU, 1)],
    "penetrator": [(FE, 3), ("minecraft:flint", 1)],
    "du":         [("#c:dusts/uranium|minecraft:netherite_scrap", 1), (FE, 2)],   # 0.7.6: 우라늄 가루(다른 모드), 없으면 네더라이트 파편
    "stacking":   [(CU, 2), ("#c:dusts/redstone", 2)],
    "swift":      [("minecraft:sugar", 3)],
    "duplex":     [(FE_NUG, 6), (GP, 1)],                                 # 0.6.0 임시
    "smart":      [("#c:nuggets/gold", 3), ("#c:dusts/redstone", 2), ("minecraft:observer", 1)],   # 0.6.0 임시
    "incendiary": [("minecraft:blaze_powder", 1), (GP, 2)],
    "snake":      [(FE_NUG, 9)],
    "slug":       [(FE, 3)],
    "flechette":  [(FE_NUG, 12), ("minecraft:flint", 2)],
    "he":         [("minecraft:tnt", 1)],
    "multi":      [("minecraft:tnt", 1), (FE, 2), ("minecraft:blaze_powder", 1)],
    "explosive":  [(GP, 4), ("minecraft:flint", 1)],
    "tear_gas":   [("minecraft:fermented_spider_eye", 2), ("#c:dyes/green", 1)],
    "smoke":      [("#minecraft:coals", 3)],
    "decoy":      [("minecraft:note_block", 1), ("#c:dusts/redstone", 2)],
    "flare":      [("#c:dusts/glowstone", 4), ("#c:strings", 2)],
    "airburst":   [("minecraft:tnt", 1), ("minecraft:observer", 1)],
    "overload":   [("minecraft:netherite_scrap", 1), (GP, 4), ("#c:storage_blocks/redstone", 1)],   # 일부러 어렵게
    "bleed":      [("minecraft:flint", 3), (FE_NUG, 3)],
    "venom":      [("minecraft:spider_eye", 3)],
    "vuln":       [("#c:slime_balls", 3)],
    "slow":       [("minecraft:fermented_spider_eye", 2)],
    "shock":      [("minecraft:lightning_rod", 1), ("#c:dusts/redstone", 2)],
    "execute":    [(FE, 3), ("minecraft:bone", 3)],
}
TAB_LANG = {"pistol": ("Variants: Pistol / PDW", "변형탄: 권총·PDW"), "rifle": ("Variants: Rifle", "변형탄: 소총"),
            "large": ("Variants: Large caliber", "변형탄: 대구경"), "special": ("Variants: Shotgun Shell", "변형탄: 산탄"),
            # 0.3.8(D 12-10): 유탄을 산탄 탭에서 따로 뺌(같이 있어서 없는 줄 알았음)
            "grenade": ("Variants: Grenade", "변형탄: 유탄")}


def recipe(cid, kind, item, stack):
    mats, count, tab = CAL_RECIPE[cid]
    count = min(count, stack)   # ItemStack 형식은 한 칸 최대 개수를 넘으면 안 됨(.308 60 → 40, .50 24 → 20)
    merged = {}
    for m, n in mats + KIND_RECIPE[kind]:
        merged[m] = merged.get(m, 0) + n
    def ing(m):
        if "|" in m:   # 0.7.6: 여럿 중 아무거나
            return [ing(x) for x in m.split("|")]
        return {"tag": m[1:]} if m.startswith("#") else {"item": m}
    return {"type": "tacz:gun_smith_table_crafting",
            "materials": [{"item": ing(m), "count": n} for m, n in merged.items()],
            # TaCZ "custom" 결과 = 아무 아이템(ItemStack 형식 {"id", "count"})
            "result": {"type": "custom", "group": f"roundshift:{tab}", "item": {"id": f"roundshift:{item}", "count": count}}}


# ── 0.7.0(D 12-14): Roundshift가 넣는 TaCZ 기본 탄(새 구경 3종) ──
# TaCZ는 데이터팩(모드 jar 포함)의 data/<ns>/index/ammo · assets/<ns>/display/ammo를 읽음 → 우리 jar에 넣으면 TaCZ 탄이 됨
EXTRA_SCALE = {"45acp": ([0.4] * 3, [0.75] * 3), "762x39": ([0.9] * 3, [1.25] * 3), "308": ([0.4] * 3, [0.75] * 3)}


def extra_ammo(cid, sil, en, ko):
    aid, ref, stack, sort, tracer = EXTRA_AMMO[cid]
    w(os.path.join(D, "index", "ammo", f"{aid}.json"),
      {"name": f"roundshift.ammo.{aid}.name", "display": f"roundshift:{aid}_display", "stack_size": stack, "sort": sort})
    tp, fx = EXTRA_SCALE[ref]
    w(os.path.join(A, "display", "ammo", f"{aid}_display.json"),
      {"model": f"tacz:ammo/{ref}", "texture": f"tacz:ammo/uv/{ref}", "slot": f"roundshift:ammo/slot/{aid}",
       "shell": {"model": f"tacz:shell/{ref}_shell", "texture": f"tacz:shell/{ref}_shell"}, "tracer_color": tracer,
       "transform": {"scale": {"thirdperson": tp, "ground": tp, "fixed": fx}}})
    os.makedirs(os.path.join(A, "textures", "ammo", "slot"), exist_ok=True)
    icon_c(sil, "base", cid, "base").save(os.path.join(A, "textures", "ammo", "slot", f"{aid}.png"))
    kp, ks, kc, ep, es, ec = NAMES[cid]
    en[f"roundshift.ammo.{aid}.name"] = ec + " ".join(x for x in (ep, es) if x)
    ko[f"roundshift.ammo.{aid}.name"] = kc + " ".join(x for x in (kp, ks) if x)
    # 기본 탄 제작법 = 그 구경 변형탄 탭 맨 앞(id ammo_<구경>)
    mats, count, tab = CAL_RECIPE[cid]
    ing = lambda m: {"tag": m[1:]} if m.startswith("#") else {"item": m}
    w(os.path.join(D, "recipe", f"ammo_{cid}.json"),
      {"type": "tacz:gun_smith_table_crafting", "materials": [{"item": ing(m), "count": n} for m, n in mats],
       "result": {"type": "ammo", "group": f"roundshift:{tab}", "id": f"roundshift:{aid}", "count": min(count, stack)}})


# ── 0.3.2(D 12-09): 32×32 픽셀 그림(사실풍) ──
# 256 매끈한 그림이 TaCZ·총기팩의 사실적인 픽셀 그림 사이에서 '애니풍'으로 튀어서 32칸 픽셀로 돌아옴.
# 표절 방지(TaCZ 그림은 CC BY-NC-ND 4.0): TaCZ 그림 파일·색 값·이름표 배치를 쓰지 않음.
#   색 = 우리 재질 색(MAT·CASE_COLOR)에서 5단 명암을 계산, 이름표 = 우리 0.1.0 디자인(아래쪽 판 + 맨 아래 종류 색 줄), 글꼴 = 우리 3×5 FONT.
PX_OUT = (34, 30, 30)
PX_TAG_BG, PX_TAG_TOP, PX_TAG_TXT = (52, 54, 62), (84, 87, 98), (240, 240, 240)
PX_TAG_Y0, PX_TAG_Y1 = 23, 30            # 이름표 판(포함), 맨 아래 2줄(29·30) = 종류 색
PX_WIDE = 1.3                            # 32칸에서는 탄을 조금 더 굵게(묶음 안 비율은 그대로)


def px_ramp(base, dark, light):
    """밝은 반사 → 밝음 → 기본 → 어둠 → 가장 어둠(오른쪽 가장자리)"""
    hl = tuple(min(255, int(l + (255 - l) * 0.45)) for l in light)
    return (hl, light, base, dark, shade(dark, 0.7))


def icon_px(sil, band_key, cal_id, kind_id):
    N = 32
    img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    filled = set()
    bcol = BAND[band_key]
    shape = CAL_SHAPE.get(cal_id, (PROFILE[sil], STAND[sil]))
    prof, stand = shape[0], shape[1]
    base_y = min(shape[2] if len(shape) > 2 else 26, 27)
    for cx in stand:
        for y in range(N):
            h = base_y + 1 - (y + 0.5)
            for s0, s1, r0, r1, mat in prof:
                if not (s0 <= h < s1):
                    continue
                r = (r0 + (r1 - r0) * (h - s0) / max(1e-6, s1 - s0)) * (1.0 if sil in ("shell", "grenade") else PX_WIDE)
                for x in range(N):
                    t = x + 0.5 - cx
                    if abs(t) > max(r, 0.5):
                        continue
                    base, dark, light = MAT[mat]
                    if mat in ("case", "rim") and cal_id in CASE_COLOR:
                        base, dark, light = CASE_COLOR[cal_id]
                    if mat in ("case", "rim") and cal_id in TWO_TONE and h < TWO_TONE[cal_id][0]:
                        base, dark, light = TWO_TONE[cal_id][1]
                    if band_key != "base":
                        tip = mat == BAND_MAT[sil] and (sil == "grenade" or h >= s0 + 0.0 and h >= _tip_start(prof) + (_tip_end(prof) - _tip_start(prof)) * 0.5)
                        if tip or (sil == "shell" and 14 <= h < 18):
                            c0 = (40, 40, 44) if band_key == "ap" else bcol
                            base, dark, light = c0, shade(c0, 0.7), ((90, 90, 98) if band_key == "ap" else shade(c0, 1.3))
                    if sil == "shell" and mat == "hull" and int(h) in (13, 18) and band_key != "base":
                        base = dark = light = (60, 14, 12)
                    ramp = px_ramp(base, dark, light)
                    k = t / max(r, 0.5)
                    c = ramp[1] if k < -0.55 else ramp[0] if k < -0.2 else ramp[2] if k < 0.3 else ramp[3] if k < 0.7 else ramp[4]
                    if mat == "rim":
                        c = ramp[3]
                    img.putpixel((x, y), (*c, 255))
                    filled.add((x, y))
                break
    out = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    for (x, y) in filled:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, ny = x + dx, y + dy
            if 0 <= nx < N and 0 <= ny < N and (nx, ny) not in filled:
                out.putpixel((nx, ny), (*PX_OUT, 255))
    out.alpha_composite(img)
    # 이름표: 테두리 → 위쪽 밝은 줄 → 어두운 판 → 맨 아래 2줄 종류 색(기본탄은 회색)
    line = (120, 122, 130) if band_key == "base" else ((22, 22, 24) if band_key == "ap" else bcol)
    for y in range(PX_TAG_Y0 - 1, PX_TAG_Y1 + 2):
        for x in range(N):
            if y == PX_TAG_Y0 - 1 or y == PX_TAG_Y1 + 1:
                c = PX_OUT
            elif y == PX_TAG_Y0:
                c = PX_TAG_TOP
            elif y >= PX_TAG_Y1 - 1:
                c = line
            else:
                c = PX_TAG_BG
            out.putpixel((x, y), (*c, 255))
    label = (CAL_TAG[cal_id] + " " + KIND_TAG[kind_id]).strip()
    if text_width(label) > N and cal_id in CAL_SHORT:
        label = (CAL_SHORT[cal_id] + " " + KIND_TAG[kind_id]).strip()
    if text_width(label) > N:
        label = (CAL_TAG[cal_id].replace(".", "") + " " + KIND_TAG[kind_id]).strip()
    if text_width(label) > N:
        label = KIND_TAG[kind_id] or CAL_TAG[cal_id]
    tx = max(0, (N - text_width(label)) // 2)
    draw_text(out, label, tx, PX_TAG_Y0 + 1, PX_TAG_TXT)
    return out


def _tip_start(prof):
    return min(s0 for s0, s1, r0, r1, m in prof if m in ("tip", "steel", "fletch")) if any(m in ("tip", "steel", "fletch") for *_, m in prof) else 0


def _tip_end(prof):
    return max(s1 for s0, s1, r0, r1, m in prof if m in ("tip", "steel", "fletch")) if any(m in ("tip", "steel", "fletch") for *_, m in prof) else 0


# ── 0.3.4(D 12-09): 256 사실풍 2 — 장난감처럼 보이는 원인을 없앰 ──
# ① 색 톤: 황동은 갈색빛·채도 ↓, 종류 색은 칠한 페인트처럼 채도·밝기 ↓  ② 윤곽선 없음 → 바닥 그림자·겹친 그림자로 모양
# ③ 살짝 위에서 본 각도(가로 단면이 타원 → 재질 경계·바닥이 휘어 보임) + 3발 높이·앞뒤를 다르게
# ④ 금속 반사(밝은 줄·어두운 반사 띠·가장자리 어둡게, 줄이 조금씩 흔들림) + 잔무늬·얼룩·림 쪽 그을음
import colorsys as _cs


def _tone(c, sat=0.78, val=0.9, hue=0.0):
    h, s_, v = _cs.rgb_to_hsv(*(x / 255 for x in c))
    r, g, b = _cs.hsv_to_rgb((h + hue) % 1, s_ * sat, v * val)
    return (r * 255, g * 255, b * 255)


def _real_mat(mat, cal_id, h, sil, band_key, tipzone):
    base, dark, light = MAT[mat]
    metal = mat in ("case", "rim", "tip", "steel", "tip_steel")
    if mat in ("case", "rim") and cal_id in CASE_COLOR:
        base = CASE_COLOR[cal_id][0]
    elif mat in ("case", "rim"):
        base = _tone(base, 0.72, 0.86, -0.012)          # 레몬색 황동 → 갈색빛 황동
    elif mat == "tip":
        base = _tone(base, 0.85, 0.82)                  # 구리 탄두 조금 짙게
    if mat in ("case", "rim") and cal_id in TWO_TONE and h < TWO_TONE[cal_id][0]:
        base = TWO_TONE[cal_id][1][0]
    if band_key != "base" and (tipzone or (sil == "shell" and 14 <= h < 18)):
        base = (38, 38, 42) if band_key == "ap" else _tone(BAND[band_key], 0.85, 0.9)   # 페인트 톤(32칸에서도 보이게 조금만 낮춤)
        metal = band_key == "ap"
    if mat == "hull":
        base = _tone(base, 0.8, 0.8)
    return base, metal


def icon_real2(sil, band_key, cal_id, kind_id, N=HD_N, tex=1.0, label=True):
    import numpy as np, zlib
    from PIL import ImageDraw, ImageFont
    from scipy import ndimage
    R = N * HD_SS
    S = R / 32.0
    rng = np.random.default_rng(zlib.crc32(f"{cal_id}_{kind_id}".encode()))
    shape = CAL_SHAPE.get(cal_id, (PROFILE[sil], STAND[sil]))
    prof, stand = shape[0], shape[1]
    base_y = shape[2] if len(shape) > 2 else 26
    wide = 1.0 if sil in ("shell", "grenade") else PX_WIDE
    tip0, tip1 = _tip_start(prof), _tip_end(prof)
    top = max(s1 for s0, s1, *_ in prof)
    bcol = BAND[band_key]
    ELL = 0.26                                           # 위에서 본 정도(단면 타원 납작함)
    Yc, Xc = np.mgrid[0:R, 0:R]
    yc, xc = (Yc + 0.5) / S, (Xc + 0.5) / S

    def rad(hh):
        r = np.zeros_like(hh); seg = np.full(hh.shape, -1)
        for i, (s0, s1, r0, r1, mat) in enumerate(prof):
            m = (hh >= s0) & (hh < s1)
            r[m] = (r0 + (r1 - r0) * (hh[m] - s0) / max(1e-6, s1 - s0)) * wide
            seg[m] = i
        return r, seg

    # 공통 잡음(재질 무늬)
    fine = ndimage.gaussian_filter(rng.normal(0, 1, (R, R)), 0.8)
    brush = ndimage.gaussian_filter(rng.normal(0, 1, (R, R)), (14, 0.7))
    blot = ndimage.gaussian_filter(rng.normal(0, 1, (R, R)), R / 22)
    wob = ndimage.gaussian_filter1d(rng.normal(0, 1, R), R / 18)
    fine, brush = fine / (fine.std() + 1e-6), brush / (brush.std() + 1e-6)
    blot, wob = blot / (blot.std() + 1e-6), wob / (wob.std() + 1e-6)

    # 배치: 가운데(또는 첫) 탄을 뒤로(위로 조금, 어둡게) — 뒤 → 앞 순서로 그림
    n = len(stand)
    order = []
    for i, cx in enumerate(stand):
        back = (n == 3 and i == 1) or (n == 2 and i == 0)
        dy = -0.9 if back else (0.35 if i == n - 1 and n > 1 else 0.0)
        dx = rng.uniform(-0.25, 0.25) if n > 1 else 0.0
        order.append((0 if back else 1, cx + dx, dy, 0.86 if back else 1.0))
    order.sort(key=lambda o: o[0])

    rgb = np.zeros((R, R, 3), np.float32)
    alpha = np.zeros((R, R), np.float32)
    for _, cx, dy, dim in order:
        h0 = base_y + 1 - yc + dy
        t = xc - cx
        # 단면 타원: 앞면 점은 화면에서 아래로 내려 보임(몸통 반지름 하나로 계산 — 탄두 끝이 울퉁불퉁해지지 않게)
        rb = max(r0 for s0, s1, r0, r1, m in prof) * wide
        kb = np.clip(t / rb, -1, 1)
        # 탄두 쪽으로 갈수록 휘는 정도를 줄임(위쪽 실루엣은 그대로 — 끝이 울퉁불퉁해지지 않게)
        cut = tip0 if tip0 > 0 else top - 2.0
        fade = np.clip((cut + 1.5 - h0) / 2.5, 0, 1)
        hh = h0 + ELL * rb * np.sqrt(1 - kb * kb) * fade
        r, seg = rad(hh)
        inside = (seg >= 0) & (np.abs(t) <= r) & (hh >= 0) & (hh < top)
        if not inside.any():
            continue
        k = np.clip(t / np.maximum(r, 1e-3), -1, 1) + 0.04 * wob[Yc] * 0  # (흔들림은 아래 반사 줄에)
        col = np.zeros((R, R, 3), np.float32)
        metal_m = np.zeros((R, R), bool)
        for i, (s0, s1, r0, r1, mat) in enumerate(prof):
            m = inside & (seg == i)
            if not m.any():
                continue
            hm = hh[m]
            tz = (mat == BAND_MAT[sil]) & ((sil == "grenade") | (hm >= tip0 + (tip1 - tip0) * 0.5))
            # 위아래로 색이 바뀌는 칸(탄두 끝·쉘 띠)은 높이마다 따로
            for zone in (False, True):
                mz = tz == zone if isinstance(tz, np.ndarray) else np.full(hm.shape, tz == zone)
                if not mz.any():
                    continue
                hmid = float(hm[mz].mean())
                if sil == "shell" and mat == "hull":
                    for band in (False, True):
                        mb = mz & (((hm >= 14) & (hm < 18)) == band)
                        if not mb.any():
                            continue
                        c, met = _real_mat(mat, cal_id, 15.0 if band else 10.0, sil, band_key, zone)
                        idx = np.argwhere(m)[mb]
                        col[idx[:, 0], idx[:, 1]] = c
                        metal_m[idx[:, 0], idx[:, 1]] = met
                    continue
                c, met = _real_mat(mat, cal_id, hmid, sil, band_key, zone)
                idx = np.argwhere(m)[mz]
                col[idx[:, 0], idx[:, 1]] = c
                metal_m[idx[:, 0], idx[:, 1]] = met
        # 금속 반사(스튜디오 조명): 밝은 줄 · 넓은 반사 · 어두운 반사 띠 · 두 번째 밝은 줄 · 가장자리 어둡게
        kw = k + 0.012 * tex * wob[Yc]
        sharp = np.exp(-((kw + 0.5) / 0.09) ** 2)
        soft = np.exp(-((kw + 0.3) / 0.32) ** 2)
        darkb = np.exp(-((kw - 0.18) / 0.16) ** 2)
        second = np.exp(-((kw - 0.66) / 0.1) ** 2)
        edge = np.clip((np.abs(k) - 0.78) / 0.22, 0, 1) ** 1.5
        mt = metal_m.astype(np.float32)
        mult = 1 + mt * (0.2 * soft - 0.3 * tex * darkb + 0.14 * tex * second) + (1 - mt) * (0.1 * soft - 0.12 * tex * darkb) - 0.45 * edge
        mult *= 1 + 0.012 * tex * fine + mt * 0.01 * tex * brush - 0.04 * tex * np.clip(blot - 1.0, 0, 2)
        col = col * mult[..., None]
        spec = (mt * (0.75 if tex >= 1 else 0.35) + (1 - mt) * 0.3 * min(1, tex + 0.5)) * sharp * (1 - edge)
        col = col + (255 - col) * spec[..., None]
        # 림·추출 홈·탄피 입구 · 림 쪽 그을음
        if sil in ("rifle", "pistol", "large"):
            g = (hh >= 1.0) & (hh < 1.55)
            col[g] *= 0.5
            col[(hh < 1.0)] *= 0.82
            mouth = (hh < tip0) & (hh > tip0 - 0.35)
            col[mouth] *= 0.78
            soot = np.clip(1 - hh / 3.0, 0, 1) * 0.08
            col *= (1 - soot)[..., None]
        if sil == "shell":
            col[(hh >= 13) & (hh < 13.5)] *= 0.55              # 쉘 접힘 줄
        col *= dim
        # 앞 탄이 뒤 탄에 드리우는 그림자(겹친 곳 근처를 어둡게)
        if alpha.any():
            sh = ndimage.gaussian_filter(inside.astype(np.float32), S * 0.9)
            sh = ndimage.shift(sh, (S * 0.15, S * 0.6), order=1)
            rgb *= (1 - 0.45 * sh * (alpha > 0))[..., None]
        rgb[inside] = np.clip(col[inside], 0, 255)
        alpha[inside] = 1.0
    # 바닥 그림자(오른쪽 아래로 부드럽게) — 윤곽선 대신
    shadow = ndimage.shift(ndimage.gaussian_filter(alpha, S * 0.7), (S * 0.5, S * 0.7), order=1) * 0.45
    img = np.zeros((R, R, 4), np.float32)
    a_out = alpha + shadow * (1 - alpha)
    img[..., :3] = np.where(alpha[..., None] > 0, rgb, 0)
    img[..., 3] = a_out * 255
    out = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGBA")
    # 0.3.5(D 12-09): 탄은 32칸 픽셀로(면적 평균 → 알파는 3단계로 또렷하게) → 다시 키움. 이름표는 아래에서 큰 해상도로 그림
    # 그림자는 32칸에서 다시 만듦(흐린 테두리 없이 오른쪽 아래 한 칸)
    bullets = Image.fromarray(np.where(alpha[..., None] > 0, np.clip(img, 0, 255), 0).astype(np.uint8), "RGBA")
    small = np.array(bullets.resize((32, 32), Image.BOX)).astype(np.float32)
    solid = small[..., 3] >= 128
    pxa = np.zeros((32, 32, 4), np.float32)
    sh = np.zeros((32, 32), bool)
    sh[1:, 1:] = solid[:-1, :-1]
    sh &= ~solid
    pxa[sh] = (20, 16, 14, 110)
    pxa[solid, :3] = small[solid, :3]
    pxa[solid, 3] = 255
    out = Image.fromarray(np.clip(pxa, 0, 255).astype(np.uint8), "RGBA").resize((R, R), Image.NEAREST)
    if not label:
        return out.resize((N, N), Image.BOX)
    d = ImageDraw.Draw(out)
    # 이름표: 테두리 줄 → 어두운 판 → 맨 아래 2칸 종류 색
    y0, y1 = TAG_Y0 * S, (TAG_Y1 + 1) * S
    d.rectangle([0, (TAG_Y0 - 1) * S, R - 1, y1 + S - 1], fill=(*OUT, 255))
    d.rectangle([0, y0, R - 1, y1 - 1], fill=(*TAG_BG, 255))
    bc = (18, 18, 20) if band_key == "ap" else bcol
    d.rectangle([0, (TAG_Y1 - 1) * S, R - 1, y1 - 1], fill=(*bc, 255))
    d.rectangle([0, y0, R - 1, y0 + S * 0.45], fill=(78, 80, 90, 255))          # 판 위쪽 밝은 선
    # 글자: 구경 + 종류, 판(위 6칸)에 맞게. 넘치면 줄인 구경 → 종류만
    label = (CAL_TAG[cal_id] + " " + KIND_TAG[kind_id]).strip()
    box_w, box_h = R - 2 * S, (TAG_Y1 - 1 - TAG_Y0) * S
    def fit(txt):
        for px in range(int(box_h * 1.05), 4, -1):
            f = ImageFont.truetype(HD_FONT, px)
            bb = d.textbbox((0, 0), txt, font=f)
            if bb[2] - bb[0] <= box_w and bb[3] - bb[1] <= box_h * 0.86:
                return f, bb
        return None, None
    f, bb = fit(label)
    if f is None or (bb[3] - bb[1]) < box_h * 0.62:
        for alt in [a for a in ((CAL_SHORT.get(cal_id, CAL_TAG[cal_id]) + " " + KIND_TAG[kind_id]).strip(), KIND_TAG[kind_id]) if a]:
            f2, bb2 = fit(alt)
            if f2 is not None and (bb2[3] - bb2[1]) > (0 if f is None else bb[3] - bb[1]):
                label, f, bb = alt, f2, bb2
                if (bb[3] - bb[1]) >= box_h * 0.62:
                    break
    tw, th = bb[2] - bb[0], bb[3] - bb[1]
    tx = (R - tw) / 2 - bb[0]
    ty = y0 + (box_h - th) / 2 - bb[1]
    d.text((tx + S * 0.25, ty + S * 0.25), label, font=f, fill=(15, 15, 18, 255))
    d.text((tx, ty), label, font=f, fill=(*TAG_TXT, 255))
    return out.resize((N, N), Image.LANCZOS)


# ── 0.3.5(D 12-09): 32칸 + 질감 줄임 — 0.3.4의 줄무늬·반사 띠가 오히려 장난감 같음 ──
# 탄은 256으로 깔끔하게 그린 뒤 32칸으로 줄임(어두운 반사 띠·두 번째 줄·잔무늬·얼룩 끔, 반사 줄 약하게), 이름표는 32칸 픽셀 글자(icon_px와 같음)
def icon_32(sil, band_key, cal_id, kind_id):
    N = 32
    img = icon_real2(sil, band_key, cal_id, kind_id, N=256, tex=0.0, label=False).resize((N, N), Image.LANCZOS)
    # 가장자리 반투명 정리: 탄 몸은 불투명, 그림자는 반투명으로 남김
    px = img.load()
    for y in range(N):
        for x in range(N):
            r, g, b, a = px[x, y]
            if a < 28:
                px[x, y] = (0, 0, 0, 0)
    out = img
    line = (120, 122, 130) if band_key == "base" else ((22, 22, 24) if band_key == "ap" else _tone(BAND[band_key], 0.7, 0.82))
    line = tuple(int(c) for c in line)
    for y in range(PX_TAG_Y0 - 1, PX_TAG_Y1 + 2):
        for x in range(N):
            if y == PX_TAG_Y0 - 1 or y == PX_TAG_Y1 + 1:
                c = PX_OUT
            elif y == PX_TAG_Y0:
                c = PX_TAG_TOP
            elif y >= PX_TAG_Y1 - 1:
                c = line
            else:
                c = PX_TAG_BG
            out.putpixel((x, y), (*c, 255))
    label = (CAL_TAG[cal_id] + " " + KIND_TAG[kind_id]).strip()
    if text_width(label) > N and cal_id in CAL_SHORT:
        label = (CAL_SHORT[cal_id] + " " + KIND_TAG[kind_id]).strip()
    if text_width(label) > N:
        label = (CAL_TAG[cal_id].replace(".", "") + " " + KIND_TAG[kind_id]).strip()
    if text_width(label) > N:
        label = KIND_TAG[kind_id] or CAL_TAG[cal_id]
    draw_text(out, label, max(0, (N - text_width(label)) // 2), PX_TAG_Y0 + 1, PX_TAG_TXT)
    return out


# ── 0.3.6(D 12-09): 256 사실풍 "C + 진한 선" + 구경 묶음별 배치 ──
# D 고름: 선 없는 C(칙칙한 금속·반사 띠·미세한 결·탄두 끝 1/4만 칠함·차분한 이름표)에 진한 선(0.45칸)을 넣은 것.
# 배치(우리가 정함): 소구경 권총 3발 + 1발 눕기 · 매그넘 2+1 · 5탄 계열 3발 · 중형 소총 2발 · 대구경 1+1 · 샷건 2 · 유탄 1
C_BRASS, C_COPPER, C_STEEL = (178, 142, 78), (166, 98, 62), (142, 146, 152)
C_LINE, C_LINE_W, C_TIP, C_PAINT, C_NOISE = (12, 10, 10), 0.45, 0.25, 0.7, 3
C_FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSansCondensed.ttf"
C_TIPCOL = {"aa_etched": (226, 214, 232), "aa_hardcore": (206, 226, 244)}   # 0.3.7 석영 탄두(흰 수정빛)
C_HULL = {"aa_cluster": (200, 200, 218)}                                    # 0.3.7 석영 산탄 몸통
C_CAT = {**{c: "small" for c in ("9mm", "45acp", "10mm", "762x25", "22wmr", "57x28", "46x30")},
         **{c: "magnum" for c in ("magnum", "357mag", "500mag")},
         **{c: "five" for c in ("556", "545", "58", "300blk")},
         **{c: "mid" for c in ("762x39", "9x39", "308", "68x51", "65cm", "762x54", "792x57", "3006", "4570")},
         "338": "large", "416": "large_pair", "50bmg": "huge", "12g": "shell", "40mm": "grenade",   # 0.3.8: 대구경 3종 배치를 다르게
         "aa_etched": "small", "aa_hardcore": "mid", "aa_cluster": "shell", "aa_grenade": "grenade", "aa_battery": "grenade"}
C_ARR = {"small": ([7, 16, 25], True, 20.8), "magnum": ([10, 21.5], True, 20.6), "five": ([8, 16, 24], False, 0),
         "mid": ([10.5, 21.5], False, 0), "large": ([21], True, 20.6), "large_pair": ([10, 22], False, 0), "huge": ([16], False, 0), "shell": ([10, 22], False, 0), "grenade": ([16], False, 0)}


def _desat(c, k):
    g = sum(c) / 3
    return tuple(int(g + (v - g) * k) for v in c)


def _c_round(sil, band_key, cal, cx, base_y, rng, R, S):
    import numpy as np
    from scipy import ndimage
    shape = CAL_SHAPE.get(cal, (PROFILE[sil], STAND[sil]))
    sabot = cal == "50bmg" and band_key == "ap"
    if sabot:
        shape = SABOT_50
    prof = shape[0]
    wide = 1.0 if sil in ("shell", "grenade") else PX_WIDE
    t0, t1 = _tip_start(prof), _tip_end(prof)
    rgb = np.zeros((R, R, 3), np.float32); mask = np.zeros((R, R), bool)
    t = (np.arange(R) + 0.5) / S - cx
    bcol = BAND[band_key]
    sm = lambda a, b, x: (lambda q: q * q * (3 - 2 * q))(np.clip((x - a) / (b - a), 0, 1))
    for Y in range(R):
        h = base_y + 1 - (Y + 0.5) / S
        for s0, s1, r0, r1, mat in prof:
            if not (s0 <= h < s1):
                continue
            r = (r0 + (r1 - r0) * (h - s0) / max(1e-6, s1 - s0)) * wide
            inside = np.abs(t) <= r
            if not inside.any():
                break
            if mat in ("case", "rim"):
                base = _desat(CASE_COLOR[cal][0], 0.75) if cal in CASE_COLOR else C_BRASS
                if cal in TWO_TONE and h < TWO_TONE[cal][0]:
                    base = TWO_TONE[cal][1][0]
            elif mat == "tip":
                base = (92, 95, 102) if sabot else C_TIPCOL.get(cal, C_COPPER)   # 0.5.0 사보 관통자 = 텅스텐
            elif mat in ("steel", "tip_steel"):
                base = C_STEEL
            elif mat == "hull":
                base = C_HULL.get(cal, (150, 40, 36))
            else:
                base = MAT[mat][0]
            paint = False
            tipzone = mat == BAND_MAT[sil] and (sil == "grenade" or h >= t0 + (t1 - t0) * (1 - C_TIP))
            if band_key != "base" and (tipzone or (sil == "shell" and 14 <= h < 18)):
                base = (36, 36, 38) if band_key == "ap" else _desat(bcol, C_PAINT); paint = True
            if band_key != "base" and sil == "shell" and mat == "hull" and (13 <= h < 13.7 or 18 <= h < 18.7):
                base = (55, 16, 14)
            k = t / max(r, 0.3); B = np.array(base, np.float32)
            metal = mat in ("case", "rim", "tip", "steel", "tip_steel") and not paint
            if metal:   # 환경 반사 띠: 밝은 반사 줄 · 넓은 반사 · 어두운 반사 띠 · 오른쪽 어둡게 · 가장자리 반사광
                I = (0.78 + 0.85 * np.exp(-((k + 0.48) / 0.07) ** 2) + 0.28 * np.exp(-((k + 0.25) / 0.22) ** 2)
                     - 0.38 * np.exp(-((k - 0.22) / 0.2) ** 2) - 0.25 * sm(0.6, 1.0, k) + 0.22 * np.exp(-((k - 0.86) / 0.06) ** 2))
            else:
                I = 0.92 + 0.35 * np.exp(-((k + 0.4) / 0.18) ** 2) - 0.35 * sm(0.3, 1.0, k)
            col = B[None, :] * I[:, None]
            col = col + (255 - col) * np.exp(-((k + 0.48) / 0.05) ** 2)[:, None] * (0.45 if metal else 0.12)
            if mat == "rim":
                col = col * 0.75
            if band_key == "duplex" and mat == "tip" and abs(h - (t0 + (t1 - t0) * 0.55)) < 0.22:   # 0.6.0 이중탄: 탄두 두 겹 이음 줄
                col = col * 0.35
            if mat == "sabot":   # 사보 꽃잎 이음 줄
                col = col * np.where(np.abs(k) < 0.07, 0.62, 1.0)[:, None]
                if s1 - h < 0.3:
                    col = col * 0.8
            if mat == "case" and sil in ("rifle", "pistol", "large") and 1.0 <= h < 1.55:
                col = col * 0.5                                    # 추출 홈
            if mat == "case" and s1 - h < 0.35 and abs(s1 - t0) < 0.05:
                col = col * 0.78                                   # 탄피 입구
            rgb[Y, inside] = col[inside]; mask[Y, inside] = True
            break
    # 미세한 결(세로로 긴 잔무늬) + 큰 얼룩
    n = ndimage.gaussian_filter(rng.normal(0, 1, (R, R)).astype(np.float32), (6, 0.8)) * C_NOISE
    n2 = ndimage.gaussian_filter(rng.normal(0, 1, (R, R)).astype(np.float32), 18) * C_NOISE * 2.5
    rgb = rgb * (1 + (n + n2)[:, :, None] / 100)
    img = np.zeros((R, R, 4), np.float32)
    rad = max(1, int(round(S * C_LINE_W))); yy, xx = np.ogrid[-rad:rad + 1, -rad:rad + 1]
    full = ndimage.binary_dilation(mask, structure=(xx * xx + yy * yy) <= rad * rad)
    img[full, :3] = C_LINE; img[full, 3] = 255
    img[mask, :3] = np.clip(rgb[mask], 0, 255)
    return Image.fromarray(img.astype(np.uint8), "RGBA")


def _c_shadow(layer, R, S):
    import numpy as np
    from scipy import ndimage
    a = np.array(layer)[..., 3].astype(np.float32) / 255
    sh = ndimage.gaussian_filter(a, S * 0.9)
    sh = np.roll(np.roll(sh, int(S * 0.5), 1), int(S * 0.4), 0) * 0.5
    out = np.zeros((R, R, 4), np.uint8); out[..., 3] = (sh * 255).astype(np.uint8)
    return Image.fromarray(out, "RGBA")


def icon_c(sil, band_key, cal_id, kind_id, N=HD_N):
    import numpy as np
    from PIL import ImageDraw, ImageFont
    R = N * HD_SS; S = R / 32.0
    rng = np.random.default_rng(sum(ord(ch) * (i + 1) for i, ch in enumerate(cal_id + "/" + kind_id)))
    shape = CAL_SHAPE.get(cal_id, (PROFILE[sil], STAND[sil]))
    base_y = shape[2] if len(shape) > 2 else 26
    xs, lie, ly = C_ARR[C_CAT.get(cal_id, "five")]
    layers = [_c_round(sil, band_key, cal_id, x, base_y, rng, R, S) for x in xs]
    if lie:   # 앞에 누운 탄 1발: 가운데에 세워 그린 뒤 시계 방향 90°(탄두 오른쪽). 너무 길면 칸 안에 들어가게 줄임
        L = max(s1 for s0, s1, *_ in shape[0])
        lay = _c_round(sil, band_key, cal_id, 16, 16 + L / 2 - 1, rng, R, S).rotate(-90, resample=Image.BICUBIC)
        if L > 29:
            f = 29 / L; w2 = int(R * f)
            lay = lay.resize((w2, w2), Image.LANCZOS); tmp = Image.new("RGBA", (R, R), (0, 0, 0, 0))
            tmp.alpha_composite(lay, ((R - w2) // 2, (R - w2) // 2)); lay = tmp
        dy = int((ly - 16) * S); tmp = Image.new("RGBA", (R, R), (0, 0, 0, 0))
        tmp.alpha_composite(lay.crop((0, max(0, -dy), R, R)), (0, max(0, dy)) if dy >= 0 else (0, 0))
        layers.append(tmp)
    canvas = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    for lay in layers:
        canvas.alpha_composite(_c_shadow(lay, R, S)); canvas.alpha_composite(lay)
    # 0.7.1(D 12-21: 개수 숫자와 이름표가 겹쳐 안 보임): 이름표는 그림에서 빼고 게임이 위쪽에 작은 글씨로 씀(client/AmmoLabels).
    # 탄은 칸 맨 아래로 내려서 위쪽에 글씨 자리를 만듦
    framed = kind_id == "overload" or KIND_DATA.get(kind_id, {}).get("property")
    bb = canvas.getbbox()
    if bb:
        dy = int(R - S * (2.2 if framed else 0.5)) - bb[3]
        if dy > 0:
            tmp = Image.new("RGBA", (R, R), (0, 0, 0, 0)); tmp.alpha_composite(canvas, (0, dy)); canvas = tmp
    d = ImageDraw.Draw(canvas)
    if kind_id == "overload":   # 0.4.0(D 12-11): 과부하(5티어) = 금색 테두리
        gw = max(3, int(S * 1.3))   # 0.5.2(D): 인벤에서 잘 보이게 굵게
        d.rectangle([gw // 2, gw // 2, R - 1 - gw // 2, R - 1 - gw // 2], outline=(222, 176, 52, 255), width=gw)
    elif KIND_DATA.get(kind_id, {}).get("property"):   # 0.5.1(D 12-12): 특수탄(휠 2페이지) = 휠 "특수" 글자와 같은 연보라 테두리
        gw = max(3, int(S * 1.3))   # 0.5.2(D): 인벤에서 잘 보이게 굵게
        d.rectangle([gw // 2, gw // 2, R - 1 - gw // 2, R - 1 - gw // 2], outline=(208, 176, 255, 255), width=gw)
    return canvas.resize((N, N), Image.LANCZOS)


def w(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)


# ── 0.5.0: 자체 효과 아이콘(18×18, 효과 목록·몹 머리 위) — 직접 그림 ──
def effect_icons():
    from PIL import ImageDraw
    out = os.path.join(A, "textures", "mob_effect")
    os.makedirs(out, exist_ok=True)
    S = 8; N = 18 * S
    ol = (24, 20, 22, 255)

    def drop(d, cx, top, w, col, hi):
        # 물방울: 아래 원 + 위 뾰족한 삼각형
        r = w / 2
        cy = N - top - r * 1.05
        d.polygon([(cx, top), (cx - r * 0.98, cy - r * 0.1), (cx + r * 0.98, cy - r * 0.1)], fill=col, outline=ol, width=S)
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=col, outline=ol, width=S)
        d.polygon([(cx - r * 0.85, cy - r * 0.2), (cx + r * 0.85, cy - r * 0.2), (cx, top + S * 1.5)], fill=col)
        d.ellipse([cx - r * 0.55, cy - r * 0.45, cx - r * 0.15, cy - r * 0.0], fill=hi)

    icons = {}
    im = Image.new("RGBA", (N, N), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    drop(d, N / 2, S * 1.5, N * 0.62, (176, 18, 28, 255), (240, 120, 120, 255))
    icons["bleed"] = im
    im = Image.new("RGBA", (N, N), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    drop(d, N * 0.44, S * 2.5, N * 0.58, (120, 46, 168, 255), (200, 150, 235, 255))
    d.ellipse([N * 0.70, N * 0.12, N * 0.88, N * 0.30], fill=(150, 220, 90, 255), outline=ol, width=S // 2)   # 독 거품
    d.ellipse([N * 0.76, N * 0.36, N * 0.88, N * 0.48], fill=(150, 220, 90, 255), outline=ol, width=S // 2)
    icons["venom"] = im
    im = Image.new("RGBA", (N, N), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    sh = [(N * 0.5, N * 0.08), (N * 0.86, N * 0.2), (N * 0.8, N * 0.6), (N * 0.5, N * 0.92), (N * 0.2, N * 0.6), (N * 0.14, N * 0.2)]
    d.polygon(sh, fill=(138, 143, 58, 255), outline=ol, width=S)
    d.line([(N * 0.52, N * 0.12), (N * 0.42, N * 0.38), (N * 0.58, N * 0.52), (N * 0.46, N * 0.86)], fill=ol, width=int(S * 1.3))   # 금 간 방패
    icons["vulnerable"] = im
    im = Image.new("RGBA", (N, N), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    c = (183, 160, 230, 255)
    d.rectangle([N * 0.18, N * 0.06, N * 0.82, N * 0.16], fill=(120, 100, 160, 255), outline=ol, width=S // 2)
    d.rectangle([N * 0.18, N * 0.84, N * 0.82, N * 0.94], fill=(120, 100, 160, 255), outline=ol, width=S // 2)
    d.polygon([(N * 0.26, N * 0.16), (N * 0.74, N * 0.16), (N * 0.53, N * 0.5), (N * 0.74, N * 0.84), (N * 0.26, N * 0.84), (N * 0.47, N * 0.5)],
              fill=c, outline=ol, width=S)   # 모래시계
    d.polygon([(N * 0.36, N * 0.84), (N * 0.64, N * 0.84), (N * 0.5, N * 0.64)], fill=(240, 220, 150, 255))
    icons["slowed"] = im
    im = Image.new("RGBA", (N, N), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    bolt = [(N * 0.6, N * 0.04), (N * 0.2, N * 0.56), (N * 0.46, N * 0.56), (N * 0.34, N * 0.96), (N * 0.82, N * 0.4), (N * 0.55, N * 0.4), (N * 0.72, N * 0.04)]
    d.polygon(bolt, fill=(70, 225, 220, 255), outline=ol, width=S)
    icons["shocked"] = im
    # 0.5.1: 누적 표시(5.7) — 주황 위쪽 화살표 3개 / 처형 준비 표시 — 뼈색 해골
    im = Image.new("RGBA", (N, N), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    for i, yy in enumerate((0.62, 0.38, 0.14)):
        d.polygon([(N * 0.5, N * yy), (N * 0.86, N * (yy + 0.26)), (N * 0.14, N * (yy + 0.26))], fill=(240, 150 + i * 30, 50, 255), outline=ol, width=S)
    icons["stack"] = im
    im = Image.new("RGBA", (N, N), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    bone = (232, 224, 200, 255)
    d.ellipse([N * 0.14, N * 0.06, N * 0.86, N * 0.7], fill=bone, outline=ol, width=S)
    d.rectangle([N * 0.3, N * 0.6, N * 0.7, N * 0.9], fill=bone, outline=ol, width=S)
    d.ellipse([N * 0.26, N * 0.3, N * 0.46, N * 0.5], fill=(150, 20, 24, 255))
    d.ellipse([N * 0.54, N * 0.3, N * 0.74, N * 0.5], fill=(150, 20, 24, 255))
    for xx in (0.4, 0.5, 0.6):
        d.line([(N * xx, N * 0.72), (N * xx, N * 0.9)], fill=ol, width=S // 2)
    icons["execute"] = im
    for name, im in icons.items():
        im.resize((18, 18), Image.LANCZOS).save(os.path.join(out, f"{name}.png"))


def main():
    # 0.4.0: 종류를 빼거나 이름을 바꾸면 옛 파일이 남지 않게 만드는 폴더를 먼저 비움
    import shutil
    for sub in (os.path.join(A, "textures", "item"), os.path.join(A, "models", "item"), os.path.join(D, "recipe"),
                os.path.join(D, "roundshift_kinds"), os.path.join(D, "roundshift_calibers")):
        shutil.rmtree(sub, ignore_errors=True)
    en, ko = {"itemGroup.roundshift": "Roundshift"}, {"itemGroup.roundshift": "Roundshift"}
    effect_icons()   # 0.5.0
    variants = []
    for cid, cen, cko, base, sil, stack, kinds in sorted(CALIBERS, key=lambda c: CAL_ORDER.index(c[0])):
        vlist = []
        for k in sorted(kinds, key=KIND_ORDER.index):
            item = f"{k}_{cid}"
            ken, kko, bk = KINDS[k]
            variants.append((item, cid, k, stack))
            vlist.append(f"roundshift:{item}")
            en[f"item.roundshift.{item}"], ko[f"item.roundshift.{item}"] = item_names(cid, k)
            icon_c(sil, bk, cid, k).save(os.path.join(A, "textures", "item", f"{item}.png")) if os.makedirs(os.path.join(A, "textures", "item"), exist_ok=True) is None else None
            w(os.path.join(A, "models", "item", f"{item}.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": f"roundshift:item/{item}"}})
            w(os.path.join(D, "recipe", f"{item}.json"), recipe(cid, k, item, stack))
        # 0.3.0: 기본탄 그림(아이템이 아니라 TaCZ 탄 칸 그림으로 씀 → 아틀라스 밖 textures/base_ammo)
        os.makedirs(os.path.join(A, "textures", "base_ammo"), exist_ok=True)
        icon_c(sil, "base", cid, "base").save(os.path.join(A, "textures", "base_ammo", f"{cid}.png"))
        if cid in EXTRA_AMMO:
            extra_ammo(cid, sil, en, ko)
        en[f"roundshift.caliber.{cid}"] = NAMES[cid][3]   # 0.3.8: 설명칸·휠의 구경 이름도 TaCZ 이름(색 없이)
        ko[f"roundshift.caliber.{cid}"] = NAMES[cid][0]
        # 구경 데이터: 기본탄(TaCZ 탄 id) → 이 구경의 변형탄 목록. 수치(stats)는 5단계 밸런스에서 채움
        # 0.3.8: unlock = 해금 랭크(설정 unlock_prefix를 켰을 때만), unlock_variants = 탄 하나만 다른 랭크
        rank = UNLOCK.get(cid, UNLOCK_BY_TAB.get(CAL_RECIPE[cid][2], 0))
        cdata = {"base": base, "variants": vlist, "unlock": rank}
        over = {f"roundshift:{i}": r for i, r in UNLOCK_ITEM.items() if i.endswith("_" + cid) and f"roundshift:{i}" in vlist}
        if over:
            cdata["unlock_variants"] = over
        w(os.path.join(D, "roundshift_calibers", f"{cid}.json"), cdata)
    for k, (ken, kko, _) in KINDS.items():
        en[f"roundshift.kind.{k}"] = ken
        ko[f"roundshift.kind.{k}"] = kko
    for k, (e_, k_) in TAB_LANG.items():
        en[f"roundshift.tab.{k}"] = e_
        ko[f"roundshift.tab.{k}"] = k_
    for k, (e_, k_) in UI_LANG.items():
        en[k] = e_
        ko[k] = k_
    used = {k for c in CALIBERS for k in c[6]}
    for k in used:
        kd = dict(KIND_DATA[k])
        r_, g_, b_ = BAND[KINDS[k][2]]
        kd["color"] = (r_ << 16) | (g_ << 8) | b_   # 0.4.1: 오른쪽 아래 탄 표시(HUD) 글자 색
        w(os.path.join(D, "roundshift_kinds", f"{k}.json"), kd)
    en["tooltip.roundshift.caliber"] = "Caliber: %s"
    ko["tooltip.roundshift.caliber"] = "구경: %s"
    en["tooltip.roundshift.kind"] = "Type: %s"
    ko["tooltip.roundshift.kind"] = "종류: %s"
    en["tooltip.roundshift.disabled"] = "Disabled: needs mod '%s'"
    ko["tooltip.roundshift.disabled"] = "꺼짐: '%s' 모드가 필요함"
    en["tooltip.roundshift.no_base"] = "Disabled: its base ammo (gun pack) is not installed"
    ko["tooltip.roundshift.no_base"] = "꺼짐: 기본 탄(총기팩)이 없음"
    en["tooltip.roundshift.no_gun"] = "Disabled: no gun uses this caliber (config extra_calibers)"
    ko["tooltip.roundshift.no_gun"] = "꺼짐: 이 구경을 쓰는 총이 없음 (설정 extra_calibers)"
    # 0.3.8: TaCZ 탄약 작업대 오른쪽 "팩 정보" 칸. 이 파일이 없으면 변형탄마다 빨간 "오류 / ID: roundshift:…"가 뜸(D 12-10)
    w(os.path.join(A, "gunpack_info.json"), {"version": MOD_VERSION, "name": "pack.roundshift.name", "desc": "pack.roundshift.desc",
                                             "license": "MIT", "authors": ["D"], "date": "2026-12-11",
                                             "url": "https://github.com/deekeo-mods/thecity-Roundshift"})
    en["pack.roundshift.name"] = "Roundshift"
    ko["pack.roundshift.name"] = "Roundshift"
    en["pack.roundshift.desc"] = "Ammo variants for TaCZ guns (hold R to switch)."
    ko["pack.roundshift.desc"] = "TaCZ 총의 변형탄 (R 꾹 눌러 바꾸기)."
    w(os.path.join(A, "lang", "en_us.json"), en)
    w(os.path.join(A, "lang", "ko_kr.json"), ko)
    # Java 목록(손으로 고치지 말 것)
    lines = ",\n".join(f'        new V("{i}", "{c}", "{k}", {s}, "{KIND_DATA[k].get('requires', '')}")' for i, c, k, s in variants)
    java = f"""package roundshift;

/** 변형탄 목록 — tools/make_assets.py가 만듦(손으로 고치지 말 것). {len(variants)}종 */
public final class Variants {{
    /** requires = 이 탄이 쓰는 효과를 가진 모드 id(없으면 ""). 그 모드가 없으면 탄이 꺼짐(0.2.4) */
    public record V(String id, String caliber, String kind, int stack, String requires) {{
        public boolean modOk() {{ return requires.isEmpty() || net.neoforged.fml.ModList.get().isLoaded(requires); }}
        /** 0.3.7: 필요한 모드가 있고, 그 구경의 기본 탄(총기팩)이 게임에 있을 때만 켜짐 */
        public boolean enabled() {{ return modOk() && BaseAmmoCheck.present(caliber); }}
    }}

    public static final V[] ALL = {{
{lines}
    }};

    private Variants() {{}}
}}
"""
    open(os.path.join(ROOT, "src", "roundshift", "Variants.java"), "w", encoding="utf-8").write(java)
    # 0.7.1: 게임이 그리는 이름표 글자·색(손으로 고치지 말 것)
    def _lab_col(bk):
        if bk == "base":
            return 0xFFFFFF
        c = (150, 150, 158) if bk == "ap" else BAND[bk]
        lum = 0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2]
        if lum < 120:
            c = tuple(int(v + (255 - v) * 0.45) for v in c)
        return (c[0] << 16) | (c[1] << 8) | c[2]
    used_k = sorted({k for _, _, k, _ in variants})
    cal_lines = ",\n".join(f'        Map.entry("{c}", new String[]{{"{CAL_TAG[c]}", "{CAL_SHORT.get(c, CAL_TAG[c])}"}})' for c in sorted(CAL_TAG))
    kind_lines = ",\n".join(f'        Map.entry("{k}", new Object[]{{"{KIND_TAG[k]}", {_lab_col(KINDS[k][2])}}})' for k in used_k)
    java2 = f"""package roundshift.client;

import java.util.Map;

/** 이름표 글자·색 — tools/make_assets.py가 만듦(손으로 고치지 말 것). 그리기는 AmmoLabels */
final class LabelData {{
    /** 구경 id → [이름표, 줄인 이름표] */
    static final Map<String, String[]> CAL = Map.ofEntries(
{cal_lines}
    );
    /** 종류 id → [이름표, 글자 색 0xRRGGBB] */
    static final Map<String, Object[]> KIND = Map.ofEntries(
{kind_lines}
    );

    private LabelData() {{}}
}}
"""
    open(os.path.join(ROOT, "src", "roundshift", "client", "LabelData.java"), "w", encoding="utf-8").write(java2)
    # 미리보기 시트
    sheet = Image.new("RGBA", (64 * 12, 64 * ((len(variants) + 11) // 12)), (139, 139, 139, 255))
    for n, (i, *_r) in enumerate(variants):
        im = Image.open(os.path.join(A, "textures", "item", f"{i}.png")).resize((64, 64), Image.NEAREST)
        sheet.alpha_composite(im, ((n % 12) * 64, (n // 12) * 64))
    sheet.save(os.path.join(ROOT, "tools", "preview_sheet.png"))
    print(len(variants), "variants")


if __name__ == "__main__":
    main()
