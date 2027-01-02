"""Modelo 3D y texturas del traje de maletin (diseno A2.2).

De aqui salen las texturas, la clase Java SuitModelLayers (generada) y la vista
previa de tools/preview_suit.py. Unidades: pixeles de modelo, con la Y hacia abajo.
Un texel por pixel, como una skin normal.

Cada letra es un texel: B b d = principal (laton), G g h = secundario (gris),
W c = luz, k = visor (sin tinte), . = transparente. Las partes simetricas se
escriben solo para el lado derecho; el izquierdo es su espejo.
"""
import json
from dataclasses import dataclass, field
from pathlib import Path

from PIL import Image

S = 1
ATLAS_W = 128
PIVOTS = {"head": (0, 0, 0), "body": (0, 0, 0), "right_arm": (-5, 2, 0), "left_arm": (5, 2, 0),
          "right_leg": (-1.9, 12, 0), "left_leg": (1.9, 12, 0)}
TEXELS = {"B": ("P", 255), "b": ("P", 222), "d": ("P", 158), "G": ("S", 255), "g": ("S", 194),
          "h": ("S", 126), "W": ("L", 255), "c": ("L", 205), "k": ("B", (30, 30, 36))}


class Face:
    def __init__(self, grid):
        self.h, self.w = len(grid), len(grid[0])
        assert all(len(row) == self.w for row in grid), grid
        self.zone = [[None if c == "." else TEXELS[c][0] for c in row] for row in grid]
        self.value = [[0 if c == "." else TEXELS[c][1] for c in row] for row in grid]


def g(text):
    """Cuadricula escrita como filas separadas por espacios."""
    return text.split()


def rows(width, keys):
    """Una fila lisa por cada letra."""
    return [key * width for key in keys]


def flip(grid):
    return [row[::-1] for row in grid]


# ---------------------------------------------------------------- cajas
@dataclass
class Box:
    part: str
    origin: tuple
    size: tuple  # tamano (enteros)
    front: list
    side: list
    top: list = None
    back: list = None
    inflate: tuple = (0, 0, 0)
    mirror_of: "Box" = None
    child: str = None  # parte opcional que se puede ocultar
    uv: tuple = None
    faces: dict = field(default_factory=dict)

    def build_faces(self):
        w, h, d = self.size
        top = self.top or rows(w, self.side[0][0] * d)
        grids = {"front": self.front, "back": self.back or self.front, "outer": self.side,
                 "inner": flip(self.side), "top": top, "bottom": top}
        self.faces = {name: Face(grid) for name, grid in grids.items()}
        expected = {"front": (w, h), "back": (w, h), "outer": (d, h), "inner": (d, h),
                    "top": (w, d), "bottom": (w, d)}
        for name, face in self.faces.items():
            assert (face.w, face.h) == expected[name], (self.part, self.origin, name)


# ---------------------------------------------------------------- dibujo
# El hueco de la cara lo tapa la visera, que se levanta al ponerse el casco
HEAD_FRONT = g("dbbbbbbd bBBBBBBb bBGGGGBb b......b b......b b......b b......b d......d")
HEAD_SIDE = rows(8, "bBBbbbbd")
# Nuca: nervio central gris y dos placas bajas, como la espalda del torso
HEAD_BACK = g("dBBGGBBd bBBGGBBb bBBggBBb bbbggbbb bbbddbbb bGbggbGb bGGddGGb dggggggd")
TORSO_FRONT = g("hgBBBBgh BBbBBbBB bBbbbbBb bbbBBbbb gGbbbbGg gGbBBbGg hgbbbbgh gGbBBbGg "
                "ggbbbbgg bBbddbBb bbGddGbb dhhbbhhd")
TORSO_SIDE = rows(4, "bbggGGggggdh")
TORSO_BACK = g("hgBBBBgh BBbBBbBB bBbbbbBb bbbddbbb gGbBBbGg gGbbbbGg hgbBBbgh gGbbbbGg "
               "ggbBBbgg bBbddbBb bbGddGbb dhhbbhhd")
ARM = g("dddd dBBb bBBb dbbd .hG. .gGg .hgg .ddd .bBB .bBb .bbb .dgd")
ARM[4:] = g("hhGg ggGg hhgg dddg bBBg bBbG bbbG dgdh")
LEG = g("gGbd gGBB hGBB ggBb dddd bGGg gBBg gBbg hBbg dbbd bBBb dddd")
LEG_SIDE = rows(4, "gGGggddGggbd")


