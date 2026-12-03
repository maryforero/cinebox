# -*- coding: utf-8 -*-
"""Libera conexiones viejas de CineBox en Clever Cloud antes de arrancar la app.

El plan DEV de Clever Cloud admite muy pocas conexiones simultáneas. Si la app se
cerró a la fuerza, sus conexiones quedan abiertas en el servidor y la app nueva no
consigue conexión (error 500 tras 10 segundos). Este script muestra las conexiones
del usuario y cierra las que llevan más de 30 segundos inactivas (estado Sleep).

Lo llama conectar_clever.ps1; lee la conexión de las variables MYSQL_ADDON_*.
"""
import os
import sys

import pymysql


def main():
    try:
        con = pymysql.connect(host=os.environ["MYSQL_ADDON_HOST"], port=int(os.environ["MYSQL_ADDON_PORT"]),
                              user=os.environ["MYSQL_ADDON_USER"], password=os.environ["MYSQL_ADDON_PASSWORD"],
                              database=os.environ["MYSQL_ADDON_DB"], connect_timeout=15)
    except pymysql.MySQLError as e:
        print(f"No se pudo conectar a Clever Cloud: {e}")
        return 1
    with con.cursor() as cur:
        cur.execute("SELECT CONNECTION_ID()")
        propia = cur.fetchone()[0]
        cur.execute("SHOW VARIABLES LIKE 'max_user_connections'")
        fila = cur.fetchone()
        cur.execute("SHOW PROCESSLIST")
        procesos = cur.fetchall()
        print(f"Conexiones abiertas en Clever Cloud: {len(procesos)}"
              + (f" (límite por usuario: {fila[1]})" if fila and fila[1] != "0" else ""))
        cerradas = 0
        for p in procesos:
            pid, comando, segundos = p[0], p[4], p[5] or 0
            if pid != propia and comando == "Sleep" and segundos > 30:
                try:
                    cur.execute(f"KILL {int(pid)}")
                    cerradas += 1
                except pymysql.MySQLError:
                    pass
        print(f"Conexiones viejas liberadas: {cerradas}")
    con.close()
    return 0


if __name__ == "__main__":
    sys.exit(main())
