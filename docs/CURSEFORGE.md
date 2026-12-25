# Roundshift

**Ammo variants for TaCZ guns.** Load hollow points for soft targets, AP for armored ones, duplex rounds for crowds, smart rounds that bend toward a head — and switch between them in the middle of a fight with a radial wheel.

> **Beta.** Everything works, but the numbers are not final. Balance and recipes will be tuned before 1.0.0.

## Features
- **176 rounds across 30 calibers**: every pistol, rifle, large-caliber, shotgun and 40mm grenade caliber of the TaCZ default gun pack, plus .416 Barrett and the Applied Armorer gun pack.
- **Each caliber has its own personality.** Small rounds (pistol, PDW) get more utility effects, big rounds (magnum, .338, .50 BMG) get damage tools like match, overload, execution and explosive rounds.
- **Radial wheel**: tap **R** to reload as usual, **hold R** to open the wheel. Page 1 shows the caliber's rounds with how many you carry, the **Special** slot opens page 2. Release R to load the round you point at — the rounds left in the magazine come back to you.
- **Special rounds** (page 2, lilac border): Bleeding, Venom, Exposing, Slowing, Shock and Execution. All of them are Roundshift's own effects with their own icons, shown over the mob's head.
- **Bosses are not immune** — they take effects scaled down. Full immunity only where it makes sense (Wither and Wither Skeleton ignore Venom), configurable.
- **Crafting**: TaCZ ammo workbench, in five Roundshift tabs (pistol, rifle, large, special, grenade).
- **Tooltip and wheel stats** show damage, blast, armor pen., pierce and headshot changes in green (better) or red (worse).
- **JEI** (optional): press **U** on a round to see every gun that can fire it.
- **Mob Senses** (optional): +P and overload rounds are loud enough to be heard as explosions, the decoy grenade rings. Without Mob Senses, vanilla vibrations are used.
- **[TaCZ] Applied Ammo Box** (optional): the wireless ammo box pulls the round you selected from your ME network, not just the base ammo.
- Rounds for a caliber that no installed gun pack uses are hidden automatically.

## Rounds
| Round | Pick it for |
|---|---|
| Hollow Point | Soft targets — a little more damage and a flinch, weak against armor, no pierce |
| AP | Armored targets — ignores armor, pierces |
| API | AP + incendiary in one round |
| Fragmenting | Packs — fragments spray behind the target |
| +P | Raw damage — harder and faster, but loud |
| Match | Headshots — tighter spread, bigger headshot bonus |
| Hard Cast | Stopping power — shoves mobs back, even knockback-resistant ones |
| Lightweight / Penetrator | 4.6mm — half recoil / pierce a whole line |
| Stacking / Swift | 5.7mm — damage grows with fast follow-up hits / speed burst on kill |
| Duplex | Crowds at short to mid range — two projectiles per shot |
| Smart | Easy headshots at range — bends toward the nearest mob's head |
| Incendiary | Sets mobs on fire (40mm: fire burst) |
| Snake Shot / Slug / Flechette | Revolver shotshell / accurate shotgun slug / armor-piercing darts |
| HE / Multipurpose / Explosive | Big blast / pierce + fire + blast / small blast on hit |
| Tear Gas / Smoke / Decoy / Illumination / Airburst | 40mm utility: gas cloud, smoke, lure, light up the night, proximity fuse |
| Overload | Top-tier damage, pierce and velocity, massive recoil (gold border) |
| Bleeding · Venom · Exposing · Slowing · Shock · Execution | Special rounds: stacking bleed that bursts, poison that hits undead, +damage taken, slow, chain lightning that locks mobs in place, instant kill at low health |

