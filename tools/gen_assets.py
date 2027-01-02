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

import suit_art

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
def armor():
    # Modelo 3D, texturas y SuitModelLayers.java salen de suit_art.py
    suit_art.write(ASSETS, RES.parent / "java/com/htdg9000/ironmod/client/SuitModelLayers.java")


# ---------------------------------------------------------------- objetos
def canvas():
    image = Image.new("RGBA", (16, 16), CLEAR)
    return image, ImageDraw.Draw(image)


def item_model(name, *layers):
    write_json(ASSETS / f"models/item/{name}.json", {
        "parent": "minecraft:item/generated",
        "textures": {f"layer{i}": f"ironmod:item/{texture}" for i, texture in enumerate(layers)},
    })


def blaster_item(name, boxes):
    """Modelo 3D del blaster como objeto: cada caja de un color liso con cantos claros y oscuros."""
    # laton, gris y luz van en gris claro y se tiñen con las tres zonas de color; lo oscuro no
    colors = {"brass": (232, 232, 232), "steel": (232, 232, 232), "dark": (88, 90, 98), "light": (240, 240, 240)}
    tints = {"brass": 0, "steel": 1, "light": 2}
    atlas = Image.new("RGBA", (16, 16), CLEAR)
    uvs = {}
    for index, (key, base) in enumerate(colors.items()):
        x = index * 4
        for j in range(4):
            factor = 1.1 if j == 0 else 0.72 if j == 3 else 1.0
            for i in range(4):
                atlas.putpixel((x + i, j), (*(min(255, int(c * factor)) for c in base), 255))
        uvs[key] = [x, 0, x + 4, 4]
    save(atlas, ASSETS / f"textures/item/{name}_3d.png")
    elements = []
    for start, end, color in boxes:
        faces = {side: {"uv": [uvs[color][0], 0, uvs[color][2], 1] if side == "up" else uvs[color],
                        "texture": "#all"} for side in ("north", "south", "east", "west", "up", "down")}
        if color in tints:
            for face in faces.values():
                face["tintindex"] = tints[color]
        element = {"from": start, "to": end, "faces": faces}
        if color == "light":
            element["neoforge_data"] = {"block_light": 15, "sky_light": 15}
        elements.append(element)

    def view(rotation, translation, scale):
        return {"rotation": rotation, "translation": translation, "scale": [scale] * 3}

    # el canon apunta al norte (-z); cada vista lo gira hacia delante
    write_json(ASSETS / f"models/item/{name}.json", {
        "gui_light": "side",
        "textures": {"all": f"ironmod:item/{name}_3d", "particle": f"ironmod:item/{name}_3d"},
        "elements": elements,
        "display": {
            "gui": view([30, 135, 0], [0, 0, 0], 0.95),
            "ground": view([0, 0, 0], [0, 3, 0], 0.5),
            "fixed": view([0, 90, 0], [0, 0, 0], 0.9),
            "thirdperson_righthand": view([90, 0, 0], [0, 0, -2], 0.6),
            "thirdperson_lefthand": view([90, 0, 0], [0, 0, -2], 0.6),
            "firstperson_righthand": view([0, 5, 0], [1, 2.5, -1], 0.36),
            "firstperson_lefthand": view([0, 5, 0], [1, 2.5, -1], 0.36),
        },
    })


def blaster_items():
    blaster_item("blaster_module", [
        ([5, 5, 6], [11, 11, 14], "brass"),
        ([4.5, 4.5, 7], [11.5, 11.5, 8.5], "steel"),
        ([4.5, 4.5, 11.5], [11.5, 11.5, 13], "steel"),
        ([6, 6, 2], [10, 10, 6], "dark"),
        ([5.5, 5.5, 1.5], [10.5, 10.5, 3], "steel"),
        ([7, 7, 1], [9, 9, 1.5], "light"),
        ([7, 1, 10], [9, 5, 12.5], "dark"),
        ([7, 11, 9], [9, 12, 11], "light"),
    ])
    blaster_item("heavy_blaster_module", [
        ([3, 4, 6], [13, 11, 15], "brass"),
        ([2.5, 3.5, 7], [13.5, 11.5, 8.5], "steel"),
        ([2.5, 3.5, 12.5], [13.5, 11.5, 14], "steel"),
        ([3.5, 5.5, 1], [7.5, 9.5, 6], "dark"),
        ([8.5, 5.5, 1], [12.5, 9.5, 6], "dark"),
        ([3, 5, 1], [8, 10, 2.5], "steel"),
        ([8, 5, 1], [13, 10, 2.5], "steel"),
        ([4.5, 6.5, 0.5], [6.5, 8.5, 1], "light"),
        ([9.5, 6.5, 0.5], [11.5, 8.5, 1], "light"),
        ([6, 11, 8], [10, 14, 12], "light"),
        ([5.5, 14, 8], [10.5, 15, 12], "dark"),
        ([7, 0, 11], [9, 4, 13.5], "dark"),
    ])


