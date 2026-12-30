#!/usr/bin/env python3
"""Genera texturas, modelos, recetas, idiomas y escenas de Ponder del mod.

Uso (desde la raiz del repositorio):  python3 tools/gen_assets.py
Necesita Pillow. Los archivos generados se guardan en src/main/resources.
"""
import gzip
import io
import json
import struct
from pathlib import Path

from PIL import Image, ImageDraw

RES = Path(__file__).resolve().parent.parent / "src/main/resources"
ASSETS = RES / "assets/ironmod"
DATA = RES / "data"
CLEAR = (0, 0, 0, 0)


def write_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def save(image, path):
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)


def gray(v, a=255):
    return (v, v, v, a)


# ---------------------------------------------------------------- armadura
def faces(u, v, w, h, d):
    """Desplegado UV de una caja de Minecraft."""
    return {
        "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h),
    }


HEAD = faces(0, 0, 8, 8, 8)
BODY = faces(16, 16, 8, 12, 4)
ARM = faces(40, 16, 4, 12, 4)
LEG = faces(0, 16, 4, 12, 4)


class Layer:
    def __init__(self):
        self.image = Image.new("RGBA", (64, 32), CLEAR)

    def rect(self, face, x, y, w, h, color):
        fx, fy, fw, fh = face
        for i in range(max(0, x), min(fw, x + w)):
            for j in range(max(0, y), min(fh, y + h)):
                self.image.putpixel((fx + i, fy + j), color)

    def plate(self, face, y0=0, y1=None, base=214):
        """Placa con bisel: borde claro arriba y oscuro abajo."""
        _, _, w, h = face
        y1 = h if y1 is None else y1
        self.rect(face, 0, y0, w, y1 - y0, gray(base))
        self.rect(face, 0, y0, w, 1, gray(min(255, base + 30)))
        self.rect(face, 0, y1 - 1, w, 1, gray(base - 50))
        self.rect(face, 0, y0, 1, y1 - y0, gray(base - 22))
        self.rect(face, w - 1, y0, 1, y1 - y0, gray(base - 34))


SIDES = ("front", "back", "left", "right")


def armor_layer_1():
    p, s, l = Layer(), Layer(), Layer()
    # Casco: placas, cresta, gafas cuadradas y rejilla
    for name, face in HEAD.items():
        if name != "bottom":
            p.plate(face)
    s.rect(HEAD["top"], 3, 0, 2, 8, gray(225))
    s.rect(HEAD["front"], 3, 0, 2, 2, gray(225))
    for x in (0, 4):
        s.rect(HEAD["front"], x, 2, 4, 4, gray(150))
        l.rect(HEAD["front"], x + 1, 3, 2, 2, gray(255))
    for x in (2, 4):
        s.rect(HEAD["front"], x, 6, 1, 2, gray(120))
    for side in ("left", "right"):
        s.rect(HEAD[side], 2, 2, 4, 4, gray(170))
        s.rect(HEAD[side], 3, 3, 2, 2, gray(235))
    for y in (3, 5):
        s.rect(HEAD["back"], 1, y, 6, 1, gray(140))
    # Torso: cuello, cinturon, manometro y deposito trasero
    for name in SIDES + ("top",):
        p.plate(BODY[name])
    s.rect(BODY["front"], 0, 0, 8, 1, gray(200))
    s.rect(BODY["front"], 1, 1, 1, 8, gray(150))
    s.rect(BODY["front"], 6, 1, 1, 8, gray(150))
    s.rect(BODY["front"], 2, 2, 4, 5, gray(130))
    l.rect(BODY["front"], 3, 3, 2, 3, gray(255))
    s.rect(BODY["front"], 0, 9, 8, 2, gray(160))
    s.rect(BODY["front"], 3, 9, 2, 2, gray(245))
    s.rect(BODY["back"], 1, 1, 6, 8, gray(150))
    s.rect(BODY["back"], 2, 2, 1, 6, gray(220))
    s.rect(BODY["back"], 5, 2, 1, 6, gray(220))
    l.rect(BODY["back"], 3, 3, 2, 1, gray(255))
    # Brazos: hombrera, codo y emisor en la palma
    for name in SIDES + ("top", "bottom"):
        p.plate(ARM[name])
    for name in SIDES:
        s.rect(ARM[name], 0, 3, 4, 1, gray(165))
        s.rect(ARM[name], 0, 6, 4, 2, gray(130))
        s.rect(ARM[name], 0, 9, 4, 1, gray(200))
    s.rect(ARM["top"], 1, 1, 2, 2, gray(230))
    l.rect(ARM["bottom"], 1, 1, 2, 2, gray(255))
    # Botas
    for name in SIDES:
        p.plate(LEG[name], 6, 12)
        s.rect(LEG[name], 0, 6, 4, 1, gray(170))
        s.rect(LEG[name], 0, 11, 4, 1, gray(120))
    p.plate(LEG["bottom"])
    l.rect(LEG["bottom"], 1, 1, 2, 2, gray(255))
    l.rect(LEG["back"], 1, 9, 2, 1, gray(255))
    return p, s, l


