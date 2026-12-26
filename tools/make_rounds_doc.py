"""docs/ROUNDS.md (English) + docs/ROUNDS_KO.md (한국어): 탄 종류별 역할·능력치 표.

숫자는 res/data/roundshift/roundshift_kinds/*.json · roundshift_calibers/*.json 에서 그대로 읽음
(손으로 옮겨 적지 않음 → 데이터를 바꾸면 이 스크립트만 다시 돌리면 됨). 역할 글만 아래 ROLE 표에 직접 씀.

    python3 tools/make_rounds_doc.py
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
import make_assets as M  # noqa: E402  (구경 표·이름·순서·해금 표)

ROOT = os.path.join(os.path.dirname(__file__), "..")
KD = os.path.join(ROOT, "res", "data", "roundshift", "roundshift_kinds")
CD = os.path.join(ROOT, "res", "data", "roundshift", "roundshift_calibers")
OUT = os.path.join(ROOT, "docs")

KIND = {f[:-5]: json.load(open(os.path.join(KD, f), encoding="utf-8")) for f in os.listdir(KD) if f.endswith(".json")}
CAL = {f[:-5]: json.load(open(os.path.join(CD, f), encoding="utf-8")) for f in os.listdir(CD) if f.endswith(".json")}
CINFO = {c[0]: c for c in M.CALIBERS}
PAGE2 = [k for k in M.KIND_ORDER if KIND.get(k, {}).get("property")]
PAGE1 = [k for k in M.KIND_ORDER if k in KIND and k not in PAGE2]

# 역할 = "언제 이걸 골라?" (설계 02.B 기준). (영어, 한국어)
ROLE = {
    "hp": ("Soft targets. A little more damage, a small flinch, but armor hurts it and it never pierces.",
           "맨몸 상대. 피해 조금 ↑·살짝 멈칫, 대신 방어구에 약하고 관통 없음."),
    "ap": ("Armored targets and lines of mobs. Ignores a big part of armor and pierces.",
           "방어구 입은 상대·줄 선 몹. 방어를 많이 무시하고 뚫고 나감."),
    "api": ("AP and incendiary in one round, each a bit weaker than on its own.",
            "철갑 + 소이를 한 발에. 둘 다 따로 쓸 때보다 조금씩 약함."),
    "frag": ("Packs. Fragments spray out behind the mob you hit.",
             "뭉친 적. 맞은 몹 뒤쪽으로 파편이 퍼짐."),
    "plusp": ("Raw damage. Hits much harder and flies faster, but it is loud.",
              "순수 피해. 훨씬 세고 빠르지만 소리가 큼."),
    "match": ("Headshots. Tighter spread, faster round, bigger headshot bonus.",
              "헤드샷. 퍼짐 ↓·탄속 ↑·헤드샷 배율 ↑."),
    "hardcast": ("Stopping power. Shoves mobs back hard, even knockback-resistant ones.",
                 "저지력. 넉백 저항 있는 몹도 크게 밀어냄."),
    "light": ("Control. Half the recoil for a little less damage.",
              "조작. 반동 절반, 대신 피해 조금 ↓."),
    "penetrator": ("Lines of mobs. Pierces three more targets with no damage loss.",
                   "일렬로 선 몹. 3마리 더 뚫고, 뚫어도 피해가 안 줄어듦."),
    "du": ("Armored mobs in a line. Ignores almost all armor and goes through several mobs, but each hit is weak.",
           "방어구 입고 줄 선 몹. 방어를 거의 다 무시하고 여러 마리를 뚫지만 한 발은 약함."),
    "stacking": ("Bursting one target. Each quick follow-up hit deals more.",
                 "한 놈 집중. 빠르게 연속으로 맞힐수록 세짐."),
    "swift": ("Moving fights. A kill gives you a short burst of speed.",
              "움직이며 싸울 때. 잡으면 잠깐 빨라짐."),
    "duplex": ("Crowds at short to mid range. Two projectiles per shot with a little spread.",
               "가까운·중간 거리의 떼. 한 발에 탄두 2개, 살짝 퍼짐."),
    "smart": ("Easy headshots at range. The round bends toward the nearest mob's head.",
              "먼 거리 헤드샷. 가장 가까운 몹 머리 쪽으로 휨."),
    "incendiary": ("Damage over time. Sets mobs on fire (grenades: a fire burst, 40mm also burning ground).",
                   "지속 피해. 몹에 불을 붙임(유탄은 불 폭발, 40mm는 불장판도)."),
    "snake": ("Close range with a revolver. Turns the round into a small shotgun blast.",
              "리볼버로 근거리. 탄 한 발이 작은 산탄이 됨."),
    "slug": ("Range with a shotgun. One heavy, accurate projectile.",
             "샷건으로 먼 거리. 무겁고 정확한 한 발."),
    "flechette": ("Armored targets with a shotgun. Darts that ignore armor and pierce.",
                  "샷건으로 방어구 상대. 방어를 무시하고 뚫는 화살촉."),
    "he": ("Big area damage. Stronger direct hit and blast than the base grenade.",
           "큰 범위 피해. 기본 유탄보다 직격·폭발 모두 셈."),
    "multi": ("Everything at once (Raufoss style): pierce, fire and a small blast. Expensive.",
              "다 한 번에(라우포스식): 관통 + 불 + 작은 폭발. 비쌈."),
    "explosive": ("A small explosion where it hits. Smaller than a grenade.",
                  "맞은 곳에서 작은 폭발. 유탄보다 작음."),
    "tear_gas": ("Crowd control. A gas cloud that slows, blinds and weakens (players too).",
                 "군중 제어. 느려짐·실명·나약함 가스(사람도 걸림)."),
    "smoke": ("Breaking line of sight. A large smoke cloud.",
              "시야 끊기. 큰 연막."),
    "decoy": ("Pulling mobs away. A beeping stick that hostile mobs walk to.",
              "몹 끌어내기. 삑삑 막대로 적대 몹이 걸어감."),
    "flare": ("Lighting the night. Fire it up: it bursts in the air and lights a wide area.",
              "밤 밝히기. 하늘로 쏘면 공중에서 터져 넓게 밝힘."),
    "airburst": ("Mobs behind cover. Explodes when it passes close to a mob.",
                 "엄폐한 몹. 몹 옆을 지나가면 터짐."),
    "overload": ("Top-tier damage. Huge damage, pierce and speed, with massive recoil.",
                 "최상급 피해. 피해·관통·탄속 크게 ↑, 반동 엄청남."),
    "bleed": ("Long fights. Bleeding stacks with each hit and bursts at the top stack.",
              "긴 싸움. 맞힐 때마다 출혈이 쌓이다 끝에서 터짐."),
    "venom": ("Undead and tough mobs. Strong poison damage that also works on undead.",
              "언데드·단단한 몹. 언데드에게도 들어가는 센 독."),
    "vuln": ("Team or follow-up damage. The target takes more damage from everything.",
             "팀·이어지는 공격. 맞은 몹이 모든 피해를 더 받음."),
    "slow": ("Kiting. Slows movement and attack speed.",
             "거리 벌리기. 이동·공격 속도 ↓."),
    "shock": ("Crowds. Chains to nearby mobs and locks them in place.",
              "떼. 근처 몹으로 튀고 그 자리에 묶음."),
    "execute": ("Finishing. Instantly kills a mob left at low health.",
                "마무리. 체력이 적게 남은 몹을 바로 처형."),
}

L = {  # 표 머리글·짧은 말 (영어, 한국어)
    "kind": ("Round", "종류"), "role": ("Pick it for", "언제 골라?"), "dmg": ("Damage", "피해"),
    "armor": ("Armor pen.", "방어 무시"), "pierce": ("Pierce", "관통"), "handling": ("Handling", "다루기"),
    "effect": ("Special effect", "특수 효과"), "where": ("Calibers", "구경"),
    "none": ("none", "없음"), "fixed": ("fixed", "고정"), "spread": ("spread", "퍼짐"), "ads": ("ADS spread", "조준 퍼짐"),
    "recoil": ("recoil", "반동"), "speed": ("velocity", "탄속"), "head": ("headshot", "헤드샷"),
    "kb": ("knockback", "넉백"), "loud": ("loud (counts as an explosion for Mob Senses)", "소리 큼(Mob Senses: 폭발 소리)"),
    "per_pierce": ("per mob pierced", "뚫을 때마다"), "no_loss": ("no loss when piercing", "뚫어도 안 줄어듦"),
    "blast": ("blast", "폭발"), "radius": ("radius", "반경"), "noblast": ("no explosion", "안 터짐"),
    "proj": ("projectiles", "탄두"),
}


def t(key, lang):
    return L[key][lang]


def num(x):
    return ("%g" % x)


def mult(v, lang):
    """TaCZ 수치 하나: multiplier / addend / function(y = n) → 글"""
    if v is None:
        return "—"
    if "function" in v:
        return num(float(v["function"].split("=")[1])) + " (" + t("fixed", lang) + ")"
    out = []
    if "multiplier" in v:
        out.append("×" + num(v["multiplier"]))
    if "addend" in v:
        a = v["addend"]
        out.append(("+" if a >= 0 else "") + num(a))
    return " ".join(out) or "—"


def cal_name(c, lang):
    kp, _ks, _kc, ep, _es, _ec = M.NAMES[c]
    return ep if lang == 0 else kp


def cals_with(k, lang):
    return [cal_name(c, lang) for c in M.CAL_ORDER if c in CAL and any(v == f"roundshift:{k}_{c}" for v in CAL[c]["variants"])]


def cal_override(k, key, lang):
    """caliber_modifiers 안의 같은 수치 → ' (.338·.50 BMG +2)'"""
    cm = KIND[k].get("caliber_modifiers", {})
    groups = {}
    for c, mods in cm.items():
        if key in mods:
            groups.setdefault(json.dumps(mods[key], sort_keys=True), []).append(c)
    parts = []
    for v, cs in groups.items():
        names = ", ".join(cal_name(c, lang) for c in M.CAL_ORDER if c in cs)
        parts.append(f"{names}: {mult(json.loads(v), lang)}")
    return (" (" + "; ".join(parts) + ")") if parts else ""


def dmg_col(k, lang):
    m = KIND[k]["modifiers"]
    s = mult(m.get("damage"), lang) if "damage" in m else "×1"
    return s + cal_override(k, "damage", lang)


def armor_col(k, lang):
    m = KIND[k]["modifiers"]
    if "armor_ignore" not in m:
        return "—"
    v = m["armor_ignore"]
    if "addend" in v:
        return "+" + num(round(v["addend"] * 100)) + "%p"
    return mult(v, lang)


def pierce_col(k, lang):
    d = KIND[k]
    m = d["modifiers"]
    if "pierce" not in m:
        return "—"
    v = m["pierce"]
    if "function" in v and float(v["function"].split("=")[1]) <= 1:
        s = t("none", lang)
    else:
        s = mult(v, lang)
    s += cal_override(k, "pierce", lang)
    if "pierce_falloff" in d and s != t("none", lang):
        f = d["pierce_falloff"]
        drop = f"−{num(round((1 - f) * 100))}%"
        s += ", " + (t("no_loss", lang) if f >= 1 else (f"{drop} {t('per_pierce', lang)}" if lang == 0 else f"{t('per_pierce', lang)} {drop}"))
    return s


def handling_col(k, lang):
    d = KIND[k]
    m = d["modifiers"]
    out = []
    if "head_shot" in m:
        out.append(f"{t('head', lang)} {mult(m['head_shot'], lang)}")
    if "inaccuracy" in m:
        out.append(f"{t('spread', lang)} {mult(m['inaccuracy'], lang)}")
    if "aim_inaccuracy" in m:
        out.append(f"{t('ads', lang)} {mult(m['aim_inaccuracy'], lang)}")
    if "ammo_speed" in m:
        out.append(f"{t('speed', lang)} {mult(m['ammo_speed'], lang)}")
    if "recoil" in m:
        out.append(f"{t('recoil', lang)} {mult(m['recoil']['pitch'], lang)}")
    if "knockback" in m:
        out.append(f"{t('kb', lang)} {mult(m['knockback'], lang)}")
    if d.get("shot_noise") == "explode":
        out.append(t("loud", lang))
    return "<br>".join(out) or "—"


def blast(v, lang):
    if not v or not v.get("explode"):
        return t("noblast", lang)
    return f"{t('blast', lang)} {mult(v.get('damage'), lang)}, {t('radius', lang)} {mult(v.get('radius'), lang)}"


def sec(x, lang):
    return f"{num(x)}s" if lang == 0 else f"{num(x)}초"


def effect_col(k, lang):  # noqa: C901 — 종류마다 한 줄
    d = KIND[k]
    m = d["modifiers"]
    E = lang == 0
    if k == "frag":
        f = d["fragment"]
        return (f"{f['count']} fragments in a {f['cone']}° cone behind the target, {num(f['range'])} blocks, each ×{num(f['damage'])} of the hit (blocked by walls)" if E else
                f"맞은 몹 뒤쪽 {f['cone']}° 원뿔로 파편 {f['count']}줄·{num(f['range'])}칸, 줄마다 원래 피해 ×{num(f['damage'])}(벽에 막힘)")
    if k in ("api", "multi") or (k == "incendiary"):
        fire = d.get("fire_seconds")
        s = (f"sets on fire {sec(fire, lang)}" if E else f"불 {sec(fire, lang)}") if fire else ""
        if k == "multi":
            s += "; " + blast(m.get("explosion"), lang)
        if "caliber_area" in d:
            a = d["caliber_area"]
            cs = ", ".join(cal_name(c, lang) for c in M.CAL_ORDER if c in a)
            r = list(a.values())[0]["radius"]
            s += (f"; {cs}: fire burst, radius {num(r)}" if E else f"; {cs}: 반경 {num(r)}칸 불")
            for c, v in a.items():
                if "fire_zone" in v:
                    z = v["fire_zone"]
                    s += (f"; {cal_name(c, lang)} also leaves burning ground, radius {num(v['radius'])}, {sec(z['seconds'], lang)}: {num(z['per_second'])} + {num(z['max_health'] * 100)}% max health per second (up to {num(z['cap'])}) to mobs inside; does not stack, does not hurt players, places no fire blocks" if E else
                          f"; {cal_name(c, lang)}는 불장판도 남김: 반경 {num(v['radius'])}칸·{sec(z['seconds'], lang)}, 안의 몹 초당 {num(z['per_second'])} + 최대 체력 {num(z['max_health'] * 100)}%(최대 {num(z['cap'])}); 안 겹침·사람은 안 다침·진짜 불 블록 아님")
        return s
    if k == "hardcast":
        p = d["push"]
        return (f"push {num(p['strength'])} (also knockback-resistant mobs); bosses ×{num(p['boss_scale'])}, at most once per {sec(p['boss_cooldown'], lang)}" if E else
                f"밀기 {num(p['strength'])}(넉백 저항 몹도); 보스는 ×{num(p['boss_scale'])}, {sec(p['boss_cooldown'], lang)}에 한 번")
    if k == "stacking":
        s = d["stack"]
        return (f"+{num(s['per_hit'] * 100)}% per hit on the same mob within {sec(s['reset_seconds'], lang)}, up to +{num(s['max'] * 100)}% (shown over its head)" if E else
                f"같은 몹을 {sec(s['reset_seconds'], lang)} 안에 연속으로 맞히면 한 발마다 +{num(s['per_hit'] * 100)}%, 최대 +{num(s['max'] * 100)}%(머리 위 표시)")
    if k == "swift":
        s = d["kill_speed"]
        return (f"kill → Speed {'I' * (s['amplifier'] + 1)} for {sec(s['seconds'], lang)}" if E else
                f"잡으면 신속 {'I' * (s['amplifier'] + 1)} {sec(s['seconds'], lang)}")
    if k == "duplex":
        n = d["bullet_amount"]
        each = m["damage"]["multiplier"] / n
        return (f"{n} projectiles, each ×{num(round(each, 2))} (total ×{num(m['damage']['multiplier'])}); worse at long range" if E else
                f"탄두 {n}개, 하나 ×{num(round(each, 2))}(합 ×{num(m['damage']['multiplier'])}); 멀리 쏘면 손해")
    if k == "smart":
        h = d["homing"]
        return (f"locks the nearest mob in a {h['cone']}° cone within {h['range']} blocks (not behind walls), turns up to {num(h['turn'])}° per tick toward its head" if E else
                f"앞쪽 {h['cone']}° 원뿔·{h['range']}칸 안 가장 가까운 몹(벽 뒤 빼고) 머리 쪽으로 한 틱 {num(h['turn'])}°까지 휨")
    if k == "snake":
        n = d["bullet_amount"]
        return (f"{n} pellets (total ×{num(m['damage']['multiplier'])})" if E else f"알 {n}개(합 ×{num(m['damage']['multiplier'])})")
    if k == "slug":
        return "1 projectile" if E else "한 발"
    if k in ("he", "airburst", "explosive"):
        s = blast(m.get("explosion"), lang)
        for c, mods in d.get("caliber_modifiers", {}).items():
            pass
        if k == "explosive":
            cm = d["caliber_modifiers"]
            grp = {}
            for c, mods in cm.items():
                grp.setdefault(json.dumps(mods, sort_keys=True), []).append(c)
            for v, cs in grp.items():
                mods = json.loads(v)
                names = ", ".join(cal_name(c, lang) for c in M.CAL_ORDER if c in cs)
                s += (f"; {names}: one projectile, hit {mult(mods['damage'], lang)}, {blast(mods['explosion'], lang)}" if E else
                      f"; {names}: 한 발로, 직격 {mult(mods['damage'], lang)}, {blast(mods['explosion'], lang)}")
        if k == "airburst":
            f = d["fuse"]
            s += (f"; proximity fuse {num(f['radius'])} blocks (checks its whole path each tick), safe for the first {num(f['arm'])} blocks" if E else
                  f"; 근접 신관 {num(f['radius'])}칸(한 틱에 지나는 길 전체 감지), 처음 {num(f['arm'])}칸은 안 터짐")
        return s
    if k == "tear_gas":
        a = d["area"]
        return (f"gas cloud radius {num(a['radius'])}, {sec(a['seconds'], lang)}: Slowness II, Blindness, Weakness ({sec(3, lang)} each pulse); affects players too" if E else
                f"가스 반경 {num(a['radius'])}칸·{sec(a['seconds'], lang)}: 구속 II·실명·나약함(한 번에 {sec(3, lang)}); 사람도 걸림")
    if k == "smoke":
        a = d["area"]
        return (f"smoke radius {num(a['radius'])}, {sec(a['seconds'], lang)}; Blindness inside" if E else
                f"연막 반경 {num(a['radius'])}칸·{sec(a['seconds'], lang)}; 안에 있으면 실명")
    if k == "decoy":
        a = d["area"]
        return (f"beeping stick for {sec(a['seconds'], lang)}; hostile mobs within {a['lure_radius']} blocks walk to it; no explosion" if E else
                f"삑삑 막대 {sec(a['seconds'], lang)}; 반경 {a['lure_radius']}칸 적대 몹이 걸어감; 안 터짐")
    if k == "flare":
        f, af = d["flare"], d["air_fuse"]
        return (f"bursts in the air after {num(af['max_dist'])} blocks (or at the top of its arc); lights a {f['radius']}-block radius for {sec(f['seconds'], lang)}; no explosion" if E else
                f"{num(af['max_dist'])}칸 날아가면(또는 꼭대기에서) 공중에서 터짐; 반경 {f['radius']}칸을 {sec(f['seconds'], lang)} 밝힘; 안 터짐")
    if k == "overload":
        return ("gold border" if E else "금색 테두리")
    if k == "flechette":
        return "—"
    # 2페이지
    if k == "bleed":
        e, dot = d["effects"][0], d["dot"]
        return (f"Bleeding {sec(e['seconds'], lang)}; each hit adds a stack (timer resets); {num(dot['per_tick'] * 2)} damage/s per stack; at stack {dot['burst_at']} it bursts: {num(dot['burst_damage'])} + {num(dot['burst_max_health'] * 100)}% max health (up to {num(dot['burst_cap'])}), and {num(dot['burst_splash'] * 100)}% of that to enemies within {num(dot['burst_radius'])} blocks" if E else
                f"출혈 {sec(e['seconds'], lang)}; 맞힐 때마다 1단계씩(시간 처음부터); 단계마다 초당 {num(dot['per_tick'] * 2)}; {dot['burst_at']}단계에서 터짐: {num(dot['burst_damage'])} + 최대 체력 {num(dot['burst_max_health'] * 100)}%(최대 {num(dot['burst_cap'])}) + 반경 {num(dot['burst_radius'])}칸 적에게 그 {num(dot['burst_splash'] * 100)}%")
    if k == "venom":
        e, dot = d["effects"][0], d["dot"]
        return (f"Venom {sec(e['seconds'], lang)}: {num(dot['per_tick'])} + {num(dot['max_health'] * 100)}% max health per second (up to {num(dot['cap'])}), direct damage (works on undead)" if E else
                f"맹독 {sec(e['seconds'], lang)}: 초당 {num(dot['per_tick'])} + 최대 체력 {num(dot['max_health'] * 100)}%(최대 {num(dot['cap'])}), 직접 피해(언데드에게도 들어감)")
    if k == "vuln":
        v = d["vulnerable"]
        return (f"Exposed {sec(v['seconds'], lang)}: takes +{num(v['bonus'] * 100)}% damage from everything" if E else
                f"취약 {sec(v['seconds'], lang)}: 모든 피해 +{num(v['bonus'] * 100)}%")
    if k == "slow":
        e = d["effects"][0]
        s = (f"Slowed {sec(e['seconds'], lang)}: movement −35%, attack speed −15%" if E else
             f"둔화 {sec(e['seconds'], lang)}: 이동 −35%, 공격 속도 −15%")
        cm = d.get("caliber_modifiers", {})
        if cm:
            mods = list(cm.values())[0]
            names = ", ".join(cal_name(c, lang) for c in M.CAL_ORDER if c in cm)
            r = list(d["caliber_area"].values())[0]["radius"]
            s += (f"; {names}: hit {mult(mods['damage'], lang)}, {blast(mods['explosion'], lang)}, slows everything within {num(r)} blocks" if E else
                  f"; {names}: 직격 {mult(mods['damage'], lang)}, {blast(mods['explosion'], lang)}, 반경 {num(r)}칸 전부 둔화")
        return s
    if k == "shock":
        c = d["chain"]
        return (f"chains to up to {c['targets'] - 1} more mobs (each jump ≤ {num(c['range'])} blocks, in sight, {num(c['damage'])} damage); every mob hit is locked in place {sec(c['bind_seconds'], lang)} (can't move or attack), then immune {sec(c['immune_seconds'], lang)}; minibosses {sec(c['miniboss_seconds'], lang)}" if E else
                f"근처 몹 최대 {c['targets'] - 1}마리로 튐(한 번에 {num(c['range'])}칸 안·보이는 곳, 피해 {num(c['damage'])}); 맞은 몹 전부 {sec(c['bind_seconds'], lang)} 묶임(못 움직이고 못 때림), 풀린 뒤 {sec(c['immune_seconds'], lang)} 면역; 미니보스는 {sec(c['miniboss_seconds'], lang)}")
    if k == "execute":
        x = d["execute"]
        return (f"if the mob is at or below {num(x['below'] * 100)}% health after the hit, it is executed; bosses and players are not executed but take +{num(x['bonus'] * 100)}% damage below that line" if E else
                f"맞은 뒤 체력이 {num(x['below'] * 100)}% 이하면 바로 처형; 보스·사람은 처형 대신 그 아래에서 피해 +{num(x['bonus'] * 100)}%")
    return "—"


def kind_name(k, lang):
    return M.KIND_WORD[k][1 if lang == 0 else 0]


def table(kinds, lang, cols):
    head = [t(c, lang) for c in cols]
    lines = ["| " + " | ".join(head) + " |", "|" + "---|" * len(cols)]
    fn = {"kind": lambda k: f"**{kind_name(k, lang)}**", "role": lambda k: ROLE[k][lang], "dmg": lambda k: dmg_col(k, lang),
          "armor": lambda k: armor_col(k, lang), "pierce": lambda k: pierce_col(k, lang), "handling": lambda k: handling_col(k, lang),
          "effect": lambda k: effect_col(k, lang), "where": lambda k: ", ".join(cals_with(k, lang))}
    for k in kinds:
        lines.append("| " + " | ".join(fn[c](k).replace("|", "/") for c in cols) + " |")
    return "\n".join(lines)


def cal_table(lang):
    E = lang == 0
    head = (["Caliber", "Group", "Wheel page 1", "Page 2 (special)", "Needs"] if E else
            ["구경", "묶음", "휠 1페이지", "2페이지(특수)", "필요한 것"])
    grp = {"pistol": ("Pistol / PDW", "권총·PDW"), "rifle": ("Rifle", "소총"), "large": ("Large caliber", "대구경"),
           "shell": ("Shotgun", "샷건"), "grenade": ("Grenade", "유탄")}
    lines = ["| " + " | ".join(head) + " |", "|" + "---|" * len(head)]
    for c in M.CAL_ORDER:
        if c not in CAL:
            continue
        info = CINFO[c]
        ks = [v.split(":")[1].rsplit("_" + c, 1)[0] for v in CAL[c]["variants"]]
        p1 = [kind_name(k, lang) for k in M.KIND_ORDER if k in ks and k not in PAGE2]
        p2 = [kind_name(k, lang) for k in M.KIND_ORDER if k in ks and k in PAGE2]
        need = ("Applied Armorer gun pack" if E else "Applied Armorer 총기팩") if c.startswith("aa_") else \
               ("a gun pack with .416 Barrett" if E else ".416 Barrett 총기팩") if c == "416" else ("TaCZ default pack" if E else "TaCZ 기본 팩")
        lines.append(f"| **{cal_name(c, lang)}** | {grp[info[4]][lang]} | {', '.join(p1) or '—'} | {', '.join(p2) or '—'} | {need} |")
    return "\n".join(lines)


def doc(lang):
    E = lang == 0
    n = sum(len(CAL[c]["variants"]) for c in CAL)
    ver = M.MOD_VERSION
    intro = (f"""# Roundshift — rounds and stats

