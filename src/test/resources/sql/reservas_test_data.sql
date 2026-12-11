-- Semillas para una BD de pruebas importada con el esquema real del sistema.
-- Ejecutar manualmente solo en una BD cuyo nombre termine en _test/_pruebas,
-- comience por test_/pruebas_ o sea hotelsys_qa_reserva_codex_20261204.
-- Requiere que existan los catálogos Sencilla, Doble, Familiar, Disponible y ADMINISTRADOR.

INSERT INTO clientes (
    nombre, apellido, documento_identidad, nacionalidad, telefono,
    correo_electronico, direccion, fecha_registro, activo
)
SELECT 'QA Reservas', 'Cliente 1', 'QA-RES-0001', 'Panameña', '6000-0001',
       'qa.reservas.1@example.test', 'Dirección de prueba', NOW(), 1
WHERE LOWER(DATABASE()) REGEXP '^([a-z0-9_]+_(test|pruebas)|test_[a-z0-9_]+|pruebas_[a-z0-9_]+|hotelsys_qa_reserva_codex_20261204)$'
  AND NOT EXISTS (SELECT 1 FROM clientes WHERE documento_identidad='QA-RES-0001');

INSERT INTO clientes (
    nombre, apellido, documento_identidad, nacionalidad, telefono,
    correo_electronico, direccion, fecha_registro, activo
)
SELECT 'QA Reservas', 'Cliente 2', 'QA-RES-0002', 'Panameña', '6000-0002',
       'qa.reservas.2@example.test', 'Dirección de prueba', NOW(), 1
WHERE LOWER(DATABASE()) REGEXP '^([a-z0-9_]+_(test|pruebas)|test_[a-z0-9_]+|pruebas_[a-z0-9_]+|hotelsys_qa_reserva_codex_20261204)$'
  AND NOT EXISTS (SELECT 1 FROM clientes WHERE documento_identidad='QA-RES-0002');

UPDATE clientes
SET activo=1
WHERE documento_identidad IN ('QA-RES-0001','QA-RES-0002')
  AND LOWER(DATABASE()) REGEXP '^([a-z0-9_]+_(test|pruebas)|test_[a-z0-9_]+|pruebas_[a-z0-9_]+|hotelsys_qa_reserva_codex_20261204)$';

INSERT INTO habitaciones (
    numero_habitacion, id_tipo_habitacion, capacidad, precio_noche, id_estado_habitacion, descripcion
)
SELECT 'QA-SEN-01', t.id_tipo_habitacion, 1, 50.00, e.id_estado_habitacion, 'Habitación de pruebas'
FROM tipos_habitacion t JOIN estados_habitacion e ON e.nombre_estado='Disponible'
WHERE t.nombre_tipo='Individual'
  AND LOWER(DATABASE()) REGEXP '^([a-z0-9_]+_(test|pruebas)|test_[a-z0-9_]+|pruebas_[a-z0-9_]+|hotelsys_qa_reserva_codex_20261204)$'
  AND NOT EXISTS (SELECT 1 FROM habitaciones WHERE numero_habitacion='QA-SEN-01');

INSERT INTO habitaciones (
    numero_habitacion, id_tipo_habitacion, capacidad, precio_noche, id_estado_habitacion, descripcion
)
SELECT 'QA-DOB-01', t.id_tipo_habitacion, 2, 80.00, e.id_estado_habitacion, 'Habitación de pruebas'
FROM tipos_habitacion t JOIN estados_habitacion e ON e.nombre_estado='Disponible'
WHERE t.nombre_tipo='Doble'
  AND LOWER(DATABASE()) REGEXP '^([a-z0-9_]+_(test|pruebas)|test_[a-z0-9_]+|pruebas_[a-z0-9_]+|hotelsys_qa_reserva_codex_20261204)$'
  AND NOT EXISTS (SELECT 1 FROM habitaciones WHERE numero_habitacion='QA-DOB-01');

INSERT INTO habitaciones (
    numero_habitacion, id_tipo_habitacion, capacidad, precio_noche, id_estado_habitacion, descripcion
)
SELECT 'QA-FAM-01', t.id_tipo_habitacion, 6, 120.00, e.id_estado_habitacion, 'Habitación de pruebas'
FROM tipos_habitacion t JOIN estados_habitacion e ON e.nombre_estado='Disponible'
WHERE t.nombre_tipo='Familiar'
  AND LOWER(DATABASE()) REGEXP '^([a-z0-9_]+_(test|pruebas)|test_[a-z0-9_]+|pruebas_[a-z0-9_]+|hotelsys_qa_reserva_codex_20261204)$'
  AND NOT EXISTS (SELECT 1 FROM habitaciones WHERE numero_habitacion='QA-FAM-01');

UPDATE habitaciones h
JOIN tipos_habitacion t ON t.id_tipo_habitacion=h.id_tipo_habitacion
JOIN estados_habitacion e ON e.nombre_estado='Disponible'
SET h.id_estado_habitacion=e.id_estado_habitacion,
    h.capacidad=1,
    h.precio_noche=50.00
WHERE h.numero_habitacion='QA-SEN-01' AND t.nombre_tipo='Individual'
  AND LOWER(DATABASE()) REGEXP '^([a-z0-9_]+_(test|pruebas)|test_[a-z0-9_]+|pruebas_[a-z0-9_]+|hotelsys_qa_reserva_codex_20261204)$';

UPDATE habitaciones h
JOIN tipos_habitacion t ON t.id_tipo_habitacion=h.id_tipo_habitacion
JOIN estados_habitacion e ON e.nombre_estado='Disponible'
SET h.id_estado_habitacion=e.id_estado_habitacion,
    h.capacidad=2,
    h.precio_noche=80.00
WHERE h.numero_habitacion='QA-DOB-01' AND t.nombre_tipo='Doble'
  AND LOWER(DATABASE()) REGEXP '^([a-z0-9_]+_(test|pruebas)|test_[a-z0-9_]+|pruebas_[a-z0-9_]+|hotelsys_qa_reserva_codex_20261204)$';

UPDATE habitaciones h
JOIN tipos_habitacion t ON t.id_tipo_habitacion=h.id_tipo_habitacion
JOIN estados_habitacion e ON e.nombre_estado='Disponible'
SET h.id_estado_habitacion=e.id_estado_habitacion,
    h.capacidad=6,
    h.precio_noche=120.00
WHERE h.numero_habitacion='QA-FAM-01' AND t.nombre_tipo='Familiar'
  AND LOWER(DATABASE()) REGEXP '^([a-z0-9_]+_(test|pruebas)|test_[a-z0-9_]+|pruebas_[a-z0-9_]+|hotelsys_qa_reserva_codex_20261204)$';

INSERT INTO usuarios (
    nombre_usuario, contrasena_hash, primer_nombre, primer_apellido,
    correo_electronico, id_rol, activo
)
SELECT 'qa_reservas', 'hash_no_usado_en_pruebas', 'QA', 'Reservas',
       'qa.usuario@example.test', r.id_rol, 1
FROM roles r
WHERE UPPER(r.nombre_rol)='ADMINISTRADOR'
  AND LOWER(DATABASE()) REGEXP '^([a-z0-9_]+_(test|pruebas)|test_[a-z0-9_]+|pruebas_[a-z0-9_]+|hotelsys_qa_reserva_codex_20261204)$'
  AND NOT EXISTS (SELECT 1 FROM usuarios WHERE nombre_usuario='qa_reservas');
