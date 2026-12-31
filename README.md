# Roundshift

TaCZ 총의 **변형탄** 모드 (NeoForge 1.21.1, MIT). 모드 ID `roundshift`.

## 지금 버전 0.7.7 (아래 목록은 0.2.0 기준, 바뀐 것은 CHANGELOG)
- 0.7.8: 조작 설정 Roundshift 탭 — 탄 휠 키(꾹 누르기 / 바로 누르기)
- 0.7.7: TaCZ: Magazines 지원(선택 연동) — 탄창에 변형탄, 탄창 총은 R 꾹 = 탄창 고르기
- 0.7.6: 열화우라늄탄 5종(.308 · 7.62x54R · .338 · .416 · .50 BMG) — 201종
- 0.7.5: 고른 탄이 없고 다른 탄만 있으면 R 꾹 안내
- 0.7.4: TaCZ 탄통(탄약 보관함 블록)에 변형탄 보관
- 0.7.3: Applied Ammo Box(AE2 무선 탄박스)에서 변형탄 장전(선택 연동)
- 0.7.2: 5단계 수치(철갑·폭발 등) · 출혈 터짐·맹독 = 고정 + 최대 체력 % · 40mm 소이 불장판
- 0.7.1: 탄 이름표를 그림에서 빼고 게임이 아이콘 왼쪽 위에 작은 글씨로 씀(개수 숫자와 안 겹침)
- 0.7.0: 새 구경 3종(10mm · 9x39 · 6.5 크리드무어) 기본 탄 + 변형탄 20종(196종), 설정 `extra_calibers`(auto = 쓰는 총이 있을 때만)
- 0.6.2: 첫 배포 준비(mods.toml·로고·`docs/` 소개글·탄 능력치 표)
- 0.6.1: check 폭발 기준 = 기본 탄의 2배
- 0.6.0: 예광 없앰 → 이중탄(탄두 2개) · 스마트탄(머리 쪽으로 휨, BulletMixin)
- 0.5.5: 공중폭발 감지 3칸(길 전체) · 최루·연막·유인·조명 직격 1 · 조명탄 15칸
- 0.5.4: 예광 쏜 곳 3.5칸 비움 · 조명탄 20칸 · 색 칸 크게
- 0.5.3: 취약 .22 → .45 · 테두리 안 색 칸
- 0.5.2: 처형 = 맞고 나서 바로 · 예광이 총알 길을 따라감 · 조명탄 30칸 · 출혈 터짐 효과·범위 · 고폭·둔화 유탄 수치 · 테두리 굵게
- 0.5.1: 안 터져야 할 유탄 폭발 끄기 · 조명탄 공중 신관·넓은 빛 · 출혈 터짐 · 특수탄 연보라 테두리 · 예광 레이저(`client/TracerRender.java`) · 누적·처형 머리 위 표시
- 0.5.0: 자체 효과(출혈 중첩·맹독·취약·둔화·감전 + 아이콘, `Effects.java`) · 전격 연쇄 · 처형 · 누적 · 기동 · 조명 빛(`FlareLights.java`) · 보스 줄이기·면역 표(설정 `boss_effect_scale`·`boss_immune`·`miniboss_tag`) · 몹 머리 위 아이콘(`client/EffectIcons.java`) · .50 AP 사보 그림 · 7.92 이름표 → 8MM
- 0.4.0: 종류 정리·id 바꿈(venom·slow·vuln·shock·multi), 새 종류 13개(철갑소이·매치·하드캐스트·경량·침투·누적·기동·다목적·폭발·조명·공중폭발·과부하·처형), 176종, 예광 궤적, MPE 안 씀(꼭 필요한 모드 = TaCZ 하나), 휠 2페이지 "특수"
- 0.3.8: 작업대 "오류" 고침(`gunpack_info.json`), .50 AE 산탄 → .357·.500 스네이크샷(129종), 순서 정리(작업대·창작 탭), 대구경 그림 구분, 해금 표(설정 `unlock_prefix`, 기본 꺼짐, 랭크 = 구경 데이터 `unlock`) · 0.3.5: 탄 32칸 픽셀 + 이름표 256, 질감 줄임 · 0.3.4: 그림 256 사실풍 2(색 톤·그림자·각도·질감) · 0.3.3: 그림 256 사실풍 · 0.3.2: 그림 32×32 픽셀, 구경 25개·변형탄 112종 · 0.3.1: JEI 변형탄 → 총 · 0.3.0: 아음속탄 → 분열탄, 기본탄 그림 설정 `base_ammo_icons`, 탄약 작업대 제작법 83개 + 변형탄 탭 4개
- 변형탄 72종 아이템 `roundshift:<종류>_<구경>` — 할로포인트·철갑·소이·아음속·+P·예광 + 구경별 특수탄(산탄·슬러그·플레셰트·최루·연막·고폭·유인 유탄) + 속성탄 5종(출혈·맹독·부식·공포·속박)
- 구경 데이터 `data/roundshift/roundshift_calibers/<구경>.json`: `{"base": [TaCZ 기본 탄 id...], "variants": [변형탄 id...]}` — 데이터팩으로 기본 탄 id를 더하거나 바꿀 수 있음
- 종류 데이터 `data/roundshift/roundshift_kinds/<종류>.json`: `modifiers`(TaCZ 부착물 수치 형식: damage·armor_ignore·pierce·knockback·ammo_speed·inaccuracy·ignite·explosion…), `caliber_modifiers`({"구경": {…}} 덮어쓰기), `bullet_amount`, `effects`([{id, fallback, seconds, amplifier}]), `pierce_falloff`, `property`(속성탄 = 휠 2페이지)
- 설정 `config/roundshift.properties`: `noise_mode = auto`(기본, Mob Senses 있으면 그걸로·없으면 바닐라 진동) | `mobsenses` | `vanilla` | `off`
- R 꾹 휠(2페이지), 장전·탄 빼기·버리기·탄박스, 총 이름 [종류], 설명칸 수치, 맞으면 효과·관통 감쇠
- 그림: 32×32, 탄 여러 발을 세운 모습 + 이름표(구경·종류 글자, 아래 줄 = 종류 색). 구경 모양 5가지(권총·소총·대구경·산탄·40mm) + 종류 색 띠 14가지(HP 노랑·AP 검정·소이 빨강·아음속 하늘·특수 초록·고폭 주황·출혈 진홍·맹독 보라·부식 올리브·공포 흰색·속박 청록·+P 금색·예광 분홍·유인 갈색), 전부 `tools/make_assets.py`가 그림
- thecity_compat 0.7.0 이상과 같이 씀(0.6.x 이하 compat에도 탄 바꾸기가 있어 겹침)

