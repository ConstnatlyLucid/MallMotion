#!/usr/bin/env python3
"""Generates every texture, sound, model, blockstate, lang file and recipe for MallMotion."""
import json, os, random, subprocess, wave, struct
import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
RES = os.path.join(ROOT, "src/main/resources")
ASSETS = os.path.join(RES, "assets/mallmotion")
DATA = os.path.join(RES, "data/mallmotion")
MOD = "mallmotion"
random.seed(7); np.random.seed(7)

FRAMES = {"silver": (200, 204, 210), "black": (38, 40, 44), "white": (236, 238, 240), "bronze": (150, 108, 62)}
GLASS = {"clear": (205, 232, 242, 46), "light_blue": (140, 195, 235, 96),
         "dark": (22, 30, 38, 176), "frosted": (232, 240, 244, 150)}
TYPES = {"single": "Single", "double": "Double", "four": "Four-Panel"}

def w(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        f.write(text)

def wj(path, obj):
    w(path, json.dumps(obj, indent=2) + "\n")

def png(path, img):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)

# ---------------- textures ----------------
def brushed(base, size=16):
    arr = np.zeros((size, size, 4), dtype=np.uint8)
    for y in range(size):
        line = random.randint(-7, 7)
        for x in range(size):
            n = line + random.randint(-3, 3)
            edge = -10 if (x in (0, size - 1) or y in (0, size - 1)) else 0
            arr[y, x] = [max(0, min(255, base[i] + n + edge)) for i in range(3)] + [255]
    return Image.fromarray(arr, "RGBA")

for name, col in FRAMES.items():
    png(f"{ASSETS}/textures/block/frame_{name}.png", brushed(col))

for name, (r, g, b, a) in GLASS.items():
    arr = np.zeros((16, 16, 4), dtype=np.uint8)
    for y in range(16):
        for x in range(16):
            alpha = a
            if name == "frosted":
                alpha = a + random.randint(-22, 22)
            # diagonal sheen
            if (x + y) % 11 in (0, 1) and name != "frosted":
                alpha = min(255, a + 38)
            arr[y, x] = [r, g, b, max(0, min(255, alpha))]
    png(f"{ASSETS}/textures/block/glass_{name}.png", Image.fromarray(arr, "RGBA"))

def solid(col, size=16, border=None):
    img = Image.new("RGBA", (size, size), col + (255,))
    if border:
        d = ImageDraw.Draw(img)
        d.rectangle([0, 0, size - 1, size - 1], outline=border + (255,))
    return img

png(f"{ASSETS}/textures/block/sensor_housing.png", solid((24, 26, 30), border=(10, 10, 12)))
png(f"{ASSETS}/textures/block/light_green.png", solid((60, 255, 110)))
png(f"{ASSETS}/textures/block/light_amber.png", solid((255, 176, 40)))
png(f"{ASSETS}/textures/block/light_red.png", solid((255, 50, 40)))

# control panel textures
png(f"{ASSETS}/textures/block/panel_plate.png", brushed((190, 194, 200)))
def button(col, glyph):
    img = Image.new("RGBA", (16, 16), col + (255,))
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=(20, 20, 20, 255))
    d.rectangle([1, 1, 14, 14], outline=tuple(max(0, c - 55) for c in col) + (255,))
    k = (255, 255, 255, 255)
    if glyph == "open":
        d.polygon([(4, 8), (8, 4), (8, 12)], fill=k); d.polygon([(12, 8), (8, 4), (8, 12)], fill=k)
    elif glyph == "close":
        d.polygon([(3, 4), (7, 8), (3, 12)], fill=k); d.polygon([(13, 4), (9, 8), (13, 12)], fill=k)
    elif glyph == "auto":
        d.ellipse([4, 4, 11, 11], outline=k); d.rectangle([7, 2, 8, 7], fill=k)
    else:
        d.rectangle([5, 8, 10, 13], fill=k); d.arc([5, 2, 10, 10], 180, 360, fill=k)
    return img
