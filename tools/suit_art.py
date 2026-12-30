"""Modelo 3D y texturas del traje de maletin (diseno A2.2).

De aqui salen las texturas, la clase Java SuitModelLayers (generada) y la vista
previa de tools/preview_suit.py. Unidades: pixeles de modelo, con la Y hacia abajo.
Un texel por pixel, como una skin normal.

Cada letra es un texel: B b d = principal (laton), G g h = secundario (gris),
W c = luz, k = visor (sin tinte), . = transparente. Las partes simetricas se
escriben solo para el lado derecho; el izquierdo es su espejo.
"""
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
HEAD_FRONT = g("dbbbbbbd bBBBBBBb bBGGGGBb bGGGGGGb bkkkkkkb bgGGGGgb bbghhgbb dbbggbbd")
HEAD_SIDE = rows(8, "bBBbbbbd")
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


def pieces():
    ears = Box("head", (4.2, -6.5, -2), (1, 4, 4), g("b b b d"), g(".bb. bGGb bggb .dd."),
               top=g("b b b b"))
    helmet = [
        Box("head", (-4, -8, -4), (8, 8, 8), HEAD_FRONT, HEAD_SIDE, top=rows(8, "BBBBbbbb"),
            back=HEAD_SIDE, inflate=(0.5, 0.5, 0.5)),
        # mascara con visor en T
        Box("head", (-3, -5, -4.95), (6, 5, 1), g("GGGGGG kkkkkk GGkkGG gGhhGg .gggg."),
            rows(1, "GGGgg"), top=["GGGGGG"]),
        # refuerzo sobre la frente
        Box("head", (-3, -7.5, -4.85), (6, 2, 1), g("GGGGGG .gggg."), rows(1, "Gg"), top=["GGGGGG"]),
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
        Box("right_arm", (-4.4, 6, -1), (2, 4, 2), g("GG hh GG kk"), g("GG hh GG gg"),
            child="blaster"),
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


def build():
    """Devuelve (piezas, altos de atlas, texturas {capa: {zona: imagen}})."""
    model = pieces()
    layers = {1: model["helmet"] + model["chest"] + model["boots"], 2: model["legs"]}
    heights, textures = {}, {}
    for layer, boxes in layers.items():
        heights[layer] = pack(boxes)
        images = {zone: Image.new("RGBA", (ATLAS_W * S, heights[layer] * S), (0, 0, 0, 0)) for zone in "PSLB"}
        for box in boxes:
            if box.mirror_of is not None:
                continue
            box.build_faces()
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
            for box in children:
                lines.append(f'        {variable}.addOrReplaceChild("{box.child}", {cubes([box])}, PartPose.ZERO);')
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
    suffixes = {"P": "primary", "S": "secondary", "L": "lights", "B": "base"}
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
    images = {zone: Image.new("RGBA", (16, 16), (0, 0, 0, 0)) for zone in "PSLB"}
    for y, row in enumerate(art):
        assert len(row) == 16, row
        for x, key in enumerate(row):
            if key != ".":
                zone, value = TEXELS[key]
                color = value if zone == "B" else (value, value, value)
                images[zone].putpixel((x, y), (*color, 255))
    return images