# ---------------------------------------------------------------- montaje
def mirrored(box):
    x, y, z = box.origin
    return Box(box.part.replace("right_", "left_"), (-x - box.size[0], y, z), box.size, box.front,
               box.side, box.top, box.back, box.inflate, mirror_of=box, child=box.child)


def pair(box):
    return [box, mirrored(box)]


def blaster_boxes():
    """Canon de antebrazo: sobresale por fuera del brazo, con la boca junto a la mano."""
    def box(origin, size, front, side, top):
        return Box("right_arm", origin, size, front, side, top=top, child="cannon")

    return [
        # carcasa de laton con una ranura gris a cada lado
        box((-5.6, 2, -1.5), (2, 6, 3), g("BB bb bh bh bb dd"), g("BBB bbb bGb bgb bbb ddd"), rows(2, "BBB")),
        # aros grises y aleta
        box((-6, 3, -2), (3, 1, 4), ["GGG"], ["GGGG"], rows(3, "GGGG")),
        box((-6, 6, -2), (3, 1, 4), ["ggg"], ["gggg"], rows(3, "gggg")),
        box((-6.3, 4, -0.5), (1, 2, 1), g("G g"), g("G g"), ["G"]),
        # canon y boca encendida
        box((-5.6, 8, -1), (2, 3, 2), g("BB bb hh"), g("BB bb hh"), rows(2, "WW")),
    ]


def heavy_boxes():
    """Version pesada: carcasa ancha, deposito de luz arriba y dos canones."""
    def box(origin, size, front, side, top):
        return Box("right_arm", origin, size, front, side, top=top, child="heavy_cannon")

    return [
        box((-6.6, 1, -2), (3, 7, 4), g("BBB BBb bbb bhb bhb bbb ddd"),
            g("BBBB BBBb bGGb bGgb bggb bbbb dddd"), rows(3, "BBBB")),
        box((-7, 2, -2.5), (4, 1, 5), ["GGGG"], ["GGGGG"], rows(4, "GGGGG")),
        box((-7, 6, -2.5), (4, 1, 5), ["gggg"], ["ggggg"], rows(4, "ggggg")),
        # deposito de luz
        box((-6.2, -1, -1), (2, 2, 2), g("GG WW"), g("GG WW"), rows(2, "GG")),
        box((-6.2, 8, -2), (2, 3, 1), g("BB bb hh"), g("B b h"), ["WW"]),
        box((-6.2, 8, 1), (2, 3, 1), g("BB bb hh"), g("B b h"), ["WW"]),
    ]


def thruster_boxes():
    """Propulsores en las pantorrillas: la turbina corta del turbo y los depositos de largo alcance."""
    def box(child, origin, size, front, side, top=None):
        return Box("right_leg", origin, size, front, side, top=top, child=child)

    def turbo(*args, **kw):
        return box("thruster", *args, **kw)

    def far(*args, **kw):
        return box("mega_thruster", *args, **kw)

    return [
        turbo((-1.8, 5, 2.3), (3, 4, 2), g("BBB bhb bbb ddd"), g("BB bb bb dd"), rows(3, "BB")),
        turbo((-1.8, 4.6, 2.1), (3, 1, 3), ["GGG"], ["GGG"], ["GGG", "GkG", "GGG"]),
        turbo((-1.3, 9, 2.5), (2, 2, 2), g("gg hh"), g("gg hh"), rows(2, "WW")),
        turbo((-3.2, 5.5, 0.5), (1, 3, 2), g("B b d"), g("BB bb .d"), rows(1, "BB")),
        # un deposito alto y estrecho por pierna, para que se vean dos separados
        far((-1.9, 2.5, 2.4), (2, 7, 2), g("BB bb bb bb bb bb dd"), g("BB bb bb bb bb bb dd"), rows(2, "GG")),
        Box("right_leg", (-1.9, 3.5, 2.4), (2, 1, 2), ["GG"], ["GG"], rows(2, "GG"), child="mega_thruster",
            inflate=(0.25, 0, 0.25)),
        Box("right_leg", (-1.9, 7.5, 2.4), (2, 1, 2), ["gg"], ["gg"], rows(2, "gg"), child="mega_thruster",
            inflate=(0.25, 0, 0.25)),
        far((-1.4, 1.5, 2.9), (1, 1, 1), ["W"], ["W"], ["W"]),
        far((-1.9, 9.5, 2.4), (2, 2, 2), g("gg hh"), g("gg hh"), rows(2, "WW")),
        far((-3, 3, 1), (1, 6, 2), g("G B b b d d"), g("G. BG bB bb db .d"), ["G", "G"]),
    ]


