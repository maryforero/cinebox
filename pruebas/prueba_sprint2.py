# -*- coding: utf-8 -*-
"""Guion automático de los casos de prueba del Sprint 2 (CP-13 a CP-23).

Se ejecuta contra la aplicación en marcha con los datos de prueba recién cargados
(01_esquema.sql + 02_datos_prueba.sql). CP-20 necesita la base MySQL local de XAMPP
para simular que una reserva venció.

Uso:  python pruebas/prueba_sprint2.py [http://localhost:8081]
Requiere: pip install requests
"""
import datetime
import re
import subprocess
import sys
import threading

import requests

BASE = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080"
CLAVE = "CineBox2026*"  # contraseña de prueba documentada en docs/usuarios_prueba.md
MYSQL = r"C:\xampp\mysql\bin\mysql.exe"
HOY = datetime.date.today()
MANANA = HOY + datetime.timedelta(days=1)
resultados = []


def caso(codigo, descripcion, ok, detalle=""):
    resultados.append(ok)
    print(f"{'PASA ' if ok else 'FALLA'} {codigo}  {descripcion}" + (f"  ({detalle})" if detalle and not ok else ""))


def texto(html):
    return re.sub(r"\s+", " ", re.sub(r"<[^>]+>", " ", html))


def csrf(html):
    m = re.search(r'name="_csrf"[^>]*value="([^"]+)"', html)
    return m.group(1) if m else ""


def entrar(correo):
    s = requests.Session()
    s.post(f"{BASE}/login", data={"correo": correo, "contrasena": CLAVE, "_csrf": csrf(s.get(f"{BASE}/login").text)})
    return s


def post(s, url_form, url, datos):
    return s.post(f"{BASE}{url}", data=dict(datos, _csrf=csrf(s.get(f"{BASE}{url_form}").text)))


def sillas_libres(html):
    return [int(m.group(1)) for m in re.finditer(r'<input type="checkbox"[^>]*name="sillas" value="(\d+)"(?![^>]*disabled)[^>]*>', html)]


def funcion_en_cartelera(fecha, hora):
    """Primer id de función de la cartelera pública de ese día a esa hora (ej. '3:00 p. m.')."""
    html = requests.get(f"{BASE}/?fecha={fecha}").text
    for m in re.finditer(r'href="/reservas/funcion/(\d+)"[^>]*>\s*<strong>([^<]+)</strong>', html):
        if m.group(2).strip().replace("\xa0", " ") == hora:
            return int(m.group(1))
    return None


cartelera = entrar("cartelera@cinebox.test")
cliente1 = entrar("cliente1@cinebox.test")
cliente2 = entrar("cliente2@cinebox.test")
cliente3 = entrar("cliente3@cinebox.test")
taquilla = entrar("taquilla2@cinebox.test")

# CP-13 / CP-14: programar funciones con y sin cruce en la Sala 1 (mañana hay una a las 3:00 p. m.)
r = post(cartelera, "/cartelera/funciones/nueva", "/cartelera/funciones", {
    "idPelicula": "1", "idSala": "1", "fecha": str(MANANA), "horaInicio": "14:00", "formato": "2D", "precioBase": "14000"})
caso("CP-13", "Función que se cruza en la Sala 1 se rechaza mostrando el horario ocupado",
     "La sala ya tiene una función entre" in texto(r.text))
r = post(cartelera, "/cartelera/funciones/nueva", "/cartelera/funciones", {
    "idPelicula": "1", "idSala": "1", "fecha": str(MANANA), "horaInicio": "12:00", "formato": "2D", "precioBase": "14000"})
caso("CP-14", "Función en un horario libre se programa", "programada en Sala 1" in texto(r.text))

# CP-15: cartelera pública: la función agotada dice «Agotada» y la ya iniciada no aparece
manana = texto(requests.get(f"{BASE}/?fecha={MANANA}").text)
hoy_html = requests.get(f"{BASE}/").text
caso("CP-15", "Cartelera: la Sala VIP de mañana sale «Agotada» y la función ya iniciada no aparece",
     "Agotada" in manana and "/reservas/funcion/36" not in hoy_html)

