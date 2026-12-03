-- =====================================================================
-- CineBox - Esquema de la base de datos (MySQL 8 en Clever Cloud)
-- Ejecutar sobre la base vacia que entrega el complemento MySQL.
-- Hibernate NO crea tablas (ddl-auto=validate): este script es la unica
-- fuente del esquema. Incluye las tablas de los tres sprints.
-- =====================================================================

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS cb_detalle_venta, cb_venta_confiteria, cb_combo_producto, cb_combo, cb_producto,
                     cb_boleta, cb_reserva, cb_funcion, cb_silla, cb_sala, cb_tipo_sala,
                     cb_pelicula_genero, cb_pelicula, cb_genero, cb_clasificacion,
                     cb_auditoria, cb_perfil, cb_usuario, cb_rol;
SET FOREIGN_KEY_CHECKS = 1;

-- ---------------------------------------------------------------------
-- Usuarios y seguridad (Sprint 1)
-- ---------------------------------------------------------------------
CREATE TABLE cb_rol (
    id_rol  INT AUTO_INCREMENT PRIMARY KEY,
    nombre  VARCHAR(30) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE cb_usuario (
    id_usuario        INT AUTO_INCREMENT PRIMARY KEY,
    nombre            VARCHAR(80)  NOT NULL,
    correo            VARCHAR(100) NOT NULL UNIQUE,
    contrasena        VARCHAR(100) NOT NULL,          -- hash BCrypt
    activo            BOOLEAN      NOT NULL DEFAULT TRUE,
    intentos_fallidos INT          NOT NULL DEFAULT 0,
    bloqueado_hasta   DATETIME     NULL,
    fecha_creacion    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_rol            INT          NOT NULL,
    CONSTRAINT fk_usuario_rol FOREIGN KEY (id_rol) REFERENCES cb_rol (id_rol)
) ENGINE=InnoDB;

-- Relacion uno a uno: cada usuario tiene un perfil
CREATE TABLE cb_perfil (
    id_perfil        INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario       INT         NOT NULL UNIQUE,
    documento        VARCHAR(12) NOT NULL UNIQUE,
    telefono         VARCHAR(10) NOT NULL,
    fecha_nacimiento DATE        NOT NULL,
    CONSTRAINT fk_perfil_usuario FOREIGN KEY (id_usuario) REFERENCES cb_usuario (id_usuario)
) ENGINE=InnoDB;

CREATE TABLE cb_auditoria (
    id_auditoria   INT AUTO_INCREMENT PRIMARY KEY,
    fecha          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_usuario     INT          NULL,
    correo_usuario VARCHAR(100) NULL,
    accion         VARCHAR(40)  NOT NULL,
    entidad        VARCHAR(40)  NULL,
    id_entidad     INT          NULL,
    detalle        VARCHAR(500) NULL,
    CONSTRAINT fk_auditoria_usuario FOREIGN KEY (id_usuario) REFERENCES cb_usuario (id_usuario)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Catalogo de peliculas (Sprint 1)
-- ---------------------------------------------------------------------
CREATE TABLE cb_clasificacion (
    id_clasificacion INT AUTO_INCREMENT PRIMARY KEY,
    nombre           VARCHAR(10) NOT NULL UNIQUE,
    edad_minima      INT         NOT NULL
) ENGINE=InnoDB;

CREATE TABLE cb_genero (
    id_genero INT AUTO_INCREMENT PRIMARY KEY,
    nombre    VARCHAR(40) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE cb_pelicula (
    id_pelicula      INT AUTO_INCREMENT PRIMARY KEY,
    titulo           VARCHAR(120)  NOT NULL,
    anio_estreno     INT           NOT NULL,
    sinopsis         VARCHAR(1000) NOT NULL,
    duracion_min     INT           NOT NULL,
    id_clasificacion INT           NOT NULL,
    poster           MEDIUMBLOB    NULL,
    poster_tipo      VARCHAR(20)   NULL,
    estado           VARCHAR(10)   NOT NULL DEFAULT 'ACTIVA',
    CONSTRAINT uq_pelicula_titulo_anio UNIQUE (titulo, anio_estreno),
    CONSTRAINT fk_pelicula_clasificacion FOREIGN KEY (id_clasificacion) REFERENCES cb_clasificacion (id_clasificacion),
    CONSTRAINT ck_pelicula_duracion CHECK (duracion_min BETWEEN 60 AND 240)
) ENGINE=InnoDB;

-- Relacion muchos a muchos: pelicula <-> genero
CREATE TABLE cb_pelicula_genero (
    id_pelicula INT NOT NULL,
    id_genero   INT NOT NULL,
    PRIMARY KEY (id_pelicula, id_genero),
    CONSTRAINT fk_pg_pelicula FOREIGN KEY (id_pelicula) REFERENCES cb_pelicula (id_pelicula),
    CONSTRAINT fk_pg_genero   FOREIGN KEY (id_genero)   REFERENCES cb_genero (id_genero)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Salas y sillas (Sprint 1)
-- ---------------------------------------------------------------------
CREATE TABLE cb_tipo_sala (
    id_tipo_sala INT AUTO_INCREMENT PRIMARY KEY,
    nombre       VARCHAR(20) NOT NULL UNIQUE,
    recargo      INT         NOT NULL DEFAULT 0
) ENGINE=InnoDB;

CREATE TABLE cb_sala (
    id_sala              INT AUTO_INCREMENT PRIMARY KEY,
    nombre               VARCHAR(40) NOT NULL UNIQUE,
    id_tipo_sala         INT         NOT NULL,
    filas                INT         NOT NULL,
    columnas             INT         NOT NULL,
    filas_preferenciales INT         NOT NULL DEFAULT 0,
    activa               BOOLEAN     NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_sala_tipo FOREIGN KEY (id_tipo_sala) REFERENCES cb_tipo_sala (id_tipo_sala),
    CONSTRAINT ck_sala_filas CHECK (filas BETWEEN 3 AND 15),
    CONSTRAINT ck_sala_columnas CHECK (columnas BETWEEN 4 AND 20)
) ENGINE=InnoDB;

-- Relacion uno a muchos: sala -> sillas
CREATE TABLE cb_silla (
    id_silla INT AUTO_INCREMENT PRIMARY KEY,
    id_sala  INT         NOT NULL,
    fila     VARCHAR(2)  NOT NULL,
    numero   INT         NOT NULL,
    tipo     VARCHAR(15) NOT NULL,
    CONSTRAINT uq_silla UNIQUE (id_sala, fila, numero),
    CONSTRAINT fk_silla_sala FOREIGN KEY (id_sala) REFERENCES cb_sala (id_sala)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Funciones, reservas y boletas (Sprint 2)
-- ---------------------------------------------------------------------
CREATE TABLE cb_funcion (
    id_funcion  INT AUTO_INCREMENT PRIMARY KEY,
    id_pelicula INT           NOT NULL,
    id_sala     INT           NOT NULL,
    fecha       DATE          NOT NULL,
    hora_inicio TIME          NOT NULL,
    hora_fin    TIME          NOT NULL,
    formato     VARCHAR(5)    NOT NULL,
    precio_base DECIMAL(10,2) NOT NULL,
    estado      VARCHAR(15)   NOT NULL DEFAULT 'PROGRAMADA',
    CONSTRAINT fk_funcion_pelicula FOREIGN KEY (id_pelicula) REFERENCES cb_pelicula (id_pelicula),
    CONSTRAINT fk_funcion_sala     FOREIGN KEY (id_sala)     REFERENCES cb_sala (id_sala)
) ENGINE=InnoDB;

CREATE TABLE cb_reserva (
    id_reserva     INT AUTO_INCREMENT PRIMARY KEY,
    codigo         VARCHAR(12)   NOT NULL UNIQUE,
    id_usuario     INT           NULL,
    id_funcion     INT           NOT NULL,
    estado         VARCHAR(15)   NOT NULL,
    canal          VARCHAR(10)   NOT NULL,
    total          DECIMAL(10,2) NOT NULL,
    fecha_creacion DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    vence_en       DATETIME      NULL,
    CONSTRAINT fk_reserva_usuario FOREIGN KEY (id_usuario) REFERENCES cb_usuario (id_usuario),
    CONSTRAINT fk_reserva_funcion FOREIGN KEY (id_funcion) REFERENCES cb_funcion (id_funcion)
) ENGINE=InnoDB;

-- "ocupa" vale 1 mientras la boleta esta vigente y NULL cuando se anula:
-- asi la restriccion unica impide vender dos veces la misma silla.
CREATE TABLE cb_boleta (
    id_boleta     INT AUTO_INCREMENT PRIMARY KEY,
    id_reserva    INT           NOT NULL,
    id_funcion    INT           NOT NULL,
    id_silla      INT           NOT NULL,
    codigo        VARCHAR(36)   NOT NULL UNIQUE,
    precio        DECIMAL(10,2) NOT NULL,
    usada         BOOLEAN       NOT NULL DEFAULT FALSE,
    fecha_ingreso DATETIME      NULL,
    ocupa         TINYINT       NULL DEFAULT 1,
    CONSTRAINT uq_boleta_silla UNIQUE (id_funcion, id_silla, ocupa),
    CONSTRAINT fk_boleta_reserva FOREIGN KEY (id_reserva) REFERENCES cb_reserva (id_reserva),
    CONSTRAINT fk_boleta_funcion FOREIGN KEY (id_funcion) REFERENCES cb_funcion (id_funcion),
    CONSTRAINT fk_boleta_silla   FOREIGN KEY (id_silla)   REFERENCES cb_silla (id_silla)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Confiteria (Sprint 3)
-- ---------------------------------------------------------------------
CREATE TABLE cb_producto (
    id_producto  INT AUTO_INCREMENT PRIMARY KEY,
    nombre       VARCHAR(60)   NOT NULL UNIQUE,
    precio       DECIMAL(10,2) NOT NULL,
    stock        INT           NOT NULL DEFAULT 0,
    stock_minimo INT           NOT NULL DEFAULT 5,
    activo       BOOLEAN       NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE cb_combo (
    id_combo INT AUTO_INCREMENT PRIMARY KEY,
    nombre   VARCHAR(60)   NOT NULL UNIQUE,
    precio   DECIMAL(10,2) NOT NULL,
    activo   BOOLEAN       NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE cb_combo_producto (
    id_combo    INT NOT NULL,
    id_producto INT NOT NULL,
    cantidad    INT NOT NULL,
    PRIMARY KEY (id_combo, id_producto),
    CONSTRAINT fk_cp_combo    FOREIGN KEY (id_combo)    REFERENCES cb_combo (id_combo),
    CONSTRAINT fk_cp_producto FOREIGN KEY (id_producto) REFERENCES cb_producto (id_producto)
) ENGINE=InnoDB;

CREATE TABLE cb_venta_confiteria (
    id_venta   INT AUTO_INCREMENT PRIMARY KEY,
    fecha      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_usuario INT           NOT NULL,
    id_boleta  INT           NULL,
    total      DECIMAL(10,2) NOT NULL,
    CONSTRAINT fk_venta_usuario FOREIGN KEY (id_usuario) REFERENCES cb_usuario (id_usuario),
    CONSTRAINT fk_venta_boleta  FOREIGN KEY (id_boleta)  REFERENCES cb_boleta (id_boleta)
) ENGINE=InnoDB;

CREATE TABLE cb_detalle_venta (
    id_detalle      INT AUTO_INCREMENT PRIMARY KEY,
    id_venta        INT           NOT NULL,
    id_producto     INT           NULL,
    id_combo        INT           NULL,
    cantidad        INT           NOT NULL,
    precio_unitario DECIMAL(10,2) NOT NULL,
    CONSTRAINT fk_detalle_venta    FOREIGN KEY (id_venta)    REFERENCES cb_venta_confiteria (id_venta),
    CONSTRAINT fk_detalle_producto FOREIGN KEY (id_producto) REFERENCES cb_producto (id_producto),
    CONSTRAINT fk_detalle_combo    FOREIGN KEY (id_combo)    REFERENCES cb_combo (id_combo)
) ENGINE=InnoDB;