def armor_layer_2():
    p, s, l = Layer(), Layer(), Layer()
    for name in SIDES:
        p.plate(BODY[name], 7, 12)
        s.rect(BODY[name], 0, 7, 8 if name in ("front", "back") else 4, 2, gray(160))
        p.plate(LEG[name], 0, 10)
        s.rect(LEG[name], 0, 4, 4, 2, gray(135))
    s.rect(BODY["front"], 3, 7, 2, 2, gray(240))
    s.rect(LEG["front"], 1, 4, 2, 2, gray(230))
    for side in ("left", "right"):
        l.rect(LEG[side], 1, 1, 1, 3, gray(255))
    return p, s, l


def armor():
    for number, layers in ((1, armor_layer_1()), (2, armor_layer_2())):
        for suffix, layer in zip(("primary", "secondary", "lights"), layers):
            save(layer.image, ASSETS / f"textures/models/armor/suit_layer_{number}_{suffix}.png")


# ---------------------------------------------------------------- objetos
def canvas():
    image = Image.new("RGBA", (16, 16), CLEAR)
    return image, ImageDraw.Draw(image)


def item_model(name, *layers):
    write_json(ASSETS / f"models/item/{name}.json", {
        "parent": "minecraft:item/generated",
        "textures": {f"layer{i}": f"ironmod:item/{texture}" for i, texture in enumerate(layers)},
    })


def case_textures():
    body, d = canvas()
    d.rectangle([1, 5, 14, 13], fill=gray(205), outline=gray(120))
    d.line([2, 6, 13, 6], fill=gray(245))
    d.line([2, 9, 13, 9], fill=gray(160))
    trim, d = canvas()
    d.rectangle([5, 2, 10, 4], outline=gray(190))
    for x, y in ((1, 5), (13, 5), (1, 12), (13, 12)):
        d.rectangle([x, y, x + 1, y + 1], fill=gray(235))
    d.rectangle([3, 8, 4, 10], fill=gray(230))
    d.rectangle([11, 8, 12, 10], fill=gray(230))
    lights, d = canvas()
    d.rectangle([7, 10, 8, 11], fill=gray(255))
    for name, image in (("suit_case_primary", body), ("suit_case_secondary", trim),
                        ("suit_case_lights", lights)):
        save(image, ASSETS / f"textures/item/{name}.png")
    layers = ("suit_case_primary", "suit_case_secondary", "suit_case_lights")
    item_model("suit_case", *layers)
    for piece in ("helmet", "chestplate", "leggings", "boots"):
        item_model(f"suit_{piece}", *layers)


BRASS = (201, 162, 75, 255)
BRASS_DARK = (122, 92, 38, 255)
BRASS_LIGHT = (246, 218, 138, 255)
STEEL = (139, 143, 148, 255)
STEEL_DARK = (66, 72, 80, 255)
CYAN = (127, 240, 230, 255)
RED = (214, 55, 46, 255)
ORANGE = (245, 140, 40, 255)