## 빌드
```
python3 tools/make_rounds_doc.py  # docs/ROUNDS.md · ROUNDS_KO.md (탄 능력치 표)
python3 tools/make_logo.py        # res/logo.png · docs/logo.png
python3 tools/make_assets.py      # 그림·모델·이름·데이터·Variants.java 다시 만들기
./build.sh <jar 폴더> <TaCZ·Mixin 폴더> <gson jar>   # roundshift.jar
```
- jar 폴더(12-21 확인): D PC `curseforge\minecraft\Install\libraries`에서 `neoforge-21.1.265-client.jar` · `neoforge-21.1.265-universal.jar` · `client-1.21.1-20240808.144430-srg.jar` + brigadier · datafixerupper · guava(+failureaccess) · joml · fastutil · log4j-api · slf4j-api · bus · fancymodloader loader · netty(buffer·common·transport·handler) · authlib · logging · night-config(core·toml) · commons-lang3 · lwjgl(+glfw·opengl) · jopt-simple · jsr305 · gson · **mixinextras-neoforge**(universal jar 안 `META-INF/jarjar/`에서 꺼냄, 0.7.7부터) · **mergetool-api**(없으면 javac가 ClassCastException으로 죽음). TaCZ·Mixin 폴더 = tacz jar · sponge-mixin · jei

## 파일
| 파일 | 역할 |
|---|---|
| `src/roundshift/Roundshift.java` | 시작점, 아이템·창작 탭 등록, 변형탄 아이템(TaCZ 탄으로 동작, 설명칸: 구경·종류) |
| `src/roundshift/RoundData.java` | 구경·종류 데이터 읽기·보내기, 총에 고른 탄, 서버 탄 바꾸기, TaCZ 부착물 계산에 수치 넣기 |
| `src/roundshift/HitEffects.java` | 맞았을 때: 관통 감쇠, 분열 파편(0.3.0), 상태이상(보스 제외) |
| `src/roundshift/client/AmmoLabels.java` | 0.7.1: 탄 아이콘 위쪽 이름표(아이템 장식). 글자·색 표 = `client/LabelData.java`(make_assets가 만듦) |
| `src/roundshift/Workbench.java` | 탄약 작업대 변형탄 탭 5개(0.3.0, 유탄 탭 0.3.8) |
| `src/roundshift/client/BaseAmmoIcons.java` | TaCZ 기본 탄 인벤토리 아이콘 → Roundshift 그림(설정 `base_ammo_icons`, 0.3.0) |
| `src/roundshift/client/WheelClient.java` · `WheelScreen.java` · `WheelKeys.java` | 휠 키(조작 설정 탭), R 짧게/꾹, 원형 휠 2페이지 |
| `src/roundshift/mixin/*` | TaCZ에 끼어드는 곳: 탄·탄박스 판정, 탄 아이템 만들기, 탄 빼기·버리기, 부착물 계산, 총알 표시, 펠릿 수, 총 이름, 설명칸, R 키 |
| `src/roundshift/MagazinesBridge.java` · `mixin/magazines/*` | 0.7.7: TaCZ: Magazines 연동(그 모드가 있을 때만). 그 모드가 업데이트되면 여기 이름들이 맞는지 다시 확인 |
| `src/roundshift/Variants.java` | 변형탄 목록(스크립트가 만듦) |
| `tools/make_assets.py` | 목록 표(구경·종류·한 칸 개수)·그림·모델·한/영 이름·구경 데이터·기본탄 그림·작업대 제작법(0.3.0) |

## docs/ (배포)
| 파일 | 내용 |
|---|---|
| `CURSEFORGE.md` | CurseForge 소개글(영 + 한) |
| `ROUNDS.md` · `ROUNDS_KO.md` | 탄 역할·능력치 전체 표(스크립트가 만듦) |
| `CHANGELOG_EN_<버전>.txt` · `CHANGELOG_KO_<버전>.txt` | CurseForge 파일 변경 내역 |
| `logo.png` | CurseForge 로고 512 |
