#!/usr/bin/env python3
"""Gera o ícone do DroidBoost: raio branco/amarelo sobre gradiente verde-azulado."""
from pathlib import Path
from PIL import Image, ImageDraw

BASE = Path("/home/robyy/Projetos/otimizar android/web-optimizer/android/app/src/main/res")
S = 1024

def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))

def gradient(size):
    top, bottom = (0, 200, 150), (0, 110, 190)  # verde -> azul
    img = Image.new("RGB", (size, size))
    px = img.load()
    for y in range(size):
        c = lerp(top, bottom, y / size)
        for x in range(size):
            px[x, y] = c
    return img

def bolt(draw, size, scale=1.0, cx=0.5, cy=0.5):
    # Raio clássico (polígono), centrado, ocupando ~58% da altura
    pts = [(0.56, 0.10), (0.30, 0.55), (0.46, 0.55), (0.40, 0.90),
           (0.72, 0.42), (0.54, 0.42)]
    poly = [((cx + (x - 0.5) * scale) * size, (cy + (y - 0.5) * scale) * size) for x, y in pts]
    draw.polygon(poly, fill=(255, 214, 64, 255), outline=(255, 255, 255, 255), width=max(2, size // 64))

# Ícone legado (quadrado arredondado com gradiente + raio)
legacy = Image.new("RGBA", (S, S), (0, 0, 0, 0))
mask = Image.new("L", (S, S), 0)
ImageDraw.Draw(mask).rounded_rectangle([0, 0, S, S], radius=S // 5, fill=255)
legacy.paste(gradient(S), (0, 0), mask)
bolt(ImageDraw.Draw(legacy), S)

densities = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
for name, px in densities.items():
    d = BASE / f"mipmap-{name}"
    d.mkdir(parents=True, exist_ok=True)
    legacy.resize((px, px), Image.LANCZOS).save(d / "ic_launcher.png")
    legacy.resize((px, px), Image.LANCZOS).save(d / "ic_launcher_round.png")

# Adaptive icon: foreground transparente (raio menor, zona segura) + fundo gradiente
fg = Image.new("RGBA", (432, 432), (0, 0, 0, 0))
bolt(ImageDraw.Draw(fg), 432, scale=0.72)
for name in densities:
    d = BASE / f"mipmap-{name}"
    fg.resize((432, 432), Image.LANCZOS).save(d / "ic_launcher_foreground.png")
bg = gradient(432).convert("RGBA")
for name in densities:
    bg.save(BASE / f"mipmap-{name}" / "ic_launcher_background.png")

anydpi = BASE / "mipmap-anydpi-v26"
anydpi.mkdir(parents=True, exist_ok=True)
xml = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@mipmap/ic_launcher_background" />
    <foreground android:drawable="@mipmap/ic_launcher_foreground" />
</adaptive-icon>
"""
(anydpi / "ic_launcher.xml").write_text(xml)
(anydpi / "ic_launcher_round.xml").write_text(xml)

# Ícone para a Play Store / README (512)
legacy.resize((512, 512), Image.LANCZOS).save(BASE.parent.parent.parent.parent / "icon-512.png")
print("icones gerados")