def pieces():
    ears = Box("head", (4.2, -6.5, -2), (1, 4, 4), g("b b b d"), g(".bb. bGGb bggb .dd."),
               top=g("b b b b"))
    helmet = [
        Box("head", (-4, -8, -4), (8, 8, 8), HEAD_FRONT, HEAD_SIDE, top=rows(8, "BBBBbbbb"),
            back=HEAD_BACK, inflate=(0.5, 0.5, 0.5)),
        # mascara con visor en T
        Box("head", (-3, -5, -4.95), (6, 5, 1), g("GGGGGG kkkkkk GGkkGG gGhhGg gggggg"),
            rows(1, "GGGgg"), top=["GGGGGG"], child="faceplate", inflate=(0.4, 0.5, 0)),
        # refuerzo sobre la frente
        Box("head", (-3, -7.5, -4.85), (6, 2, 1), g("GGGGGG .gggg."), rows(1, "Gg"), top=["GGGGGG"], child="faceplate", inflate=(0.4, 0, 0)),
        ears,
        Box("head", (-5.2, -6.5, -2), (1, 4, 4), ears.front, ears.side, top=ears.top, mirror_of=ears),
    ]
    right_arm = [
        Box("right_arm", (-3, -2, -2), (4, 12, 4), ARM, [row[1] * 4 for row in ARM],
            top=rows(4, "BBBB"), inflate=(0.3, 0.3, 0.3)),
        # placa del hombro
        Box("right_arm", (-3.75, -2.5, -2.5), (5, 2, 5), g("GGGGG ggggg"), rows(5, "Gg"),
            top=rows(5, "GGGGG")),
        # puno grueso
        Box("right_arm", (-3.5, 4, -2.5), (5, 4, 5), g("ddddd bBBBb bBBBb ddddd"),
            g("ddddd bBGBb bBGBb ddddd"), top=rows(5, "bbbbb")),
    ]
    chest = [
        Box("body", (-4, 0, -2), (8, 12, 4), TORSO_FRONT, TORSO_SIDE, top=rows(8, "BBBB"),
            back=TORSO_BACK, inflate=(0.35, 0.32, 0.35)),
        # circulo del pecho: el unico punto de luz
        Box("body", (-2, 2, -3.1), (4, 4, 1), g(".hh. hWWh hWWh .hh."), rows(1, "hhhh"), top=["hhhh"],
            inflate=(0.05, 0.05, 0.05)),
        *right_arm, *[mirrored(box) for box in right_arm],
        # dron espia posado en el hombro derecho
        Box("body", (-8, -3, -1), (3, 2, 3), g("BBB bbb"), g("BBB bbb"), top=rows(3, "BBB"), child="drone"),
        Box("body", (-7, -2.5, -1.6), (1, 1, 1), ["W"], ["k"], top=["k"], child="drone"),
        Box("body", (-9, -3.5, 0), (5, 1, 1), ["GGGGG"], ["g"], top=["GGGGG"], child="drone"),
        Box("body", (-9.5, -4, -0.5), (2, 1, 2), ["gg"], ["gg"], top=["GG", "GG"], child="drone"),
        Box("body", (-5.5, -4, -0.5), (2, 1, 2), ["gg"], ["gg"], top=["GG", "GG"], child="drone"),
        # emisores en las palmas
        *pair(Box("right_arm", (-2, 9.6, -1), (2, 1, 2), ["WW"], ["WW"], top=["WW", "WW"], child="blaster")),
        *[both for box in blaster_boxes() + heavy_boxes() for both in pair(box)],
    ]
    right_leg = [
        Box("right_leg", (-2, 0, -2), (4, 12, 4), LEG[:9] + ["...."] * 3,
            LEG_SIDE[:9] + ["...."] * 3, top=rows(4, "gggg"), inflate=(0.28, 0.28, 0.28)),
        # rodillera
        Box("right_leg", (-1.5, 4, -3), (3, 3, 1), g("GGG GhG ggg"), rows(1, "Ggg"), top=["GGG"]),
    ]
    right_boot = [
        Box("right_leg", (-2, 0, -2), (4, 12, 4), ["...."] * 9 + LEG[9:], ["...."] * 9 + LEG_SIDE[9:],
            top=rows(4, "...."), inflate=(0.45, 0.45, 0.45)),
    ]
    right_boot += thruster_boxes()
    return {"helmet": helmet, "chest": chest,
            "legs": [box for part in right_leg for box in pair(part)],
            "boots": [box for part in right_boot for box in pair(part)]}


