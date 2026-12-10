"""Draws the three nine-slice button sprites the title screen wiki shot uses (idle, hover, pressed) into assets/mypack/textures/gui/sprites/widget/."""
import json
from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parent / 'assets/mypack/textures/gui/sprites/widget'
OUT.mkdir(parents=True, exist_ok=True)
SIZE, BORDER = 24, 4


def sprite(name, fill, light, dark):
    image = Image.new('RGBA', (SIZE, SIZE), fill + (255,))
    for i in range(SIZE):
        for k in range(BORDER - 1):
            image.putpixel((i, k), light + (255,) if k == 0 else dark + (255,))
            image.putpixel((i, SIZE - 1 - k), dark + (255,))
            image.putpixel((k, i), light + (255,) if k == 0 else dark + (255,))
            image.putpixel((SIZE - 1 - k, i), dark + (255,))
    for i in range(SIZE):
        for edge in ((i, 0), (i, SIZE - 1), (0, i), (SIZE - 1, i)):
            image.putpixel(edge, (10, 14, 24, 255))
    image.save(OUT / f'{name}.png')
    (OUT / f'{name}.png.mcmeta').write_text(json.dumps({'gui': {'scaling': {'type': 'nine_slice', 'width': SIZE, 'height': SIZE, 'border': BORDER}}}), encoding='utf-8')


sprite('button', (28, 58, 92), (84, 130, 184), (18, 36, 62))
sprite('button_hover', (40, 96, 150), (130, 190, 240), (24, 60, 100))
sprite('button_pressed', (14, 30, 52), (22, 44, 74), (8, 18, 32))
print('sprites written to', OUT)