def bracelet_texture():
    image, d = canvas()
    d.ellipse([2, 3, 13, 14], outline=BRASS_DARK, width=3)
    d.ellipse([3, 4, 12, 13], outline=BRASS, width=1)
    d.rectangle([5, 2, 10, 6], fill=BRASS_LIGHT, outline=BRASS_DARK)
    d.rectangle([7, 3, 8, 5], fill=CYAN)
    d.line([11, 1, 13, 3], fill=CYAN)
    d.point([(13, 1), (3, 2), (2, 1)], fill=CYAN)
    save(image, ASSETS / "textures/item/arc_bracelet.png")
    item_model("arc_bracelet", "arc_bracelet")


def module_base():
    image, d = canvas()
    d.rectangle([1, 1, 14, 14], fill=(172, 140, 74, 255), outline=BRASS_DARK)
    d.line([2, 2, 13, 2], fill=BRASS_LIGHT)
    d.point([(2, 3), (13, 3), (2, 13), (13, 13)], fill=BRASS_DARK)
    return image, d


def module_textures():
    def visor(d):
        d.rectangle([2, 6, 7, 10], fill=CYAN, outline=STEEL_DARK)
        d.rectangle([8, 6, 13, 10], fill=CYAN, outline=STEEL_DARK)

    def plating(d):
        d.polygon([(4, 4), (11, 4), (11, 9), (7, 13), (4, 9)], fill=STEEL, outline=STEEL_DARK)
        d.line([7, 5, 7, 11], fill=(220, 222, 225, 255))

    def battery(d):
        d.rectangle([6, 3, 9, 4], fill=STEEL_DARK)
        d.rectangle([4, 5, 11, 13], fill=STEEL, outline=STEEL_DARK)
        d.line([6, 9, 9, 9], fill=CYAN)
        d.line([7, 8, 7, 10], fill=CYAN)
        d.line([8, 8, 8, 10], fill=CYAN)

    def drone(d):
        d.rectangle([5, 7, 10, 10], fill=STEEL_DARK)
        d.rectangle([7, 8, 8, 9], fill=CYAN)
        for x in (2, 10):
            d.line([x, 4, x + 3, 4], fill=(235, 235, 235, 255))
            d.line([x + 1, 5, x + 1, 6], fill=STEEL_DARK)
        d.line([4, 6, 11, 6], fill=STEEL_DARK)

    def blaster(d):
        d.rectangle([3, 6, 10, 9], fill=STEEL, outline=STEEL_DARK)
        d.rectangle([4, 10, 6, 13], fill=STEEL_DARK)
        d.rectangle([11, 7, 12, 8], fill=CYAN)

    def heavy(d):
        for y in (4, 8):
            d.rectangle([3, y, 10, y + 3], fill=STEEL, outline=STEEL_DARK)
            d.rectangle([11, y + 1, 13, y + 2], fill=RED)
        d.rectangle([4, 12, 7, 13], fill=STEEL_DARK)

    def thruster(d):
        d.polygon([(5, 3), (10, 3), (12, 9), (3, 9)], fill=STEEL, outline=STEEL_DARK)
        d.polygon([(5, 10), (10, 10), (7, 14)], fill=ORANGE)
        d.line([7, 10, 8, 10], fill=(255, 230, 120, 255))

    def mega(d):
        for x in (2, 9):
            d.polygon([(x + 1, 3), (x + 3, 3), (x + 4, 9), (x, 9)], fill=STEEL, outline=STEEL_DARK)
            d.polygon([(x, 10), (x + 4, 10), (x + 2, 14)], fill=CYAN)

    drawings = {
        "visor": visor, "plating": plating, "battery": battery, "stealth_drone": drone,
        "blaster": blaster, "heavy_blaster": heavy, "thruster": thruster, "mega_thruster": mega,
    }
    for name, drawing in drawings.items():
        image, d = module_base()
        drawing(d)
        save(image, ASSETS / f"textures/item/{name}_module.png")
        item_model(f"{name}_module", f"{name}_module")


