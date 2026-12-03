# -*- coding: utf-8 -*-
"""Guion automático de los casos de prueba del Sprint 3 (CP-24 a CP-31) y de la API GraphQL.

Se ejecuta contra la aplicación en marcha con los datos de prueba recién cargados
(01_esquema.sql + 02_datos_prueba.sql). CP-24 necesita que la «función de demostración»
esté en su horario de ingreso: los datos se cargan como máximo 40 minutos antes.

Uso:  python pruebas/prueba_sprint3.py [http://localhost:8080]
"""
import datetime
import re
import sys

import requests

BASE = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080"
CLAVE = "CineBox2026*"  # contraseña de prueba documentada en docs/usuarios_prueba.md
MANANA = datetime.date.today() + datetime.timedelta(days=1)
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


def gql(sesion, consulta, variables=None):
    return (sesion or requests).post(f"{BASE}/graphql", json={"query": consulta, "variables": variables or {}}).json()


def validar(s, codigo):
    pagina = s.get(f"{BASE}/taquilla/ingreso").text
    return texto(s.post(f"{BASE}/taquilla/ingreso", data={"codigo": codigo, "_csrf": csrf(pagina)}).text)


taquilla = entrar("taquilla1@cinebox.test")
confiteria = entrar("confiteria@cinebox.test")
gerente = entrar("gerencia@cinebox.test")
admin = entrar("admin@cinebox.test")
cliente = entrar("cliente1@cinebox.test")

# CP-24 / CP-25: validar el ingreso con el QR una sola vez
t = validar(taquilla, "CINEBOX-DEMO-C4")
caso("CP-24", "Boleta válida en su horario: «Puede ingresar» con sala y silla", "Puede ingresar" in t and "Silla C4" in t, t[-200:])
t = validar(taquilla, "CINEBOX-DEMO-C4")
caso("CP-25", "La misma boleta otra vez: «Boleta usada a las…»", "Boleta usada a las" in t)
caso("CP-25b", "Código inexistente: «Boleta no válida»", "Boleta no válida" in validar(taquilla, "NO-EXISTE-123"))
detalle = cliente.get(f"{BASE}/reservas/mias").text
ids = re.findall(r'href="/reservas/(\d+)"', detalle)
codigos_futuros = []
for i in ids[:6]:
    codigos_futuros += re.findall(r'<code class="small">([0-9a-f-]{36})</code>', cliente.get(f"{BASE}/reservas/{i}").text)
t = validar(taquilla, codigos_futuros[0]) if codigos_futuros else ""
caso("CP-25c", "Boleta de otro día: «Fuera del horario de ingreso»", "Fuera del horario de ingreso" in t, t[-150:])

# CP-26: combo más caro que sus productos -> rechazado; combo válido -> creado
combos = confiteria.get(f"{BASE}/confiteria/combos").text
r = confiteria.post(f"{BASE}/confiteria/combos", data={"nombre": "Combo Caro", "precio": "25000", "p-3": "1", "p-4": "1",
                                                       "_csrf": csrf(combos)})
caso("CP-26", "Combo más caro que la suma de sus productos se rechaza", "debe ser menor que la suma" in texto(r.text))
r = confiteria.post(f"{BASE}/confiteria/combos", data={"nombre": "Combo Café", "precio": "8000", "p-8": "1", "p-9": "1",
                                                       "_csrf": csrf(combos)})
caso("CP-26b", "Combo más barato que sus productos se crea", "Combo «Combo Café» creado" in texto(r.text))

# CP-27: vender más agua que el stock -> rechazada y el stock no cambia; venta válida descuenta inventario
def stock(nombre):
    html = texto(confiteria.get(f"{BASE}/confiteria/productos").text)
    return int(re.search(re.escape(nombre) + r" \$[\d.]+ (\d+)", html).group(1))


venta = confiteria.get(f"{BASE}/confiteria/venta").text
antes = stock("Agua")
r = confiteria.post(f"{BASE}/confiteria/venta", data={"p-5": str(antes + 1), "_csrf": csrf(venta)})
caso("CP-27", "Vender más agua que el stock se rechaza y el stock queda igual",
     "No hay stock suficiente de «Agua»" in texto(r.text) and stock("Agua") == antes)
grandes, gaseosa = stock("Crispetas grandes"), stock("Gaseosa")
r = confiteria.post(f"{BASE}/confiteria/venta", data={"c-1": "1", "codigoBoleta": "CINEBOX-DEMO-C5", "_csrf": csrf(venta)})
caso("CP-27b", "Vender un Combo Pareja descuenta 1 crispeta grande y 2 gaseosas",
     "Venta registrada por $23.000" in texto(r.text) and stock("Crispetas grandes") == grandes - 1 and stock("Gaseosa") == gaseosa - 2)

# CP-28: reportes del gerente y CSV
t = texto(gerente.get(f"{BASE}/gerencia/reportes").text)
caso("CP-28", "Reporte del gerente con totales, ocupación y confitería", all(x in t for x in ["Total vendido", "Ocupación promedio", "Confitería"]))
hoy = datetime.date.today()
csv = gerente.get(f"{BASE}/gerencia/reportes.csv", params={"desde": hoy - datetime.timedelta(days=7), "hasta": hoy + datetime.timedelta(days=6)})
caso("CP-28b", "El reporte se exporta en CSV", csv.status_code == 200 and "Película;Funciones;Boletas;Ingresos" in csv.content.decode("utf-8-sig"))
caso("CP-28c", "El cliente no puede abrir los reportes (403)", cliente.get(f"{BASE}/gerencia/reportes").status_code == 403)