png(f"{ASSETS}/textures/block/panel_open.png", button((40, 160, 70), "open"))
png(f"{ASSETS}/textures/block/panel_close.png", button((190, 50, 45), "close"))
png(f"{ASSETS}/textures/block/panel_auto.png", button((50, 110, 200), "auto"))
png(f"{ASSETS}/textures/block/panel_lock.png", button((210, 150, 30), "lock"))

# item icons
def door_icon(frame, kind, glass=(160, 205, 230, 120)):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(img)
    f = FRAMES[frame] + (255,); dark = tuple(max(0, c - 60) for c in FRAMES[frame]) + (255,)
    d.rectangle([1, 1, 14, 3], fill=f); d.rectangle([1, 1, 14, 1], fill=dark)  # header
    d.rectangle([1, 14, 14, 14], fill=dark)
    panels = {"single": [(2, 13)], "double": [(2, 7), (8, 13)], "four": [(2, 4), (5, 7), (8, 10), (11, 13)]}[kind]
    for (a, b) in panels:
        d.rectangle([a, 4, b, 13], fill=f)
        if b - a >= 2:
            d.rectangle([a + 1, 5, b - 1, 12], fill=glass)
        else:
            d.rectangle([a, 5, b, 12], fill=glass)
    d.rectangle([7, 2, 8, 2], fill=(60, 255, 110, 255))
    return img
for fr in FRAMES:
    for kind in TYPES:
        png(f"{ASSETS}/textures/item/{fr}_{kind}_sliding_door.png", door_icon(fr, kind))

for fr, col in FRAMES.items():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(img)
    c = col + (255,); dk = tuple(max(0, v - 55) for v in col) + (255,)
    d.rectangle([3, 2, 12, 4], fill=c); d.rectangle([3, 2, 5, 13], fill=c)
    d.rectangle([3, 11, 12, 13], fill=c); d.rectangle([3, 4, 5, 4], fill=dk)
    d.rectangle([3, 13, 12, 13], fill=dk)
    png(f"{ASSETS}/textures/item/{fr}_aluminium_profile.png", img)
for gl, (r, g, b, a) in GLASS.items():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(img)
    d.rectangle([3, 1, 12, 14], fill=(r, g, b, max(a + 70, 130)), outline=(235, 245, 250, 255))
    d.line([5, 11, 9, 3], fill=(255, 255, 255, 200))
    png(f"{ASSETS}/textures/item/{gl}_door_glass.png", img)

img = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(img)
d.rectangle([3, 5, 12, 12], fill=(40, 42, 48, 255), outline=(15, 15, 18, 255))
d.ellipse([6, 7, 9, 10], fill=(60, 255, 110, 255)); d.arc([2, 1, 13, 8], 200, 340, fill=(120, 200, 255, 255))
png(f"{ASSETS}/textures/item/motion_sensor.png", img)

img = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(img)
d.line([3, 13, 11, 5], fill=(150, 150, 156, 255), width=2)
d.ellipse([9, 1, 14, 6], outline=(200, 204, 210, 255), width=2)
d.rectangle([2, 12, 4, 14], fill=(190, 120, 60, 255))
png(f"{ASSETS}/textures/item/door_wrench.png", img)

# ---------------- models, blockstates, item defs ----------------
for fr in FRAMES:
    wj(f"{ASSETS}/models/block/door_{fr}.json", {"textures": {"particle": f"{MOD}:block/frame_{fr}"}})
    for kind in TYPES:
        name = f"{fr}_{kind}_sliding_door"
        wj(f"{ASSETS}/blockstates/{name}.json", {"variants": {"": {"model": f"{MOD}:block/door_{fr}"}}})
        wj(f"{ASSETS}/models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/{name}"}})
        wj(f"{ASSETS}/items/{name}.json", {"model": {"type": "minecraft:model", "model": f"{MOD}:item/{name}"}})
    n = f"{fr}_aluminium_profile"
    wj(f"{ASSETS}/models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/{n}"}})
    wj(f"{ASSETS}/items/{n}.json", {"model": {"type": "minecraft:model", "model": f"{MOD}:item/{n}"}})