# CP-16: el cliente reserva 3 sillas -> reserva PENDIENTE con contador de 10 minutos
pasado = HOY + datetime.timedelta(days=2)
fid = funcion_en_cartelera(pasado, "7:30 p. m.")
mapa = cliente1.get(f"{BASE}/reservas/funcion/{fid}").text
elegidas = sillas_libres(mapa)[:3]
r = cliente1.post(f"{BASE}/reservas", data={"idFuncion": fid, "sillas": elegidas, "_csrf": csrf(mapa)})
m = re.search(r"/reservas/(\d+)/pago", r.url)
id_reserva = int(m.group(1)) if m else None
caso("CP-16", "Cliente reserva 3 sillas: queda PENDIENTE con contador de 10 minutos",
     id_reserva is not None and "bloqueadas por" in texto(r.text), r.url)

# CP-17: dos clientes reservan la misma silla al mismo tiempo -> solo uno lo logra
fid2 = funcion_en_cartelera(pasado, "4:00 p. m.")
mapa1 = cliente1.get(f"{BASE}/reservas/funcion/{fid2}").text
mapa2 = cliente2.get(f"{BASE}/reservas/funcion/{fid2}").text
silla = sillas_libres(mapa1)[0]
respuestas = {}


def intentar(nombre, sesion, html):
    respuestas[nombre] = sesion.post(f"{BASE}/reservas", data={"idFuncion": fid2, "sillas": [silla], "_csrf": csrf(html)})


hilos = [threading.Thread(target=intentar, args=("c1", cliente1, mapa1)),
         threading.Thread(target=intentar, args=("c2", cliente2, mapa2))]
[h.start() for h in hilos]
[h.join() for h in hilos]
exitos = sum(1 for r in respuestas.values() if "/pago" in r.url)
caso("CP-17", "Dos clientes reservan la misma silla al mismo tiempo: solo una reserva se crea", exitos == 1, f"éxitos={exitos}")

# CP-18: cliente de 16 años intenta una película 18+
html = requests.get(f"{BASE}/?fecha={pasado}").text
m18 = re.search(r'La Casa del Río Oro.*?href="/reservas/funcion/(\d+)"', html, re.S)
for d in range(0, 7):
    if m18:
        break
    html = requests.get(f"{BASE}/?fecha={HOY + datetime.timedelta(days=d)}").text
    m18 = re.search(r'La Casa del Río Oro.*?href="/reservas/funcion/(\d+)"', html, re.S)
f18 = int(m18.group(1))
mapa = cliente3.get(f"{BASE}/reservas/funcion/{f18}").text
r = cliente3.post(f"{BASE}/reservas", data={"idFuncion": f18, "sillas": sillas_libres(mapa)[:1], "_csrf": csrf(mapa)})
caso("CP-18", "Cliente de 16 años no puede reservar una película 18+", "mayores de 18 años" in texto(r.text))

# CP-19: pagar la reserva de CP-16 -> PAGADA con 3 boletas y sus QR
pago = cliente1.get(f"{BASE}/reservas/{id_reserva}/pago").text
r = cliente1.post(f"{BASE}/reservas/{id_reserva}/pago", data={"medio": "TARJETA_PRUEBA", "_csrf": csrf(pago)})
qrs = re.findall(r'src="(/boletas/[^"]+/qr\.png)"', r.text)
qr_ok = bool(qrs) and cliente1.get(BASE + qrs[0]).headers.get("Content-Type") == "image/png"
caso("CP-19", "Pago aprobado: reserva PAGADA con 3 boletas y 3 códigos QR distintos",
     "Pago aprobado" in texto(r.text) and len(set(qrs)) == 3 and qr_ok, f"qrs={len(set(qrs))}")

