# CineBox

Sistema web para administrar un cine: cartelera, salas con mapa de sillas, reservas, ingreso con QR, confitería y reportes.
Parcial de Programación Java (UTS, 2026) · Scrum + desarrollo dirigido por especificaciones (SDD).

**Estado:** Sprint 1 terminado (HU-01 a HU-06 + pico técnico de GraphQL). Detalle en [`docs/tasks.md`](docs/tasks.md).

## Estructura

```
CineBox/
├── docs/        constitution.md, spec.md, plan.md, tasks.md, usuarios_prueba.md, guion_demo_sprint1.md
├── sql/         01_esquema.sql, 02_datos_prueba.sql, generar_datos_prueba.py
├── pruebas/     prueba_sprint1.py (casos CP-01 a CP-12 automáticos)
└── src/         código Spring Boot (config, controlador, dto, modelo, repositorio, servicio)
```

## Requisitos

- JDK 17 o superior
- MySQL (Clever Cloud en línea; el MySQL de XAMPP sirve para trabajar sin internet)
- No hace falta instalar Maven: el proyecto trae `mvnw.cmd`

## 1. Base de datos en Clever Cloud

Se usa el complemento MySQL **UTS-SERVER-MYSQL** (MySQL 8.4, plan DEV). Esa base también tiene las tablas de otro
proyecto (trabajos de grado), por eso **todas las tablas de CineBox llevan el prefijo `cb_`** (`cb_usuario`,
`cb_sala`…): los dos proyectos conviven sin tocarse.

Los datos de conexión están en la consola de Clever Cloud → complemento → pestaña **Information**.

## 2. Cargar los datos y arrancar la aplicación (un solo comando)

Desde la carpeta `CineBox`, en PowerShell:

```powershell
powershell -ExecutionPolicy Bypass -File .\conectar_clever.ps1 -CargarDatos -HostBd HOST_DE_CLEVER_CLOUD -Puerto 3306 -NombreBd NOMBRE_DE_LA_BASE -Usuario USUARIO_DE_LA_BASE
```

El script pide la contraseña (oculta; no se guarda en ningún archivo) y:

1. Se conecta a Clever Cloud y muestra las tablas de otros proyectos, que **no toca**.
2. Si ya existen tablas `cb_`, pregunta antes de recargarlas: ahí se escribe `SI` para dejar los datos de prueba limpios.
3. Carga `sql/01_esquema.sql` y `sql/02_datos_prueba.sql` con Python (`sql/cargar_en_clever.py`), porque el
   cliente `mysql` de XAMPP no soporta la autenticación `caching_sha2_password` de MySQL 8.4.
4. Arranca CineBox en <http://localhost:8080> conectada a Clever Cloud.

Sin `-CargarDatos` solo arranca la aplicación, sin tocar los datos.

Requisitos de Python para el paso 3: `pip install pymysql cryptography`.

Si las variables `MYSQL_ADDON_*` no existen (por ejemplo, con `.\mvnw.cmd spring-boot:run` directo), la aplicación
se conecta al MySQL local de XAMPP (base `cinebox`, usuario `root` sin contraseña). Es el plan B sin internet.

Usuarios de prueba: [`docs/usuarios_prueba.md`](docs/usuarios_prueba.md).

## 3. Pruebas

```powershell
.\mvnw.cmd test                          # JUnit: arranca el contexto contra MySQL y prueba la generación de sillas
python pruebas\prueba_sprint1.py         # CP-01 a CP-12 contra la app en marcha (pip install requests)
```

El guion automático deja datos nuevos en la base; antes de una demostración se recargan los dos scripts SQL.

## API GraphQL

- Consola: <http://localhost:8080/graphiql>
- Punto de entrada: `POST /graphql`

```graphql
{ salas { nombre tipo capacidad }  peliculas { titulo clasificacion generos } }
```
