"""Makes the textures, Bedrock models and animations the wiki screenshot pack uses (run once; the output goes to assets/).

The models are small hand-built examples: a crystal beast (quadruped with crystal spikes), a glow moth and a reef shark. Each model is
a list of bones with boxes; the texture is painted per box using Minecraft's box UV layout, so the same data makes both files.
"""
import json
import random
import zipfile
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
OUT = HERE / 'assets' / 'modjs'
random.seed(7)


def box_faces(u, v, w, h, d):
    """The six face rectangles of a box with this UV offset, as (name, x, y, width, height)."""
    return [
        ('top', u + d, v, w, d), ('bottom', u + d + w, v, w, d),
        ('right', u, v + d, d, h), ('front', u + d, v + d, w, h),
        ('left', u + d + w, v + d, d, h), ('back', u + d + w + d, v + d, w, h),
    ]


def paint_box(image, u, v, size, base, accent=None, noise=14):
    import math
    w, h, d = (math.ceil(s) for s in size)
    for name, x, y, fw, fh in box_faces(u, v, w, h, d):
        shade = {'top': 1.12, 'bottom': 0.7, 'front': 1.0, 'back': 0.85, 'left': 0.92, 'right': 0.92}[name]
        for py in range(fh):
            for px in range(fw):
                n = random.randint(-noise, noise)
                color = tuple(max(0, min(255, int(c * shade) + n)) for c in base)
                if accent and random.random() < 0.08:
                    color = accent
                image.putpixel((x + px, y + py), color + (255,))


def build(name, tex_size, bones, colors, accents=None):
    """bones: list of dicts {name, parent, pivot, rotation?, cubes: [{origin, size, uv, rotation?, pivot?}]}."""
    image = Image.new('RGBA', tex_size, (0, 0, 0, 0))
    for bone in bones:
        for cube in bone.get('cubes', []):
            paint_box(image, cube['uv'][0], cube['uv'][1], cube['size'], colors.get(bone['name'], colors['default']), (accents or {}).get(bone['name']))
    geo = {'format_version': '1.12.0', 'minecraft:geometry': [{
        'description': {'identifier': f'geometry.{name}', 'texture_width': tex_size[0], 'texture_height': tex_size[1]},
        'bones': bones}]}
    return image, geo


def keys(*pairs):
    return {str(t): v for t, v in pairs}


def anim(length, loop, bones):
    return {'loop': loop, 'animation_length': length, 'bones': bones}


def save(name, image, geo, animations):
    base = OUT
    (base / 'textures/entity').mkdir(parents=True, exist_ok=True)
    (base / 'models/entity').mkdir(parents=True, exist_ok=True)
    (base / 'animations').mkdir(parents=True, exist_ok=True)
    image.save(base / f'textures/entity/{name}.png')
    (base / f'models/entity/{name}.geo.json').write_text(json.dumps(geo, indent=1), encoding='utf-8')
    (base / f'animations/{name}.animation.json').write_text(json.dumps({'format_version': '1.8.0', 'animations': animations}, indent=1), encoding='utf-8')


# ---- crystal beast: a four-legged body with a head, a tail and crystal spikes on the back
beast_bones = [
    {'name': 'root', 'pivot': [0, 0, 0]},
    {'name': 'body', 'parent': 'root', 'pivot': [0, 10, 0], 'cubes': [{'origin': [-5, 6, -8], 'size': [10, 8, 16], 'uv': [0, 0]}]},
    {'name': 'head', 'parent': 'body', 'pivot': [0, 12, -8], 'cubes': [
        {'origin': [-4, 9, -14], 'size': [8, 7, 6], 'uv': [0, 24]},
        {'origin': [-2, 8, -16], 'size': [4, 3, 2], 'uv': [28, 24]}]},
    {'name': 'tail', 'parent': 'body', 'pivot': [0, 11, 8], 'cubes': [{'origin': [-1.5, 9.5, 8], 'size': [3, 3, 7], 'uv': [0, 37]}]},
    {'name': 'crystals', 'parent': 'body', 'pivot': [0, 14, 0], 'cubes': [
        {'origin': [-1, 14, -5], 'size': [2, 6, 2], 'uv': [40, 24]},
        {'origin': [-1, 14, 0], 'size': [2, 8, 2], 'uv': [40, 24]},
        {'origin': [-1, 14, 5], 'size': [2, 5, 2], 'uv': [40, 24], 'pivot': [0, 14, 5], 'rotation': [0, 0, 18]}]},
]
for leg, (x, z) in {'leg_fl': (3.5, -6), 'leg_fr': (-3.5, -6), 'leg_bl': (3.5, 6), 'leg_br': (-3.5, 6)}.items():
    beast_bones.append({'name': leg, 'parent': 'root', 'pivot': [x, 6, z], 'cubes': [{'origin': [x - 1.5, 0, z - 1.5], 'size': [3, 6, 3], 'uv': [0, 50]}]})
