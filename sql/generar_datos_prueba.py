# -*- coding: utf-8 -*-
"""Genera 02_datos_prueba.sql (datos de prueba del Sprint 1).

Se usa un generador para calcular los hash BCrypt de las contrasenas y las
200 sillas de las tres salas. El resultado es SQL puro: la aplicacion Java
no inserta ningun dato.

Uso:  python generar_datos_prueba.py   (requiere: pip install bcrypt)
"""
import os
import bcrypt

CONTRASENA_PRUEBA = "CineBox2026*"   # documentada en docs/usuarios_prueba.md

ROLES = ["ADMINISTRADOR", "PROGRAMADOR", "TAQUILLERO", "CONFITERIA", "GERENTE", "CLIENTE"]

# (nombre, correo, rol, activo, documento, telefono, fecha_nacimiento)
USUARIOS = [
    ("Laura Méndez Ríos",     "admin@cinebox.test",      "ADMINISTRADOR", 1, "1098100001", "3001000001", "1990-03-14"),
    ("Andrés Rueda Pinto",    "cartelera@cinebox.test",  "PROGRAMADOR",   1, "1098100002", "3001000002", "1993-07-22"),
    ("Camila Pardo Silva",    "taquilla1@cinebox.test",  "TAQUILLERO",    1, "1098100003", "3001000003", "1998-11-05"),
    ("Julián Ortiz Mora",     "taquilla2@cinebox.test",  "TAQUILLERO",    1, "1098100004", "3001000004", "2000-01-30"),
    ("Sofía Rangel Díaz",     "confiteria@cinebox.test", "CONFITERIA",    1, "1098100005", "3001000005", "1999-06-18"),
    ("Diego Cáceres León",    "gerencia@cinebox.test",   "GERENTE",       1, "1098100006", "3001000006", "1985-09-09"),
    ("Valentina Gómez Arias", "cliente1@cinebox.test",   "CLIENTE",       1, "1098100007", "3101000007", "2002-04-12"),
    ("Sebastián Duarte Vega", "cliente2@cinebox.test",   "CLIENTE",       1, "1098100008", "3101000008", "1995-02-27"),
    ("Natalia Suárez Cruz",   "cliente3@cinebox.test",   "CLIENTE",       1, "1098100009", "3101000009", "2010-08-03"),
    ("Mateo Plata Herrera",   "cliente4@cinebox.test",   "CLIENTE",       0, "1098100010", "3101000010", "2001-12-01"),
]

CLASIFICACIONES = [("Todos", 0), ("7+", 7), ("12+", 12), ("15+", 15), ("18+", 18)]
GENEROS = ["Acción", "Animación", "Comedia", "Drama", "Terror", "Ciencia ficción"]

# (titulo, anio, sinopsis, duracion, clasificacion, estado, generos)
PELICULAS = [
    ("El Último Faro", 2026, "Una guardiana de faro en la costa del Pacífico descubre que las luces que ve en el mar no son barcos.", 112, "12+", "ACTIVA", ["Drama", "Ciencia ficción"]),
    ("Turbo y la Ciudad de Papel", 2026, "Un perro mensajero recorre una ciudad hecha de origami para entregar la última carta del año.", 95, "Todos", "ACTIVA", ["Animación", "Comedia"]),
    ("Frontera Roja", 2026, "Un equipo de rescate cruza la cordillera para sacar a un grupo de mineros atrapados por una avalancha.", 128, "15+", "ACTIVA", ["Acción", "Drama"]),
    ("La Casa del Río Oro", 2025, "Una familia hereda una casona en Santander donde cada noche se escuchan pasos en el segundo piso.", 104, "18+", "ACTIVA", ["Terror"]),
    ("Contraseña: Abuela", 2026, "Una abuela experta en informática ayuda a su nieto a recuperar la cuenta que le robaron.", 98, "7+", "ACTIVA", ["Comedia"]),
    ("Órbita Cero", 2026, "Dos astronautas quedan solos en una estación espacial cuando la Tierra deja de responder.", 135, "12+", "ACTIVA", ["Ciencia ficción", "Drama"]),
    ("Gol de Último Minuto", 2025, "Un equipo de fútbol de barrio en Bucaramanga se clasifica, contra todo pronóstico, a la final nacional.", 101, "Todos", "ACTIVA", ["Comedia", "Drama"]),
    ("Sombras de Neón", 2024, "Un detective privado investiga desapariciones en una ciudad que nunca apaga sus luces.", 117, "15+", "INACTIVA", ["Acción"]),
]

