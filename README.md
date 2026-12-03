# Roundshift

TaCZ 총의 **변형탄** 모드 (NeoForge 1.21.1, MIT). 모드 ID `roundshift`.

## 지금 버전 0.1.0 (뼈대)
- 변형탄 77종 아이템 `roundshift:<종류>_<구경>` — 할로포인트·철갑·소이·아음속·+P·예광 + 구경별 특수탄(산탄·슬러그·플레셰트·최루·연막·고폭·폭발·유인 유탄) + 속성탄 5종(출혈·맹독·부식·공포·속박)
- 구경 데이터 `data/roundshift/roundshift_calibers/<구경>.json`: `{"base": [TaCZ 기본 탄 id...], "variants": [변형탄 id...]}` — 데이터팩으로 기본 탄 id를 더하거나 바꿀 수 있음. 수치(stats)는 다음 단계
- 그림: 32×32, 탄 여러 발을 세운 모습 + 이름표(구경·종류 글자, 아래 줄 = 종류 색). 구경 모양 6가지(권총·소총·대구경·산탄·40mm·화살) + 종류 색 띠 14가지(HP 노랑·AP 검정·소이 빨강·아음속 하늘·특수 초록·고폭 주황·출혈 진홍·맹독 보라·부식 올리브·공포 흰색·속박 청록·+P 금색·예광 분홍·유인 갈색), 전부 `tools/make_assets.py`가 그림
- 아직 총에 넣고 쏘는 기능은 없음 → 다음 버전에서 thecity_compat의 탄 바꿔 끼우기(R 꾹 휠)를 옮겨 옴(그때 compat에서 같은 기능을 뺌)

## 빌드
```
python3 tools/make_assets.py      # 그림·모델·이름·데이터·Variants.java 다시 만들기
./build.sh <jar 폴더>               # roundshift.jar (MC srg jar, NeoForge client jar 등)
```

## 파일
| 파일 | 역할 |
|---|---|
| `src/roundshift/Roundshift.java` | 시작점, 아이템·창작 탭 등록, 변형탄 아이템(설명칸: 구경·종류) |
| `src/roundshift/Variants.java` | 변형탄 목록(스크립트가 만듦) |
| `tools/make_assets.py` | 목록 표(구경·종류·한 칸 개수)·그림·모델·한/영 이름·구경 데이터 |
