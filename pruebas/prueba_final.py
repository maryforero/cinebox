# -*- coding: utf-8 -*-
"""Prueba final del proyecto (sección 3.7 del plan): ejecuta el guion completo de los tres sprints.

Participan los 10 usuarios de prueba: admin, cartelera, taquilla1, taquilla2, confiteria, gerencia,
cliente1, cliente2, cliente3 (16 años) y cliente4 (inactivo), además de visitantes sin sesión.
El orden importa: el Sprint 1 bloquea a cliente2 a propósito (CP-02), así que va de último.

Uso:  python pruebas/prueba_final.py [http://localhost:8080]
"""
import os
import re
import subprocess
import sys

BASE = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080"
CARPETA = os.path.dirname(os.path.abspath(__file__))
total_pasan = total_casos = 0
for nombre in ("prueba_sprint3.py", "prueba_sprint2.py", "prueba_sprint1.py"):
    print(f"\n===== {nombre} =====")
    salida = subprocess.run([sys.executable, os.path.join(CARPETA, nombre), BASE], capture_output=True, text=True,
                            encoding="utf-8", env=dict(os.environ, PYTHONIOENCODING="utf-8"))
    print(salida.stdout.strip() or salida.stderr.strip())
    m = re.search(r"(\d+) de (\d+) casos pasan", salida.stdout)
    if m:
        total_pasan += int(m.group(1))
        total_casos += int(m.group(2))
print(f"\n===== RESULTADO FINAL: {total_pasan} de {total_casos} casos pasan =====")
sys.exit(0 if total_casos and total_pasan == total_casos else 1)