TIPOS_SALA = [("GENERAL", 0), ("VIP", 10000)]
# (nombre, tipo, filas, columnas, filas_preferenciales)
SALAS = [("Sala 1", "GENERAL", 8, 10, 2), ("Sala 2", "GENERAL", 8, 10, 2), ("Sala VIP", "VIP", 5, 8, 0)]


def q(texto):
    return "'" + texto.replace("'", "''") + "'"


# ---------------------------------------------------------------------
# Sprint 2: funciones, reservas y boletas
# Las fechas se escriben relativas a CURDATE(), así los datos siempre
# quedan en los próximos 7 días el día en que se cargan.
# ---------------------------------------------------------------------
PRECIO_2D, PRECIO_3D, RECARGO_PREFERENCIAL = 14000, 18000, 4000
# (sala, hora, formato, desplazamiento de película): 5 funciones por día sin cruces
HORARIO = [(1, "15:00", "2D", 0), (1, "19:30", "2D", 1), (2, "16:00", "2D", 2), (2, "20:30", "3D", 3), (3, "18:00", "2D", 4)]
DIAS = 7
LETRAS_CODIGO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"


def sillas_de(sala):
    """[(id_silla, etiqueta, tipo)] con los mismos ids que les da la base al insertarlas en orden."""
    resultado, siguiente = [], 1
    for i, (_, _, filas_, cols, pref) in enumerate(SALAS, 1):
        for f in range(filas_):
            for n in range(1, cols + 1):
                if i == sala:
                    resultado.append((siguiente, chr(65 + f) + str(n), "PREFERENCIAL" if f >= filas_ - pref else "GENERAL"))
                siguiente += 1
    return resultado