for gl in GLASS:
    n = f"{gl}_door_glass"
    wj(f"{ASSETS}/models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/{n}"}})
    wj(f"{ASSETS}/items/{n}.json", {"model": {"type": "minecraft:model", "model": f"{MOD}:item/{n}"}})
for n in ("motion_sensor", "door_wrench"):
    wj(f"{ASSETS}/models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/{n}"}})
    wj(f"{ASSETS}/items/{n}.json", {"model": {"type": "minecraft:model", "model": f"{MOD}:item/{n}"}})

# control panel model (north-facing: front toward -Z, plate against the +Z wall)
def face_all(tex): return {d: {"texture": tex} for d in ("north", "south", "east", "west", "up", "down")}
elements = [{"from": [5, 2, 14], "to": [11, 14, 16], "faces": face_all("#plate")}]
for i, key in enumerate(["open", "close", "auto", "lock"]):
    top = 14 - 0.5 - i * 3
    elements.append({"from": [6, round(top - 2, 2), 13], "to": [10, round(top, 2), 14], "faces": face_all("#" + key)})
wj(f"{ASSETS}/models/block/control_panel.json", {
    "parent": "minecraft:block/block",
    "textures": {"particle": f"{MOD}:block/panel_plate", "plate": f"{MOD}:block/panel_plate",
                 "open": f"{MOD}:block/panel_open", "close": f"{MOD}:block/panel_close",
                 "auto": f"{MOD}:block/panel_auto", "lock": f"{MOD}:block/panel_lock"},
    "elements": elements})
wj(f"{ASSETS}/blockstates/control_panel.json", {"variants": {
    "facing=north": {"model": f"{MOD}:block/control_panel"},
    "facing=east": {"model": f"{MOD}:block/control_panel", "y": 90},
    "facing=south": {"model": f"{MOD}:block/control_panel", "y": 180},
    "facing=west": {"model": f"{MOD}:block/control_panel", "y": 270}}})
wj(f"{ASSETS}/items/control_panel.json", {"model": {"type": "minecraft:model", "model": f"{MOD}:block/control_panel"}})

# ---------------- lang ----------------
lang = {"itemGroup.mallmotion": "MallMotion",
        "item.mallmotion.motion_sensor": "Motion Sensor Module",
        "item.mallmotion.door_wrench": "Door Adjuster",
        "block.mallmotion.control_panel": "Door Control Panel",
        "subtitles.mallmotion.door_open": "Sliding door opens",
        "subtitles.mallmotion.door_close": "Sliding door closes",
        "subtitles.mallmotion.door_latch": "Sliding door latches",
        "subtitles.mallmotion.panel_beep": "Control panel beeps",
        "subtitles.mallmotion.panel_denied": "Control panel refuses",
        "message.mallmotion.no_space": "Not enough free space for a %s x %s door.",
        "message.mallmotion.resize_failed": "Not enough free space to resize the door.",
        "message.mallmotion.set": "%s: %s",
        "message.mallmotion.panel_mode": "Control panel: %s (%s door(s))",
        "message.mallmotion.panel_none": "No sliding doors within range of this panel.",
        "message.mallmotion.panel_locked": "Doors are locked - press AUTO to unlock first.",
        "message.mallmotion.glass_swapped": "Door glass replaced.",
        "message.mallmotion.single_only": "Slide direction only applies to single doors.",
        "message.mallmotion.no_door": "Right-click a sliding door. Sneak + right-click to change the property.",
        "mode.mallmotion.auto": "Automatic", "mode.mallmotion.hold_open": "Held open",
        "mode.mallmotion.hold_closed": "Held closed", "mode.mallmotion.locked": "Locked",
        "wrench.mallmotion.width": "Width", "wrench.mallmotion.height": "Height",
        "wrench.mallmotion.range": "Sensor range", "wrench.mallmotion.close_delay": "Close delay",
        "wrench.mallmotion.open_speed": "Opening speed", "wrench.mallmotion.close_speed": "Closing speed",
        "wrench.mallmotion.sensor_lights": "Sensor lights", "wrench.mallmotion.slide_side": "Slide side",
        "wrench.mallmotion.selected": "Adjuster mode: %s",
        "wrench.mallmotion.on": "on", "wrench.mallmotion.off": "off",
        "wrench.mallmotion.left": "left", "wrench.mallmotion.right": "right"}
