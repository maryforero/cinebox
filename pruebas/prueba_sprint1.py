# -*- coding: utf-8 -*-
"""Guion automático de los casos de prueba del Sprint 1 (CP-01 a CP-12).

Se ejecuta contra la aplicación en marcha y la base de datos con los datos de
prueba recién cargados (01_esquema.sql + 02_datos_prueba.sql).

Uso:  python pruebas/prueba_sprint1.py [http://localhost:8080]
Requiere: pip install requests
"""
import os
import re
import sys
import time

import requests

BASE = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080"
CLAVE = "CineBox2026*"  # contraseña de prueba documentada en docs/usuarios_prueba.md
SUFIJO = str(int(time.time()))[-6:]
resultados = []


def caso(codigo, descripcion, ok, detalle=""):
    resultados.append((codigo, descripcion, ok))
    print(f"{'PASA ' if ok else 'FALLA'} {codigo}  {descripcion}" + (f"  ({detalle})" if detalle and not ok else ""))


def csrf(html):
    m = re.search(r'name="_csrf"[^>]*value="([^"]+)"', html) or re.search(r'value="([^"]+)"[^>]*name="_csrf"', html)
    return m.group(1) if m else ""


def sesion():
    return requests.Session()


def entrar(correo, clave=CLAVE):
    s = sesion()
    token = csrf(s.get(f"{BASE}/login").text)
    r = s.post(f"{BASE}/login", data={"correo": correo, "contrasena": clave, "_csrf": token})
    return s, r


def enviar(s, url_form, url_post, datos, archivos=None):
    datos = dict(datos, _csrf=csrf(s.get(f"{BASE}{url_form}").text))
    return s.post(f"{BASE}{url_post}", data=datos, files=archivos)


# CP-01: inicio de sesión correcto lleva al panel del rol
s, r = entrar("taquilla1@cinebox.test")
caso("CP-01", "Taquillero inicia sesión y llega a /panel/taquilla", r.url.endswith("/panel/taquilla"), r.url)

# CP-02: cinco intentos fallidos bloquean la cuenta
for i in range(5):
    _, r = entrar("cliente2@cinebox.test", "Incorrecta1")
caso("CP-02", "Cinco intentos fallidos bloquean la cuenta 15 minutos",
     "Cuenta bloqueada por 15 minutos" in r.text, r.url)
_, r = entrar("cliente2@cinebox.test")
caso("CP-02b", "Con la cuenta bloqueada no entra ni con la contraseña correcta", "Cuenta bloqueada" in r.text, r.url)

# CP-03: cuenta inactiva
_, r = entrar("cliente4@cinebox.test")
caso("CP-03", "Cuenta inactiva ve «La cuenta está desactivada»", "La cuenta está desactivada" in r.text, r.url)

# CP-04: registro de un cliente nuevo
v = sesion()
correo_nuevo = f"nuevo{SUFIJO}@cinebox.test"
r = enviar(v, "/registro", "/registro", {
    "nombre": "Cliente Nuevo Prueba", "documento": "77" + SUFIJO, "correo": correo_nuevo,
    "telefono": "3209998877", "fechaNacimiento": "2000-05-10", "contrasena": CLAVE,
    "confirmacion": CLAVE, "aceptaDatos": "true"})
ok_registro = "Cuenta creada" in r.text
s2, r2 = entrar(correo_nuevo)
caso("CP-04", "Visitante se registra y entra con rol Cliente",
     ok_registro and r2.url.endswith("/panel/cliente"), r2.url)

# CP-05: correo repetido
r = enviar(sesion(), "/registro", "/registro", {
    "nombre": "Otra Persona", "documento": "88" + SUFIJO, "correo": "cliente1@cinebox.test",
    "telefono": "3209998877", "fechaNacimiento": "2000-05-10", "contrasena": CLAVE,
    "confirmacion": CLAVE, "aceptaDatos": "true"})
caso("CP-05", "Registro con correo existente muestra «Este correo ya está registrado»",
     "Este correo ya está registrado" in r.text)

