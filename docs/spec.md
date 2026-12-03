# Especificación v1.0 — CineBox (Fases 1 a 3 · Puerta 1)

**Product Goal:** «Que ninguna silla de CineBox se venda dos veces: toda función queda programada sin cruces, toda boleta se vende o reserva sobre una silla libre, se valida una sola vez al entrar y cada operación queda registrada para el reporte del gerente.»

**Estado:** aprobada para el Sprint 1 (HU-01 a HU-06). Las historias HU-07 a HU-18 están en el plan de trabajo y se refinan antes de su sprint.

## Actores (roles del sistema)

Administrador, Programador de cartelera, Taquillero, Encargado de confitería, Gerente y Cliente. Los roles viven en la tabla `rol`.

---

## HU-01. Iniciar y cerrar sesión

**Historia:** Como usuario de cualquier rol, quiero iniciar sesión con mi correo y contraseña y cerrarla, para usar solo las funciones de mi rol.

**Reglas:** RN-01 contraseña comparada con hash BCrypt · RN-02 tras 5 intentos fallidos seguidos la cuenta se bloquea 15 minutos · RN-03 un usuario inactivo no entra · RN-04 la sesión vence a los 30 minutos sin actividad.

**Requisitos EARS**
- REQ-01.1 Cuando el usuario envíe credenciales válidas, el sistema deberá abrir la sesión y redirigir al panel de su rol.
- REQ-01.2 Si las credenciales son inválidas, entonces el sistema deberá mostrar «Correo o contraseña incorrectos» sin indicar cuál dato falló.
- REQ-01.3 Si el usuario acumula 5 intentos fallidos, entonces el sistema deberá bloquear la cuenta 15 minutos.
- REQ-01.4 Cuando el usuario pulse «Salir», el sistema deberá invalidar la sesión y volver a /login.

**Criterios de aceptación**
- Dado un Taquillero activo, cuando ingresa taquilla1@cinebox.test con su contraseña, entonces ve /panel/taquilla. (CP-01)
- Dado un usuario con 4 intentos fallidos, cuando falla el quinto, entonces ve «Cuenta bloqueada por 15 minutos». (CP-02)
- Dado un usuario inactivo, cuando ingresa datos correctos, entonces ve «La cuenta está desactivada». (CP-03)

**Implementación:** `SecurityConfig`, `UsuarioService.loadUserByUsername`, `registrarIntentoFallido`, `registrarIngreso` · vista `login.html`.

## HU-02. Registrarse como Cliente

**Historia:** Como visitante, quiero crear mi cuenta, para reservar boletas en línea.

**Datos:** nombre 3–80 letras · documento 6–12 dígitos, único · correo único · teléfono 10 dígitos que empieza por 3 · fecha de nacimiento, edad mínima 14 · contraseña 8–64 con mayúscula, minúscula y número, y su confirmación · aceptación de la Ley 1581.

**Reglas:** RN-05 el registro público siempre crea el rol Cliente · RN-06 usuario y perfil en la misma transacción.

**Requisitos EARS**
- REQ-02.1 Cuando el visitante envíe el formulario válido, el sistema deberá crear el usuario Cliente y su perfil y mostrar «Cuenta creada, ya puedes iniciar sesión».
- REQ-02.2 Si el correo o el documento ya existen, entonces el sistema deberá mostrar el error junto al campo y conservar los demás datos.
- REQ-02.3 El sistema deberá guardar la contraseña solo como hash BCrypt.

**Criterios:** registro válido → puede entrar con rol Cliente (CP-04) · correo repetido → «Este correo ya está registrado» (CP-05).

**Implementación:** `RegistroForm`, `UsuarioService.registrarCliente`, `registro.html`.

## HU-03. Gestionar usuarios y roles

**Historia:** Como Administrador, quiero crear usuarios del personal, asignarles un rol y desactivarlos, para controlar quién trabaja en el sistema.

**Reglas:** RN-07 no se borra, se desactiva · RN-08 el Administrador no puede desactivarse a sí mismo · RN-09 siempre queda al menos un Administrador activo.

