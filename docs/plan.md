# Plan técnico — CineBox (Fase 4 · Puerta 2)

## Tecnologías (versiones reales del proyecto)

| Capa | Tecnología |
|---|---|
| Lenguaje | Java 17 (JDK Temurin instalado en los equipos del equipo) |
| Framework | Spring Boot 4.1.2 (versión estable que ofrece hoy start.spring.io) |
| Web | Spring MVC + Thymeleaf |
| Interfaz | Bootstrap 5.3.3 y Bootstrap Icons desde CDN |
| Seguridad | Spring Security con BCrypt |
| Persistencia | Spring Data JPA + Hibernate, `ddl-auto=validate` |
| Base de datos | MySQL 8 en Clever Cloud (sin H2) |
| API | Spring for GraphQL (`/graphql`, consola `/graphiql`) |
| Pruebas | JUnit 5 + Spring Boot Test; guion automático `pruebas/prueba_sprint1.py` |

## Decisiones de arquitectura (ADR)

- **ADR-01. Monolito por capas.** Equipo de dos personas y tres semanas: microservicios no aportan valor.
- **ADR-02. Esquema por script SQL.** Hibernate solo valida (`validate`); el esquema se crea con `sql/01_esquema.sql` y los datos con `sql/02_datos_prueba.sql`. Así se cumple C-03.
- **ADR-03. Credenciales por variables de entorno.** `MYSQL_ADDON_HOST`, `MYSQL_ADDON_PORT`, `MYSQL_ADDON_DB`, `MYSQL_ADDON_USER`, `MYSQL_ADDON_PASSWORD` (las crea Clever Cloud). Si no existen, la aplicación usa el MySQL local de XAMPP.
- **ADR-04. Pool de 3 conexiones.** El plan gratuito de Clever Cloud admite pocas conexiones simultáneas.
- **ADR-05. API con GraphQL y no REST.** Un solo punto de entrada; los controladores GraphQL reutilizan los servicios de la web.
- **ADR-07. Prefijo `cb_` en las tablas.** La base MySQL de Clever Cloud (plan DEV, una sola base) ya tiene las tablas de otro proyecto, entre ellas `usuario` y `rol`. Todas las tablas de CineBox llevan el prefijo `cb_` para convivir sin borrar nada ajeno.
- **ADR-08. Carga de datos con Python.** El cliente `mysql` de XAMPP (MariaDB 10.4) no soporta `caching_sha2_password` de MySQL 8.4; los scripts se cargan con PyMySQL (`sql/cargar_en_clever.py`) desde `conectar_clever.ps1`.
- **ADR-06. Versión de Spring Boot.** El plan de trabajo decía Spring Boot 3.5 y Java 21; se usa Spring Boot 4.1.2 con Java 17 porque es la versión estable disponible y el JDK instalado. No cambia ninguna historia.

## Paquetes

```
co.edu.uts.cinebox
├── config        SecurityConfig (login, roles, 403, auditoría de accesos)
├── controlador   InicioController, UsuarioAdminController, PeliculaController,
│                 SalaController, CarteleraGraphqlController
├── dto           RegistroForm, UsuarioForm, PeliculaForm, SalaForm (Bean Validation)
├── modelo        Rol, Usuario, Perfil, Auditoria, Clasificacion, Genero,
│                 Pelicula, TipoSala, Sala, Silla
├── repositorio   un JpaRepository por entidad
└── servicio      UsuarioService, PeliculaService, SalaService, AuditoriaService
```

## Relaciones JPA usadas en el Sprint 1

| Relación | Dónde |
|---|---|
| `@OneToOne` | `Usuario` ↔ `Perfil` (el perfil tiene la FK `id_usuario`) |
| `@ManyToOne` | `Usuario` → `Rol`, `Pelicula` → `Clasificacion`, `Sala` → `TipoSala` |
| `@OneToMany` | `Sala` → `Silla` con `@JoinColumn(name = "id_sala")` (sin tabla intermedia) |
| `@ManyToMany` | `Pelicula` ↔ `Genero` con la tabla `pelicula_genero` |

## Esquema GraphQL del Sprint 1 (pico técnico)

```graphql
type Query { peliculas: [Pelicula!]!  salas: [Sala!]! }
```

Ejemplo para GraphiQL (`http://localhost:8080/graphiql`):

```graphql
{ salas { nombre tipo capacidad }  peliculas { titulo clasificacion generos } }
```
