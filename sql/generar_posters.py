# -*- coding: utf-8 -*-
"""Genera los pósters de prueba de las 8 películas ficticias (sql/posters/*.jpg).

Son imágenes propias (degradado + título), sin material con derechos de autor.
generar_datos_prueba.py los incrusta en 02_datos_prueba.sql.

Uso:  python generar_posters.py   (requiere: pip install pillow)
"""
import os

from PIL import Image, ImageDraw, ImageFont

CARPETA = os.path.join(os.path.dirname(os.path.abspath(__file__)), "posters")
FUENTE_TITULO = "C:/Windows/Fonts/georgiab.ttf"
FUENTE_TEXTO = "C:/Windows/Fonts/segoeuib.ttf"

# (archivo, título, color superior, color inferior, figura)
POSTERS = [
    ("01.jpg", "El Último Faro", (16, 32, 64), (210, 120, 40), "faro"),
    ("02.jpg", "Turbo y la Ciudad de Papel", (250, 200, 60), (230, 90, 70), "sol"),
    ("03.jpg", "Frontera Roja", (90, 10, 10), (230, 80, 30), "montana"),
    ("04.jpg", "La Casa del Río Oro", (10, 10, 20), (70, 60, 30), "luna"),
    ("05.jpg", "Contraseña: Abuela", (40, 160, 140), (20, 60, 90), "sol"),
    ("06.jpg", "Órbita Cero", (5, 5, 25), (40, 30, 110), "planeta"),
    ("07.jpg", "Gol de Último Minuto", (20, 110, 50), (10, 50, 20), "sol"),
    ("08.jpg", "Sombras de Neón", (30, 0, 50), (200, 20, 120), "luna"),
]
ANCHO, ALTO = 400, 600


def degradado(arriba, abajo):
    img = Image.new("RGB", (ANCHO, ALTO))
    d = ImageDraw.Draw(img)
    for y in range(ALTO):
        t = y / (ALTO - 1)
        d.line([(0, y), (ANCHO, y)], fill=tuple(int(a + (b - a) * t) for a, b in zip(arriba, abajo)))
    return img


def figura(d, tipo):
    if tipo == "faro":
        d.polygon([(185, 420), (215, 420), (225, 250), (175, 250)], fill=(240, 240, 240))
        d.rectangle([170, 230, 230, 250], fill=(60, 60, 60))
        d.polygon([(200, 240), (400, 180), (400, 300)], fill=(255, 230, 150))
    elif tipo == "montana":
        d.polygon([(0, 470), (130, 260), (230, 400), (300, 300), (400, 470)], fill=(40, 10, 10))
        d.polygon([(110, 292), (130, 260), (150, 292)], fill=(250, 250, 250))
    elif tipo == "luna":
        d.ellipse([240, 90, 340, 190], fill=(240, 235, 200))
    elif tipo == "planeta":
        d.ellipse([110, 170, 290, 350], fill=(120, 90, 220))
        d.ellipse([60, 245, 340, 275], outline=(220, 210, 255), width=4)
    else:
        d.ellipse([140, 140, 260, 260], fill=(255, 240, 180))


def partir(texto, fuente, d, ancho_max):
    palabras, lineas, actual = texto.split(), [], ""
    for p in palabras:
        prueba = (actual + " " + p).strip()
        if d.textlength(prueba, font=fuente) <= ancho_max:
            actual = prueba
        else:
            lineas.append(actual)
            actual = p
    lineas.append(actual)
    return lineas


def main():
    os.makedirs(CARPETA, exist_ok=True)
    titulo_f = ImageFont.truetype(FUENTE_TITULO, 38)
    texto_f = ImageFont.truetype(FUENTE_TEXTO, 16)
    for archivo, titulo, arriba, abajo, tipo in POSTERS:
        img = degradado(arriba, abajo)
        d = ImageDraw.Draw(img)
        figura(d, tipo)
        y = 455
        for linea in partir(titulo.upper(), titulo_f, d, ANCHO - 40):
            w = d.textlength(linea, font=titulo_f)
            d.text(((ANCHO - w) / 2, y), linea, font=titulo_f, fill=(255, 255, 255))
            y += 44
        pie = "CINEBOX PRESENTA"
        d.text(((ANCHO - d.textlength(pie, font=texto_f)) / 2, 30), pie, font=texto_f, fill=(255, 255, 255))
        img.save(os.path.join(CARPETA, archivo), "JPEG", quality=80)
    print("Pósters generados en", CARPETA)


if __name__ == "__main__":
    main()