def datos_sprint2():
    import random
    import uuid
    rng = random.Random(2026)
    activas = [i for i, p in enumerate(PELICULAS, 1) if p[5] == "ACTIVA"]
    recargo_sala = {i: dict(TIPOS_SALA)[s[1]] for i, s in enumerate(SALAS, 1)}
    funciones, filas = [], []
    for d in range(DIAS):
        for sala, hora, formato, desp in HORARIO:
            pelicula = activas[(d + desp) % len(activas)]
            h, m = map(int, hora.split(":"))
            fin = (h * 60 + m + PELICULAS[pelicula - 1][3] + 20) % (24 * 60)
            base = PRECIO_3D if formato == "3D" else PRECIO_2D
            fid = len(funciones) + 1
            funciones.append({"id": fid, "dia": d, "sala": sala, "pelicula": pelicula, "base": base, "hora": hora})
            filas.append(f"  ({fid}, {pelicula}, {sala}, CURDATE() + INTERVAL {d} DAY, '{hora}:00', "
                         f"'{fin // 60:02d}:{fin % 60:02d}:00', '{formato}', {base})")
    # Una función de hoy que empezó hace 30 minutos (no debe salir en la cartelera, RN-20)
    iniciada = len(funciones) + 1
    filas.append(f"  ({iniciada}, {activas[0]}, 2, CURDATE(), SEC_TO_TIME(MOD(TIME_TO_SEC(CURTIME()) + 84600, 86400)), "
                 f"SEC_TO_TIME(MOD(TIME_TO_SEC(CURTIME()) + 5400, 86400)), '2D', {PRECIO_2D})")
    out = ["-- Funciones de los próximos 7 días (Sprint 2)",
           "INSERT INTO cb_funcion (id_funcion, id_pelicula, id_sala, fecha, hora_inicio, hora_fin, formato, precio_base) VALUES",
           ",\n".join(filas) + ";", ""]

    reservas, boletas = [], []
    usados_codigo = set()

    def codigo():
        while True:
            c = "CB" + "".join(rng.choice(LETRAS_CODIGO) for _ in range(6))
            if c not in usados_codigo:
                usados_codigo.add(c)
                return c

    ocupadas = {}

    def reservar(f, sillas, usuario, estado, canal, horas_atras):
        rid = len(reservas) + 1
        total = 0
        for sid, _, tipo in sillas:
            precio = f["base"] + recargo_sala[f["sala"]] + (RECARGO_PREFERENCIAL if tipo == "PREFERENCIAL" else 0)
            total += precio
            ocupa = "1" if estado == "PAGADA" else "NULL"
            boletas.append(f"  ({rid}, {f['id']}, {sid}, '{uuid.UUID(int=rng.getrandbits(128))}', {precio}, {ocupa})")
            if estado == "PAGADA":
                ocupadas.setdefault(f["id"], set()).add(sid)
        reservas.append(f"  ({rid}, '{codigo()}', {usuario if usuario else 'NULL'}, {f['id']}, '{estado}', '{canal}', {total}, "
                        f"NOW() - INTERVAL {horas_atras} HOUR)")

    def libres(f, cantidad, desde_fila=None):
        disponibles = [s for s in sillas_de(f["sala"]) if s[0] not in ocupadas.get(f["id"], set())
                       and (desde_fila is None or s[1][0] == desde_fila)]
        inicio = rng.randrange(0, max(1, len(disponibles) - cantidad))
        return disponibles[inicio:inicio + cantidad]

    por_clave = {(f["dia"], f["sala"], f["hora"]): f for f in funciones}
    # Función agotada: Sala VIP de mañana a las 6:00 p. m. (40 sillas vendidas)
    vip = por_clave[(1, 3, "18:00")]
    sillas_vip = sillas_de(3)
    for k in range(5):
        reservar(vip, sillas_vip[k * 8:(k + 1) * 8], [7, 8, None, None, 8][k], "PAGADA",
                 "WEB" if k in (0, 1, 4) else "TAQUILLA", 30 - k)
    # Reservas fijas para la demostración
    reservar(por_clave[(1, 1, "15:00")], [s for s in sillas_de(1) if s[1] in ("D5", "D6", "D7")], 7, "PAGADA", "WEB", 20)
    reservar(por_clave[(2, 2, "16:00")], [s for s in sillas_de(2) if s[1] in ("E4", "E5")], 8, "PAGADA", "WEB", 18)
    reservar(por_clave[(3, 1, "19:30")], [s for s in sillas_de(1) if s[1] in ("G3", "G4")], 9, "PAGADA", "WEB", 10)
    reservar(por_clave[(2, 1, "15:00")], [s for s in sillas_de(1) if s[1] in ("F1", "F2")], 7, "CANCELADA", "WEB", 26)
    reservar(por_clave[(1, 2, "16:00")], [s for s in sillas_de(2) if s[1] in ("C3",)], 8, "VENCIDA", "WEB", 22)
    # Reservas variadas en las funciones de los primeros 4 días
    estados = ["PAGADA"] * 7 + ["CANCELADA", "VENCIDA"]
    for f in funciones:
        if f["dia"] > 3 or f is vip:
            continue
        for _ in range(rng.randint(1, 2)):
            canal = rng.choice(["WEB", "WEB", "TAQUILLA"])
            estado = rng.choice(estados) if canal == "WEB" else "PAGADA"     # en taquilla se paga en el acto
            usuario = None
            if canal == "WEB":
                edad_minima = dict(CLASIFICACIONES)[PELICULAS[f["pelicula"] - 1][4]]
                usuario = rng.choice([7, 8] if edad_minima > 15 else [7, 8, 9])
            reservar(f, libres(f, rng.randint(1, 4)), usuario, estado, canal, rng.randint(1, 48))

    out += [f"-- {len(reservas)} reservas y {len(boletas)} boletas",
            "INSERT INTO cb_reserva (id_reserva, codigo, id_usuario, id_funcion, estado, canal, total, fecha_creacion) VALUES",
            ",\n".join(reservas) + ";", "",
            "INSERT INTO cb_boleta (id_reserva, id_funcion, id_silla, codigo, precio, ocupa) VALUES",
            ",\n".join(boletas) + ";", ""]

    # Sprint 3 (HU-13): función de demostración que empieza 20 minutos después de cargar los datos,
    # para validar el ingreso con QR (se valida desde 30 min antes hasta 20 min después del inicio).
    demo = iniciada + 1
    out += ["-- Función de demostración para validar el ingreso (empieza 20 minutos después de la carga)",
            "INSERT INTO cb_funcion (id_funcion, id_pelicula, id_sala, fecha, hora_inicio, hora_fin, formato, precio_base) VALUES",
            f"  ({demo}, {activas[1]}, 3, CURDATE(), SEC_TO_TIME(MOD(TIME_TO_SEC(CURTIME()) + 1200, 86400)), "
            f"SEC_TO_TIME(MOD(TIME_TO_SEC(CURTIME()) + 1200 + 7200, 86400)), '2D', {PRECIO_2D});", ""]
    vip = {s[1]: s[0] for s in sillas_de(3)}
    precio_vip = PRECIO_2D + recargo_sala[3]
    r1, r2 = len(reservas) + 1, len(reservas) + 2
    out += ["INSERT INTO cb_reserva (id_reserva, codigo, id_usuario, id_funcion, estado, canal, total, fecha_creacion) VALUES",
            f"  ({r1}, 'CBDEMO01', 7, {demo}, 'PAGADA', 'WEB', {precio_vip * 2}, NOW() - INTERVAL 2 HOUR),",
            f"  ({r2}, 'CBDEMO02', 8, {demo}, 'PAGADA', 'WEB', {precio_vip}, NOW() - INTERVAL 3 HOUR);",
            "INSERT INTO cb_boleta (id_reserva, id_funcion, id_silla, codigo, precio, ocupa, usada, fecha_ingreso) VALUES",
            f"  ({r1}, {demo}, {vip['C4']}, 'CINEBOX-DEMO-C4', {precio_vip}, 1, FALSE, NULL),",
            f"  ({r1}, {demo}, {vip['C5']}, 'CINEBOX-DEMO-C5', {precio_vip}, 1, FALSE, NULL),",
            f"  ({r2}, {demo}, {vip['A1']}, 'CINEBOX-DEMO-USADA', {precio_vip}, 1, TRUE, NOW() - INTERVAL 5 MINUTE);", ""]
    pagadas = [i + 1 for i, b in enumerate(boletas) if b.rstrip(")").endswith(", 1")]
    print(f"Sprint 2: {len(funciones) + 2} funciones, {len(reservas) + 2} reservas, {len(boletas) + 3} boletas")
    return out, pagadas


