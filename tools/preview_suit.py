#!/usr/bin/env python3
"""Dibuja el traje en un PNG sin abrir Minecraft (misma geometria y texturas que el juego).

Uso:  python3 tools/preview_suit.py salida.png
"""
import math
import sys

from PIL import Image, ImageDraw

import suit_art

SCHEMES = [(0x8E9AAB, 0xD9AE52, 0x7FF0E6), (0x9C3B32, 0x3F454E, 0xFFD27A), (0x2F3742, 0x6C7786, 0x66FF99)]


def corners(box, name):
    """Esquinas (arriba-izq, arriba-der, abajo-der, abajo-izq) de una cara vista desde fuera."""
    x0, y0, z0 = (box.origin[i] - box.inflate[i] for i in range(3))
    x1, y1, z1 = (box.origin[i] + box.size[i] + box.inflate[i] for i in range(3))
    left = box.part.startswith("left") or (box.mirror_of is not None)
    right_side = ((x0, y0, z1), (x0, y0, z0), (x0, y1, z0), (x0, y1, z1))
    left_side = ((x1, y0, z0), (x1, y0, z1), (x1, y1, z1), (x1, y1, z0))
    front = ((x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0))
    back = ((x1, y0, z1), (x0, y0, z1), (x0, y1, z1), (x1, y1, z1))
    top = ((x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0))
    bottom = ((x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1))
    table = {"front": front, "back": back, "top": top, "bottom": bottom,
             "outer": left_side if left else right_side, "inner": right_side if left else left_side}
    quad = table[name]
    if left:  # textura reflejada
        quad = (quad[1], quad[0], quad[3], quad[2])
    return quad


def lerp(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def quads(model, scheme, yaw, blaster):
    colors = {"P": scheme[0], "S": scheme[1], "L": scheme[2]}
    sin, cos = math.sin(math.radians(yaw)), math.cos(math.radians(yaw))
    pitch = math.radians(8)

    def view(point):
        x, y, z = point
        x, z = x * cos - z * sin, x * sin + z * cos
        y, z = y * math.cos(pitch) + z * math.sin(pitch), z * math.cos(pitch) - y * math.sin(pitch)
        return x, y, z

    for name in ("legs", "boots", "chest", "helmet"):
        for box in model[name]:
            if box.child == "blaster" and not blaster:
                continue
            pivot = suit_art.PIVOTS[box.part]
            for face_name, face in box.faces.items():
                quad = [tuple(c[i] + pivot[i] for i in range(3)) for c in corners(box, face_name)]
                shade = {"top": 1.0, "bottom": 0.5, "front": 0.92, "back": 0.8}.get(face_name, 0.68)
                for j in range(face.h):
                    for i in range(face.w):
                        zone = face.zone[j][i]
                        if zone is None:
                            continue
                        value = face.value[j][i]
                        if zone == "B":
                            rgb = value
                        else:
                            tint = colors[zone]
                            rgb = tuple((tint >> s & 255) * value // 255 for s in (16, 8, 0))
                        k = 1.0 if zone == "L" else shade
                        points = []
                        for du, dv in ((0, 0), (1, 0), (1, 1), (0, 1)):
                            u, v = (i + du) / face.w, (j + dv) / face.h
                            points.append(view(lerp(lerp(quad[0], quad[1], u), lerp(quad[3], quad[2], u), v)))
                        depth = sum(p[2] for p in points) / 4
                        yield depth, points, tuple(int(c * k) for c in rgb)


def render(model, scheme, yaw, blaster=False, scale=14, size=(280, 540)):
    image = Image.new("RGB", size, (52, 58, 66))
    draw = ImageDraw.Draw(image)
    for _, points, color in sorted(quads(model, scheme, yaw, blaster), key=lambda q: -q[0]):
        draw.polygon([(size[0] / 2 + p[0] * scale, 150 + p[1] * scale) for p in points], fill=color)
    return image


def main(path):
    model, _, _ = suit_art.build()
    views = [render(model, SCHEMES[0], yaw) for yaw in (0, 35, 90, 180)]
    views += [render(model, scheme, -30, blaster=index == 0) for index, scheme in enumerate(SCHEMES[1:])]
    sheet = Image.new("RGB", (280 * 3, 540 * 2), (52, 58, 66))
    for index, view in enumerate(views):
        sheet.paste(view, (280 * (index % 3), 540 * (index // 3)))
    sheet.save(path)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "traje.png")