# ---------------------------------------------------------------- bloques
def gauntlet_textures():
    image = Image.new("RGBA", (16, 16), gray(215))
    d = ImageDraw.Draw(image)
    d.rectangle([0, 0, 15, 15], outline=gray(150))
    for y in (4, 9):
        d.line([1, y, 14, y], fill=gray(165))
        d.line([1, y + 1, 14, y + 1], fill=gray(245))
    d.point([(2, 2), (13, 2), (2, 13), (13, 13)], fill=gray(255))
    save(image, ASSETS / "textures/block/gauntlet.png")
    light = Image.new("RGBA", (16, 16), CYAN)
    ImageDraw.Draw(light).rectangle([3, 3, 12, 12], fill=(220, 255, 250, 255))
    save(light, ASSETS / "textures/block/gauntlet_light.png")


def element(start, end, texture, tint=False):
    sx, sy, sz = (min(16.0, end[i] - start[i]) for i in range(3))
    sizes = {"north": (sx, sy), "south": (sx, sy), "east": (sz, sy), "west": (sz, sy),
             "up": (sx, sz), "down": (sx, sz)}
    result = {"from": list(start), "to": list(end), "faces": {}}
    for face, (w, h) in sizes.items():
        data = {"uv": [0, 0, w, h], "texture": f"#{texture}"}
        if tint:
            data["tintindex"] = 0
        result["faces"][face] = data
    return result


def block_models():
    casing = "create:block/andesite_casing"
    brass = "create:block/brass_casing"
    metal = "create:block/brass_block"
    light = "ironmod:block/gauntlet_light"
    gauntlet = "ironmod:block/gauntlet"

    station = {
        "parent": "minecraft:block/block",
        "textures": {"particle": brass, "casing": casing, "brass": brass, "metal": metal, "light": light},
        "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, -2.5, 0], "scale": [0.5, 0.5, 0.5]}},
        "elements": [
            element((0, 0, 0), (16, 3, 16), "casing"),
            element((5, 3, 5), (11, 10, 11), "metal"),
            element((1, 10, 1), (15, 13, 15), "brass"),
            element((1, 13, 13), (3, 24, 15), "casing"),
            element((13, 13, 13), (15, 24, 15), "casing"),
            element((1, 24, 13), (15, 26, 15), "metal"),
            element((7, 22, 13.5), (9, 24, 14.5), "light"),
        ],
    }
    table = {
        "parent": "minecraft:block/block",
        "textures": {"particle": brass, "casing": casing, "brass": brass},
        "elements": [
            element((0, 0, 0), (3, 10, 3), "casing"),
            element((13, 0, 0), (16, 10, 3), "casing"),
            element((0, 0, 13), (3, 10, 16), "casing"),
            element((13, 0, 13), (16, 10, 16), "casing"),
            element((0, 10, 0), (16, 12, 16), "brass"),
            element((7, 12, 13), (9, 21, 15), "casing"),
        ],
    }
    arm = {
        "textures": {"particle": metal, "metal": metal, "casing": casing, "light": light},
        "elements": [
            element((6.5, 19, 13), (9.5, 22, 15.5), "metal"),
            element((7, 19.5, 7), (9, 21, 13), "casing"),
            element((6.5, 16, 6.5), (9.5, 20, 8.5), "metal"),
            element((7.5, 14.5, 7), (8.5, 16, 8), "light"),
        ],
    }
    worn = {
        "textures": {"particle": gauntlet, "plate": gauntlet, "light": light},
        "elements": [
            element((5.75, 5.5, 5.75), (10.25, 10.25, 10.25), "plate", tint=True),
            element((5.5, 5.25, 5.5), (10.5, 6.5, 10.5), "plate", tint=True),
            element((7, 10.25, 7), (9, 10.75, 9), "light"),
        ],
    }
    for name, model in (("suit_station", station), ("repair_table", table),
                        ("repair_arm", arm), ("gauntlet", worn)):
        write_json(ASSETS / f"models/block/{name}.json", model)

    for name in ("suit_station", "repair_table"):
        variants = {}
        for facing, angle in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            variant = {"model": f"ironmod:block/{name}"}
            if angle:
                variant["y"] = angle
            variants[f"facing={facing}"] = variant
        write_json(ASSETS / f"blockstates/{name}.json", {"variants": variants})
        write_json(ASSETS / f"models/item/{name}.json", {"parent": f"ironmod:block/{name}"})