beast_colors = {'default': (70, 96, 128), 'head': (84, 112, 146), 'crystals': (90, 220, 230), 'tail': (60, 84, 112)}
image, geo = build('crystal_beast', (64, 64), beast_bones, beast_colors, {'crystals': (220, 255, 255), 'body': (110, 150, 190)})
swing = lambda a: keys((0.0, [-a, 0, 0]), (0.4, [a, 0, 0]), (0.8, [-a, 0, 0]))
swing_back = lambda a: keys((0.0, [a, 0, 0]), (0.4, [-a, 0, 0]), (0.8, [a, 0, 0]))
save('crystal_beast', image, geo, {
    'animation.crystal_beast.idle': anim(2.0, True, {
        'body': {'position': keys((0.0, [0, 0, 0]), (1.0, [0, 0.6, 0]), (2.0, [0, 0, 0]))},
        'head': {'rotation': keys((0.0, [0, 0, 0]), (1.0, [4, 0, 0]), (2.0, [0, 0, 0]))},
        'tail': {'rotation': keys((0.0, [0, -8, 0]), (1.0, [0, 8, 0]), (2.0, [0, -8, 0]))}}),
    'animation.crystal_beast.walk': anim(0.8, True, {
        'leg_fl': {'rotation': swing(32)}, 'leg_br': {'rotation': swing(32)},
        'leg_fr': {'rotation': swing_back(32)}, 'leg_bl': {'rotation': swing_back(32)},
        'body': {'position': keys((0.0, [0, 0, 0]), (0.2, [0, 0.5, 0]), (0.4, [0, 0, 0]), (0.6, [0, 0.5, 0]), (0.8, [0, 0, 0]))},
        'tail': {'rotation': keys((0.0, [0, -14, 0]), (0.4, [0, 14, 0]), (0.8, [0, -14, 0]))}}),
    'animation.crystal_beast.bite': anim(0.5, False, {
        'head': {'rotation': keys((0.0, [0, 0, 0]), (0.2, [38, 0, 0]), (0.5, [0, 0, 0])), 'position': keys((0.0, [0, 0, 0]), (0.2, [0, -1, -3]), (0.5, [0, 0, 0]))}}),
})

# ---- glow moth: a thin body and two wing plates
moth_bones = [
    {'name': 'root', 'pivot': [0, 0, 0]},
    {'name': 'body', 'parent': 'root', 'pivot': [0, 6, 0], 'cubes': [{'origin': [-1.5, 4, -3], 'size': [3, 3, 7], 'uv': [0, 0]}]},
    {'name': 'head', 'parent': 'body', 'pivot': [0, 6, -3], 'cubes': [{'origin': [-1.5, 4.5, -6], 'size': [3, 3, 3], 'uv': [0, 10]}]},
    {'name': 'wing_l', 'parent': 'body', 'pivot': [1.5, 7, 0], 'cubes': [{'origin': [1.5, 6.9, -3], 'size': [9, 0.5, 8], 'uv': [12, 0]}]},
    {'name': 'wing_r', 'parent': 'body', 'pivot': [-1.5, 7, 0], 'cubes': [{'origin': [-10.5, 6.9, -3], 'size': [9, 0.5, 8], 'uv': [12, 10]}]},
]
image, geo = build('glow_moth', (48, 24), moth_bones, {'default': (200, 170, 90), 'wing_l': (255, 240, 140), 'wing_r': (255, 240, 140), 'head': (170, 140, 70)},
                   {'wing_l': (255, 255, 220), 'wing_r': (255, 255, 220)})
flap = lambda a: keys((0.0, [0, 0, -a]), (0.15, [0, 0, a]), (0.3, [0, 0, -a]))
flap_r = lambda a: keys((0.0, [0, 0, a]), (0.15, [0, 0, -a]), (0.3, [0, 0, a]))
save('glow_moth', image, geo, {
    'animation.glow_moth.idle': anim(0.3, True, {'wing_l': {'rotation': flap(30)}, 'wing_r': {'rotation': flap_r(30)},
                                                 'body': {'position': keys((0.0, [0, 0, 0]), (0.15, [0, 0.4, 0]), (0.3, [0, 0, 0]))}}),
    'animation.glow_moth.walk': anim(0.2, True, {'wing_l': {'rotation': keys((0.0, [0, 0, -45]), (0.1, [0, 0, 45]), (0.2, [0, 0, -45]))},
                                                 'wing_r': {'rotation': keys((0.0, [0, 0, 45]), (0.1, [0, 0, -45]), (0.2, [0, 0, 45]))}}),
})