# CP-29: cartelera por la API sin sesión = mismas funciones que la página
datos = gql(None, "query($f:String){ cartelera(fecha:$f){ pelicula{ titulo } funciones{ id sillasLibres agotada } } }", {"f": str(MANANA)})
api_ids = sorted(f["id"] for p in datos["data"]["cartelera"] for f in p["funciones"])
pagina = requests.get(f"{BASE}/?fecha={MANANA}").text
web_ids = sorted(set(re.findall(r'href="/reservas/funcion/(\d+)"', pagina)))
agotada_api = any(f["agotada"] for p in datos["data"]["cartelera"] for f in p["funciones"])
caso("CP-29", "API: la cartelera de mañana trae las mismas funciones que la web (y la agotada)",
     set(api_ids) >= set(web_ids) and agotada_api, f"api={api_ids} web={web_ids}")

# CP-30: mutación sin sesión -> UNAUTHORIZED; con sesión de cliente -> reserva con canal API
fid = web_ids[0]
mapa = gql(None, "query($id:ID!){ sillasDisponibles(funcionId:$id){ sillas{ id ocupada } } }", {"id": fid})
libres = [s["id"] for s in mapa["data"]["sillasDisponibles"]["sillas"] if not s["ocupada"]][:2]
sin = gql(None, "mutation($f:ID!,$s:[ID!]!){ reservarSillas(funcionId:$f, sillas:$s){ codigo } }", {"f": fid, "s": libres})
caso("CP-30", "Mutación reservarSillas sin sesión responde UNAUTHORIZED y no crea la reserva",
     sin.get("errors") and sin["errors"][0]["extensions"]["classification"] == "UNAUTHORIZED")
con = gql(cliente, "mutation($f:ID!,$s:[ID!]!){ reservarSillas(funcionId:$f, sillas:$s){ id codigo estado canal sillas } }", {"f": fid, "s": libres})
res = (con.get("data") or {}).get("reservarSillas") or {}
caso("CP-30b", "Mutación con sesión de cliente crea la reserva PENDIENTE con canal API",
     res.get("canal") == "API" and res.get("estado") == "PENDIENTE", str(con)[:200])
otra = gql(entrar("cliente2@cinebox.test"), "mutation($f:ID!,$s:[ID!]!){ reservarSillas(funcionId:$f, sillas:$s){ codigo } }", {"f": fid, "s": libres})
caso("CP-30c", "Reservar por la API una silla ya tomada devuelve el mismo mensaje que la web",
     otra.get("errors") and "Alguien tomó una de las sillas" in otra["errors"][0]["message"])
mias = gql(cliente, "{ misReservas { codigo canal } }")
caso("CP-30d", "misReservas por la API incluye la reserva hecha por la API",
     any(r["codigo"] == res.get("codigo") and r["canal"] == "API" for r in mias["data"]["misReservas"]))
can = gql(cliente, "mutation($id:ID!){ cancelarReserva(reservaId:$id){ estado } }", {"id": res.get("id")})
caso("CP-30e", "cancelarReserva por la API deja la reserva CANCELADA", (can.get("data") or {}).get("cancelarReserva", {}).get("estado") == "CANCELADA")
oc = gql(gerente, "query($id:ID!){ ocupacionFuncion(funcionId:$id){ vendidas libres porcentaje } }", {"id": fid})
caso("CP-30f", "ocupacionFuncion responde al Gerente", "data" in oc and oc["data"]["ocupacionFuncion"]["libres"] >= 0)
caso("CP-30g", "ocupacionFuncion se niega a un Cliente", gql(cliente, "query($id:ID!){ ocupacionFuncion(funcionId:$id){ vendidas } }", {"id": fid}).get("errors") is not None)
caso("CP-30h", "La app móvil carga y usa la API", requests.get(f"{BASE}/movil/index.html").status_code == 200
     and "/graphql" in requests.get(f"{BASE}/movil/movil.js").text)

# CP-31: auditoría filtrada por usuario
t = texto(admin.get(f"{BASE}/admin/auditoria", params={"usuario": "taquilla1"}).text)
caso("CP-31", "El Administrador filtra la auditoría por la taquillera y ve sus validaciones de ingreso",
     "INGRESO" in t and "INGRESO_RECHAZADO" in t and "confiteria@" not in t)
html = admin.get(f"{BASE}/admin/auditoria", params={"accion": "VENTA_CONFITERIA"}).text
filas = texto(html.split("<tbody>")[1].split("</tbody>")[0]) if "<tbody>" in html else ""
caso("CP-31b", "Filtrar por acción muestra solo esa acción", "VENTA_CONFITERIA" in filas and "CREAR_RESERVA" not in filas)

total, pasan = len(resultados), sum(1 for r in resultados if r)
print(f"\n{pasan} de {total} casos pasan")
sys.exit(0 if pasan == total else 1)