# CP-20: pagar una reserva vencida -> rechazado
mapa = cliente2.get(f"{BASE}/reservas/funcion/{fid}").text
r = cliente2.post(f"{BASE}/reservas", data={"idFuncion": fid, "sillas": sillas_libres(mapa)[-1:], "_csrf": csrf(mapa)})
id_vencida = int(re.search(r"/reservas/(\d+)/pago", r.url).group(1))
subprocess.run([MYSQL, "-u", "root", "cinebox", "-e",
                f"UPDATE cb_reserva SET vence_en = NOW() - INTERVAL 1 MINUTE WHERE id_reserva = {id_vencida}"], check=True)
r = cliente2.post(f"{BASE}/reservas/{id_vencida}/pago", data={"medio": "PSE_PRUEBA", "_csrf": csrf(r.text)})
caso("CP-20", "Pagar una reserva vencida se rechaza", "Tu reserva venció" in texto(r.text))

# CP-21: cancelar la reserva de mañana de cliente2 -> sillas liberadas
mias = cliente2.get(f"{BASE}/reservas/mias").text
ids = re.findall(r'action="/reservas/(\d+)/cancelar"', mias)
antes = len(sillas_libres(cliente2.get(f"{BASE}/reservas/funcion/{fid2}").text))
r = cliente2.post(f"{BASE}/reservas/{ids[0]}/cancelar", data={"_csrf": csrf(mias)})
caso("CP-21", "Cliente cancela su reserva y ve «Reserva cancelada»", "Reserva cancelada" in texto(r.text))

# CP-22: cancelar la reserva de otro cliente cambiando el id -> 403
r = cliente2.post(f"{BASE}/reservas/{id_reserva}/cancelar", data={"_csrf": csrf(mias)})
caso("CP-22", "Cliente que cancela la reserva de otro cambiando el id recibe 403", r.status_code == 403, str(r.status_code))
r = cliente2.get(f"{BASE}/reservas/{id_reserva}")
caso("CP-22b", "Cliente que abre las boletas de otro recibe 403", r.status_code == 403, str(r.status_code))

# CP-23: venta en taquilla en efectivo con 50.000 -> cambio calculado
lista = taquilla.get(f"{BASE}/taquilla/venta").text
fv = re.findall(r'href="/taquilla/venta/(\d+)"', lista)[-1]
mapa = taquilla.get(f"{BASE}/taquilla/venta/{fv}").text
r = taquilla.post(f"{BASE}/taquilla/venta", data={"idFuncion": fv, "sillas": sillas_libres(mapa)[:2], "medio": "EFECTIVO",
                                                   "recibido": "50000", "_csrf": csrf(mapa)})
t = texto(r.text)
caso("CP-23", "Taquillero vende 2 boletas en efectivo con $50.000 y ve el cambio", "Venta registrada" in t and "Cambio" in t, t[:200])

# HU-12: cobrar en taquilla una reserva en línea pendiente buscándola por código
mapa = cliente1.get(f"{BASE}/reservas/funcion/{fid2}").text
r = cliente1.post(f"{BASE}/reservas", data={"idFuncion": fid2, "sillas": sillas_libres(mapa)[-2:], "_csrf": csrf(mapa)})
cod = re.search(r"Pagar reserva\s*<span[^>]*>(CB\w+)<", r.text).group(1)
busqueda = taquilla.get(f"{BASE}/taquilla/reservas", params={"codigo": cod.lower()}).text
idr = re.search(r'action="/taquilla/reservas/(\d+)/cobrar"', busqueda).group(1)
r = taquilla.post(f"{BASE}/taquilla/reservas/{idr}/cobrar", data={"medio": "DATAFONO", "_csrf": csrf(busqueda)})
caso("CP-23b", "Taquillero cobra por código una reserva hecha en línea", "Venta registrada" in texto(r.text))

total = len(resultados)
pasan = sum(resultados)
print(f"\n{pasan} de {total} casos pasan")
sys.exit(0 if pasan == total else 1)
