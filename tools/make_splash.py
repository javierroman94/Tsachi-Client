#!/usr/bin/env python3
"""Genera el logo de arranque de TSÁCHI Client (512x512).

Minecraft dibuja ese archivo en dos mitades: la de arriba es la parte izquierda del logo y la de abajo, la derecha.
Uso: python3 tools/make_splash.py <fuente.ttf> <salida.png> [claro]

Con «blanco» genera la versión para 1.8.9 (256x256, texto blanco centrado; el fondo azul noche lo pone el mixin).
Con «claro» genera la versión para 1.15.2 (256x256, texto oscuro, porque allí el fondo es blanco).
"""
import sys
from PIL import Image, ImageDraw, ImageFont

font_path, out = sys.argv[1], sys.argv[2]
claro = len(sys.argv) > 3 and sys.argv[3] == 'claro'
blanco = len(sys.argv) > 3 and sys.argv[3] == 'blanco'

if claro or blanco:
    img = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    dd = ImageDraw.Draw(img)
    f = ImageFont.truetype(font_path, 52)
    b = dd.textbbox((0, 0), 'TSÁCHI', font=f)
    dd.text(((256 - (b[2] - b[0])) // 2 - b[0], 96 - b[1]), 'TSÁCHI', font=f, fill=(255, 255, 255, 255) if blanco else (7, 11, 20, 255))
    dd.rectangle((78, 160, 178, 164), fill=(196, 237, 121, 255) if blanco else (96, 140, 40, 255))
    img.save(out)
    sys.exit(0)
W, H = 1024, 256  # lienzo del logo completo; se corta por la mitad
canvas = Image.new('RGBA', (W, H), (0, 0, 0, 0))
d = ImageDraw.Draw(canvas)
font = ImageFont.truetype(font_path, 170)
text = 'TSÁCHI'
box = d.textbbox((0, 0), text, font=font)
tw, th = box[2] - box[0], box[3] - box[1]
x, y = (W - tw) // 2 - box[0], (H - th) // 2 - box[1] - 14
d.text((x, y), text, font=font, fill=(255, 255, 255, 255))
d.rectangle((W // 2 - 150, H - 34, W // 2 + 150, H - 28), fill=(196, 237, 121, 255))
sheet = Image.new('RGBA', (512, 512), (0, 0, 0, 0))
sheet.paste(canvas.crop((0, 0, 512, 256)), (0, 0))
sheet.paste(canvas.crop((512, 0, 1024, 256)), (0, 256))
sheet.save(out)
