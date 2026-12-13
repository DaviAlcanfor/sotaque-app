"""Emoji do Noto -> pixel art no estilo do design system: grade pequena, poucas cores, contorno escuro.

Gera shared/src/commonMain/composeResources/files/px/<codepoints>.png, que o PixelEmoji mostra.
Rodar quando o core-api ganhar imagem nova (lista de emojis em JSON):
    python3 tools/pixelize.py emojis.json shared/src/commonMain/composeResources/files/px 24 10
Precisa do Pillow e da fonte Noto Color Emoji (licença OFL).
"""
import json, sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

FONT = ImageFont.truetype("/usr/share/fonts/truetype/noto/NotoColorEmoji.ttf", 109)
OUTLINE = (10, 33, 28, 255)  # FlorestaEdge


def render(emoji: str) -> Image.Image:
    canvas = Image.new("RGBA", (160, 160), (0, 0, 0, 0))
    ImageDraw.Draw(canvas).text((80, 80), emoji, font=FONT, embedded_color=True, anchor="mm")
    box = canvas.getbbox()
    return canvas.crop(box) if box else canvas


def pixelize(emoji: str, grid: int, colors: int) -> Image.Image:
    src = render(emoji)
    inner = grid - 2  # 1 px de contorno em volta
    w, h = src.size
    scale = inner / max(w, h)
    small = src.resize((max(1, round(w * scale)), max(1, round(h * scale))), Image.Resampling.BOX)
    # alfa binário: pixel art não tem meio-transparente
    alpha = small.getchannel("A").point(lambda a: 255 if a >= 110 else 0)
    rgb = Image.new("RGB", small.size, (255, 255, 255))
    rgb.paste(small.convert("RGB"), mask=alpha)
    quant = rgb.quantize(colors=colors, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE).convert("RGBA")
    quant.putalpha(alpha)
    out = Image.new("RGBA", (grid, grid), (0, 0, 0, 0))
    ox, oy = (grid - small.width) // 2, (grid - small.height) // 2
    out.paste(quant, (ox, oy), quant)
    # contorno: pixel vazio encostado (4 vizinhos) num pixel cheio
    px = out.load()
    filled = {(x, y) for x in range(grid) for y in range(grid) if px[x, y][3] == 255}
    for x in range(grid):
        for y in range(grid):
            if (x, y) not in filled and any((x + dx, y + dy) in filled for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                px[x, y] = OUTLINE
    return out


def key(emoji: str) -> str:
    """Nome do arquivo: os codepoints sem o seletor de variação (FE0F)."""
    return "_".join(f"{ord(c):x}" for c in emoji if ord(c) != 0xFE0F)


if __name__ == "__main__":
    emojis = json.load(open(sys.argv[1]))
    out_dir = Path(sys.argv[2]); out_dir.mkdir(parents=True, exist_ok=True)
    grid, colors = int(sys.argv[3]), int(sys.argv[4])
    for e in emojis:
        if len(e) > 4:  # a chave "_sobre" do json, não é emoji
            continue
        pixelize(e, grid, colors).save(out_dir / f"{key(e)}.png")
