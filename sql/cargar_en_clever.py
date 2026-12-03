# -*- coding: utf-8 -*-
"""Carga 01_esquema.sql y 02_datos_prueba.sql en la base MySQL de Clever Cloud.

Lo llama conectar_clever.ps1. Lee la conexión de las variables de entorno
MYSQL_ADDON_* (la contraseña nunca va en un archivo). Se usa Python porque el
cliente mysql de XAMPP no soporta caching_sha2_password de MySQL 8.4.

Requiere: pip install pymysql cryptography
"""
import os
import sys

import pymysql

TABLAS_CINEBOX = {"cb_rol", "cb_usuario", "cb_perfil", "cb_auditoria", "cb_clasificacion", "cb_genero", "cb_pelicula",
                  "cb_pelicula_genero", "cb_tipo_sala", "cb_sala", "cb_silla", "cb_funcion", "cb_reserva", "cb_boleta",
                  "cb_producto", "cb_combo", "cb_combo_producto", "cb_venta_confiteria", "cb_detalle_venta"}
CARPETA = os.path.dirname(os.path.abspath(__file__))


def sentencias(ruta):
    """Divide el script en sentencias (los scripts de CineBox no tienen ';' dentro de textos)."""
    with open(ruta, encoding="utf-8") as f:
        lineas = [l for l in f if not l.strip().startswith("--")]
    return [s.strip() for s in "".join(lineas).split(";") if s.strip()]


def main():
    try:
        con = pymysql.connect(host=os.environ["MYSQL_ADDON_HOST"], port=int(os.environ["MYSQL_ADDON_PORT"]),
                              user=os.environ["MYSQL_ADDON_USER"], password=os.environ["MYSQL_ADDON_PASSWORD"],
                              database=os.environ["MYSQL_ADDON_DB"], charset="utf8mb4", autocommit=True)
    except pymysql.MySQLError as e:
        print(f"No se pudo conectar a Clever Cloud: {e}")
        return 1
    print("Conexión correcta con Clever Cloud.")
    with con.cursor() as cur:
        # Los datos del Sprint 2 usan CURDATE()/NOW(): se calculan con la hora de Colombia, no la del servidor (UTC)
        cur.execute("SET time_zone = '-05:00'")
        cur.execute("SELECT VERSION()")
        print("Versión del servidor:", cur.fetchone()[0])
        cur.execute("SHOW TABLES")
        existentes = [r[0] for r in cur.fetchall()]
        otras = [t for t in existentes if t not in TABLAS_CINEBOX]
        if otras:
            print("Tablas de otros proyectos (NO se tocan):", ", ".join(otras))
        choques = [t for t in existentes if t in TABLAS_CINEBOX]
        if choques:
            # Solo tablas con prefijo cb_: son las de CineBox y se recargan con datos limpios
            print(f"Ya existen {len(choques)} tablas de CineBox (cb_...). Se borrarán y se cargarán de nuevo con los datos de prueba.")
            if input("Escribe SI para recargar CineBox (cualquier otra cosa cancela): ").strip().upper() != "SI":
                print("Cancelado. No se modificó nada.")
                return 1
        for archivo in ("01_esquema.sql", "02_datos_prueba.sql"):
            print(f"Ejecutando {archivo}...")
            for s in sentencias(os.path.join(CARPETA, archivo)):
                cur.execute(s)
        cur.execute("SELECT COUNT(*) FROM cb_usuario")
        usuarios = cur.fetchone()[0]
        cur.execute("SELECT COUNT(*) FROM cb_silla")
        sillas = cur.fetchone()[0]
        cur.execute("SELECT COUNT(*) FROM cb_pelicula")
        peliculas = cur.fetchone()[0]
    con.close()
    print(f"Base de datos lista: {usuarios} usuarios, {peliculas} películas, {sillas} sillas.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
