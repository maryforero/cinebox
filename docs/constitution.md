# Constitución del proyecto CineBox (Fase 0 · Puerta 0)

Reglas que no se negocian. Se entregan a la IA al inicio de cada sesión de trabajo.

| Código | Regla |
|---|---|
| C-01 | La especificación aprobada (`spec.md`) es la fuente de verdad: si algo no está especificado, la IA no lo programa; pregunta. |
| C-02 | La base de datos es MySQL en Clever Cloud. Está prohibido agregar H2, HSQLDB o cualquier base embebida, incluso para pruebas. |
| C-03 | Ninguna clase Java contiene datos de negocio: nada de listas estáticas, usuarios de ejemplo, precios, roles o catálogos en el código, ni `CommandLineRunner` que inserte datos. Los datos se cargan con scripts SQL (`sql/`). |
| C-04 | Ninguna credencial va en el código ni en el repositorio: la conexión usa las variables de entorno `MYSQL_ADDON_*`. |
| C-05 | La API se construye con Spring for GraphQL. No se crean clases `@RestController` ni rutas `/api/...` de estilo REST. |
| C-06 | Arquitectura por capas: controlador (`@Controller`), servicio (`@Service`), repositorio (`JpaRepository`) y entidad (`@Entity`). La lógica de negocio solo va en los servicios. |
| C-07 | Las contraseñas se guardan con BCrypt; las vistas usan Thymeleaf y Bootstrap 5.3 y deben verse bien en celular. |
| C-08 | Toda operación que crea, modifica, anula o valida algo escribe un registro en la tabla `auditoria`. |
| C-09 | Cada historia se cierra solo si sus criterios Given/When/Then tienen una prueba que pasa. |

## Cómo se cumple en el código del Sprint 1

- C-02: `pom.xml` no tiene H2; `application.properties` apunta a MySQL.
- C-03: los 10 usuarios, roles, géneros, clasificaciones, películas y salas están en `sql/02_datos_prueba.sql`. Las clases de `modelo/` solo tienen atributos y relaciones.
- C-04: `application.properties` usa `${MYSQL_ADDON_HOST}`, `${MYSQL_ADDON_USER}`, etc.
- C-05: `CarteleraGraphqlController` usa `@QueryMapping`; no existe ningún `@RestController`.
- C-08: `AuditoriaService` se llama desde todos los servicios y desde la configuración de seguridad.
