# Tareas del Sprint 1 (Fase 5 · Puerta 3)

Sprint 1: viernes 13 al jueves 19 de noviembre de 2026 · Entrega: primer avance, jueves 19 de noviembre.

| Tarea | Descripción | HU | Responsable | Horas | Estado |
|---|---|---|---|---|---|
| T1.01 | Constitución y especificación v1.0; aprobación del PO (Puerta 1) | Todas | Forero | 4 | Hecho (`docs/`) — falta la aprobación del docente en la Review |
| T1.02 | Planning, tablero de Trello y burndown | — | Forero | 2 | Pendiente de actualizar en Trello |
| T1.03 | Proyecto Spring Boot con estructura por capas | — | Alzate | 2 | Hecho |
| T1.04 | Base MySQL en Clever Cloud y `01_esquema.sql` | — | Alzate | 3 | Hecho · tablas con prefijo `cb_` (ADR-07) cargadas con `conectar_clever.ps1` |
| T1.05 | `02_datos_prueba.sql` con los 10 usuarios y catálogos | — | Forero | 2 | Hecho |
| T1.06 | Inicio de sesión con Spring Security, BCrypt y bloqueo | HU-01 | Alzate | 3 | Hecho · CP-01, CP-02, CP-03 pasan |
| T1.07 | Registro de clientes con perfil | HU-02 | Forero | 2 | Hecho · CP-04, CP-05 pasan |
| T1.08 | Gestión de usuarios y roles | HU-03 | Alzate | 3 | Hecho · CP-06, CP-07 pasan |
| T1.09 | Menú según el rol y página 403 | HU-04 | Forero | 2 | Hecho · CP-08, CP-09 pasan |
| T1.10 | Películas con géneros y póster | HU-05 | Forero | 3 | Hecho · CP-10, CP-11 pasan |
| T1.11 | Salas y generación de sillas | HU-06 | Alzate | 3 | Hecho · CP-12 pasa |
| T1.12 | Pico técnico de GraphQL | HU-17 | Alzate | 2 | Hecho · `/graphql` responde salas y películas |
| T1.13 | Ejecutar CP-01 a CP-12, Review y Retrospective | HU-01 a HU-06 | Forero | 2 | Pruebas ejecutadas; Review el 19 de noviembre |

## Matriz de trazabilidad del Sprint 1

| Requisito | Criterio / caso | Prueba | Resultado (18-nov-2026) |
|---|---|---|---|
| REQ-01.1 | CP-01 | `prueba_sprint1.py` | Pasa |
| REQ-01.3 | CP-02 | `prueba_sprint1.py` | Pasa |
| RN-03 | CP-03 | `prueba_sprint1.py` | Pasa |
| REQ-02.1 | CP-04 | `prueba_sprint1.py` | Pasa |
| REQ-02.2 | CP-05 | `prueba_sprint1.py` | Pasa |
| REQ-03.1 | CP-06 | `prueba_sprint1.py` | Pasa |
| REQ-03.2 | CP-07 | `prueba_sprint1.py` | Pasa |
| REQ-04.1 | CP-08 | `prueba_sprint1.py` | Pasa |
| REQ-04.2 | CP-09 | `prueba_sprint1.py` | Pasa |
| REQ-05.1 | CP-10 | `prueba_sprint1.py` | Pasa |
| REQ-05.x (duración) | CP-11 | `prueba_sprint1.py` | Pasa |
| REQ-06.1, RN-13, RN-14 | CP-12 | `prueba_sprint1.py` y `SalaServiceTest` (JUnit) | Pasa |
| C-02, ADR-02 | Contexto arranca y valida el esquema | `CineBoxApplicationTests` (JUnit) | Pasa |

---

# Tareas del Sprint 2

Sprint 2: viernes 20 al jueves 26 de noviembre de 2026 · Entrega: segundo avance, jueves 26 de noviembre.

| Tarea | Descripción | HU | Estado |
|---|---|---|---|
| T2.02 | Programación de funciones con validación de cruces (incluye funciones que pasan medianoche) | HU-07 | Hecho · CP-13, CP-14 pasan |
| T2.03 | Cartelera por fecha (7 días) con filtro por género y sillas libres | HU-08 | Hecho · CP-15 pasa |
| T2.04 | Mapa de sillas y reserva con bloqueo pesimista (`SELECT … FOR UPDATE`), restricción única y vencimiento cada minuto | HU-09 | Hecho · CP-16, CP-17, CP-18 pasan |
| T2.05 | Pago simulado, boletas con QR (ZXing) y correo opcional | HU-10 | Hecho · CP-19, CP-20 pasan |
| T2.06 | Cancelación hasta 2 horas antes, solo el dueño | HU-11 | Hecho · CP-21, CP-22 pasan |
| T2.07 | Venta en taquilla con cambio y cobro de reservas por código | HU-12 | Hecho · CP-23 pasa |
| T2.08 | Datos de prueba: 36 funciones relativas a la fecha de carga, 38 reservas, 120 boletas, una función agotada y una iniciada | — | Hecho |
| T2.09 | Guion automático `pruebas/prueba_sprint2.py` | HU-07 a HU-12 | 13 de 13 casos pasan (25-nov-2026) |

Notas técnicas: el bloqueo usa una consulta nativa `SELECT … FOR UPDATE` porque `FOR UPDATE OF` (lo que genera Hibernate)
no existe en MariaDB; la conexión fija `time_zone = '-05:00'` porque el MySQL de Clever Cloud está en UTC.
El correo es opcional (RN-28): se activa con las variables `SPRING_MAIL_HOST`, `SPRING_MAIL_USERNAME` y `SPRING_MAIL_PASSWORD`.
