# Guion de la Sprint Review del Sprint 2 — jueves 26 de noviembre de 2026

Segundo avance: funciones, cartelera, reservas con mapa de sillas, pago con boleta QR, cancelación y taquilla.
Todos los usuarios usan la contraseña `CineBox2026*`; en `/login` están los botones de acceso rápido.

## Antes de la clase

1. En PowerShell, desde la carpeta `CineBox`, cargar los datos del Sprint 2 en Clever Cloud y arrancar:
   `powershell -ExecutionPolicy Bypass -File .\conectar_clever.ps1 -CargarDatos -HostBd ... -Usuario ...`
   (escribir `SI` cuando pregunte por las tablas `cb_`). Las funciones se calculan desde el día en que se cargan.
2. Esperar `Started CineBoxApplication` y abrir <http://localhost:8080>.

## Demostración

| # | Qué se muestra | Cómo | Qué debe verse | Caso |
|---|---|---|---|---|
| 1 | Cartelera por fecha | Página de inicio sin sesión; cambiar de día y filtrar por género | Películas con sus funciones, hora, sala y sillas libres | HU-08 |
| 2 | Función agotada | Día de mañana | La Sala VIP de las 6:00 p. m. dice «Agotada» | CP-15 |
| 3 | Programar función sin cruces | Botón **Cartelera** → Funciones → Programar: Sala 1, mañana, 2:00 p. m. | Rechazo «La sala ya tiene una función entre…»; luego 12:00 m. se acepta | CP-13, CP-14 |
| 4 | Reservar en el mapa | Botón **Cliente** → Cartelera → una función → elegir 2 o 3 sillas | Total en vivo; al reservar, contador de 10 minutos | CP-16 |
| 5 | Pagar y boleta QR | Pagar ahora (tarjeta de prueba) | Boletas con un código QR por silla, listas para imprimir | CP-19 |
| 6 | Mis reservas | Menú **Mis reservas** | Reservas pagadas, canceladas y vencidas; botón Cancelar | HU-11 |
| 7 | Cancelar | Cancelar una reserva de otro día | Mensaje y las sillas vuelven a verse libres en el mapa | CP-21 |
| 8 | Película +18 | Botón **Salir** → entrar como cliente3@cinebox.test (16 años) → reservar «La Casa del Río Oro» | «Esta película es para mayores de 18 años» | CP-18 |
| 9 | Venta en taquilla | Botón **Taquilla** → Vender → una función → 2 sillas, efectivo, recibido 50.000 | Venta registrada con el cambio y boletas impresas | CP-23 |
| 10 | Cobrar reserva por código | Taquilla → Cobrar reserva → código de una reserva pendiente | Se cobra y salen las boletas | HU-12 |
| 11 | Auditoría | Botón **Administrador** → Mi panel | CREAR_FUNCION, CREAR_RESERVA, PAGO_RESERVA, VENTA_TAQUILLA… | C-08 |

## Pruebas automáticas

- `python pruebas/prueba_sprint2.py http://localhost:8080` → CP-13 a CP-23 (13 casos). CP-20 usa la base local.
- `python pruebas/prueba_sprint1.py http://localhost:8080` → CP-01 a CP-12 (14 casos).
- Ambos guiones crean datos nuevos: antes de presentar se recargan los datos con `-CargarDatos`.
