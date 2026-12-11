-- Módulo nuevo: Gestión de mantenimiento de instalaciones.
-- Selecciona primero la base correcta (por ejemplo, USE sistema_hotelero_test;).
-- Script aditivo e idempotente: no borra tablas ni modifica las existentes.

INSERT INTO roles (nombre_rol)
SELECT 'MANTENIMIENTO'
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE UPPER(nombre_rol)='MANTENIMIENTO');

CREATE TABLE IF NOT EXISTS mantenimiento_activos (
    id_activo INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(120) NOT NULL,
    categoria ENUM('AREA','EQUIPO') NOT NULL,
    zona ENUM('INTERIOR','EXTERIOR') NOT NULL,
    ubicacion VARCHAR(180) NOT NULL,
    descripcion TEXT NULL,
    activo TINYINT(1) NOT NULL DEFAULT 1,
    fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id_activo),
    KEY idx_mant_activo_ubicacion (zona, ubicacion),
    KEY idx_mant_activo_activo (activo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS mantenimiento_personal (
    id_personal INT NOT NULL AUTO_INCREMENT,
    nombre_completo VARCHAR(150) NOT NULL,
    especialidad VARCHAR(60) NOT NULL,
    telefono VARCHAR(40) NULL,
    correo VARCHAR(150) NULL,
    id_usuario INT NULL,
    activo TINYINT(1) NOT NULL DEFAULT 1,
    fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id_personal),
    UNIQUE KEY uq_mant_personal_usuario (id_usuario),
    KEY idx_mant_personal_especialidad (especialidad, activo),
    CONSTRAINT fk_mant_personal_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuarios (id_usuario) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS mantenimiento_ordenes (
    id_orden INT NOT NULL AUTO_INCREMENT,
    id_activo INT NOT NULL,
    tipo_trabajo VARCHAR(70) NOT NULL,
    tipo_plan ENUM('CORRECTIVO','PREVENTIVO') NOT NULL DEFAULT 'CORRECTIVO',
    especialidad VARCHAR(60) NOT NULL,
    prioridad ENUM('BAJA','MEDIA','ALTA','CRITICA') NOT NULL DEFAULT 'MEDIA',
    nivel_riesgo ENUM('BAJO','MEDIO','ALTO','CRITICO') NOT NULL DEFAULT 'BAJO',
    es_critica TINYINT(1) NOT NULL DEFAULT 0,
    descripcion TEXT NOT NULL,
    metodo_trabajo TEXT NOT NULL,
    fecha_programada DATE NULL,
    frecuencia ENUM('NO_APLICA','DIARIA','SEMANAL','MENSUAL','TRIMESTRAL','SEMESTRAL','ANUAL') NOT NULL DEFAULT 'NO_APLICA',
    fecha_siguiente DATE NULL,
    costo_estimado DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    costo_real DECIMAL(12,2) NULL,
    materiales TEXT NULL,
    trabajo_realizado TEXT NULL,
    id_responsable INT NULL,
    estado ENUM('REPORTADA','PROGRAMADA','ASIGNADA','EN_PROCESO','EN_ESPERA','CERRADA','CANCELADA') NOT NULL DEFAULT 'REPORTADA',
    id_usuario_registro INT NOT NULL,
    fecha_inicio DATETIME NULL,
    fecha_cierre DATETIME NULL,
    fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_actualizacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id_orden),
    KEY idx_mant_orden_estado_fecha (estado, fecha_programada),
    KEY idx_mant_orden_responsable (id_responsable, estado),
    KEY idx_mant_orden_activo (id_activo, estado),
    CONSTRAINT fk_mant_orden_activo FOREIGN KEY (id_activo)
        REFERENCES mantenimiento_activos (id_activo) ON UPDATE CASCADE,
    CONSTRAINT fk_mant_orden_responsable FOREIGN KEY (id_responsable)
        REFERENCES mantenimiento_personal (id_personal) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_mant_orden_registro FOREIGN KEY (id_usuario_registro)
        REFERENCES usuarios (id_usuario) ON UPDATE CASCADE,
    CONSTRAINT chk_mant_costo_estimado CHECK (costo_estimado >= 0),
    CONSTRAINT chk_mant_costo_real CHECK (costo_real IS NULL OR costo_real >= 0),
    CONSTRAINT chk_mant_preventivo_fecha CHECK (tipo_plan <> 'PREVENTIVO' OR fecha_programada IS NOT NULL),
    CONSTRAINT chk_mant_correctivo_frecuencia CHECK (tipo_plan <> 'CORRECTIVO' OR frecuencia = 'NO_APLICA')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS mantenimiento_seguimiento (
    id_seguimiento INT NOT NULL AUTO_INCREMENT,
    id_orden INT NOT NULL,
    id_usuario INT NOT NULL,
    estado VARCHAR(24) NOT NULL,
    nota TEXT NOT NULL,
    fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id_seguimiento),
    KEY idx_mant_seguimiento_orden_fecha (id_orden, fecha_registro),
    CONSTRAINT fk_mant_seguimiento_orden FOREIGN KEY (id_orden)
        REFERENCES mantenimiento_ordenes (id_orden) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_mant_seguimiento_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuarios (id_usuario) ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS mantenimiento_mediciones (
    id_medicion INT NOT NULL AUTO_INCREMENT,
    id_orden INT NOT NULL,
    id_usuario INT NOT NULL,
    parametro VARCHAR(70) NOT NULL,
    valor DECIMAL(14,4) NOT NULL,
    unidad VARCHAR(30) NOT NULL,
    observacion VARCHAR(500) NULL,
    fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id_medicion),
    KEY idx_mant_medicion_orden_fecha (id_orden, fecha_registro),
    CONSTRAINT fk_mant_medicion_orden FOREIGN KEY (id_orden)
        REFERENCES mantenimiento_ordenes (id_orden) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_mant_medicion_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuarios (id_usuario) ON UPDATE CASCADE,
    CONSTRAINT chk_mant_medicion_valor CHECK (valor >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Inventario inicial de referencia; si tu hotel tiene otras áreas, regístralas desde la vista.
INSERT INTO mantenimiento_activos (nombre,categoria,zona,ubicacion,descripcion,activo)
SELECT seed.nombre,seed.categoria,seed.zona,seed.ubicacion,seed.descripcion,1
FROM (
    SELECT 'Piscina principal' nombre,'AREA' categoria,'EXTERIOR' zona,'Área exterior · piscina principal' ubicacion,'Piscina y cuarto de bombas.' descripcion
    UNION ALL SELECT 'Jardines y zonas verdes','AREA','EXTERIOR','Perímetro exterior','Jardinería, riego y senderos.'
    UNION ALL SELECT 'Estacionamiento','AREA','EXTERIOR','Frente y laterales del hotel','Pavimento, señalización e iluminación.'
    UNION ALL SELECT 'Fachada principal','AREA','EXTERIOR','Acceso principal','Pintura, ventanas y acabados exteriores.'
    UNION ALL SELECT 'Techo y canaletas','AREA','EXTERIOR','Edificio principal','Cubierta, canaletas y drenaje pluvial.'
    UNION ALL SELECT 'Lobby y recepción','AREA','INTERIOR','Planta baja · lobby','Pisos, ventanas, mobiliario e iluminación.'
    UNION ALL SELECT 'Lavandería','AREA','INTERIOR','Área de servicio','Limpieza y condiciones del área.'
    UNION ALL SELECT 'Ascensor principal','EQUIPO','INTERIOR','Vestíbulo principal','Equipo de elevación e inspecciones.'
    UNION ALL SELECT 'Generador eléctrico','EQUIPO','EXTERIOR','Cuarto técnico exterior','Generación eléctrica de respaldo.'
    UNION ALL SELECT 'Bomba de piscina','EQUIPO','EXTERIOR','Cuarto de bombas · piscina','Bombeo y circulación del agua.'
    UNION ALL SELECT 'Aire acondicionado del lobby','EQUIPO','INTERIOR','Planta baja · lobby','Equipo de climatización.'
    UNION ALL SELECT 'Sistema de drenaje','EQUIPO','EXTERIOR','Perímetro del hotel','Drenajes pluviales y canalizaciones.'
) seed
WHERE NOT EXISTS (
    SELECT 1 FROM mantenimiento_activos a
    WHERE a.nombre=seed.nombre AND a.ubicacion=seed.ubicacion
);