def thruster_items():
    # Turbo: una turbina corta y ancha con toma delantera y un alerón
    blaster_item("thruster_module", [
        ([5, 4, 5], [11, 11, 11], "brass"),
        ([4, 11, 4], [12, 13, 12], "steel"),
        ([6, 13, 6], [10, 13.5, 10], "dark"),
        ([4.5, 5.5, 4.5], [11.5, 6.5, 11.5], "steel"),
        ([6, 2, 6], [10, 4, 10], "dark"),
        ([7, 1.5, 7], [9, 2, 9], "light"),
        ([11, 5, 7], [13, 10, 9], "brass"),
    ])
    # Largo alcance: dos depósitos altos unidos, cada uno con su tobera
    boxes = [([2.5, 6, 6.5], [13.5, 7.5, 9.5], "steel"), ([2.5, 11, 6.5], [13.5, 12.5, 9.5], "steel")]
    for x in (3, 9):
        boxes += [
            ([x, 4, 6], [x + 4, 14, 10], "brass"),
            ([x + 1, 14, 7], [x + 3, 15, 9], "light"),
            ([x + 0.5, 1.5, 6.5], [x + 3.5, 4, 9.5], "dark"),
            ([x + 1, 1, 7], [x + 3, 1.5, 9], "light"),
        ]
    blaster_item("mega_thruster_module", boxes)


def drone_item():
    boxes = [
        ([5.5, 6, 5], [10.5, 9.5, 11], "brass"),
        ([6.5, 7, 4], [9.5, 9, 5], "dark"),
        ([7, 7.5, 3.5], [9, 8.5, 4], "light"),
        ([2, 8.5, 7.5], [14, 9.5, 8.5], "steel"),
        ([7.5, 9.5, 8.5], [8.5, 11.5, 9.5], "steel"),
        ([7.5, 11.5, 8.5], [8.5, 12, 9.5], "light"),
    ]
    for x in (0.5, 10.5):
        boxes += [([x + 2, 9.5, 7.5], [x + 3, 10.5, 8.5], "dark"), ([x, 10.5, 5.5], [x + 5, 11, 10.5], "steel")]
    blaster_item("spy_drone_module", boxes)


def case_textures():
    images = suit_art.icon()
    layers = []
    for zone, suffix in (("P", "primary"), ("S", "secondary"), ("L", "lights"), ("B", "base"),
                         ("H", "shine"), ("D", "shade")):
        layers.append(f"suit_case_{suffix}")
        save(images[zone], ASSETS / f"textures/item/suit_case_{suffix}.png")
    suit_art.write_case(ASSETS)  # el maletin es un modelo 3D
    suit_art.write_case(ASSETS, suit_art.open_boxes(), "suit_case_open")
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

    def chest_beam(d):
        d.ellipse([3, 4, 12, 13], fill=STEEL, outline=STEEL_DARK)
        d.ellipse([5, 6, 10, 11], fill=CYAN)
        d.rectangle([7, 8, 8, 9], fill=(255, 255, 255, 255))

    drawings = {
        "chest_beam": chest_beam,
        "visor": visor, "plating": plating, "battery": battery, "stealth_drone": drone,
        "blaster": blaster, "heavy_blaster": heavy,
    }
    for name, drawing in drawings.items():
        image, d = module_base()
        drawing(d)
        save(image, ASSETS / f"textures/item/{name}_module.png")
        item_model(f"{name}_module", f"{name}_module")
    blaster_items()  # estos tienen modelo 3D en vez de icono plano
    thruster_items()
    drone_item()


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
    for name, model in (("repair_table", table),
                        ("repair_arm", arm), ("gauntlet", worn)):
        write_json(ASSETS / f"models/block/{name}.json", model)

    for name in ("repair_table",):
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


