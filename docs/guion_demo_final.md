# Guion de la entrega final — jueves 3 de diciembre de 2026

Todos los usuarios usan la contraseña `CineBox2026*`; en `/login` están los botones de acceso rápido.

## Antes de la clase (máximo 30 minutos antes)

1. Cerrar la app que esté corriendo (Ctrl+C en su ventana, o Administrador de tareas → `java.exe` → Finalizar tarea).
2. En PowerShell, desde la carpeta `CineBox`, recargar los datos en Clever Cloud y arrancar:
   `powershell -ExecutionPolicy Bypass -File .\conectar_clever.ps1 -CargarDatos -HostBd ... -Usuario ...` → contraseña → `si`.
3. Esperar `Started CineBoxApplication` y abrir <http://localhost:8080>.

Por qué justo antes: la «función de demostración» de la Sala VIP empieza 20 minutos después de cargar los datos,
y sus boletas solo se validan desde 30 minutos antes hasta 20 minutos después del inicio (RN-36).

## Demostración del Sprint 3

| # | Qué se muestra | Cómo | Qué debe verse | Caso |
|---|---|---|---|---|
| 1 | Validar ingreso | Botón **Taquilla** → Ingreso → código `CINEBOX-DEMO-C4` | Verde «Puede ingresar», sala y silla | CP-24 |
| 2 | Boleta usada | Validar `CINEBOX-DEMO-C4` otra vez, y `CINEBOX-DEMO-USADA` | Rojo «Boleta usada a las…» | CP-25 |
| 3 | Código falso | Validar `ABC123` | Rojo «Boleta no válida» | REQ-13.3 |
| 4 | Inventario | Botón **Confitería** → Inventario | «Agua» con la etiqueta roja «Por agotarse» | RN-39 |
| 5 | Combo inválido | Combos → crear uno más caro que sus productos | Rechazo «debe ser menor que la suma…» | CP-26 |
| 6 | Venta de confitería | Vender → 1 Combo Pareja (+ código `CINEBOX-DEMO-C5` opcional) | Venta registrada; en Inventario bajan crispetas y gaseosas | HU-15 |
| 7 | Sin stock | Vender 6 aguas | «No hay stock suficiente de «Agua»…» y el stock no cambia | CP-27 |
| 8 | Reportes | Botón **Gerencia** → Reportes → Exportar CSV | Tarjetas, gráfico de barras, tabla por película y archivo CSV | CP-28 |
| 9 | API GraphQL | Abrir `/graphiql` y ejecutar `{ cartelera { pelicula { titulo } funciones { hora sala sillasLibres } } }` | JSON con la cartelera de hoy | CP-29 |
| 10 | API sin sesión | En GraphiQL: `mutation { reservarSillas(funcionId: 1, sillas: [1]) { codigo } }` | Error UNAUTHORIZED | CP-30 |
| 11 | App móvil | Menú **App móvil** (o `/movil`) → elegir día y función → sillas → Reservar; botón **API** para ver la consulta | Reserva creada con canal API; aparece en Mis reservas | HU-17 |
| 12 | Auditoría | Botón **Administrador** → Auditoría → filtrar por `taquilla1` | INGRESO e INGRESO_RECHAZADO de la demostración | CP-31 |

Lo de los sprints anteriores sigue funcionando: cartelera por fecha, reservas con mapa y QR, cancelación,
taquilla, películas, salas y usuarios.

## Prueba final con los 10 usuarios

`python pruebas/prueba_final.py http://localhost:8080` ejecuta los tres guiones (49 casos) con los 10 usuarios.
Resultado del 2 de diciembre de 2026 en la base local: **49 de 49 casos pasan**. Crea datos de prueba, así que
después se recargan los datos con `-CargarDatos`.