# ---- reef shark: a long body, head, dorsal fin and a tail that swishes
shark_bones = [
    {'name': 'root', 'pivot': [0, 0, 0]},
    {'name': 'body', 'parent': 'root', 'pivot': [0, 8, 0], 'cubes': [{'origin': [-4, 5, -10], 'size': [8, 7, 20], 'uv': [0, 0]}]},
    {'name': 'head', 'parent': 'body', 'pivot': [0, 8, -10], 'cubes': [{'origin': [-3.5, 6, -16], 'size': [7, 5, 6], 'uv': [0, 27]}]},
    {'name': 'fin', 'parent': 'body', 'pivot': [0, 12, 0], 'cubes': [{'origin': [-0.5, 12, -2], 'size': [1, 6, 6], 'uv': [26, 27]}]},
    {'name': 'tail', 'parent': 'body', 'pivot': [0, 8.5, 10], 'cubes': [{'origin': [-1.5, 6, 10], 'size': [3, 5, 8], 'uv': [0, 39]},
                                                                           {'origin': [-0.5, 5, 17], 'size': [1, 9, 5], 'uv': [26, 39]}]},
    {'name': 'fin_l', 'parent': 'body', 'pivot': [4, 6, -4], 'cubes': [{'origin': [4, 5.5, -6], 'size': [7, 1, 4], 'uv': [26, 0], 'pivot': [4, 6, -4], 'rotation': [0, 0, -20]}]},
    {'name': 'fin_r', 'parent': 'body', 'pivot': [-4, 6, -4], 'cubes': [{'origin': [-11, 5.5, -6], 'size': [7, 1, 4], 'uv': [26, 0], 'pivot': [-4, 6, -4], 'rotation': [0, 0, 20]}]},
]
image, geo = build('reef_shark', (64, 64), shark_bones, {'default': (96, 112, 128), 'head': (110, 126, 142), 'fin': (70, 84, 100), 'tail': (84, 100, 116)}, {'body': (210, 220, 230)})
swish = lambda a, t: keys((0.0, [0, -a, 0]), (t / 2, [0, a, 0]), (t, [0, -a, 0]))
save('reef_shark', image, geo, {
    'animation.reef_shark.idle': anim(1.6, True, {'tail': {'rotation': swish(14, 1.6)}, 'body': {'rotation': keys((0.0, [0, 3, 0]), (0.8, [0, -3, 0]), (1.6, [0, 3, 0]))}}),
    'animation.reef_shark.walk': anim(0.8, True, {'tail': {'rotation': swish(24, 0.8)}, 'body': {'rotation': keys((0.0, [0, 6, 0]), (0.4, [0, -6, 0]), (0.8, [0, 6, 0]))}}),
})

# ---- recolored game skins for the humanoid golem and the pig
def find_resources():
    root = HERE.parent.parent
    return next((root / 'neoforge-1.21.1/build/moddev/artifacts').glob('*client-extra*.jar'))


def tint(src, dest, mult):
    with zipfile.ZipFile(find_resources()) as jar:
        with jar.open(src) as handle:
            image = Image.open(handle).convert('RGBA')
    pixels = image.load()
    for y in range(image.height):
        for x in range(image.width):
            r, g, b, a = pixels[x, y]
            gray = (r + g + b) / 3
            pixels[x, y] = (min(255, int(gray * mult[0])), min(255, int(gray * mult[1])), min(255, int(gray * mult[2])), a)
    (OUT / 'textures/entity').mkdir(parents=True, exist_ok=True)
    image.save(OUT / 'textures/entity' / dest)


tint('assets/minecraft/textures/entity/zombie/zombie.png', 'ruby_golem.png', (1.7, 0.55, 0.6))
tint('assets/minecraft/textures/entity/pig/pig.png', 'ruby_pig.png', (1.9, 0.5, 0.75))
print('written to', OUT)


# ---- item and block pictures for the content pack (recolored game textures and two drawn gems)
def vanilla(path):
    with zipfile.ZipFile(find_resources()) as jar:
        with jar.open('assets/minecraft/textures/' + path) as handle:
            return Image.open(handle).convert('RGBA')