def gantry():
    """Plataforma de laton y el pedestal de cada brazo."""
    def cube(start, end, texture):
        return {"from": start, "to": end,
                "faces": {side: {"texture": texture} for side in ("north", "south", "east", "west", "up", "down")}}

    models = {"suit_gantry": [cube([0, 0, 0], [16, 2, 16], "#casing"), cube([3, 2, 3], [13, 3, 13], "#plate")],
              "gantry_arm": [cube([3, 0, 3], [13, 6, 13], "#casing")],
              "small_gantry_arm": [cube([4, 0, 4], [12, 4, 12], "#casing")]}
    for name, elements in models.items():
        write_json(ASSETS / f"models/block/{name}.json", {
            "parent": "minecraft:block/block", "ambientocclusion": False,
            "textures": {"casing": "create:block/brass_casing", "plate": "create:block/andesite_casing",
                         "particle": "create:block/brass_casing"},
            "elements": elements})
        write_json(ASSETS / f"models/item/{name}.json", {"parent": f"ironmod:block/{name}"})
        write_json(ASSETS / f"blockstates/{name}.json", {"variants": {"": {"model": f"ironmod:block/{name}"}}})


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
    shaped("suit_gantry", ["BPB", "BCB"],
           {"P": "create:precision_mechanism", "B": "create:brass_sheet", "C": "create:brass_casing"})
    shaped("gantry_arm", ["M", "C"], {"M": "create:mechanical_arm", "C": "create:brass_casing"})
    shaped("small_gantry_arm", ["M", "B"], {"M": "create:mechanical_arm", "B": "create:brass_sheet"})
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
    shaped("chest_beam_module", ["BEB", "EPE", "BEB"], {"B": brass, "E": tube, "P": mechanism})
    shaped("thruster_module", ["BEB", "BRB", " F "],
           {"B": brass, "E": tube, "R": propeller, "F": "minecraft:blaze_powder"})
    shaped("mega_thruster_module", ["BPB", "BXB", "F F"],
           {"B": brass, "P": mechanism, "X": "ironmod:thruster_module", "F": "minecraft:blaze_rod"})

    shaped("spy_drone_module", ["F F", "BEB", " R "],
           {"F": "minecraft:feather", "B": brass, "E": "minecraft:ender_pearl", "R": "minecraft:redstone"})

    blocks = ["ironmod:repair_table", "ironmod:suit_gantry", "ironmod:gantry_arm", "ironmod:small_gantry_arm"]
    for name in ("repair_table", "suit_gantry", "gantry_arm", "small_gantry_arm"):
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
    "block.ironmod.suit_gantry": ("Suit-Up Gantry", "Pórtico de armado"),
    "message.ironmod.gantry_no_suit": ("Wear your suit first",
        "Ponte primero el traje"),
    "block.ironmod.gantry_arm": ("Gantry Arm", "Brazo del pórtico"),
    "block.ironmod.small_gantry_arm": ("Small Gantry Arm", "Brazo pequeño del pórtico"),
    "message.ironmod.gantry_no_power": ("Two gantry arms need rotation", "Dos brazos del pórtico necesitan rotación"),
    "gui.ironmod.tab.modules": ("Modules", "Módulos"),
    "gui.ironmod.tab.customize": ("Customize", "Personalizar"),
    "gui.ironmod.module.head": ("Head", "Cabeza"),
    "gui.ironmod.module.shoulders": ("Shoulders", "Hombros"),
    "gui.ironmod.module.legs": ("Legs", "Piernas"),
    "gui.ironmod.slot.shoulders": ("Shoulder augment", "Mejora de hombros"),
    "gui.ironmod.slot.legs": ("Leg augment", "Mejora de piernas"),
    "gui.ironmod.hud": ("HUD bars", "Barras del HUD"),
    "gui.ironmod.hud.vertical": ("Vertical bar", "Barra vertical"),
    "gui.ironmod.hud.health": ("Over hearts", "Sobre corazones"),
    "gui.ironmod.hud.food": ("Over food", "Sobre comida"),
    "gui.ironmod.hud.height": ("Height %s", "Alto %s"),
    "gui.ironmod.hud.width": ("Width %s", "Ancho %s"),
    "gui.ironmod.hud.back": ("Back", "Volver"),
    "gui.ironmod.hud.energy": ("Energy", "Energía"),
    "gui.ironmod.hud.integrity": ("Integrity", "Integridad"),
    "gui.ironmod.tab.extras": ("Extra options", "Opciones extra"),
    "gui.ironmod.piece.cannons": ("Cannons", "Cañones"),
    "gui.ironmod.piece.thrusters": ("Thrusters", "Propulsores"),
    "gui.ironmod.piece.drone": ("Drone", "Dron"),
    "gui.ironmod.drone_feed": ("Your body", "Tu cuerpo"),
    "gui.ironmod.drone.camera": ("Body camera: drag it", "Cámara del cuerpo: arrástrala"),
    "gui.ironmod.drone.weak": ("Weak connection", "Baja conexión"),
    "gui.ironmod.drone.distance": ("%s m", "%s m"),
    "gui.ironmod.thrusters": ("Thrusters", "Propulsores"),
    "gui.ironmod.extras.none": ("No extra options", "Sin opciones extra"),
    "gui.ironmod.cannons": ("Arm cannons", "Cañones de los brazos"),
    "gui.ironmod.cannons.auto": ("Retracted", "Retraídos"),
    "gui.ironmod.cannons.out": ("Never retracted", "No retraídos"),
    "gui.ironmod.cannons.key": ("Retract with key [%s]", "Retraer con tecla [%s]"),
    "key.ironmod.fold": ("Fold suit devices", "Plegar los aparatos del traje"),
    "key.ironmod.beam": ("Fire chest beam", "Disparar el rayo del pecho"),
    "item.ironmod.spy_drone_module": ("Spy Drone", "Dron espía"),
    "tooltip.ironmod.module.spy_drone": ("A shoulder drone you can see through and fly", "Un dron de hombro por el que ver y que puedes pilotar"),
    "key.ironmod.drone": ("Deploy or recall the spy drone", "Sacar o recoger el dron espía"),
    "message.ironmod.no_spy_drone": ("Your suit has no spy drone", "Tu traje no lleva dron espía"),
    "message.ironmod.drone_pilot": ("Spy drone: press %s to come back", "Dron espía: pulsa %s para volver"),
    "message.ironmod.drone_destroyed": ("Your drone was destroyed: 3 minutes to rebuild", "Tu dron ha sido destruido: 3 minutos para reponerlo"),
    "message.ironmod.drone_cooldown": ("Drone available in %s s", "Dron disponible en %s s"),
    "message.ironmod.no_beam": ("Your suit has no chest beam", "Tu traje no lleva rayo de pecho"),
    "tooltip.ironmod.module.chest_beam": ("Press Z: long beam that drains a lot of energy",
        "Pulsa Z: rayo largo que gasta mucha energía"),
    "gui.ironmod.module.chest": ("Chest", "Pecho"),
    "gui.ironmod.module.back": ("Back", "Espalda"),
    "gui.ironmod.module.arms": ("Arms", "Brazos"),
    "gui.ironmod.module.feet": ("Feet", "Pies"),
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
    "item.ironmod.blaster_module": ("Hand Blasters", "Blasters de mano"),
    "item.ironmod.chest_beam_module": ("Chest Beam", "Rayo del pecho"),
    "item.ironmod.heavy_blaster_module": ("Heavy Hand Blasters", "Blasters de mano pesados"),
    "item.ironmod.thruster_module": ("Turbo Thruster", "Propulsor turbo"),
    "item.ironmod.mega_thruster_module": ("Long Range Thruster", "Propulsor de largas distancias"),
    "key.categories.ironmod": ("Iron Mod", "Iron Mod"),
    "key.ironmod.activate": ("Deploy or retract suit", "Desplegar o replegar traje"),
    "key.ironmod.fire": ("Fire", "Disparar"),
    "key.ironmod.stealth": ("Stealth", "Sigilo"),
    "key.ironmod.gear": ("Open artifact slot", "Abrir ranura de artefacto"),
    "gui.ironmod.gear": ("Artifact", "Artefacto"),
    "gui.ironmod.reset": ("Reset", "Restaurar"),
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
    "tooltip.ironmod.suit_case": ("Right-click a block: set it down, then step on it. Sneak + click air: artifact slot",
        "Clic derecho en un bloque: dejarlo en el suelo y pisarlo. Agachado + clic al aire: ranura de artefacto"),
    "block.ironmod.suit_case": ("Suit Case", "Maletín del traje"),
    "tooltip.ironmod.arc_bracelet": ("Right-click: fire. Sneak + right-click: artifact slot",
                                     "Clic derecho: disparar. Agachado: ranura de artefacto"),
    "tooltip.ironmod.module.visor": ("Night vision, altitude and speed", "Visión nocturna, altitud y velocidad"),
    "tooltip.ironmod.module.plating": ("+250 integrity", "+250 de resistencia"),
    "tooltip.ironmod.module.battery": ("Double energy", "El doble de energía"),
    "tooltip.ironmod.module.stealth_drone": ("Press V to vanish", "Pulsa V para desaparecer"),
    "tooltip.ironmod.module.blaster": ("Press R to fire from your palms", "Pulsa R para disparar con las manos"),
    "tooltip.ironmod.module.heavy_blaster": ("Charges an energy bomb that explodes on impact", "Carga una bomba de energía que explota al impactar"),
    "tooltip.ironmod.module.thruster": ("A small turbo: much faster sprint flight", "Un pequeño turbo: vuelo a toda potencia mucho más rápido"),
    "tooltip.ironmod.module.mega_thruster": ("Slower, but flies three times longer", "Algo más lento, pero vuela el triple de tiempo"),
    "message.ironmod.broke": ("Your suit gave out and folded away", "El traje no aguanta más y se repliega"),
    "message.ironmod.broken": ("The suit is too damaged. Repair it", "El traje está muy dañado. Repáralo"),
    "message.ironmod.cursed": ("You cannot take off cursed armor", "No puedes quitarte una armadura maldita"),
    "message.ironmod.inventory_full": ("Not enough inventory space for your armor",
                                       "No hay hueco en el inventario para tu armadura"),
    "message.ironmod.no_artifact": ("You have no artifact ready", "No tienes ningún artefacto preparado"),
    "message.ironmod.place_case": ("Place the case on the ground and step on it",
        "Pon el maletín en el suelo y súbete encima"),
    "message.ironmod.no_drone": ("Your suit has no stealth drone", "Tu traje no lleva dron de sigilo"),
    "message.ironmod.no_energy": ("Out of energy", "Sin energía"),
    "message.ironmod.stored": ("Artifact slot updated", "Ranura de artefacto actualizada"),
    "hud.ironmod.stealth": ("Stealth active", "Sigilo activo"),
    "hud.ironmod.visor": ("Altitude %s | %s blocks/s", "Altitud %s | %s bloques/s"),

    "ironmod.ponder.suit_case.header": ("Wearing the suit case", "Ponerse el traje del maletín"),
    "ironmod.ponder.suit_case.text_1": ("The suit travels folded inside its case",
                                        "El traje viaja plegado dentro de su maletín"),
    "ironmod.ponder.suit_case.text_2": ("Right-click the ground to set it down, then step on it",
        "Clic derecho en el suelo para dejarlo y súbete encima"),
    "ironmod.ponder.suit_case.text_3": ("Your armor moves to your inventory. Without enough room, the suit stays closed",
                                        "Tu armadura pasa al inventario. Si no cabe, el traje no se abre"),
    "ironmod.ponder.suit_case.text_4": ("Press G to fold the suit back into its case",
        "Pulsa G para plegar el traje en su maletín"),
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
    gantry()
    test_structure()
    print("Recursos generados en", RES)
