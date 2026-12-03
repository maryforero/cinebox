# Guion de la Sprint Review del Sprint 1 — jueves 19 de noviembre de 2026

Duración: 30 minutos. Contraseña de todos los usuarios: ver `usuarios_prueba.md`.

## Antes de la clase (la noche anterior o temprano)

1. Recargar la base y arrancar la aplicación con un solo comando (README, paso 2): `conectar_clever.ps1 -CargarDatos`, pegar la contraseña y escribir `SI` cuando pregunte por las tablas `cb_`. Así se empieza con datos limpios: 10 usuarios, 8 películas con póster, 3 salas con 200 sillas y el historial de auditoría.
2. Esperar `Started CineBoxApplication` y abrir <http://localhost:8080>.
3. Tener abiertas estas pestañas: la aplicación, la consola de Clever Cloud (complemento MySQL) y el tablero de Trello.
4. Plan B sin internet: arrancar sin variables de entorno (usa el MySQL de XAMPP con los mismos scripts).

## Demostración, en este orden

| # | Qué se muestra | Cómo | Qué debe verse | Caso |
|---|---|---|---|---|
| 1 | Especificación v1.0 | Abrir `docs/constitution.md`, `spec.md`, `plan.md`, `tasks.md` | Constitución, HU-01 a HU-06 con EARS y Given/When/Then, plan y tareas | T1.01 |
| 2 | Base de datos en Clever Cloud, sin H2 | PHPMyAdmin de Clever Cloud → tabla `cb_usuario`; mostrar `pom.xml` sin H2 y `application.properties` con `MYSQL_ADDON_*` | 19 tablas `cb_` (junto a las del otro proyecto), 10 usuarios con contraseña en hash | T1.04, T1.05 |
| 3 | Un menú distinto por rol | Entrar con admin@, cartelera@, taquilla1@, gerencia@ y cliente1@ (salir entre uno y otro) | Cada uno llega a su panel (`/panel/admin`, `/panel/taquilla`…) con opciones distintas | CP-01, CP-08 |
| 4 | Ruta prohibida | Con cliente1@ escribir `localhost:8080/admin/usuarios` | Página 403 «Acceso denegado» | CP-09 |
| 5 | Cuenta inactiva | Entrar con cliente4@ | «La cuenta está desactivada» | CP-03 |
| 6 | Bloqueo | Con cliente2@ poner 5 veces una contraseña errada | «Cuenta bloqueada por 15 minutos» | CP-02 |
| 7 | Registro de cliente | Botón **Registrarme**, llenar el formulario; probar primero con cliente1@cinebox.test | Error «Este correo ya está registrado»; luego, con otro correo, «Cuenta creada» | CP-04, CP-05 |
| 8 | Gestión de usuarios | admin@ → Usuarios → Nuevo usuario con rol Taquillero; luego intentar **Desactivar** a Laura Méndez (el propio admin) | Usuario creado; «No puedes desactivar tu propia cuenta». Mostrar que Sebastián aparece «Bloqueado» | CP-06, CP-07 |
| 9 | Películas | cartelera@ → Películas → Nueva película con 2 géneros y un póster; probar duración 30 | Aparece en la lista y en la página de inicio; error de duración | CP-10, CP-11 |
| 10 | Salas y mapa | admin@ → Salas → Nueva sala: escribir 8 filas, 10 columnas, 2 preferenciales y mirar la vista previa; guardar | Mapa con 80 sillas, las 2 últimas filas en morado | CP-12 |
| 11 | Auditoría | admin@ → Mi panel | Últimos movimientos: LOGIN, ACCESO_DENEGADO, CUENTA_BLOQUEADA, CREAR_USUARIO, CREAR_PELICULA, CREAR_SALA | C-08 |
| 12 | API GraphQL (pico técnico) | Abrir `/graphiql` y ejecutar la consulta del README | JSON con salas y películas, sin @RestController | T1.12 |
| 13 | Pruebas | Mostrar la salida de `mvnw test` y de `prueba_sprint1.py` | 4 pruebas JUnit y 14 casos en verde | T1.13 |
| 14 | Tablero | Trello y burndown | Tareas del Sprint 1 en «Hecho» | T1.02 |

## Sprint Retrospective (20 minutos, después de la Review)

Dinámica «Comenzar, Dejar, Continuar». Anotar el resultado en `acta_sprint1.md`.