**Full table with every number and the round list per caliber:** [ROUNDS.md](https://github.com/deekeo-mods/thecity-Roundshift/blob/main/docs/ROUNDS.md)

## Requirements
- Minecraft 1.21.1 · NeoForge
- **TaCZ (Timeless and Classics Zero) 1.2.0 or newer** — required
- Optional: JEI, Mob Senses, [TaCZ] Applied Ammo Box, Applied Armorer gun pack

## Config (`config/roundshift.properties`)
- `noise_mode` — `auto` (Mob Senses if installed, otherwise vanilla vibrations) · `mobsenses` · `vanilla` · `off`
- `base_ammo_icons` — draw the TaCZ base ammo icons in the Roundshift style (`true`) or keep TaCZ's (`false`)
- `boss_effect_scale` — how strongly bosses (`c:bosses`) take effects, 0–1 (default 0.4)
- `boss_immune` — mob/round pairs that are fully immune (default: Wither and Wither Skeleton ↔ Venom)
- `miniboss_tag` — entities with this tag are locked by Shock for a shorter time
- `unlock_prefix` — for modpacks: empty (default) = every round can be crafted. Set a player-tag prefix to lock rounds behind ranks.

## License
MIT

AI disclosure: the code, round textures, effect icons and logo were made with AI assistance (Claude) — the textures, icons and logo are drawn by scripts, not by an AI image generator.

Bug reports and ideas are welcome.

**Next:** 1.0.0 — final balance numbers and recipes.

---

# Roundshift (한국어)

**TaCZ 총의 변형탄 모드.** 맨몸 상대엔 할로포인트, 방어구엔 철갑, 떼에는 이중탄, 머리로 휘는 스마트탄 — 싸우는 중에 원형 휠로 바꿔 끼웁니다.

> **베타.** 기능은 다 되지만 숫자는 아직 확정이 아닙니다. 밸런스·제작법은 1.0.0 전에 다듬습니다.

## 기능
- **30개 구경, 탄 176종**: TaCZ 기본 총기팩의 권총·소총·대구경·샷건·40mm 유탄 구경 전부 + .416 Barrett · Applied Armorer 총기팩.
- **구경마다 성격이 다름.** 작은 탄(권총·PDW)은 유틸 효과가 많고, 큰 탄(매그넘·.338·.50 BMG)은 매치·과부하·처형·폭발 같은 딜 기능.
- **원형 휠**: **R 짧게** = 평소처럼 장전, **R 꾹** = 휠. 1페이지에 그 구경 탄과 가진 개수, **특수** 칸을 누르면 2페이지. R을 떼면 가리킨 탄으로 바꿔 장전 — 탄창에 남은 탄은 돌려받습니다.
- **특수 탄**(2페이지, 연보라 테두리): 출혈·맹독·취약·둔화·전격·처형. 전부 Roundshift 자체 효과이고 아이콘이 몹 머리 위에 보입니다.
- **보스도 면역이 아님** — 줄여서 받습니다. 완전 면역은 말이 되는 곳만(위더·위더 스켈레톤은 맹독 면역), 설정으로 바꿀 수 있음.
- **제작**: TaCZ 탄약 작업대, Roundshift 탭 5개(권총·소총·대구경·특수·유탄).
- **설명칸·휠 수치**: 피해·폭발·방어 무시·관통·헤드샷 변화를 좋으면 초록, 나쁘면 빨강으로.
- **JEI**(선택): 탄에 **U** → 그 탄을 쓰는 총 목록.
- **Mob Senses**(선택): +P·과부하 탄은 폭발 소리처럼 크게 들리고, 유인 유탄이 울립니다. 없으면 바닐라 진동을 씀.
- **[TaCZ] Applied Ammo Box**(선택): 무선 탄박스가 기본 탄뿐 아니라 고른 변형탄도 ME 저장망에서 꺼내 장전합니다.
- 깔린 총기팩이 안 쓰는 구경의 탄은 자동으로 숨겨짐.

## 탄 종류
| 종류 | 언제 골라? |
|---|---|
| 할로포인트 | 맨몸 상대 — 피해 조금 ↑·멈칫, 방어구에 약하고 관통 없음 |
| 철갑 | 방어구 상대 — 방어 무시, 관통 |
| 철갑소이 | 철갑 + 소이를 한 발에 |
| 분열 | 뭉친 적 — 맞은 몹 뒤로 파편 |
| +P | 순수 피해 — 세고 빠르지만 소리가 큼 |
| 매치 | 헤드샷 — 퍼짐 ↓, 헤드샷 배율 ↑ |
| 하드캐스트 | 저지력 — 넉백 저항 몹도 밀어냄 |
| 경량 / 침투 | 4.6mm — 반동 절반 / 한 줄을 다 뚫음 |
| 누적 / 기동 | 5.7mm — 연속으로 맞힐수록 셈 / 잡으면 잠깐 빨라짐 |
| 이중 | 가까운·중간 거리의 떼 — 한 발에 탄두 2개 |
| 스마트 | 먼 거리 헤드샷 — 가장 가까운 몹 머리 쪽으로 휨 |
| 소이 | 불 붙이기(40mm: 불 폭발) |
| 스네이크샷 / 슬러그 / 플레셰트 | 리볼버 산탄 / 정확한 샷건 한 발 / 방어 무시 화살촉 |
| 고폭 / 다목적 / 폭발 | 큰 폭발 / 관통 + 불 + 폭발 / 맞은 곳 작은 폭발 |
| 최루 / 연막 / 유인 / 조명 / 공중폭발 | 40mm 유틸: 가스, 연막, 몹 끌기, 밤 밝히기, 근접 신관 |
| 과부하 | 최상급 피해·관통·탄속, 반동 엄청남(금색 테두리) |
| 출혈 · 맹독 · 취약 · 둔화 · 전격 · 처형 | 특수 탄: 쌓이다 터지는 출혈, 언데드에도 드는 독, 받는 피해 ↑, 느려짐, 튀면서 묶는 전기, 체력 적으면 바로 처형 |

**모든 숫자와 구경별 탄 목록 전체 표:** [ROUNDS_KO.md](https://github.com/deekeo-mods/thecity-Roundshift/blob/main/docs/ROUNDS_KO.md)

## 필요한 것
- Minecraft 1.21.1 · NeoForge
- **TaCZ 1.2.0 이상** — 필수
- 선택: JEI, Mob Senses, [TaCZ] Applied Ammo Box, Applied Armorer 총기팩

## 설정 (`config/roundshift.properties`)
- `noise_mode` — `auto`(Mob Senses 있으면 그걸로, 없으면 바닐라 진동) · `mobsenses` · `vanilla` · `off`
- `base_ammo_icons` — TaCZ 기본 탄 아이콘도 Roundshift 그림으로(`true`) / TaCZ 그대로(`false`)
- `boss_effect_scale` — 보스(`c:bosses`)가 효과를 받는 세기, 0~1(기본 0.4)
- `boss_immune` — 완전 면역인 몹/탄 짝(기본: 위더·위더 스켈레톤 ↔ 맹독)
- `miniboss_tag` — 이 태그가 있는 몹은 전격에 짧게 묶임
- `unlock_prefix` — 모드팩용: 비우면(기본) 전부 제작 가능. 플레이어 태그 접두사를 넣으면 랭크별로 잠금.

## 라이선스
MIT

AI 사용 안내: 코드·탄 그림·효과 아이콘·로고는 AI(Claude)의 도움으로 만들었습니다 — 그림·아이콘·로고는 AI 그림 생성기가 아니라 스크립트로 그렸습니다.

버그나 아이디어 제보 바랍니다.

**다음:** 1.0.0 — 밸런스 숫자·제작법 확정.
