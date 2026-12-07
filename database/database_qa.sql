-- Esquema compatible con las entidades JPA y MySQL.
-- DELETE de la API: usuarios.estado = 'inactivo'; vehiculos.activo = 0.
CREATE DATABASE IF NOT EXISTS miparqueo_qa
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE miparqueo_qa;

CREATE TABLE IF NOT EXISTS usuarios (
    id_usuario INT NOT NULL AUTO_INCREMENT,
    nombres VARCHAR(255) NOT NULL,
    apellidos VARCHAR(255) NOT NULL,
    correo VARCHAR(255) NOT NULL,
    telefono VARCHAR(15) NOT NULL,
    contrasena_hash VARCHAR(255) NOT NULL,
    fecha_registro DATETIME DEFAULT CURRENT_TIMESTAMP,
    estado VARCHAR(255) NOT NULL DEFAULT 'activo',
    PRIMARY KEY (id_usuario),
    UNIQUE KEY uk_usuarios_correo (correo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS parqueaderos (
    id_parqueadero INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(255) NOT NULL,
    direccion VARCHAR(255) NOT NULL,
    ciudad VARCHAR(255) NOT NULL,
    latitud DECIMAL(10,7) NOT NULL,
    longitud DECIMAL(10,7) NOT NULL,
    total_espacios INT NOT NULL,
    estado VARCHAR(255) NOT NULL DEFAULT 'activo',
    PRIMARY KEY (id_parqueadero)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS espacios (
    id_espacio INT NOT NULL AUTO_INCREMENT,
    id_parqueadero INT NOT NULL,
    codigo_espacio VARCHAR(255) NOT NULL,
    tipo_espacio VARCHAR(255) NOT NULL DEFAULT 'general',
    zona VARCHAR(255),
    estado VARCHAR(255) NOT NULL,
    nivel VARCHAR(255),
    PRIMARY KEY (id_espacio),
    UNIQUE KEY uk_espacios_codigo (id_parqueadero, codigo_espacio),
    CONSTRAINT fk_espacios_parqueadero
        FOREIGN KEY (id_parqueadero) REFERENCES parqueaderos (id_parqueadero)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS vehiculos (
    id_vehiculo INT NOT NULL AUTO_INCREMENT,
    id_usuario INT NOT NULL,
    placa VARCHAR(10) NOT NULL,
    tipo_vehiculo VARCHAR(255) NOT NULL,
    marca VARCHAR(255) NOT NULL DEFAULT 'No especificada',
    modelo VARCHAR(255) NOT NULL DEFAULT 'No especificado',
    color VARCHAR(255) NOT NULL DEFAULT 'No especificado',
    codigo_qr VARCHAR(255),
    activo TINYINT(1) NOT NULL DEFAULT 1,
    PRIMARY KEY (id_vehiculo),
    UNIQUE KEY uk_vehiculos_placa (placa),
    UNIQUE KEY uk_vehiculos_codigo_qr (codigo_qr),
    CONSTRAINT fk_vehiculos_usuario
        FOREIGN KEY (id_usuario) REFERENCES usuarios (id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS reservas (
    id_reserva INT NOT NULL AUTO_INCREMENT,
    id_usuario INT NOT NULL,
    id_vehiculo INT NOT NULL,
    id_espacio INT NOT NULL,
    codigo_reserva VARCHAR(40) NOT NULL,
    fecha_reserva DATETIME DEFAULT CURRENT_TIMESTAMP,
    hora_inicio DATETIME NOT NULL,
    hora_fin_estimada DATETIME NOT NULL,
    estado VARCHAR(255) NOT NULL DEFAULT 'activa',
    PRIMARY KEY (id_reserva),
    UNIQUE KEY uk_reservas_codigo (codigo_reserva),
    CONSTRAINT fk_reservas_usuario
        FOREIGN KEY (id_usuario) REFERENCES usuarios (id_usuario),
    CONSTRAINT fk_reservas_vehiculo
        FOREIGN KEY (id_vehiculo) REFERENCES vehiculos (id_vehiculo),
    CONSTRAINT fk_reservas_espacio
        FOREIGN KEY (id_espacio) REFERENCES espacios (id_espacio)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ingresos_salidas (
    id_movimiento INT NOT NULL AUTO_INCREMENT,
    id_vehiculo INT NOT NULL,
    id_reserva INT,
    hora_ingreso DATETIME NOT NULL,
    hora_salida DATETIME,
    metodo_acceso VARCHAR(255) NOT NULL,
    observaciones VARCHAR(255),
    PRIMARY KEY (id_movimiento),
    CONSTRAINT fk_ingresos_vehiculo
        FOREIGN KEY (id_vehiculo) REFERENCES vehiculos (id_vehiculo),
    CONSTRAINT fk_ingresos_reserva
        FOREIGN KEY (id_reserva) REFERENCES reservas (id_reserva)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS pagos (
    id_pago INT NOT NULL AUTO_INCREMENT,
    id_reserva INT NOT NULL,
    monto DECIMAL(10,2) NOT NULL,
    metodo_pago VARCHAR(255) NOT NULL,
    estado_pago VARCHAR(255) NOT NULL DEFAULT 'pendiente',
    fecha_pago DATETIME,
    referencia_transaccion VARCHAR(255),
    PRIMARY KEY (id_pago),
    UNIQUE KEY uk_pagos_referencia (referencia_transaccion),
    CONSTRAINT fk_pagos_reserva
        FOREIGN KEY (id_reserva) REFERENCES reservas (id_reserva)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ubicaciones_vehiculo (
    id_ubicacion INT NOT NULL AUTO_INCREMENT,
    id_movimiento INT NOT NULL,
    latitud DECIMAL(10,7) NOT NULL,
    longitud DECIMAL(10,7) NOT NULL,
    nivel VARCHAR(255),
    zona VARCHAR(255),
    fecha_registro DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id_ubicacion),
    CONSTRAINT fk_ubicaciones_movimiento
        FOREIGN KEY (id_movimiento) REFERENCES ingresos_salidas (id_movimiento)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS notificaciones (
    id_notificacion INT NOT NULL AUTO_INCREMENT,
    id_usuario INT NOT NULL,
    titulo VARCHAR(255) NOT NULL,
    mensaje VARCHAR(255) NOT NULL,
    tipo VARCHAR(255) NOT NULL,
    fecha_envio DATETIME DEFAULT CURRENT_TIMESTAMP,
    leida TINYINT(1) NOT NULL DEFAULT 0,
    PRIMARY KEY (id_notificacion),
    CONSTRAINT fk_notificaciones_usuario
        FOREIGN KEY (id_usuario) REFERENCES usuarios (id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS fidelizacion (
    id_fidelizacion INT NOT NULL AUTO_INCREMENT,
    id_usuario INT NOT NULL,
    puntos_acumulados INT NOT NULL DEFAULT 0,
    nivel VARCHAR(255) NOT NULL DEFAULT 'basico',
    ultima_actualizacion DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id_fidelizacion),
    UNIQUE KEY uk_fidelizacion_usuario (id_usuario),
    CONSTRAINT fk_fidelizacion_usuario
        FOREIGN KEY (id_usuario) REFERENCES usuarios (id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Datos iniciales persistentes e idempotentes.
START TRANSACTION;

INSERT IGNORE INTO parqueaderos (
    nombre,
    direccion,
    ciudad,
    latitud,
    longitud,
    total_espacios,
    estado
)
SELECT
    'MiParqueo Central',
    'Dirección por configurar',
    'Bogotá',
    4.7110000,
    -74.0721000,
    24,
    'activo'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1
    FROM parqueaderos
    WHERE estado = 'activo'
);

SET @id_parqueadero = (
    SELECT id_parqueadero
    FROM parqueaderos
    WHERE estado = 'activo'
    ORDER BY id_parqueadero ASC
    LIMIT 1
);

UPDATE parqueaderos
SET total_espacios = 24
WHERE id_parqueadero = @id_parqueadero;

INSERT IGNORE INTO espacios
(
    id_parqueadero,
    codigo_espacio,
    tipo_espacio,
    zona,
    estado,
    nivel
)
VALUES
(@id_parqueadero, 'A-01', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-02', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-03', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-04', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-05', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-06', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-07', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-08', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-09', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-10', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-11', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-12', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-13', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-14', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-15', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-16', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-17', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-18', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-19', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-20', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-21', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-22', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-23', 'general', 'Nivel 1', 'disponible', '1'),
(@id_parqueadero, 'A-24', 'general', 'Nivel 1', 'disponible', '1');

COMMIT;