for gl, nm in {"clear": "Clear", "light_blue": "Light Blue Tinted", "dark": "Dark Tinted", "frosted": "Frosted"}.items():
    lang[f"glass.mallmotion.{gl}"] = f"{nm} Glass"
    lang[f"item.mallmotion.{gl}_door_glass"] = f"{nm} Door Glass"
for fr in FRAMES:
    lang[f"item.mallmotion.{fr}_aluminium_profile"] = f"{fr.capitalize()} Aluminium Profile"
    for kind, kn in TYPES.items():
        lang[f"block.mallmotion.{fr}_{kind}_sliding_door"] = f"{fr.capitalize()} {kn} Sliding Door"
wj(f"{ASSETS}/lang/en_us.json", lang)

# ---------------- recipes ----------------
def recipe(name, obj):
    wj(f"{DATA}/recipe/{name}.json", obj)
def item(n): return f"{MOD}:{n}"
for fr in FRAMES:
    if fr == "silver":
        recipe("silver_aluminium_profile", {"type": "minecraft:crafting_shaped", "category": "building",
               "pattern": ["I", "I", "I"], "key": {"I": "minecraft:iron_ingot"},
               "result": {"id": item("silver_aluminium_profile"), "count": 6}})
    else:
        dye = {"black": "minecraft:black_dye", "white": "minecraft:white_dye", "bronze": "minecraft:copper_ingot"}[fr]
        recipe(f"{fr}_aluminium_profile", {"type": "minecraft:crafting_shaped", "category": "building",
               "pattern": ["PPP", "PDP", "PPP"], "key": {"P": item("silver_aluminium_profile"), "D": dye},
               "result": {"id": item(f"{fr}_aluminium_profile"), "count": 8}})
glass_src = {"clear": None, "light_blue": "minecraft:light_blue_dye", "dark": "minecraft:black_dye", "frosted": "minecraft:snowball"}
recipe("clear_door_glass", {"type": "minecraft:crafting_shaped", "category": "building",
       "pattern": ["GG", "GG"], "key": {"G": "minecraft:glass"},
       "result": {"id": item("clear_door_glass"), "count": 2}})
for gl, extra in glass_src.items():
    if extra:
        recipe(f"{gl}_door_glass", {"type": "minecraft:crafting_shapeless", "category": "building",
               "ingredients": [item("clear_door_glass"), extra],
               "result": {"id": item(f"{gl}_door_glass"), "count": 1}})
recipe("motion_sensor", {"type": "minecraft:crafting_shaped", "category": "redstone",
       "pattern": ["IRI", "IQI", "III"],
       "key": {"I": "minecraft:iron_ingot", "R": "minecraft:redstone", "Q": "minecraft:quartz"},
       "result": {"id": item("motion_sensor"), "count": 1}})
recipe("control_panel", {"type": "minecraft:crafting_shaped", "category": "redstone",
       "pattern": ["IBI", "BRB", "III"],
       "key": {"I": "minecraft:iron_ingot", "B": "minecraft:stone_button", "R": "minecraft:redstone"},
       "result": {"id": item("control_panel"), "count": 1}})
recipe("door_wrench", {"type": "minecraft:crafting_shaped", "category": "equipment",
       "pattern": [" I ", "ICI", " S "],
       "key": {"I": "minecraft:iron_ingot", "C": "minecraft:copper_ingot", "S": "minecraft:stick"},
       "result": {"id": item("door_wrench"), "count": 1}})