# ---------------------------------------------------------------- datos
def item(name):
    return {"item": name}


def shaped(name, pattern, key, category="equipment"):
    write_json(DATA / f"ironmod/recipe/{name}.json", {
        "type": "minecraft:crafting_shaped",
        "category": category,
        "pattern": pattern,
        "key": {letter: item(value) for letter, value in key.items()},
        "result": {"id": f"ironmod:{name}", "count": 1},
    })


def data():
    brass = "create:brass_sheet"
    iron = "create:iron_sheet"
    tube = "create:electron_tube"
    mechanism = "create:precision_mechanism"
    propeller = "create:propeller"

    write_json(DATA / "ironmod/recipe/suit_case.json", {
        "type": "create:mechanical_crafting",
        "accept_mirrored": False,
        "category": "misc",
        "key": {"B": item(brass), "E": item(tube), "P": item(mechanism),
                "C": item("create:brass_casing"), "I": item(iron)},
        "pattern": [" BBB ", "BEPEB", "BPCPB", "BIIIB", " BBB "],
        "result": {"count": 1, "id": "ironmod:suit_case"},
        "show_notification": False,
    })
    shaped("arc_bracelet", [" Q ", "BPB", " B "],
           {"Q": "create:polished_rose_quartz", "B": brass, "P": mechanism})
    shaped("suit_station", ["BBB", "PCP", "A A"],
           {"B": brass, "P": mechanism, "C": "create:brass_casing", "A": "create:andesite_alloy"}, "misc")
    shaped("repair_table", ["IHI", " C ", "ASA"],
           {"I": iron, "H": "create:brass_hand", "C": "create:andesite_casing",
            "A": "create:andesite_alloy", "S": "create:shaft"}, "misc")
    shaped("visor_module", ["BBB", "GEG"], {"B": brass, "G": "minecraft:glass_pane", "E": tube})
    shaped("plating_module", ["III", "IAI", " I "], {"I": iron, "A": "create:andesite_alloy"})
    shaped("battery_module", ["CEC", "CEC", "CBC"],
           {"C": "create:copper_sheet", "E": tube, "B": brass})
    shaped("stealth_drone_module", [" R ", "BPB", " E "],
           {"R": propeller, "B": brass, "P": mechanism, "E": tube})
    shaped("blaster_module", ["II ", "IPE", "II "], {"I": iron, "P": mechanism, "E": tube})
    shaped("heavy_blaster_module", ["BEB", "BXB", "BEB"],
           {"B": brass, "E": tube, "X": "ironmod:blaster_module"})
    shaped("thruster_module", ["BEB", "BRB", " F "],
           {"B": brass, "E": tube, "R": propeller, "F": "minecraft:blaze_powder"})
    shaped("mega_thruster_module", ["BPB", "BXB", "F F"],
           {"B": brass, "P": mechanism, "X": "ironmod:thruster_module", "F": "minecraft:blaze_rod"})

    blocks = ["ironmod:suit_station", "ironmod:repair_table"]
    for name in ("suit_station", "repair_table"):
        write_json(DATA / f"ironmod/loot_table/blocks/{name}.json", {
            "type": "minecraft:block",
            "pools": [{
                "rolls": 1,
                "entries": [{"type": "minecraft:item", "name": f"ironmod:{name}"}],
                "conditions": [{"condition": "minecraft:survives_explosion"}],
            }],
        })
    write_json(DATA / "minecraft/tags/block/mineable/pickaxe.json", {"values": blocks})
    write_json(DATA / "create/tags/block/wrench_pickup.json", {"values": blocks})


