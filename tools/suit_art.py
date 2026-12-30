"""Modelo 3D y texturas del traje de maletin.

La geometria y la pintura viven juntas: de aqui salen las texturas, la clase Java
SuitModelLayers (generada) y la vista previa de tools/preview_suit.py.

Unidades: pixeles de modelo (16 = un bloque), con la Y hacia abajo como en Minecraft.
Las texturas se pintan a 4 texeles por pixel. Cada texel va a una sola zona:
P principal y S secundario (grises que el juego tine), L luces, B fondo (sin tinte).
"""
from dataclasses import dataclass, field
from pathlib import Path

from PIL import Image

S = 4  # texeles por pixel de modelo
ATLAS_W = 128
PIVOTS = {"head": (0, 0, 0), "body": (0, 0, 0), "right_arm": (-5, 2, 0), "left_arm": (5, 2, 0),
          "right_leg": (-1.9, 12, 0), "left_leg": (1.9, 12, 0)}
FABRIC, WEAVE, GROOVE = (38, 41, 49), (43, 46, 55), (22, 24, 30)


# ---------------------------------------------------------------- lienzo de una cara
class Face:
    """Cara de una caja. Se pinta en pixeles de modelo, mirandola desde fuera."""

    def __init__(self, w, h):
        self.w, self.h = max(1, round(w * S)), max(1, round(h * S))
        self.zone = [["B"] * self.w for _ in range(self.h)]
        self.value = [[FABRIC if (x // 2 + y // 2) % 2 else WEAVE for x in range(self.w)]
                      for y in range(self.h)]

    def mask(self, points):
        """Texeles cuyo centro cae dentro del poligono."""
        result = set()
        for y in range(self.h):
            cy = (y + 0.5) / S
            xs = []
            for (x1, y1), (x2, y2) in zip(points, points[1:] + points[:1]):
                if (y1 <= cy < y2) or (y2 <= cy < y1):
                    xs.append(x1 + (cy - y1) * (x2 - x1) / (y2 - y1))
            xs.sort()
            for a, b in zip(xs[::2], xs[1::2]):
                result.update((x, y) for x in range(self.w) if a <= (x + 0.5) / S < b)
        return result

    @staticmethod
    def box(x0, y0, x1, y1):
        return [(x0, y0), (x1, y0), (x1, y1), (x0, y1)]

    def plate(self, shape, zone="P", base=222, wrap=False):
        """Placa metalica con contorno, bisel y degradado. wrap: sigue por los lados."""
        mask = self.mask(shape)
        if not mask:
            return
        top = min(y for _, y in mask)
        height = max(1, max(y for _, y in mask) - top)

        def inside(x, y):
            if wrap and (x < 0 or x >= self.w):
                x = min(max(x, 0), self.w - 1)
            return (x, y) in mask

        for x, y in mask:
            if not all(inside(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                value = 112
            elif not inside(x, y - 2) or not inside(x - 2, y):
                value = 255
            elif not inside(x, y + 2) or not inside(x + 2, y):
                value = 168
            else:
                brushed = ((y * 7 + x // 5) % 5) - 2
                value = base + 16 - 34 * (y - top) // height + brushed * 2
            self.zone[y][x] = zone
            self.value[y][x] = max(0, min(255, value))

    def rect(self, x0, y0, x1, y1, zone="P", **kwargs):
        self.plate(self.box(x0, y0, x1, y1), zone, **kwargs)

    def fill(self, shape, zone, value):
        for x, y in self.mask(shape):
            self.zone[y][x] = zone
            self.value[y][x] = value

    def groove(self, x0, y0, x1, y1):
        self.fill(self.box(x0, y0, x1, y1), "B", GROOVE)

    def light(self, shape):
        mask = self.mask(shape)
        for x, y in mask:
            edge = not all((x + dx, y + dy) in mask or not (0 <= x + dx < self.w and 0 <= y + dy < self.h)
                           for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            self.zone[y][x] = "L"
            self.value[y][x] = 200 if edge else 255

    def rivet(self, x, y):
        px, py = int(x * S), int(y * S)
        for dx, dy, value in ((0, 0, 255), (1, 0, 190), (0, 1, 190), (1, 1, 105)):
            if 0 <= px + dx < self.w and 0 <= py + dy < self.h:
                zone = self.zone[py + dy][px + dx]
                if zone in "PS":
                    self.value[py + dy][px + dx] = value


# ---------------------------------------------------------------- cajas
@dataclass
class Box:
    part: str
    origin: tuple
    size: tuple  # tamano UV (enteros)
    paint: object
    inflate: tuple = (0, 0, 0)
    mirror_of: "Box" = None
    child: str = None  # parte opcional que se puede ocultar
    uv: tuple = None
    faces: dict = field(default_factory=dict)

    def build_faces(self):
        w, h, d = self.size
        self.faces = {"front": Face(w, h), "back": Face(w, h), "outer": Face(d, h), "inner": Face(d, h),
                      "top": Face(w, d), "bottom": Face(w, d)}
        self.paint(self.faces)


class Side:
    """Cara lateral descrita por la distancia al borde delantero (f=0 es delante)."""

    def __init__(self, face, front_at_right):
        self.face, self.flip, self.width = face, front_at_right, face.w / S

    def points(self, points):
        return [(self.width - f, y) for f, y in points] if self.flip else points

    def plate(self, points, *args, **kwargs):
        self.face.plate(self.points(points), *args, **kwargs)

    def rect(self, f0, y0, f1, y1, *args, **kwargs):
        self.plate(Face.box(f0, y0, f1, y1), *args, **kwargs)

    def light(self, f0, y0, f1, y1):
        self.face.light(self.points(Face.box(f0, y0, f1, y1)))

    def groove(self, f0, y0, f1, y1):
        self.face.fill(self.points(Face.box(f0, y0, f1, y1)), "B", GROOVE)

    def rivet(self, f, y):
        self.face.rivet(self.width - f - 0.5 if self.flip else f, y)


def sides(f):
    """(lado exterior, lado interior) para una extremidad o mitad derecha."""
    return Side(f["outer"], True), Side(f["inner"], False)


def octagon(cx, cy, r):
    a = r * 0.45
    return [(cx - a, cy - r), (cx + a, cy - r), (cx + r, cy - a), (cx + r, cy + a),
            (cx + a, cy + r), (cx - a, cy + r), (cx - r, cy + a), (cx - r, cy - a)]


def all_plates(zone, base=222):
    def paint(f):
        for face in f.values():
            face.rect(0, 0, face.w / S, face.h / S, zone, base=base)
    return paint


# ---------------------------------------------------------------- casco
def helmet_shell(f):
    top = f["top"]
    top.rect(0, 0, 8, 8)
    top.groove(2, 0.5, 2.25, 7.5)
    top.groove(5.75, 0.5, 6, 7.5)
    for x, y in ((0.75, 0.75), (6.75, 0.75), (0.75, 6.75), (6.75, 6.75)):
        top.rivet(x, y)
    front = f["front"]
    front.rect(0, 0, 8, 2.25)
    front.rect(1.5, 1.25, 6.5, 2, "S")
    for x0, x1 in ((0, 1.25), (6.75, 8)):
        front.rect(x0, 2.25, x1, 7)
        front.light(Face.box(x0, 3, x1, 4))
    front.rect(0.25, 7, 7.75, 8, "S")
    for side in sides(f):
        side.plate([(0, 0), (8, 0), (8, 5.5), (5.5, 8), (0, 8)])
        side.rect(0, 2.5, 3.25, 4.5, "S")
        side.light(0, 3, 2.5, 4)
        side.plate(octagon(4.75, 4.25, 2), "S", base=200)
        side.groove(0.25, 6, 3.5, 6.25)
        side.rect(5.75, 6.25, 8, 7, "S")
        side.rect(5.75, 7.25, 8, 8, "S")
        side.rivet(0.75, 0.75)
        side.rivet(6.75, 0.75)
    back = f["back"]
    back.plate([(0, 0), (8, 0), (8, 4), (6, 5), (2, 5), (0, 4)])
    back.groove(3.875, 0.5, 4.125, 4.5)
    for y in (5.25, 6.25, 7.25):
        back.rect(1, y, 7, y + 0.75, "S")
    back.light(Face.box(3.25, 3.5, 4.75, 4))


def faceplate(f):
    front = f["front"]
    front.plate([(0, 0), (6, 0), (6, 4), (4.5, 6), (1.5, 6), (0, 4)])
    front.plate([(0, 0.5), (2.25, 0.5), (3, 1.25), (3.75, 0.5), (6, 0.5), (6, 2.75),
                 (4, 2.75), (3, 3.5), (2, 2.75), (0, 2.75)], "S", base=190)
    front.light([(0, 1), (2.1, 1), (3, 1.9), (3.9, 1), (6, 1), (6, 2.25), (3.8, 2.25),
                 (3, 3), (2.2, 2.25), (0, 2.25)])
    front.plate([(1.75, 3.9), (4.25, 3.9), (3.75, 5.75), (2.25, 5.75)], "S", base=200)
    front.groove(2.25, 4.5, 3.75, 4.75)
    front.groove(2.5, 5.125, 3.5, 5.375)
    for side in (f["outer"], f["inner"], f["top"], f["bottom"]):
        side.rect(0, 0, side.w / S, side.h / S)
    for side in (f["outer"], f["inner"]):
        side.light(Face.box(0, 1, 1, 2.25))


def crest(f):
    top = f["top"]
    for y in (0, 2.75, 5.5):
        top.rect(0, y, 2, y + 2.5, "S")
    for face in (f["outer"], f["inner"]):
        face.rect(0, 0, 8, 1, "S", base=190)
    f["front"].rect(0, 0, 2, 1, "S")
    f["front"].light(Face.box(0.5, 0.25, 1.5, 0.75))
    f["back"].rect(0, 0, 2, 1, "S")


def ear(f):
    for name, face in f.items():
        face.rect(0, 0, face.w / S, face.h / S, "S")
    f["outer"].plate(octagon(1.5, 1.5, 1.25), "P")
    f["outer"].light(octagon(1.5, 1.5, 0.55))


# ---------------------------------------------------------------- torso
def torso(f):
    front = f["front"]
    front.rect(0, 0, 8, 1.25, "S", wrap=True)
    front.rect(0.25, 1.25, 7.75, 5.75)
    front.plate([(1, 6), (7, 6), (6.5, 7.25), (1.5, 7.25)])
    front.plate([(1.5, 7.25), (6.5, 7.25), (6, 8.5), (2, 8.5)])
    front.plate([(2, 8.5), (6, 8.5), (5.5, 9.75), (2.5, 9.75)])
    for x0, x1 in ((0.25, 1.25), (6.75, 7.75)):
        front.rect(x0, 6.25, x1, 9.5, "S", base=170)
    front.rect(0, 10, 8, 11, "S", wrap=True)
    for name in ("outer", "inner"):
        side = f[name]
        side.rect(0.25, 0, 3.75, 4.25)
        side.rect(0.75, 2, 3.25, 2.75, "S")
        side.rect(0.5, 5, 3.5, 6.25)
        side.rect(0.75, 6.5, 3.25, 7.75)
        side.rect(0.5, 10, 3.5, 11, "S")
    back = f["back"]
    back.rect(0, 0, 8, 1.25, "S", wrap=True)
    back.rect(0.25, 1.25, 7.75, 5)
    back.plate([(0.5, 5), (7.5, 5), (6, 9), (2, 9)])
    for y in (5.5, 6.75, 8, 9.25):
        back.rect(3, y, 5, y + 1, "S")
    back.rect(0, 10.25, 8, 11.25, "S", wrap=True)
    f["top"].rect(0, 0, 8, 4)


def pectoral(f):
    front = f["front"]
    front.plate([(0, 0), (3.75, 0), (3.75, 1.25), (2.5, 2), (2.5, 4), (1.75, 5), (0, 3.75)])
    front.plate([(8, 0), (4.25, 0), (4.25, 1.25), (5.5, 2), (5.5, 4), (6.25, 5), (8, 3.75)])
    front.rect(0.25, 0.25, 3.25, 1, "S")
    front.rect(4.75, 0.25, 7.75, 1, "S")
    front.light(Face.box(0.75, 2.75, 1.75, 3.25))
    front.light(Face.box(6.25, 2.75, 7.25, 3.25))
    front.rivet(0.5, 1.5)
    front.rivet(7, 1.5)
    for name in ("outer", "inner"):
        f[name].rect(0, 0, 1, 4)
    f["top"].rect(0, 0, 8, 1, "S")
    f["bottom"].rect(0, 0, 8, 1, "S", base=160)


def core(f):
    front = f["front"]
    front.plate(octagon(2, 1.5, 2), "S")
    front.fill(octagon(2, 1.5, 1.25), "B", GROOVE)
    front.light(octagon(2, 1.5, 0.9))
    front.rivet(0.25, 0.25)
    front.rivet(3.25, 2.25)
    for name in ("outer", "inner", "top", "bottom"):
        face = f[name]
        face.rect(0, 0, face.w / S, face.h / S, "S", base=185)


def case_pack(f):
    """El propio maletin, plegado a la espalda."""
    back = f["back"]
    back.plate([(0.5, 0), (6.5, 0), (7, 0.5), (7, 7.5), (6.5, 8), (0.5, 8), (0, 7.5), (0, 0.5)])
    for x, y in ((0, 0), (5.5, 0), (0, 6.5), (5.5, 6.5)):
        back.rect(x, y, x + 1.5, y + 1.5, "S")
        back.rivet(x + 0.5, y + 0.5)
    for x0, y0, x1, y1 in ((1.5, 0, 5.5, 0.75), (1.5, 7.25, 5.5, 8), (0, 1.5, 0.75, 6.5), (6.25, 1.5, 7, 6.5)):
        back.rect(x0, y0, x1, y1, "S")
    back.groove(0.75, 3.875, 6.25, 4.125)
    back.plate([(2.25, 1.25), (4.75, 1.25), (5, 2.5), (4.25, 2.5), (4.25, 1.9), (2.75, 1.9),
                (2.75, 2.5), (2, 2.5)], "S")
    back.rect(1.75, 5.75, 5.25, 6.25, "P", base=190)
    back.rect(1, 3.25, 2.25, 4.75, "S")
    back.rect(4.75, 3.25, 6, 4.75, "S")
    back.plate(octagon(3.5, 4, 1), "S")
    back.light(octagon(3.5, 4, 0.55))
    for name in ("outer", "inner"):
        side = f[name]
        side.rect(0, 0, 2, 8, "P", base=185)
        for y in (1, 3.5, 6):
            side.rect(0.25, y, 1.75, y + 1, "S")
    for name in ("top", "bottom"):
        f[name].rect(0, 0, 7, 2, "P", base=190)
        f[name].groove(0.25, 0.875, 6.75, 1.125)


def collar(f):
    all_plates("S")(f)
    f["front"].groove(2.875, 0.25, 3.125, 1.75)


# ---------------------------------------------------------------- brazos
def arm(f):
    outer, inner = sides(f)
    front, back = f["front"], f["back"]
    for face in (front, back):
        face.rect(0, 0, 4, 3)
        face.rect(1, 3.25, 3, 4.5, "S")
    for side in (outer, inner):
        side.rect(0, 0, 4, 3)
        side.rect(1.5, 3.25, 2.5, 4.75, "S")
    front.rect(0.25, 9.75, 3.75, 11.25)
    back.rect(0.25, 9.75, 3.75, 11.25)
    for x in (1, 2, 3):
        front.groove(x - 0.125, 10.75, x + 0.125, 12)
    outer.plate([(0.25, 9.75), (3.75, 9.75), (3.75, 11), (2, 11.75), (0.25, 11)])
    outer.rivet(1.75, 10.25)
    inner.face.plate(octagon(2, 10.75, 1.1), "S")
    inner.face.light(octagon(2, 10.75, 0.55))
    f["top"].rect(0, 0, 4, 4)
    f["bottom"].rect(0, 0, 4, 4, "S")
    f["bottom"].light(octagon(2, 2, 0.9))


def pauldron(f):
    top = f["top"]
    top.rect(0, 0, 5, 5)
    top.rect(1.75, 0.25, 3.25, 4.75, "S")
    for x, y in ((0.5, 0.5), (4, 0.5), (0.5, 4), (4, 4)):
        top.rivet(x, y)
    outer = f["outer"]
    outer.plate([(0, 0), (5, 0), (5, 3), (3.75, 4), (1.25, 4), (0, 3)])
    outer.rect(0.75, 0.75, 4.25, 2.25, "S")
    outer.light(Face.box(1.25, 1.25, 3.75, 1.75))
    for name in ("front", "back"):
        face = f[name]
        face.plate([(0, 0), (5, 0), (5, 4), (3, 4), (0, 2.75)])
        face.rect(0.75, 0.75, 4.25, 1.5, "S")
        face.rivet(3.75, 2.5)
    f["inner"].rect(0, 0, 5, 4, "P", base=180)
    f["bottom"].rect(0, 0, 5, 5, "S", base=150)


def pauldron_slat(f):
    for face in f.values():
        face.rect(0, 0, face.w / S, face.h / S, "P", base=200)


def cuff(f):
    for name in ("front", "back", "outer", "inner"):
        face = f[name]
        face.rect(0, 0, 5, 4)
        face.rect(0, 3.25, 5, 4, "S", wrap=True)
    f["front"].groove(2.375, 1, 2.625, 3)
    f["front"].rivet(0.75, 1.25)
    f["front"].rivet(3.75, 1.25)
    f["outer"].rect(1.5, 0.75, 3.5, 3.25, "S")
    f["outer"].light(Face.box(2.25, 1.25, 2.75, 2.75))
    f["back"].light(Face.box(1.5, 1.75, 3.5, 2.25))
    for name in ("top", "bottom"):
        f[name].rect(0, 0, 5, 5, "S", base=170)
        f[name].fill(Face.box(1, 1, 4, 4), "B", GROOVE)


def blaster(f):
    for face in f.values():
        face.rect(0, 0, face.w / S, face.h / S, "S", base=205)
    for name in ("outer", "front", "back"):
        face = f[name]
        face.groove(0, 1.25, face.w / S, 1.5)
        face.groove(0, 3.25, face.w / S, 3.5)
    f["outer"].light(Face.box(0.5, 1.75, 1.5, 3))
    f["bottom"].fill(Face.box(0, 0, 2, 2), "B", GROOVE)
    f["bottom"].light(Face.box(0.25, 0.25, 1.75, 1.75))


# ---------------------------------------------------------------- piernas (capa 2)
def waist(f):
    for name in ("front", "back"):
        face = f[name]
        face.rect(0, 9, 8, 10, "S", wrap=True)
        face.plate([(1.5, 10), (6.5, 10), (5, 12), (3, 12)])
    for name in ("outer", "inner"):
        f[name].rect(0.5, 10, 3.5, 11.5)


def belt(f):
    for name in ("front", "back", "outer", "inner"):
        face = f[name]
        width = face.w / S
        face.rect(0, 0, width, 2, "S", wrap=True)
        face.groove(0, 0.875, width, 1.125)
        for x in range(1, int(width), 2):
            face.rivet(x - 0.25, 0.25)
    f["top"].rect(0, 0, 8, 4, "S", base=160)
    f["bottom"].rect(0, 0, 8, 4, "S", base=150)


def buckle(f):
    all_plates("P")(f)
    f["front"].plate(octagon(1.5, 1, 1), "S")
    f["front"].light(octagon(1.5, 1, 0.55))


def thigh(f):
    outer, inner = sides(f)
    front, back = f["front"], f["back"]
    front.plate([(0.25, 0.5), (3.75, 0.5), (3.75, 3), (2, 4.25), (0.25, 3)])
    front.groove(1.875, 1, 2.125, 3)
    front.rect(0.5, 7, 3.5, 10)
    back.rect(0.25, 1, 3.75, 3.75)
    back.rect(1, 4.25, 3, 5.75, "S")
    back.rect(0.5, 6.25, 3.5, 9.5)
    for side in (outer, inner):
        side.rect(0.5, 0.5, 3.5, 3.5)
        side.rect(1.25, 3.75, 2.75, 6, "S")
        side.rect(0.5, 6.5, 3.5, 9.5)
    outer.light(1.75, 6.75, 2.25, 9)
    f["top"].rect(0, 0, 4, 4, "S")


def tasset(f):
    for name, face in f.items():
        face.rect(0, 0, face.w / S, face.h / S)
    outer = f["outer"]
    outer.rect(0, 3.75, 4, 5, "S")
    outer.rect(1, 0.75, 3, 3, "S")
    outer.light(Face.box(1.75, 1.25, 2.25, 2.5))


def knee(f):
    all_plates("S")(f)
    f["front"].plate([(0.75, 0), (2.25, 0), (3, 1), (3, 2), (1.5, 3), (0, 2), (0, 1)], "P")
    f["front"].rivet(1.25, 1.25)


# ---------------------------------------------------------------- botas
def boot(f):
    outer, inner = sides(f)
    front, back = f["front"], f["back"]
    # Solo las filas de abajo: arriba queda transparente para que se vean las perneras
    for face in (front, back, outer.face, inner.face):
        for y in range(int(6 * S)):
            face.zone[y] = [None] * face.w
    f["top"].zone = [[None] * f["top"].w for _ in range(f["top"].h)]
    for face in (front, back, outer.face, inner.face):
        face.rect(0, 6, 4, 7, "S", wrap=True)
        face.rect(0, 11, 4, 12, "S", wrap=True, base=170)
    front.plate([(0.25, 7), (3.75, 7), (3.75, 10), (2, 11), (0.25, 10)])
    front.rect(1.5, 7, 2.5, 9.75, "S")
    front.light(Face.box(1.75, 7.5, 2.25, 8.75))
    back.rect(0.25, 7, 3.75, 11)
    for side in (outer, inner):
        side.rect(0, 7, 4, 11)
        side.face.plate(octagon(2, 9, 1.25), "S")
        side.face.rivet(1.75, 8.75)
    outer.light(0.25, 10.25, 3.75, 10.75)
    f["bottom"].rect(0, 0, 4, 4, "S", base=165)
    f["bottom"].light(octagon(2, 2, 1.1))


def toe(f):
    all_plates("P")(f)
    f["front"].rect(0, 1.25, 4, 2, "S")
    f["top"].groove(0, 0.375, 4, 0.625)


def sole(f):
    all_plates("S", 165)(f)
    f["bottom"].fill(octagon(2, 2.5, 1.5), "B", GROOVE)
    f["bottom"].light(octagon(2, 2.5, 0.9))


def nozzle(f):
    all_plates("S")(f)
    f["back"].groove(0, 0.875, 2, 1.125)
    f["back"].groove(0, 1.875, 2, 2.125)
    f["bottom"].fill(Face.box(0, 0, 2, 1), "B", GROOVE)
    f["bottom"].light(Face.box(0.25, 0.25, 1.75, 0.75))


# ---------------------------------------------------------------- montaje
def mirrored(box):
    part = box.part.replace("right_", "left_")
    x, y, z = box.origin
    child = box.child
    return Box(part, (-x - box.size[0], y, z), box.size, box.paint, box.inflate, mirror_of=box, child=child)


def pieces():
    ears = Box("head", (4.4, -5.5, -1.5), (1, 3, 3), ear)
    helmet = [
        Box("head", (-4, -8, -4), (8, 8, 8), helmet_shell, (0.7, 0.7, 0.7)),
        Box("head", (-3, -6, -5.2), (6, 6, 1), faceplate, (0.1, 0.15, 0)),
        Box("head", (-1, -9.25, -4), (2, 1, 8), crest, (0, 0, 0.2)),
        ears,
        Box("head", (-5.4, -5.5, -1.5), (1, 3, 3), ear, mirror_of=ears),
    ]
    right_arm = [
        Box("right_arm", (-3, -2, -2), (4, 12, 4), arm, (0.45, 0.45, 0.45)),
        Box("right_arm", (-3.9, -3.3, -2.5), (5, 4, 5), pauldron, (0.25, 0.1, 0.25)),
        Box("right_arm", (-3.8, 0.9, -2.5), (5, 1, 5), pauldron_slat, (0.1, 0, 0.1)),
        Box("right_arm", (-3.5, 3, -2.5), (5, 4, 5), cuff, (0.1, 0, 0.1)),
    ]
    chest = [
        Box("body", (-4, 0, -2), (8, 12, 4), torso, (0.6, 0.55, 0.6)),
        Box("body", (-4, 0.75, -3.2), (8, 5, 1), pectoral, (0.2, 0, 0)),
        Box("body", (-2, 1.75, -3.8), (4, 3, 1), core),
        Box("body", (-3, -1.1, 1.7), (6, 2, 1), collar, (0.3, 0, 0.2)),
        Box("body", (-3.5, 1, 2.5), (7, 8, 2), case_pack),
        *right_arm, *[mirrored(box) for box in right_arm],
        Box("right_arm", (-4.8, 4.5, -1), (2, 5, 2), blaster, child="blaster"),
    ]
    right_leg = [
        Box("right_leg", (-2, 0, -2), (4, 12, 4), thigh, (0.42, 0.42, 0.42)),
        Box("right_leg", (-3.1, -0.5, -2), (1, 5, 4), tasset, (0.1, 0, 0.3)),
        Box("right_leg", (-1.5, 3.75, -3.1), (3, 3, 1), knee),
    ]
    legs = [
        Box("body", (-4, 0, -2), (8, 12, 4), waist, (0.45, 0.45, 0.45)),
        Box("body", (-4, 9.25, -2), (8, 2, 4), belt, (0.75, 0, 0.75)),
        Box("body", (-1.5, 9.25, -3.3), (3, 2, 1), buckle),
        *right_leg, *[mirrored(box) for box in right_leg],
    ]
    right_boot = [
        Box("right_leg", (-2, 0, -2), (4, 12, 4), boot, (0.68, 0.68, 0.68)),
        Box("right_leg", (-2, 10.6, -3.4), (4, 2, 1), toe, (0.5, 0, 0)),
        Box("right_leg", (-2, 11.75, -3), (4, 1, 5), sole, (0.75, 0.05, 0.35)),
        Box("right_leg", (-1, 7.75, 2.4), (2, 3, 1), nozzle),
    ]
    boots = [*right_boot, *[mirrored(box) for box in right_boot]]
    return {"helmet": helmet, "chest": chest, "legs": legs, "boots": boots}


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
    """Icono del maletin, 32x32 (8x8 pixeles de modelo)."""
    face = Face(8, 8)
    face.zone = [[None] * face.w for _ in range(face.h)]
    face.plate([(2.25, 0.5), (5.75, 0.5), (6.25, 1), (6.25, 2.5), (5.25, 2.5), (5.25, 1.5),
                (2.75, 1.5), (2.75, 2.5), (1.75, 2.5), (1.75, 1)], "S")
    face.plate([(0.75, 2), (7.25, 2), (7.75, 2.5), (7.75, 7), (7.25, 7.5), (0.75, 7.5),
                (0.25, 7), (0.25, 2.5)])
    for x, y in ((0.25, 2), (6.5, 2), (0.25, 6.25), (6.5, 6.25)):
        face.rect(x, y, x + 1.25, y + 1.25, "S")
        face.rivet(x + 0.5, y + 0.5)
    face.groove(0.5, 4, 7.5, 4.25)
    for x in (1.75, 5.25):
        face.rect(x, 3.5, x + 1, 5, "S")
    face.plate(octagon(4, 5.25, 1.5), "S")
    face.fill(octagon(4, 5.25, 1), "B", GROOVE)
    face.light(octagon(4, 5.25, 0.7))
    images = {zone: Image.new("RGBA", (face.w, face.h), (0, 0, 0, 0)) for zone in "PSLB"}
    for j in range(face.h):
        for i in range(face.w):
            zone = face.zone[j][i]
            if zone is not None:
                value = face.value[j][i]
                color = value if zone == "B" else (value, value, value)
                images[zone].putpixel((i, j), (*color, 255))
    return images