# ---------------------------------------------------------------------
# Sprint 3: confitería (productos, combos y ventas)
# ---------------------------------------------------------------------
# (nombre, precio, stock, stock_minimo)
PRODUCTOS = [
    ("Crispetas pequeñas", 9000, 80, 10), ("Crispetas medianas", 12000, 70, 10), ("Crispetas grandes", 15000, 60, 10),
    ("Gaseosa", 6000, 150, 20), ("Agua", 4000, 5, 5), ("Perro caliente", 10000, 40, 8), ("Nachos con queso", 13000, 35, 8),
    ("Chocolatina", 4500, 90, 15), ("Café", 5000, 50, 10), ("Jugo natural", 6500, 45, 10),
]
# (nombre, precio, [(producto, cantidad)])
COMBOS = [
    ("Combo Pareja", 23000, [("Crispetas grandes", 1), ("Gaseosa", 2)]),
    ("Combo Individual", 15500, [("Crispetas medianas", 1), ("Gaseosa", 1)]),
    ("Combo Nachos", 16000, [("Nachos con queso", 1), ("Gaseosa", 1)]),
    ("Combo Kids", 16500, [("Crispetas pequeñas", 1), ("Jugo natural", 1), ("Chocolatina", 1)]),
]


def datos_sprint3(boletas_pagadas):
    import random
    rng = random.Random(3003)
    pid = {p[0]: i for i, p in enumerate(PRODUCTOS, 1)}
    out = ["-- Confitería (Sprint 3)",
           "INSERT INTO cb_producto (id_producto, nombre, precio, stock, stock_minimo) VALUES",
           ",\n".join(f"  ({i}, {q(p[0])}, {p[1]}, {p[2]}, {p[3]})" for i, p in enumerate(PRODUCTOS, 1)) + ";",
           "INSERT INTO cb_combo (id_combo, nombre, precio) VALUES",
           ",\n".join(f"  ({i}, {q(c[0])}, {c[1]})" for i, c in enumerate(COMBOS, 1)) + ";",
           "INSERT INTO cb_combo_producto (id_combo, id_producto, cantidad) VALUES",
           ",\n".join(f"  ({i}, {pid[n]}, {k})" for i, c in enumerate(COMBOS, 1) for n, k in c[2]) + ";", ""]
    ventas, detalles = [], []
    for v in range(1, 31):
        lineas, total = [], 0
        for _ in range(rng.randint(1, 3)):
            if rng.random() < 0.5:
                ci = rng.randint(1, len(COMBOS))
                cant = rng.randint(1, 2)
                lineas.append(f"  ({v}, NULL, {ci}, {cant}, {COMBOS[ci - 1][1]})")
                total += cant * COMBOS[ci - 1][1]
            else:
                pi = rng.choice([i for i, p in enumerate(PRODUCTOS, 1) if p[0] != "Agua"])
                cant = rng.randint(1, 3)
                lineas.append(f"  ({v}, {pi}, NULL, {cant}, {PRODUCTOS[pi - 1][1]})")
                total += cant * PRODUCTOS[pi - 1][1]
        boleta = rng.choice(boletas_pagadas) if rng.random() < 0.4 else "NULL"
        ventas.append(f"  ({v}, NOW() - INTERVAL {rng.randint(1, 160)} HOUR, 5, {boleta}, {total})")
        detalles += lineas
    out += [f"-- {len(ventas)} ventas de confitería",
            "INSERT INTO cb_venta_confiteria (id_venta, fecha, id_usuario, id_boleta, total) VALUES",
            ",\n".join(ventas) + ";",
            "INSERT INTO cb_detalle_venta (id_venta, id_producto, id_combo, cantidad, precio_unitario) VALUES",
            ",\n".join(detalles) + ";", ""]
    print(f"Sprint 3: {len(PRODUCTOS)} productos, {len(COMBOS)} combos, {len(ventas)} ventas")
    return out