# ---------------------------------------------------------------- idiomas
# clave: (ingles, espanol)
LANG = {
    "itemGroup.ironmod": ("Iron Mod", "Iron Mod"),
    "block.ironmod.suit_station": ("Suit Station", "Estación de trajes"),
    "block.ironmod.repair_table": ("Repair Table", "Mesa de reparación"),
    "item.ironmod.suit_case": ("Suit Case", "Maletín del traje"),
    "item.ironmod.arc_bracelet": ("Arc Bracelet", "Pulsera de rayos"),
    "item.ironmod.suit_helmet": ("Suit Helmet", "Casco del traje"),
    "item.ironmod.suit_chestplate": ("Suit Chestplate", "Pechera del traje"),
    "item.ironmod.suit_leggings": ("Suit Leggings", "Perneras del traje"),
    "item.ironmod.suit_boots": ("Suit Boots", "Botas del traje"),
    "item.ironmod.visor_module": ("Visor Module", "Módulo de visor"),
    "item.ironmod.plating_module": ("Plating Module", "Módulo de blindaje"),
    "item.ironmod.battery_module": ("Battery Module", "Módulo de batería"),
    "item.ironmod.stealth_drone_module": ("Stealth Drone", "Dron de sigilo"),
    "item.ironmod.blaster_module": ("Blaster Module", "Módulo de blaster"),
    "item.ironmod.heavy_blaster_module": ("Heavy Blaster Module", "Módulo de blaster pesado"),
    "item.ironmod.thruster_module": ("Thruster Module", "Módulo de propulsor"),
    "item.ironmod.mega_thruster_module": ("Mega Thruster Module", "Módulo de megapropulsor"),
    "key.categories.ironmod": ("Iron Mod", "Iron Mod"),
    "key.ironmod.activate": ("Deploy or retract suit", "Desplegar o replegar traje"),
    "key.ironmod.fire": ("Fire", "Disparar"),
    "key.ironmod.stealth": ("Stealth", "Sigilo"),
    "key.ironmod.gear": ("Open artifact slot", "Abrir ranura de artefacto"),
    "gui.ironmod.gear": ("Artifact", "Artefacto"),
    "gui.ironmod.hex": ("Hex color", "Color hexadecimal"),
    "gui.ironmod.apply": ("Apply", "Aplicar"),
    "gui.ironmod.piece": ("Piece: %s", "Pieza: %s"),
    "gui.ironmod.piece.all": ("All", "Todas"),
    "gui.ironmod.piece.head": ("Helmet", "Casco"),
    "gui.ironmod.piece.chest": ("Chest", "Pecho"),
    "gui.ironmod.piece.legs": ("Legs", "Piernas"),
    "gui.ironmod.piece.feet": ("Boots", "Botas"),
    "gui.ironmod.zone": ("Zone: %s", "Zona: %s"),
    "gui.ironmod.zone.primary": ("Primary", "Principal"),
    "gui.ironmod.zone.secondary": ("Secondary", "Secundario"),
    "gui.ironmod.zone.lights": ("Lights", "Luces"),
    "gui.ironmod.slot.case": ("Suit case", "Maletín"),
    "gui.ironmod.slot.head": ("Head module", "Módulo de cabeza"),
    "gui.ironmod.slot.chest": ("Chest module", "Módulo de pecho"),
    "gui.ironmod.slot.back": ("Back module", "Módulo de espalda"),
    "gui.ironmod.slot.arms": ("Arm module", "Módulo de brazos"),
    "gui.ironmod.slot.feet": ("Feet module", "Módulo de pies"),
    "gui.ironmod.short.head": ("H", "C"),
    "gui.ironmod.short.chest": ("C", "P"),
    "gui.ironmod.short.back": ("B", "E"),
    "gui.ironmod.short.arms": ("A", "B"),
    "gui.ironmod.short.feet": ("F", "Pi"),
    "tooltip.ironmod.integrity": ("Integrity: %s/%s", "Resistencia: %s/%s"),
    "tooltip.ironmod.energy": ("Energy: %s/%s", "Energía: %s/%s"),
    "tooltip.ironmod.suit_case": ("Right-click: wear. Sneak + right-click: artifact slot",
                                  "Clic derecho: ponerse. Agachado: ranura de artefacto"),
    "tooltip.ironmod.arc_bracelet": ("Right-click: fire. Sneak + right-click: artifact slot",
                                     "Clic derecho: disparar. Agachado: ranura de artefacto"),
    "tooltip.ironmod.module.visor": ("Night vision, altitude and speed", "Visión nocturna, altitud y velocidad"),
    "tooltip.ironmod.module.plating": ("+250 integrity", "+250 de resistencia"),
    "tooltip.ironmod.module.battery": ("Double energy", "El doble de energía"),
    "tooltip.ironmod.module.stealth_drone": ("Press V to vanish", "Pulsa V para desaparecer"),
    "tooltip.ironmod.module.blaster": ("Press R to fire", "Pulsa R para disparar"),
    "tooltip.ironmod.module.heavy_blaster": ("Slower, much stronger shot", "Disparo más lento y mucho más fuerte"),
    "tooltip.ironmod.module.thruster": ("Flight (double jump)", "Vuelo (doble salto)"),
    "tooltip.ironmod.module.mega_thruster": ("Flight, sprint to boost", "Vuelo, corre para acelerar"),
    "message.ironmod.broke": ("Your suit gave out and folded away", "El traje no aguanta más y se repliega"),
    "message.ironmod.broken": ("The suit is too damaged. Repair it", "El traje está muy dañado. Repáralo"),
    "message.ironmod.cursed": ("You cannot take off cursed armor", "No puedes quitarte una armadura maldita"),
    "message.ironmod.inventory_full": ("Not enough inventory space for your armor",
                                       "No hay hueco en el inventario para tu armadura"),
    "message.ironmod.no_artifact": ("You have no artifact ready", "No tienes ningún artefacto preparado"),
    "message.ironmod.no_drone": ("Your suit has no stealth drone", "Tu traje no lleva dron de sigilo"),
    "message.ironmod.no_energy": ("Out of energy", "Sin energía"),
    "message.ironmod.stored": ("Artifact slot updated", "Ranura de artefacto actualizada"),
    "hud.ironmod.stealth": ("Stealth active", "Sigilo activo"),
    "hud.ironmod.visor": ("Altitude %s | %s blocks/s", "Altitud %s | %s bloques/s"),

    "ironmod.ponder.suit_case.header": ("Wearing the suit case", "Ponerse el traje del maletín"),
    "ironmod.ponder.suit_case.text_1": ("The suit travels folded inside its case",
                                        "El traje viaja plegado dentro de su maletín"),
    "ironmod.ponder.suit_case.text_2": ("Right-click it, or press G, to deploy all four pieces as one set",
                                        "Haz clic derecho o pulsa G para desplegar las cuatro piezas a la vez"),
    "ironmod.ponder.suit_case.text_3": ("Your armor moves to your inventory. Without enough room, the suit stays closed",
                                        "Tu armadura pasa al inventario. Si no cabe, el traje no se abre"),
    "ironmod.ponder.suit_case.text_4": ("Press J to keep the case in the artifact slot and deploy it from there",
                                        "Pulsa J para guardar el maletín en la ranura de artefacto y usarlo desde ahí"),
    "ironmod.ponder.suit_station.header": ("Customizing your suit", "Personalizar el traje"),
    "ironmod.ponder.suit_station.text_1": ("Open the Suit Station and place your case inside",
                                           "Abre la estación de trajes y coloca dentro tu maletín"),
    "ironmod.ponder.suit_station.text_2": ("Paint each piece separately: primary, secondary and lights",
                                           "Pinta cada pieza por separado: principal, secundario y luces"),
    "ironmod.ponder.suit_station.text_3": ("Five module slots: head, chest, back, arms and feet",
                                           "Cinco ranuras de módulo: cabeza, pecho, espalda, brazos y pies"),
    "ironmod.ponder.suit_station.text_4": ("Take the case out to keep every change",
                                           "Saca el maletín y conservará todos los cambios"),
    "ironmod.ponder.repair_table.header": ("Repairing and recharging", "Reparar y recargar"),
    "ironmod.ponder.repair_table.text_1": ("A broken suit folds away. Place its case on the Repair Table",
                                           "Un traje roto se repliega. Pon su maletín en la mesa de reparación"),
    "ironmod.ponder.repair_table.text_2": ("With rotation, the arm slowly repairs and recharges it",
                                           "Con rotación, el brazo lo repara y recarga poco a poco"),
    "ironmod.ponder.repair_table.text_3": ("More speed means less waiting",
                                           "Cuanta más velocidad, menos hay que esperar"),
    "ironmod.ponder.repair_table.text_4": ("Take it back with an empty hand",
                                           "Recógelo con la mano vacía"),
}