def unwrap(size):
    w, h, d = size
    return 2 * (w + d), d + h


def pack(boxes):
    """Coloca los desplegados en estantes; devuelve el alto del atlas (potencia de dos)."""
    x = y = shelf = 0
    for box in sorted((b for b in boxes if b.mirror_of is None), key=lambda b: -unwrap(b.size)[1]):
        w, h = unwrap(box.size)
        if x + w > ATLAS_W:
            x, y, shelf = 0, y + shelf, 0
        box.uv = (x, y)
        x, shelf = x + w, max(shelf, h)
    for box in boxes:
        if box.mirror_of is not None:
            box.uv = box.mirror_of.uv
    height = 32
    while height < y + shelf:
        height *= 2
    return height


def rects(box):
    """Zona de cada cara en el atlas, en pixeles."""
    u, v = box.uv
    w, h, d = box.size
    return {"top": (u + d, v), "bottom": (u + d + w, v), "outer": (u, v + d), "front": (u + d, v + d),
            "inner": (u + d + w, v + d), "back": (u + 2 * d + w, v + d)}


def metallic(face, glint=True):
    """Reparte el color principal en tres capas: brillo (H), medio (P) y sombra (D)."""
    base = [row[:] for row in face.zone]
    for j in range(face.h):
        for i in range(face.w):
            if base[j][i] != "P":
                continue
            value = face.value[j][i]
            top = j == 0 or base[j - 1][i] != "P"
            bottom = j == face.h - 1 or base[j + 1][i] != "P"
            if value < 200 or (bottom and not top):
                face.zone[j][i], face.value[j][i] = "D", 255 if value >= 200 else 205
            elif (value == 255 and top) or (glint and min(face.w, face.h) >= 4 and i + j == (face.w + face.h) // 3):
                face.zone[j][i], face.value[j][i] = "H", 255


def build():
    """Devuelve (piezas, altos de atlas, texturas {capa: {zona: imagen}})."""
    model = pieces()
    layers = {1: model["helmet"] + model["chest"] + model["boots"], 2: model["legs"]}
    heights, textures = {}, {}
    for layer, boxes in layers.items():
        heights[layer] = pack(boxes)
        images = {zone: Image.new("RGBA", (ATLAS_W * S, heights[layer] * S), (0, 0, 0, 0)) for zone in "PSLBHD"}
        for box in boxes:
            if box.mirror_of is not None:
                continue
            box.build_faces()
            for face in box.faces.values():
                metallic(face, glint=box.part != "head")
            for name, (fx, fy) in rects(box).items():
                face = box.faces[name]
                for j in range(face.h):
                    for i in range(face.w):
                        zone = face.zone[j][i]
                        if zone is None:
                            continue
                        value = face.value[j][i]
                        color = value if zone == "B" else (value, value, value)
                        images[zone].putpixel((fx * S + i, fy * S + j), (*color, 255))
        for box in boxes:
            if box.mirror_of is not None:
                box.faces = box.mirror_of.faces or box.faces
        textures[layer] = images
    for boxes in model.values():
        for box in boxes:
            if box.mirror_of is not None:
                box.faces = box.mirror_of.faces
    return model, heights, textures


def java(model, heights):
    def number(value):
        return f"{value:g}F" if value != int(value) else f"{int(value)}F"

    def cubes(boxes):
        text = "CubeListBuilder.create()"
        for box in boxes:
            u, v = box.uv
            flip = ".mirror()" if box.mirror_of is not None else ".mirror(false)"
            args = ", ".join(number(c) for c in (*box.origin, *box.size))
            inflate = ", ".join(number(c) for c in box.inflate)
            text += (f"\n                .texOffs({u}, {v}){flip}"
                     f"\n                .addBox({args}, new CubeDeformation({inflate}))")
        return text

    methods = []
    for name, boxes in model.items():
        layer = 2 if name == "legs" else 1
        lines = [f"    static LayerDefinition {name}() {{",
                 "        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);",
                 "        PartDefinition root = mesh.getRoot();",
                 '        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);']
        for part, pivot in PIVOTS.items():
            own = [b for b in boxes if b.part == part and b.child is None]
            offset = ", ".join(number(c) for c in pivot)
            variable = part.replace("_a", "A").replace("_l", "L")
            children = [b for b in boxes if b.part == part and b.child is not None]
            prefix = f"PartDefinition {variable} = " if children else ""
            lines.append(f'        {prefix}root.addOrReplaceChild("{part}", {cubes(own)},\n'
                         f"                PartPose.offset({offset}));")
            for child in dict.fromkeys(b.child for b in children):
                shapes = cubes([b for b in children if b.child == child])
                lines.append(f'        {variable}.addOrReplaceChild("{child}", {shapes}, PartPose.ZERO);')
        lines.append(f"        return LayerDefinition.create(mesh, {ATLAS_W}, {heights[layer]});")
        lines.append("    }")
        methods.append("\n".join(lines))
    return """package com.htdg9000.ironmod.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** GENERADO por tools/gen_assets.py (tools/suit_art.py). No editar a mano. */
final class SuitModelLayers {
""" + "\n\n".join(methods) + """

    private SuitModelLayers() {
    }
}
"""


def write(assets, java_path):
    model, heights, textures = build()
    suffixes = {"P": "primary", "S": "secondary", "L": "lights", "B": "base", "H": "shine", "D": "shade"}
    folder = assets / "textures/models/armor"
    folder.mkdir(parents=True, exist_ok=True)
    for layer, images in textures.items():
        for zone, image in images.items():
            image.save(folder / f"suit_layer_{layer}_{suffixes[zone]}.png")
    Path(java_path).write_text(java(model, heights), encoding="utf-8")


def icon():
    """Icono del maletin, 16x16."""
    art = g("................ ................ .....gggggg..... .....g....g..... .....g....g..... "
            ".GGBBBBBBBBBBGG. .GBbbbbbbbbbbBG. .BbbbbhhhhbbbbB. .dddGdhWWhdGddd. .BbbbbhWWhbbbbB. "
            ".BbbbbbhhbbbbbB. .GbbbbbbbbbbbbG. .GGddddddddddGG. ................ ................ "
            "................")
    images = {zone: Image.new("RGBA", (16, 16), (0, 0, 0, 0)) for zone in "PSLBHD"}
    face = Face(art)
    metallic(face)
    for y in range(face.h):
        for x in range(face.w):
            zone = face.zone[y][x]
            if zone is not None:
                value = face.value[y][x]
                color = value if zone == "B" else (value, value, value)
                images[zone].putpixel((x, y), (*color, 255))
    return images


# ---------------------------------------------------------------- maletin 3D (diseno M3)
def case_boxes():
    def canvas(w, h):
        return [["b"] * w for _ in range(h)]

    def fill(grid, x, y, w, h, key):
        for j in range(y, y + h):
            for i in range(x, x + w):
                grid[j][i] = key

    def frame(w, h):
        grid = canvas(w, h)
        fill(grid, 0, 0, w, 1, "B")
        fill(grid, 0, h - 1, w, 1, "d")
        fill(grid, 0, 0, 1, h, "d")
        fill(grid, w - 1, 0, 1, h, "d")
        return grid

    front, side = frame(14, 10), frame(5, 10)
    fill(side, 1, 1, 3, 8, "g")
    fill(side, 2, 1, 1, 8, "G")
    for x in (3, 10):
        fill(front, x, 0, 1, 10, "h")
    fill(front, 4, 2, 6, 1, "d")
    fill(front, 4, 7, 6, 1, "d")

    boxes = []  # (origen, tamano, frente, lado, arriba, margen)

    def add(origin, size, front_grid, side_grid, top, inflate=0.0):
        boxes.append((origin, size, front_grid, side_grid, top, inflate))

    add((-7, 0, -2.5), (14, 10, 5), front, side, rows(14, "BBdBB"))
    for x in (-3, 2):  # asa
        add((x, -2, -0.5), (1, 2, 1), g("g g"), g("g g"), ["h"])
    add((-3, -3, -0.5), (6, 1, 1), ["GGGGGG"], ["g"], ["GGGGGG"])
    for x in (-7.2, 5.2):  # esquineras
        for y in (-0.2, 8.2):
            add((x, y, -2.7), (2, 2, 5), g("GG gh"), g("GGGGG ggggg"), rows(2, "GGGGG"), 0.05)
    add((-2, 3, -3.45), (4, 4, 1), g(".hh. hWWh hWWh .hh."), rows(1, "hhhh"), ["hhhh"])
    for x in (-8.5, 4.5):  # los punos a los lados
        add((x, 2.5, -3), (4, 5, 6), g("dddd bBBb bBBb bBBb dddd"),
            g("dddddd bBGGBb bBGGBb bBGGBb dddddd"), rows(4, "bbbbbb"))
    add((-3, -0.5, -3), (6, 2, 1), g("GGGGGG .kkkk."), rows(1, "Gg"), ["GGGGGG"])
    return boxes


def open_boxes():
    """El maletin abierto en el suelo: bandeja honda, tapa levantada y piezas plegadas."""
    boxes = []

    def add(x, y, z, w, h, d, front=None, side=None, top=None, key="b", inflate=0.0):
        """Caja en coordenadas de bloque (x, z de 0 a 16; y desde el suelo). La z alta es el fondo."""
        def panel(width, height):
            # canto claro arriba y oscuro abajo, para que cada placa se lea suelta
            light, mid, dark = {"b": "Bbd", "g": "Ggh", "h": "ghh"}[key]
            return [light * width] + [mid * width] * (height - 2) + ([dark * width] if height > 1 else [])

        boxes.append(((8 - x - w, 10.2 - h - y, z - 8), (w, h, d), front or panel(w, h),
                      side or panel(d, h), top or panel(w, d), inflate))

    # bandeja y suelo interior con el hueco de las botas
    floor = [["h"] * 16 for _ in range(16)]
    for i in range(16):
        floor[0][i] = floor[15][i] = floor[i][0] = floor[i][15] = "G"
    for x0 in (4, 9):
        for row in range(4, 12):
            for col in range(x0, x0 + 3):
                floor[row][col] = "g" if col in (x0, x0 + 2) or row in (4, 11) else "k"
    add(0, 0, 0, 16, 2, 16, top=["".join(row) for row in floor])

    for x, mirror in ((0, False), (13, True)):
        add(x, 2, 1, 3, 2, 13)                                   # pared
        add(x, 4, 7, 3, 2, 6)                                    # guantelete plegado
        add(x, 6, 9, 3, 1, 3, key="g")                           # nudillos
        add(x, 4, 2, 3, 1, 4, key="g")                           # hombrera
        add(x, 5, 3, 3, 1, 2)
        add(0 if not mirror else 14, 2, 0, 2, 3, 2, key="g")     # esquinera delantera
        add(3 if not mirror else 12, 2, 4, 1, 2, 8, key="g")     # sujecion de la bota
        add(4 if not mirror else 9, 2, 12, 3, 3, 1)              # talonera
        add(1 if not mirror else 14, 4, 13, 1, 7, 1, key="g")    # piston de la tapa

    add(4, 2, 0, 8, 1, 2, key="g")                               # labio delantero
    add(5, 2, 13, 6, 2, 1, key="h")                              # bisagra

    # tapa levantada: forro por dentro y carcasa por fuera
    lining = [["h"] * 14 for _ in range(11)]
    for i in range(14):
        lining[0][i] = "B"
        lining[10][i] = "d"
    for j in range(1, 10):
        lining[j][0] = lining[j][13] = "b"
        lining[j][2] = lining[j][11] = "g"
    add(1, 2, 14, 14, 11, 1, front=["".join(row) for row in lining])
    add(1, 2, 15, 14, 11, 1)
    for x in (0, 14):
        add(x, 11, 13, 2, 3, 3, key="g")                         # esquineras de la tapa
    add(5, 13, 14, 1, 2, 1, key="g")                             # asa
    add(10, 13, 14, 1, 2, 1, key="g")
    add(5, 15, 14, 6, 1, 1, key="g")

    # la mascara guardada en la tapa y el nucleo del pecho encima
    add(5, 4, 13, 6, 5, 1, front=g("GGGGGG kkkkkk GGkkGG gGhhGg gggggg"), side=g("G g g g h"), key="g")
    add(6, 9, 13, 4, 4, 1, front=g(".hh. hWWh hWWh .hh."), side=rows(1, "hhhh"), top=["hhhh"])
    return boxes


def write_case(assets, boxes=None, name="suit_case"):
    """Modelo de bloque e item del maletin, con una textura por zona de color."""
    size = 64 if boxes is None else 128  # el abierto tiene muchas mas caras
    texel = size / 16
    images = {zone: Image.new("RGBA", (size, size), (0, 0, 0, 0)) for zone in "PSLBHD"}
    places, cursor = {}, [0, 0, 0]  # x, y, alto del estante

    def place(grid):
        key = tuple("".join(row) for row in grid)
        if key not in places:
            w, h = len(key[0]), len(key)
            if cursor[0] + w > size:
                cursor[0], cursor[1], cursor[2] = 0, cursor[1] + cursor[2], 0
            x, y = cursor[0], cursor[1]
            assert y + h <= size
            face = Face(list(key))
            metallic(face)
            for j in range(h):
                for i in range(w):
                    zone = face.zone[j][i]
                    if zone is not None:
                        value = face.value[j][i]
                        color = value if zone == "B" else (value, value, value)
                        images[zone].putpixel((x + i, y + j), (*color, 255))
            zones = {zone for row in face.zone for zone in row if zone is not None}
            places[key] = ([x / texel, y / texel, (x + w) / texel, (y + h) / texel], zones)
            cursor[0], cursor[2] = x + w, max(cursor[2], h)
        return places[key]

    tints = {"P": 0, "S": 1, "L": 2, "H": 4, "D": 5}  # como las capas del traje
    elements = []
    for (x, y, z), (w, h, d), front, side, top, inflate in boxes or case_boxes():
        start = [8 - x - w - inflate, 10.2 - y - h - inflate, z + 8 - inflate]
        end = [8 - x + inflate, 10.2 - y + inflate, z + d + 8 + inflate]
        start, end = ([round(v, 3) for v in point] for point in (start, end))
        faces = {"north": place(front), "south": place(front), "east": place(side),
                 "west": place(side), "up": place(top), "down": place(top)}
        for zone in "PSLBHD":
            own = {}
            for side_name, (uv, zones) in faces.items():
                if zone in zones:
                    face = {"uv": uv, "texture": f"#{zone}"}
                    if zone in tints:
                        face["tintindex"] = tints[zone]
                    if zone == "L":
                        face["neoforge_data"] = {"block_light": 15, "sky_light": 15}
                    own[side_name] = face
            if own:
                elements.append({"from": start, "to": end, "faces": own})

    names = {"P": "primary", "S": "secondary", "L": "lights", "B": "base", "H": "shine", "D": "shade"}
    for zone, image in images.items():
        path = assets / f"textures/block/{name}_{names[zone]}.png"
        path.parent.mkdir(parents=True, exist_ok=True)
        image.save(path)
    textures = {zone: f"ironmod:block/{name}_{suffix}" for zone, suffix in names.items()}
    textures["particle"] = textures["P"]

    def view(rotation, translation, scale):
        return {"rotation": rotation, "translation": translation, "scale": [scale] * 3}

    model = {
        "parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": False,
        "textures": textures, "elements": elements,
        "display": {
            "gui": view([25, 200, 0], [0, 1, 0], 0.8),
            "ground": view([0, 0, 0], [0, 2, 0], 0.4),
            "fixed": view([0, 0, 0], [0, 1, 0], 0.8),
            "thirdperson_righthand": view([0, 90, 0], [0, -3, 1], 0.55),
            "thirdperson_lefthand": view([0, 90, 0], [0, -3, 1], 0.55),
            "firstperson_righthand": view([0, 100, 0], [0, 2, 0], 0.45),
            "firstperson_lefthand": view([0, 80, 0], [0, 2, 0], 0.45),
        },
    }
    variants = {}
    for facing, angle in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        variant = {"model": "ironmod:block/suit_case_open"}  # en el suelo, abierto
        if angle:
            variant["y"] = angle
        variants[f"facing={facing}"] = variant
    if name == "suit_case":
        files = (("models/block/suit_case.json", model),
                 ("models/item/suit_case.json", {"parent": "ironmod:block/suit_case"}),
                 ("blockstates/suit_case.json", {"variants": variants}))
    else:
        files = ((f"models/block/{name}.json", model),)
    for relative, value in files:
        path = assets / relative
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps(value, indent=2) + "\n", encoding="utf-8")