Roundshift {ver} · {n} round items · generated from the mod's data by `tools/make_rounds_doc.py`.

**How to read the numbers**
- Every number is **relative to the base round of the same caliber** (TaCZ damage comes from the gun, so a variant changes the base value, it does not set it). `×1.25` = 25% more, `+1` = one more, `fixed` = always that value.
- **Armor pen.** adds to (or multiplies) the share of armor the round ignores. `+30%p` = 30 percentage points more ignored.
- **Pierce**: how many extra mobs the round can go through.
- **Beta numbers.** Balance is not final and will change before 1.0.0.
- Hold **R** to open the wheel. Page 1 = the caliber's rounds, the **Special** slot opens page 2.
- **Bosses** (`c:bosses`) are not immune: they take effects scaled down (config `boss_effect_scale`, default 0.4: shorter durations, smaller bonuses, smaller max-health damage). Full immunity only for pairs listed in `boss_immune` (default: Wither and Wither Skeleton ↔ Venom).
- Rounds for a caliber that no installed gun pack uses are hidden.
""" if E else f"""# Roundshift — 탄 종류와 능력치

Roundshift {ver} · 탄 {n}종 · 모드 데이터에서 `tools/make_rounds_doc.py`로 만든 표.

**숫자 보는 법**
- 모든 숫자는 **같은 구경 기본 탄과 비교한 값**(TaCZ 피해는 총이 정하므로 변형탄은 그 값을 바꿀 뿐 새로 정하지 않음). `×1.25` = 25% 더, `+1` = 하나 더, `고정` = 항상 그 값.
- **방어 무시**: 방어구를 무시하는 비율에 더하거나 곱함. `+30%p` = 30%포인트 더 무시.
- **관통**: 몹 몇 마리를 더 뚫는지.
- **베타 숫자**: 밸런스는 아직 확정이 아니고 1.0.0 전에 바뀜.
- **R 꾹** = 휠. 1페이지 = 그 구경 탄, **특수** 칸 = 2페이지.
- **보스**(`c:bosses`)는 면역이 아니라 줄여서 받음(설정 `boss_effect_scale`, 기본 0.4: 시간·추가 피해·최대 체력 % 피해 줄어듦). 완전 면역은 `boss_immune` 표에 적힌 것만(기본: 위더·위더 스켈레톤 ↔ 맹독).
- 깔린 총기팩이 안 쓰는 구경의 탄은 숨겨짐.
""")
    s1 = ("## Page 1 — standard rounds\n\n" if E else "## 1페이지 — 일반 탄\n\n")
    s1b = ("### Stats\n\n" if E else "### 능력치\n\n")
    s2 = ("## Page 2 — special rounds (lilac border)\n\n" if E else "## 2페이지 — 특수 탄 (연보라 테두리)\n\n")
    s3 = ("## Rounds by caliber\n\n" if E else "## 구경별 탄 목록\n\n")
    return "\n".join([
        intro,
        s1 + table(PAGE1, lang, ["kind", "role", "where"]), "",
        s1b + table(PAGE1, lang, ["kind", "dmg", "armor", "pierce", "handling", "effect"]), "",
        s2 + table(PAGE2, lang, ["kind", "role", "dmg", "effect", "where"]), "",
        s3 + cal_table(lang), "",
    ])


def main():
    os.makedirs(OUT, exist_ok=True)
    for lang, name in ((0, "ROUNDS.md"), (1, "ROUNDS_KO.md")):
        with open(os.path.join(OUT, name), "w", encoding="utf-8", newline="\n") as f:
            f.write(doc(lang))
        print(name)


if __name__ == "__main__":
    main()