# CP-06: el Administrador crea un Taquillero
admin, _ = entrar("admin@cinebox.test")
correo_taq = f"taquilla{SUFIJO}@cinebox.test"
r = enviar(admin, "/admin/usuarios/nuevo", "/admin/usuarios", {
    "idRol": "3", "nombre": "Taquillero Nuevo", "documento": "66" + SUFIJO, "correo": correo_taq,
    "telefono": "3151112233", "fechaNacimiento": "1999-01-01", "contrasena": CLAVE,
    "confirmacion": CLAVE, "aceptaDatos": "true"})
_, r2 = entrar(correo_taq)
caso("CP-06", "Administrador crea un Taquillero que entra a su panel",
     "creado" in r.text and r2.url.endswith("/panel/taquilla"), r2.url)

# CP-07: el Administrador no puede desactivarse a sí mismo (id 1)
r = enviar(admin, "/admin/usuarios", "/admin/usuarios/1/estado", {"activar": "false"})
caso("CP-07", "Administrador no puede desactivar su propia cuenta", "No puedes desactivar tu propia cuenta" in r.text)

# CP-08: menú del Gerente
g, r = entrar("gerencia@cinebox.test")
menu = r.text.split("</nav>")[0]
caso("CP-08", "El Gerente no ve Usuarios ni Películas en el menú",
     "/admin/usuarios" not in menu and "/cartelera/peliculas" not in menu and "/salas" in menu)

# CP-09: un Cliente abre una ruta de administrador
c, _ = entrar("cliente1@cinebox.test")
r = c.get(f"{BASE}/admin/usuarios")
caso("CP-09", "Cliente que abre /admin/usuarios recibe la página 403",
     r.status_code == 403 and "Acceso denegado" in r.text, str(r.status_code))

# CP-10: el Programador registra una película con dos géneros y póster
p, _ = entrar("cartelera@cinebox.test")
png = os.path.join(os.path.dirname(os.path.abspath(__file__)), "poster_prueba.png")
titulo = f"Película de Prueba {SUFIJO}"
with open(png, "rb") as f:
    r = enviar(p, "/cartelera/peliculas/nueva", "/cartelera/peliculas", {
        "titulo": titulo, "anioEstreno": "2026", "sinopsis": "Sinopsis de prueba del Sprint 1.",
        "duracionMin": "110", "idClasificacion": "3", "idGeneros": ["1", "4"]},
        archivos={"poster": ("poster.png", f, "image/png")})
texto = re.sub(r"<[^>]+>", "", r.text)
caso("CP-10", "Programador registra una película con 2 géneros y póster",
     titulo in texto and "Acción, Drama" in texto)

# CP-11: duración inválida
r = enviar(p, "/cartelera/peliculas/nueva", "/cartelera/peliculas", {
    "titulo": "Corto", "anioEstreno": "2026", "sinopsis": "x", "duracionMin": "30",
    "idClasificacion": "1", "idGeneros": ["3"]})
caso("CP-11", "Película de 30 minutos muestra el error de duración",
     "La duración debe estar entre 60 y 240 minutos" in r.text)

# CP-12: sala 8 x 10 con 2 filas preferenciales
r = enviar(admin, "/admin/salas/nueva", "/admin/salas", {
    "nombre": f"Sala Prueba {SUFIJO}", "idTipo": "1", "filas": "8", "columnas": "10",
    "filasPreferenciales": "2", "activa": "true"})
caso("CP-12", "Sala 8 x 10 con 2 filas preferenciales tiene 80 sillas, 20 preferenciales",
     "con 80 sillas" in r.text and r.text.count("silla silla-preferencial") == 20 + 1)

# API GraphQL (pico técnico T1.12)
r = requests.post(f"{BASE}/graphql", json={"query": "{ salas { nombre capacidad } peliculas { titulo generos } }"})
datos = r.json().get("data") or {}
caso("T1.12", "La API GraphQL responde salas y películas", bool(datos.get("salas")) and bool(datos.get("peliculas")))

total = len(resultados)
pasan = sum(1 for _, _, ok in resultados if ok)
print(f"\n{pasan} de {total} casos pasan")
sys.exit(0 if pasan == total else 1)