def recolor(image, mult, lift=0):
    out = image.copy()
    pixels = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = pixels[x, y]
            gray = (r + g + b) / 3 + lift
            pixels[x, y] = (min(255, int(gray * mult[0])), min(255, int(gray * mult[1])), min(255, int(gray * mult[2])), a)
    return out


def put(kind, name, image):
    folder = OUT / 'textures' / kind
    folder.mkdir(parents=True, exist_ok=True)
    image.save(folder / f'{name}.png')


def gem(base, light, dark):
    image = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    shape = ['................', '................', '.....DDDDDD.....', '....DLLLLBBD....', '...DLLBBBBBBD...', '..DLBBBBBBBBBD..', '..DBBBBBBBBBBD..',
             '..DBBBBBBBBBDD..', '...DBBBBBBBDD...', '....DBBBBBDD....', '.....DBBBBD.....', '......DBBD......', '.......DD.......', '................', '................', '................']
    colors = {'B': base, 'L': light, 'D': dark}
    for y, row in enumerate(shape):
        for x, c in enumerate(row):
            if c in colors:
                image.putpixel((x, y), colors[c] + (255,))
    return image


RUBY = (1.9, 0.42, 0.5)
put('item', 'ruby', gem((214, 32, 60), (255, 140, 150), (120, 10, 30)))
put('item', 'sapphire', gem((40, 90, 220), (150, 190, 255), (15, 35, 120)))
put('item', 'raw_zircon', recolor(vanilla('item/raw_iron.png'), (0.9, 1.0, 1.5)))
put('item', 'flint_pickaxe', recolor(vanilla('item/stone_pickaxe.png'), (0.8, 0.85, 0.95), -20))
put('item', 'iron_cap', vanilla('item/iron_helmet.png'))
put('item', 'ruby_pickaxe', recolor(vanilla('item/diamond_pickaxe.png'), RUBY))
put('item', 'ruby_sword', recolor(vanilla('item/diamond_sword.png'), RUBY))
for piece in ('helmet', 'chestplate', 'leggings', 'boots'):
    put('item', f'ruby_{piece}', recolor(vanilla(f'item/diamond_{piece}.png'), RUBY))
ruby_block = recolor(vanilla('block/diamond_block.png'), RUBY)
for block in ('ruby_block', 'ruby_slab', 'ruby_stairs', 'ruby_wall', 'ruby_fence', 'ruby_plate', 'ruby_post'):
    put('block', block, ruby_block)
put('block', 'ruby_lamp', vanilla('block/glowstone.png'))
put('block', 'crate', vanilla('block/barrel_side.png'))
put('block', 'ruby_ore_block', recolor(vanilla('block/diamond_ore.png'), (1.7, 0.45, 0.55)))
put('block', 'zircon_ore', recolor(vanilla('block/iron_ore.png'), (0.85, 1.0, 1.5)))
print('item and block pictures written')


# ---- translucent and cutout blocks (blocks page: noOcclusion, renderType)
glass = Image.new('RGBA', (16, 16), (214, 32, 60, 120))
for i in range(16):
    for edge in ((i, 0), (i, 15), (0, i), (15, i)):
        glass.putpixel(edge, (150, 14, 40, 235))
for i in range(3, 9):
    glass.putpixel((i, i), (255, 170, 180, 200))
put('block', 'ruby_glass', glass)
pane = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
for i in range(16):
    for edge in ((i, 0), (i, 1), (i, 14), (i, 15), (0, i), (1, i), (14, i), (15, i), (i, 7), (i, 8), (7, i), (8, i)):
        pane.putpixel(edge, (196, 200, 208, 255) if (i + edge[0]) % 5 else (150, 154, 164, 255))
put('block', 'clear_pane', pane)


# ---- block states (stateModel and stateTexture)
def tinted(base, jitter=10):
    image = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            n = random.randint(-jitter, jitter)
            image.putpixel((x, y), tuple(max(0, min(255, c + n)) for c in base) + (255,))
    return image


lamp_off = tinted((70, 70, 78))
lamp_on = tinted((250, 220, 90), 8)
for edge in range(16):
    for pos in ((edge, 0), (edge, 15), (0, edge), (15, edge)):
        lamp_off.putpixel(pos, (40, 40, 46, 255))
        lamp_on.putpixel(pos, (200, 150, 30, 255))
put('block', 'state_lamp_off', lamp_off)
put('block', 'state_lamp_on', lamp_on)
put('block', 'state_crop_young', tinted((90, 170, 70)))
put('block', 'state_crop_ripe', tinted((220, 40, 60), 14))
print('block state pictures written')