def lang():
    write_json(ASSETS / "lang/en_us.json", {key: value[0] for key, value in LANG.items()})
    for code in ("es_es", "es_mx", "es_ar"):
        write_json(ASSETS / f"lang/{code}.json", {key: value[1] for key, value in LANG.items()})


# ---------------------------------------------------------------- ponder (NBT)
def nbt_string(text):
    raw = text.encode("utf-8")
    return struct.pack(">H", len(raw)) + raw


def tag_id(value):
    if isinstance(value, bool):
        return 1
    return {int: 3, str: 8, list: 9, dict: 10}[type(value)]


def nbt_payload(value):
    if isinstance(value, bool):
        return struct.pack(">b", value)
    if isinstance(value, int):
        return struct.pack(">i", value)
    if isinstance(value, str):
        return nbt_string(value)
    if isinstance(value, list):
        kind = tag_id(value[0]) if value else 0
        return struct.pack(">bi", kind, len(value)) + b"".join(nbt_payload(v) for v in value)
    out = io.BytesIO()
    for key, child in value.items():
        out.write(struct.pack(">b", tag_id(child)) + nbt_string(key) + nbt_payload(child))
    out.write(b"\x00")
    return out.getvalue()


def structure(name, size, extra):
    """Placa base ajedrezada de 5x5 mas los bloques indicados."""
    palette = []
    blocks = []

    def add(pos, block, properties=None):
        state = {"Name": block}
        if properties:
            state["Properties"] = properties
        if state not in palette:
            palette.append(state)
        blocks.append({"pos": list(pos), "state": palette.index(state)})

    for x in range(5):
        for z in range(5):
            add((x, 0, z), "minecraft:white_concrete" if (x + z) % 2 == 0 else "minecraft:snow_block")
    for pos, block, properties in extra:
        add(pos, block, properties)

    root = {"DataVersion": 3955, "size": list(size), "palette": palette, "blocks": blocks, "entities": []}
    write_nbt(ASSETS / f"ponder/{name}.nbt", root)


