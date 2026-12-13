"""로고 그리기(0.6.2): 탄 그림 함수(_c_round)로 구경이 다른 탄 5발을 나란히 + ROUNDSHIFT 글자. AI 그림 생성기 안 씀.

    python3 tools/make_logo.py   → res/logo.png (jar 안 모드 목록) + docs/logo.png (CurseForge, 512)
"""
import os, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter
sys.path.insert(0, os.path.dirname(__file__))
import make_assets as M

ROOT = os.path.join(os.path.dirname(__file__), "..")
N = 512
U = 4  # 32칸 한 발 그림의 확대
# (구경, 종류) — 작은 탄 → 큰 탄, 탄두 끝 색이 다 다르게
ROUNDS = [("9mm", "hp"), ("556", "duplex"), ("308", "smart"), ("12g", "slug"), ("50bmg", "overload")]
FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSansCondensed-Bold.ttf"


def one(cal, kind):
    sil = [c for c in M.CALIBERS if c[0] == cal][0][4]
    band = M.KINDS[kind][2]
    R = 32 * U * M.HD_SS
    S = R / 32.0
    rng = np.random.default_rng(7)
    shape = M.CAL_SHAPE.get(cal, (M.PROFILE[sil], M.STAND[sil]))
    base_y = shape[2] if len(shape) > 2 else 26
    lay = M._c_round(sil, band, cal, 16, base_y, rng, R, S)
    out = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    out.alpha_composite(M._c_shadow(lay, R, S)); out.alpha_composite(lay)
    return out.crop(out.getbbox())


def main():
    SS = 2
    W = N * SS
    bg = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    d = ImageDraw.Draw(bg)
    # 어두운 둥근 판 + 위쪽이 살짝 밝은 그러데이션
    grad = Image.new("L", (1, W))
    for y in range(W):
        grad.putpixel((0, y), int(46 - 22 * y / W))
    g = grad.resize((W, W))
    plate = Image.merge("RGBA", (g, g.point(lambda v: v + 2), g.point(lambda v: v + 6), Image.new("L", (W, W), 255)))
    mask = Image.new("L", (W, W), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, W - 1, W - 1], radius=int(W * 0.12), fill=255)
    bg.paste(plate, (0, 0), mask)
    ImageDraw.Draw(bg).rounded_rectangle([6, 6, W - 7, W - 7], radius=int(W * 0.12) - 6, outline=(222, 176, 52, 255), width=10)

    imgs = [one(c, k) for c, k in ROUNDS]
    tall = max(i.height for i in imgs)
    target_h = int(W * 0.62)
    f = target_h / tall
    imgs = [i.resize((max(1, int(i.width * f)), max(1, int(i.height * f))), Image.LANCZOS) for i in imgs]
    gap = int(W * 0.02)
    total = sum(i.width for i in imgs) + gap * (len(imgs) - 1)
    if total > W * 0.88:
        k = W * 0.88 / total
        imgs = [i.resize((int(i.width * k), int(i.height * k)), Image.LANCZOS) for i in imgs]
        gap = int(gap * k)
        total = sum(i.width for i in imgs) + gap * (len(imgs) - 1)
    floor = int(W * 0.71)
    x = (W - total) // 2
    for i in imgs:
        bg.alpha_composite(i, (x, floor - i.height))
        x += i.width + gap

    d = ImageDraw.Draw(bg)
    text = "ROUNDSHIFT"
    for px in range(int(W * 0.16), 10, -2):
        fnt = ImageFont.truetype(FONT, px)
        bb = d.textbbox((0, 0), text, font=fnt)
        if bb[2] - bb[0] <= W * 0.84:
            break
    tw, th = bb[2] - bb[0], bb[3] - bb[1]
    tx, ty = (W - tw) // 2 - bb[0], int(W * 0.765) - bb[1]
    sh = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    ImageDraw.Draw(sh).text((tx + 6, ty + 8), text, font=fnt, fill=(0, 0, 0, 200))
    bg.alpha_composite(sh.filter(ImageFilter.GaussianBlur(6)))
    d.text((tx, ty), text, font=fnt, fill=(232, 226, 210, 255))
    # 아래 얇은 금색 줄
    d.rectangle([int(W * 0.30), ty + bb[3] + int(W * 0.03), int(W * 0.70), ty + bb[3] + int(W * 0.03) + 6], fill=(222, 176, 52, 255))

    out = bg.resize((N, N), Image.LANCZOS)
    os.makedirs(os.path.join(ROOT, "docs"), exist_ok=True)
    out.save(os.path.join(ROOT, "docs", "logo.png"))
    out.resize((256, 256), Image.LANCZOS).save(os.path.join(ROOT, "res", "logo.png"))
    print("logo.png")


if __name__ == "__main__":
    main()