def main():
    out = ["-- =====================================================================",
           "-- CineBox - Datos de prueba (generado por generar_datos_prueba.py)",
           "-- Ejecutar despues de 01_esquema.sql.",
           "-- =====================================================================",
           "SET NAMES utf8mb4;", ""]

    out.append("INSERT INTO cb_rol (id_rol, nombre) VALUES")
    out.append(",\n".join(f"  ({i}, {q(r)})" for i, r in enumerate(ROLES, 1)) + ";\n")

    out.append("INSERT INTO cb_usuario (id_usuario, nombre, correo, contrasena, activo, id_rol) VALUES")
    filas = []
    for i, u in enumerate(USUARIOS, 1):
        h = bcrypt.hashpw(CONTRASENA_PRUEBA.encode(), bcrypt.gensalt(10, prefix=b"2a")).decode()
        filas.append(f"  ({i}, {q(u[0])}, {q(u[1])}, {q(h)}, {u[3]}, {ROLES.index(u[2]) + 1})")
    out.append(",\n".join(filas) + ";\n")

    out.append("INSERT INTO cb_perfil (id_usuario, documento, telefono, fecha_nacimiento) VALUES")
    out.append(",\n".join(f"  ({i}, {q(u[4])}, {q(u[5])}, {q(u[6])})" for i, u in enumerate(USUARIOS, 1)) + ";\n")

    out.append("INSERT INTO cb_clasificacion (id_clasificacion, nombre, edad_minima) VALUES")
    out.append(",\n".join(f"  ({i}, {q(c)}, {e})" for i, (c, e) in enumerate(CLASIFICACIONES, 1)) + ";\n")
    clas = {c: i for i, (c, _) in enumerate(CLASIFICACIONES, 1)}

    out.append("INSERT INTO cb_genero (id_genero, nombre) VALUES")
    out.append(",\n".join(f"  ({i}, {q(g)})" for i, g in enumerate(GENEROS, 1)) + ";\n")

    out.append("INSERT INTO cb_pelicula (id_pelicula, titulo, anio_estreno, sinopsis, duracion_min, id_clasificacion, estado) VALUES")
    out.append(",\n".join(f"  ({i}, {q(p[0])}, {p[1]}, {q(p[2])}, {p[3]}, {clas[p[4]]}, {q(p[5])})"
                          for i, p in enumerate(PELICULAS, 1)) + ";\n")
    out.append("INSERT INTO cb_pelicula_genero (id_pelicula, id_genero) VALUES")
    out.append(",\n".join(f"  ({i}, {GENEROS.index(g) + 1})" for i, p in enumerate(PELICULAS, 1) for g in p[6]) + ";\n")

    out.append("INSERT INTO cb_tipo_sala (id_tipo_sala, nombre, recargo) VALUES")
    out.append(",\n".join(f"  ({i}, {q(t)}, {r})" for i, (t, r) in enumerate(TIPOS_SALA, 1)) + ";\n")
    tipos = {t: i for i, (t, _) in enumerate(TIPOS_SALA, 1)}

    out.append("INSERT INTO cb_sala (id_sala, nombre, id_tipo_sala, filas, columnas, filas_preferenciales) VALUES")
    out.append(",\n".join(f"  ({i}, {q(s[0])}, {tipos[s[1]]}, {s[2]}, {s[3]}, {s[4]})" for i, s in enumerate(SALAS, 1)) + ";\n")

    sillas = []
    for i, (_, _, filas_, cols, pref) in enumerate(SALAS, 1):
        for f in range(filas_):
            letra = chr(ord("A") + f)
            tipo = "PREFERENCIAL" if f >= filas_ - pref else "GENERAL"
            for n in range(1, cols + 1):
                sillas.append(f"  ({i}, {q(letra)}, {n}, {q(tipo)})")
    out.append(f"-- {len(sillas)} sillas")
    out.append("INSERT INTO cb_silla (id_sala, fila, numero, tipo) VALUES")
    out.append(",\n".join(sillas) + ";\n")

    # Pósters generados por generar_posters.py (imágenes propias, sin derechos de terceros)
    carpeta_posters = os.path.join(os.path.dirname(os.path.abspath(__file__)), "posters")
    out.append("-- Pósters de las películas (JPEG en hexadecimal)")
    for i in range(1, len(PELICULAS) + 1):
        ruta_poster = os.path.join(carpeta_posters, f"{i:02d}.jpg")
        if os.path.exists(ruta_poster):
            with open(ruta_poster, "rb") as f:
                out.append(f"UPDATE cb_pelicula SET poster = 0x{f.read().hex()}, poster_tipo = 'image/jpeg' WHERE id_pelicula = {i};")
    out.append("")

    sprint2, pagadas = datos_sprint2()
    out += sprint2
    out += datos_sprint3(pagadas)

    # Historial de auditoría del Sprint 1, para que el panel del Administrador muestre actividad real
    correos = {u[1]: i for i, u in enumerate(USUARIOS, 1)}
    eventos = [("2026-11-13 08:05:00", "admin@cinebox.test", "LOGIN", "usuario", None, None)]
    for j, s in enumerate(SALAS, 1):
        eventos.append((f"2026-11-13 08:{10 + j:02d}:00", "admin@cinebox.test", "CREAR_SALA", "sala", j,
                        f"{s[0]}: {s[2]} x {s[3]} = {s[2] * s[3]} sillas"))
    for j, u in enumerate(USUARIOS[1:6], 2):
        eventos.append((f"2026-11-13 09:{j:02d}:00", "admin@cinebox.test", "CREAR_USUARIO", "usuario", j,
                        f"{u[1]} con rol {u[2]}"))
    eventos.append(("2026-11-17 10:00:00", "cartelera@cinebox.test", "LOGIN", "usuario", 2, None))
    for j, p in enumerate(PELICULAS, 1):
        eventos.append((f"2026-11-17 10:{5 + j:02d}:00", "cartelera@cinebox.test", "CREAR_PELICULA", "pelicula", j, p[0]))
    eventos.append(("2026-11-17 10:30:00", "cartelera@cinebox.test", "DESACTIVAR_PELICULA", "pelicula", 8, PELICULAS[7][0]))
    for j, u in enumerate(USUARIOS[6:], 7):
        eventos.append((f"2026-11-17 1{j - 3}:15:00", u[1], "REGISTRO_CLIENTE", "usuario", j, None))
    eventos += [
        ("2026-11-18 09:00:00", "admin@cinebox.test", "DESACTIVAR_USUARIO", "usuario", 10, "cliente4@cinebox.test"),
        ("2026-11-18 11:20:00", "taquilla1@cinebox.test", "LOGIN", "usuario", 3, None),
        ("2026-11-18 14:40:00", "cliente2@cinebox.test", "LOGIN_FALLIDO", "usuario", 8, "Intento 1 de 5"),
        ("2026-11-18 14:41:00", "cliente2@cinebox.test", "LOGIN", "usuario", 8, None),
        ("2026-11-18 15:05:00", "cliente1@cinebox.test", "ACCESO_DENEGADO", None, None, "GET /admin/usuarios"),
        ("2026-11-18 16:00:00", "gerencia@cinebox.test", "LOGIN", "usuario", 6, None),
    ]

    def valor(v):
        return "NULL" if v is None else (str(v) if isinstance(v, int) else q(v))

    out.append("INSERT INTO cb_auditoria (fecha, id_usuario, correo_usuario, accion, entidad, id_entidad, detalle) VALUES")
    out.append(",\n".join(f"  ({q(e[0])}, {correos.get(e[1], 'NULL')}, {q(e[1])}, {q(e[2])}, {valor(e[3])}, {valor(e[4])}, {valor(e[5])})"
                          for e in eventos) + ";")

    ruta = os.path.join(os.path.dirname(os.path.abspath(__file__)), "02_datos_prueba.sql")
    with open(ruta, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(out) + "\n")
    print("Generado", ruta, "-", len(USUARIOS), "usuarios,", len(sillas), "sillas")


if __name__ == "__main__":
    main()