def write_nbt(path, root):
    path.parent.mkdir(parents=True, exist_ok=True)
    raw = struct.pack(">b", 10) + nbt_string("") + nbt_payload(root)
    path.write_bytes(gzip.compress(raw, mtime=0))


def test_structure():
    """Estructura vacia de 6x6x6 para las pruebas automaticas."""
    write_nbt(DATA / "ironmod/structure/empty.nbt", {
        "DataVersion": 3955, "size": [6, 6, 6],
        "palette": [{"Name": "minecraft:polished_andesite"}],
        "blocks": [{"pos": [x, 0, z], "state": 0} for x in range(6) for z in range(6)],
        "entities": [],
    })


def ponder():
    structure("suit_case", (5, 4, 5), [])
    structure("suit_station", (5, 4, 5), [((2, 1, 2), "ironmod:suit_station", {"facing": "north"})])
    structure("repair_table", (5, 4, 5), [
        ((2, 1, 2), "ironmod:repair_table", {"facing": "north"}),
        ((3, 1, 2), "create:shaft", {"axis": "x", "waterlogged": "false"}),
        ((4, 1, 2), "create:creative_motor", {"facing": "west"}),
    ])


if __name__ == "__main__":
    armor()
    case_textures()
    bracelet_texture()
    module_textures()
    gauntlet_textures()
    block_models()
    data()
    lang()
    ponder()
    test_structure()
    print("Recursos generados en", RES)