patterns = {"single": ["PSP", "PGP", "PGP"], "double": ["PSP", "GPG", "GPG"], "four": ["PSP", "GGG", "GGG"]}
for fr in FRAMES:
    for kind, pat in patterns.items():
        recipe(f"{fr}_{kind}_sliding_door", {"type": "minecraft:crafting_shaped", "category": "building",
               "pattern": pat,
               "key": {"P": item(f"{fr}_aluminium_profile"), "S": item("motion_sensor"), "G": item("clear_door_glass")},
               "result": {"id": item(f"{fr}_{kind}_sliding_door"), "count": 1}})

wj(f"{DATA}/loot_table/blocks/control_panel.json", {"type": "minecraft:block", "pools": [{"rolls": 1,
   "entries": [{"type": "minecraft:item", "name": item("control_panel")}],
   "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

# ---------------- sounds ----------------
SR = 44100
def noise(n): return np.random.uniform(-1, 1, n)
def lowpass(x, k):
    out = np.zeros_like(x); a = 1.0 / k; acc = 0.0
    for i, v in enumerate(x):
        acc += a * (v - acc); out[i] = acc
    return out
def env(n, a, r):
    e = np.ones(n); na = int(a * SR); nr = int(r * SR)
    e[:na] = np.linspace(0, 1, na); e[-nr:] = np.linspace(1, 0, nr); return e
def save(name, x):
    x = x / (np.max(np.abs(x)) + 1e-9) * 0.85
    wav = f"/tmp/{name}.wav"
    with wave.open(wav, "wb") as f:
        f.setnchannels(1); f.setsampwidth(2); f.setframerate(SR)
        f.writeframes(b"".join(struct.pack("<h", int(s * 32767)) for s in x))
    out = f"{ASSETS}/sounds/{name}.ogg"
    os.makedirs(os.path.dirname(out), exist_ok=True)
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-c:a", "libvorbis", "-ac", "1", "-q:a", "4", out], check=True)

def motor_slide(dur, f0, f1):
    n = int(dur * SR); t = np.arange(n) / SR
    f = np.linspace(f0, f1, n); ph = 2 * np.pi * np.cumsum(f) / SR
    hum = 0.5 * np.sin(ph) + 0.25 * np.sin(2 * ph) + 0.1 * np.sin(3.01 * ph)
    roll = lowpass(noise(n), 6) * (0.5 + 0.5 * np.sin(2 * np.pi * 9 * t * (f / f0)))
    swish = lowpass(noise(n), 3) * np.sin(np.pi * t / dur) ** 2 * 0.6
    return (hum * 0.5 + roll * 0.5 + swish) * env(n, 0.08, 0.25)
def clunk(n_ms=140, f=95):
    n = int(n_ms / 1000 * SR); t = np.arange(n) / SR
    return (np.sin(2 * np.pi * f * t) * np.exp(-t * 28) + lowpass(noise(n), 4) * np.exp(-t * 45) * 0.8)

o = motor_slide(1.05, 140, 230); o[-int(0.12 * SR):] *= 0.6
save("door_open", np.concatenate([o, np.zeros(int(0.02 * SR))]))
c = motor_slide(1.15, 230, 120)
cl = clunk(); tail = np.zeros(len(c) + len(cl)); tail[:len(c)] += c; tail[len(c) - int(0.05 * SR):len(c) - int(0.05 * SR) + len(cl)] += cl * 0.9
save("door_close", tail[:len(c) + len(cl) - int(0.05 * SR)])
save("door_latch", clunk(180, 80))
def beep(f, d, n=1):
    parts = []
    for _ in range(n):
        m = int(d * SR); t = np.arange(m) / SR
        parts += [np.sin(2 * np.pi * f * t) * env(m, 0.004, 0.02), np.zeros(int(0.04 * SR))]
    return np.concatenate(parts)
save("panel_beep", beep(1760, 0.07))
save("panel_denied", beep(440, 0.09, 2))
sounds = {n: {"subtitle": f"subtitles.mallmotion.{n}", "sounds": [f"{MOD}:{n}"]}
          for n in ("door_open", "door_close", "door_latch", "panel_beep", "panel_denied")}
wj(f"{ASSETS}/sounds.json", sounds)
print("assets generated")
