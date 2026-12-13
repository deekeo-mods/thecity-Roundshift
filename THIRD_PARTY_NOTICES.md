# Third-party notices

None — all code, textures, names and data in Roundshift are original. (Korean below / 한국어는 아래)

- **TaCZ (Timeless and Classics Zero)** is a required dependency. No TaCZ files are included; Roundshift hooks into it with mixins and its public API.
- **Mob Senses** (optional): its public method `ServerHearing.onGameEvent` is looked up by name and called if the mod is present. No Mob Senses files or code are included.
- **JEI** (optional): used through its public plugin API. No JEI files are included.
- The round-switching and wheel code (0.2.0) was moved from thecity_compat 0.5.x by the same author (D, MIT) — not external code.
- Label text on the round textures is drawn with the DejaVu Sans Condensed Bold font (the font file is not included, only the rendered images). DejaVu font license (Bitstream Vera / Arev, free use): https://dejavu-fonts.github.io/License.html
- Since 0.5.0 every status effect is Roundshift's own; nothing points to More Potion Effects any more.

---

없음 — 코드·그림·이름·데이터 모두 직접 만듦.

- **TaCZ**: 꼭 필요한 모드. TaCZ 파일은 넣지 않음(믹스인·공개 API로 연결).
- **Mob Senses**(선택): 공개 메서드 `ServerHearing.onGameEvent`를 이름으로 찾아 부름(있을 때만). 그 모드 파일·코드는 넣지 않음.
- **JEI**(선택): 공개 플러그인 API로 연결. JEI 파일은 넣지 않음.
- 0.2.0의 탄 바꿔 끼우기·휠 코드는 같은 저자(D)의 thecity_compat(0.5.x, MIT)에서 옮겨 옴 — 외부 코드 아님.
- 탄 그림 이름표 글자는 DejaVu Sans Condensed Bold 글꼴로 그림(글꼴 파일은 넣지 않음, 그린 그림만). DejaVu 글꼴 라이선스(Bitstream Vera·Arev, 자유 사용).
- 0.5.0부터 효과는 전부 Roundshift 자체 효과 — More Potion Effects는 더 가리키지 않음.