**Requisitos EARS**
- REQ-03.1 Cuando el Administrador cree un usuario, el sistema deberá guardarlo con el rol elegido y registrarlo en auditoría.
- REQ-03.2 Si el Administrador intenta desactivar su propia cuenta o al último Administrador activo, entonces el sistema deberá rechazarlo con un mensaje.
- REQ-03.3 El sistema deberá listar los usuarios con filtro por rol y estado, de 10 en 10.

**Criterios:** el Taquillero creado entra a su panel (CP-06) · el Administrador no puede desactivarse (CP-07).

**Implementación:** `UsuarioAdminController`, `UsuarioService.crearUsuario` y `cambiarEstado`, `admin/usuarios.html`.

## HU-04. Menú según el rol

**Historia:** Como usuario de cualquier rol, quiero ver en el menú solo las opciones de mi rol.

**Regla:** RN-10 la seguridad no depende de ocultar el menú: cada ruta valida el rol en el servidor.

**Requisitos EARS**
- REQ-04.1 El sistema deberá mostrar en la barra de navegación solo las opciones permitidas por la matriz de permisos.
- REQ-04.2 Si un usuario abre una ruta no permitida, entonces el sistema deberá responder con la página 403 y registrar el intento.

**Criterios:** el Gerente no ve «Usuarios» ni «Películas» (CP-08) · un Cliente que abre /admin/usuarios ve la página 403 (CP-09).

**Implementación:** `fragmentos/base.html` (`sec:authorize`) y `requestMatchers` en `SecurityConfig`.

## HU-05. Registrar películas

**Historia:** Como Programador de cartelera, quiero registrar películas con sus géneros, para programarlas en funciones.

**Datos:** título 2–120 · año de estreno · sinopsis ≤ 1000 · duración 60–240 min · clasificación (tabla `clasificacion`) · al menos un género · póster JPG o PNG ≤ 2 MB (opcional).

**Reglas:** RN-11 no se repite título + año · RN-12 una película con funciones futuras no se puede desactivar.

**Requisitos EARS**
- REQ-05.1 Cuando el Programador guarde una película válida, el sistema deberá registrarla ACTIVA con sus géneros.
- REQ-05.2 Si el póster supera 2 MB o no es JPG o PNG, entonces el sistema deberá rechazarlo con «El póster debe ser JPG o PNG de máximo 2 MB».
- REQ-05.3 Si se intenta desactivar una película con funciones futuras, entonces el sistema deberá impedirlo.

**Criterios:** película con dos géneros aparece en el listado con ambos (CP-10) · duración de 30 → error del campo (CP-11).

**Implementación:** `PeliculaService`, `PeliculaController`, relación `@ManyToMany` en `Pelicula`.

## HU-06. Registrar salas y su mapa de sillas

**Historia:** Como Administrador, quiero registrar una sala con su número de filas y columnas, para que el sistema genere su mapa de sillas.

**Datos:** nombre único · tipo (tabla `tipo_sala`) · filas 3–15 · columnas 4–20 · filas preferenciales 0–5.

**Reglas:** RN-13 filas con letras desde A y sillas desde 1 · RN-14 las últimas N filas son PREFERENCIAL · RN-15 una sala con funciones futuras no cambia de tamaño.

**Requisitos EARS**
- REQ-06.1 Cuando el Administrador guarde una sala, el sistema deberá crear filas × columnas sillas en la misma transacción.
- REQ-06.2 El sistema deberá mostrar una vista previa del mapa antes de guardar.
- REQ-06.3 Si la sala tiene funciones, entonces el sistema deberá bloquear el cambio de filas y columnas.

**Criterios:** sala de 8 × 10 con 2 preferenciales → 80 sillas, 20 preferenciales (CP-12).

**Implementación:** `SalaService.generarSillas`, relación `@OneToMany` con `@JoinColumn(name = "id_sala")`, `sala-form.html` + `vista-previa-sala.js`.
