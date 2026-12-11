-- phpMyAdmin SQL Dump
-- version 5.2.3
-- https://www.phpmyadmin.net/
--
-- Servidor: 127.0.0.1
-- Tiempo de generación: 11-12-2026 a las 18:15:12
-- Versión del servidor: 10.11.16-MariaDB
-- Versión de PHP: 8.5.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Base de datos: `sistema_hotelero`
--

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `auditoria`
--

CREATE TABLE `auditoria` (
  `id_auditoria` bigint(20) NOT NULL,
  `id_usuario` int(11) DEFAULT NULL,
  `accion` varchar(100) NOT NULL,
  `tabla_afectada` varchar(100) DEFAULT NULL,
  `id_registro_afectado` bigint(20) DEFAULT NULL,
  `detalle` text DEFAULT NULL,
  `fecha_hora` datetime NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `auditoria`
--

INSERT INTO `auditoria` (`id_auditoria`, `id_usuario`, `accion`, `tabla_afectada`, `id_registro_afectado`, `detalle`, `fecha_hora`) VALUES
(1, 9, 'REGISTRO_CLIENTE', 'usuarios', 9, 'Registro público de cliente: JOJO', '2026-12-02 18:30:59'),
(2, 7, 'LIMPIEZA_ESTADO', 'habitaciones', 2, 'Habitación 103 -> 1 - Disponible', '2026-12-02 20:02:20'),
(3, 7, 'LIMPIEZA_ESTADO', 'habitaciones', 4, 'Habitación 105 -> 1 - Disponible', '2026-12-02 20:02:23'),
(4, 10, 'REGISTRO_CLIENTE', 'usuarios', 10, 'Registro público de cliente: APEDRA', '2026-12-04 18:36:26');

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `clientes`
--

CREATE TABLE `clientes` (
  `id_cliente` int(11) NOT NULL,
  `nombre` varchar(100) NOT NULL,
  `apellido` varchar(100) NOT NULL,
  `documento_identidad` varchar(50) NOT NULL,
  `nacionalidad` varchar(80) DEFAULT NULL,
  `telefono` varchar(30) DEFAULT NULL,
  `correo_electronico` varchar(150) DEFAULT NULL,
  `id_usuario` int(11) DEFAULT NULL,
  `direccion` varchar(255) DEFAULT NULL,
  `fecha_registro` datetime NOT NULL DEFAULT current_timestamp(),
  `activo` tinyint(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `clientes`
--

INSERT INTO `clientes` (`id_cliente`, `nombre`, `apellido`, `documento_identidad`, `nacionalidad`, `telefono`, `correo_electronico`, `id_usuario`, `direccion`, `fecha_registro`, `activo`) VALUES
(1, 'Ana', 'Pérez', 'DEMO-CLI-001', 'Panameña', '6000-0001', 'ana.perez@example.test', NULL, 'Ciudad de Panamá', '2026-11-25 15:09:49', 0),
(2, 'Luis', 'Gómez', 'DEMO-CLI-002', 'Panameño', '6000-0002', 'luis.gomez@example.test', NULL, 'San Miguelito', '2026-11-25 15:09:49', 1),
(3, 'Carla', 'Díaz', 'DEMO-CLI-003', 'Costarricense', '6000-0003', 'carla.diaz@example.test', NULL, 'David, Chiriquí', '2026-11-25 15:09:49', 0),
(4, 'Jimena', 'Villa', '8-338-989', 'Panameña', '6000-2345', 'jimena.villa@example.test', NULL, NULL, '2026-12-01 15:25:34', 0),
(5, 'Jose', 'Matos Aguirre', '8-223-990', 'Peruano', '6000-2355', 'matos@example.test', NULL, NULL, '2026-12-01 15:35:07', 0),
(6, 'pedro', 'pascal', '83-3125-5121', 'Español', '6666-3321', 'pedropascal@gmail.com', NULL, 'Madrid', '2026-12-01 15:50:04', 0),
(7, 'JOSE', 'JOSE', '9-1312-1234', NULL, NULL, 'JOSEJOSE@GMAIL.COM', NULL, NULL, '2026-12-02 18:30:59', 1),
(8, 'PEDRO', 'APEDRA', '8-8888-8888', 'Panameña', '6666-6666', 'APEDRA@GMAIL.COM', NULL, 'Barrio Balboa', '2026-12-04 18:34:28', 1);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `cuentas_banco`
--

CREATE TABLE `cuentas_banco` (
  `id_cuenta` int(11) NOT NULL,
  `banco` varchar(100) NOT NULL,
  `tipo_cuenta` varchar(50) NOT NULL,
  `numero_cuenta` varchar(80) NOT NULL,
  `activa` tinyint(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `cuentas_banco`
--

INSERT INTO `cuentas_banco` (`id_cuenta`, `banco`, `tipo_cuenta`, `numero_cuenta`, `activa`) VALUES
(1, 'Banco de Demostración', 'Ahorros', '000-000-000-DEMO', 0),
(2, 'Caja de Ahooro', 'Ahorros', '18000061523', 1);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `detalle_reserva`
--

CREATE TABLE `detalle_reserva` (
  `id_detalle_reserva` int(11) NOT NULL,
  `id_reserva` int(11) NOT NULL,
  `id_habitacion` int(11) NOT NULL,
  `tarifa_noche` decimal(10,2) NOT NULL,
  `cantidad_noches` int(11) NOT NULL,
  `subtotal_habitacion` decimal(10,2) NOT NULL
) ;

--
-- Volcado de datos para la tabla `detalle_reserva`
--

INSERT INTO `detalle_reserva` (`id_detalle_reserva`, `id_reserva`, `id_habitacion`, `tarifa_noche`, `cantidad_noches`, `subtotal_habitacion`) VALUES
(1, 1, 1, 45.00, 2, 90.00),
(2, 2, 2, 70.00, 2, 140.00),
(3, 3, 1, 45.00, 1, 45.00),
(4, 4, 2, 70.00, 29, 2030.00),
(5, 5, 2, 70.00, 1, 70.00),
(6, 6, 1, 35.00, 1, 35.00),
(7, 7, 4, 250.00, 1, 250.00),
(9, 9, 1, 35.00, 1, 35.00),
(10, 10, 2, 70.00, 1, 70.00),
(11, 11, 4, 250.00, 1, 250.00),
(12, 12, 2, 70.00, 1, 70.00),
(13, 13, 4, 250.00, 1, 250.00),
(14, 14, 1, 35.00, 1, 35.00),
(15, 15, 1, 35.00, 1, 35.00),
(16, 16, 2, 70.00, 1, 70.00),
(17, 17, 3, 110.00, 1, 110.00),
(18, 18, 4, 250.00, 1, 250.00),
(19, 19, 1, 35.00, 1, 35.00),
(20, 20, 1, 35.00, 1, 35.00),
(21, 21, 4, 250.00, 1, 250.00),
(22, 22, 2, 70.00, 1, 70.00),
(23, 23, 2, 70.00, 1, 70.00),
(24, 24, 2, 70.00, 2, 140.00),
(25, 25, 2, 70.00, 2, 140.00),
(36, 36, 5, 35.00, 6, 210.00),
(37, 37, 4, 250.00, 1, 250.00),
(38, 38, 2, 70.00, 1, 70.00),
(39, 39, 6, 80.00, 1, 80.00),
(40, 40, 2, 70.00, 3, 210.00),
(41, 41, 3, 110.00, 3, 330.00),
(42, 42, 2, 70.00, 3, 210.00);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `detalle_servicios`
--

CREATE TABLE `detalle_servicios` (
  `id_detalle_servicio` int(11) NOT NULL,
  `id_reserva` int(11) NOT NULL,
  `id_servicio` int(11) NOT NULL,
  `cantidad` int(11) NOT NULL,
  `precio_unitario` decimal(10,2) NOT NULL,
  `subtotal` decimal(10,2) NOT NULL,
  `fecha_registro` datetime NOT NULL DEFAULT current_timestamp()
) ;

--
-- Volcado de datos para la tabla `detalle_servicios`
--

INSERT INTO `detalle_servicios` (`id_detalle_servicio`, `id_reserva`, `id_servicio`, `cantidad`, `precio_unitario`, `subtotal`, `fecha_registro`) VALUES
(1, 2, 1, 2, 8.00, 16.00, '2026-11-25 15:11:21'),
(3, 3, 1, 7, 8.00, 56.00, '2026-12-01 15:30:33'),
(4, 1, 3, 1, 45.00, 45.00, '2026-12-01 15:31:16'),
(6, 4, 3, 1, 70.00, 70.00, '2026-12-02 10:05:46'),
(7, 5, 3, 1, 70.00, 70.00, '2026-12-02 18:05:47'),
(9, 6, 3, 1, 1.00, 1.00, '2026-12-02 18:09:55'),
(10, 6, 6, 1, 20.00, 20.00, '2026-12-02 18:10:21'),
(11, 7, 6, 1, 20.00, 20.00, '2026-12-02 18:12:59'),
(12, 7, 3, 1, 25.00, 25.00, '2026-12-02 18:13:23'),
(15, 9, 3, 1, 25.00, 25.00, '2026-12-02 18:34:17'),
(16, 11, 6, 1, 20.00, 20.00, '2026-12-02 19:31:58'),
(17, 11, 6, 1, 20.00, 20.00, '2026-12-02 19:32:00'),
(18, 11, 6, 1, 20.00, 20.00, '2026-12-02 19:32:01'),
(19, 11, 3, 1, 250.00, 250.00, '2026-12-02 19:48:18'),
(20, 10, 3, 1, 70.00, 70.00, '2026-12-02 19:54:56');

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `estados_habitacion`
--

CREATE TABLE `estados_habitacion` (
  `id_estado_habitacion` int(11) NOT NULL,
  `nombre_estado` varchar(50) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `estados_habitacion`
--

INSERT INTO `estados_habitacion` (`id_estado_habitacion`, `nombre_estado`) VALUES
(1, 'Disponible'),
(4, 'En mantenimiento'),
(3, 'Ocupada'),
(5, 'Por limpiar'),
(2, 'Reservada');

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `estados_reserva`
--

CREATE TABLE `estados_reserva` (
  `id_estado_reserva` int(11) NOT NULL,
  `nombre_estado` varchar(50) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `estados_reserva`
--

INSERT INTO `estados_reserva` (`id_estado_reserva`, `nombre_estado`) VALUES
(5, 'Cancelada'),
(2, 'Confirmada'),
(3, 'En curso'),
(4, 'Finalizada'),
(1, 'Pendiente');

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `habitaciones`
--

CREATE TABLE `habitaciones` (
  `id_habitacion` int(11) NOT NULL,
  `numero_habitacion` varchar(20) NOT NULL,
  `id_tipo_habitacion` int(11) NOT NULL,
  `capacidad` int(11) NOT NULL,
  `precio_noche` decimal(10,2) NOT NULL,
  `id_estado_habitacion` int(11) NOT NULL,
  `descripcion` varchar(255) DEFAULT NULL
) ;

--
-- Volcado de datos para la tabla `habitaciones`
--

INSERT INTO `habitaciones` (`id_habitacion`, `numero_habitacion`, `id_tipo_habitacion`, `capacidad`, `precio_noche`, `id_estado_habitacion`, `descripcion`) VALUES
(1, '110', 1, 1, 35.00, 1, 'Habitación individual de demostración si'),
(2, '103', 2, 2, 70.00, 2, 'Habitación doble de demostración'),
(3, '201', 3, 6, 110.00, 2, 'Habitación familiar temporalmente en mantenimiento'),
(4, '105', 3, 6, 250.00, 2, 'Habitacion familiar de demostracion.'),
(5, '101', 1, 1, 35.00, 3, 'habitacion de una cama un baño una tele con valcon'),
(6, '122', 2, 2, 80.00, 2, 'HABITACION PARA DOS PERSONAS');

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `mantenimiento_activos`
--

CREATE TABLE `mantenimiento_activos` (
  `id_activo` int(11) NOT NULL,
  `nombre` varchar(120) NOT NULL,
  `categoria` enum('AREA','EQUIPO') NOT NULL,
  `zona` enum('INTERIOR','EXTERIOR') NOT NULL,
  `ubicacion` varchar(180) NOT NULL,
  `descripcion` text DEFAULT NULL,
  `activo` tinyint(1) NOT NULL DEFAULT 1,
  `fecha_registro` datetime NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `mantenimiento_activos`
--

INSERT INTO `mantenimiento_activos` (`id_activo`, `nombre`, `categoria`, `zona`, `ubicacion`, `descripcion`, `activo`, `fecha_registro`) VALUES
(1, 'Piscina principal', 'AREA', 'EXTERIOR', 'Área exterior · piscina principal', 'Piscina y cuarto de bombas.', 1, '2026-12-09 14:15:10'),
(2, 'Jardines y zonas verdes', 'AREA', 'EXTERIOR', 'Perímetro exterior', 'Jardinería, riego y senderos.', 1, '2026-12-09 14:15:10'),
(3, 'Estacionamiento', 'AREA', 'EXTERIOR', 'Frente y laterales del hotel', 'Pavimento, señalización e iluminación.', 1, '2026-12-09 14:15:10'),
(4, 'Fachada principal', 'AREA', 'EXTERIOR', 'Acceso principal', 'Pintura, ventanas y acabados exteriores.', 1, '2026-12-09 14:15:10'),
(5, 'Techo y canaletas', 'AREA', 'EXTERIOR', 'Edificio principal', 'Cubierta, canaletas y drenaje pluvial.', 1, '2026-12-09 14:15:10'),
(6, 'Lobby y recepción', 'AREA', 'INTERIOR', 'Planta baja · lobby', 'Pisos, ventanas, mobiliario e iluminación.', 1, '2026-12-09 14:15:10'),
(7, 'Lavandería', 'AREA', 'INTERIOR', 'Área de servicio', 'Limpieza y condiciones del área.', 1, '2026-12-09 14:15:10'),
(8, 'Ascensor principal', 'EQUIPO', 'INTERIOR', 'Vestíbulo principal', 'Equipo de elevación e inspecciones.', 1, '2026-12-09 14:15:10'),
(9, 'Generador eléctrico', 'EQUIPO', 'EXTERIOR', 'Cuarto técnico exterior', 'Generación eléctrica de respaldo.', 1, '2026-12-09 14:15:10'),
(10, 'Bomba de piscina', 'EQUIPO', 'EXTERIOR', 'Cuarto de bombas · piscina', 'Bombeo y circulación del agua.', 1, '2026-12-09 14:15:10'),
(11, 'Aire acondicionado del lobby', 'EQUIPO', 'INTERIOR', 'Planta baja · lobby', 'Equipo de climatización.', 1, '2026-12-09 14:15:10'),
(12, 'Sistema de drenaje', 'EQUIPO', 'EXTERIOR', 'Perímetro del hotel', 'Drenajes pluviales y canalizaciones.', 1, '2026-12-09 14:15:10'),
(36, 'NNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNN', 'AREA', 'INTERIOR', 'Lobby', NULL, 1, '2026-12-10 11:12:27');

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `mantenimiento_mediciones`
--

CREATE TABLE `mantenimiento_mediciones` (
  `id_medicion` int(11) NOT NULL,
  `id_orden` int(11) NOT NULL,
  `id_usuario` int(11) NOT NULL,
  `parametro` varchar(70) NOT NULL,
  `valor` decimal(14,4) NOT NULL,
  `unidad` varchar(30) NOT NULL,
  `observacion` varchar(500) DEFAULT NULL,
  `fecha_registro` datetime NOT NULL DEFAULT current_timestamp()
) ;

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `mantenimiento_ordenes`
--

CREATE TABLE `mantenimiento_ordenes` (
  `id_orden` int(11) NOT NULL,
  `id_activo` int(11) NOT NULL,
  `tipo_trabajo` varchar(70) NOT NULL,
  `tipo_plan` enum('CORRECTIVO','PREVENTIVO') NOT NULL DEFAULT 'CORRECTIVO',
  `especialidad` varchar(60) NOT NULL,
  `prioridad` enum('BAJA','MEDIA','ALTA','CRITICA') NOT NULL DEFAULT 'MEDIA',
  `nivel_riesgo` enum('BAJO','MEDIO','ALTO','CRITICO') NOT NULL DEFAULT 'BAJO',
  `es_critica` tinyint(1) NOT NULL DEFAULT 0,
  `descripcion` text NOT NULL,
  `metodo_trabajo` text NOT NULL,
  `fecha_programada` date DEFAULT NULL,
  `frecuencia` enum('NO_APLICA','DIARIA','SEMANAL','MENSUAL','TRIMESTRAL','SEMESTRAL','ANUAL') NOT NULL DEFAULT 'NO_APLICA',
  `fecha_siguiente` date DEFAULT NULL,
  `costo_estimado` decimal(12,2) NOT NULL DEFAULT 0.00,
  `costo_real` decimal(12,2) DEFAULT NULL,
  `materiales` text DEFAULT NULL,
  `trabajo_realizado` text DEFAULT NULL,
  `id_responsable` int(11) DEFAULT NULL,
  `estado` enum('REPORTADA','PROGRAMADA','ASIGNADA','EN_PROCESO','EN_ESPERA','CERRADA','CANCELADA') NOT NULL DEFAULT 'REPORTADA',
  `id_usuario_registro` int(11) NOT NULL,
  `fecha_inicio` datetime DEFAULT NULL,
  `fecha_cierre` datetime DEFAULT NULL,
  `fecha_registro` datetime NOT NULL DEFAULT current_timestamp(),
  `fecha_actualizacion` datetime NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp()
) ;

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `mantenimiento_personal`
--

CREATE TABLE `mantenimiento_personal` (
  `id_personal` int(11) NOT NULL,
  `nombre_completo` varchar(150) NOT NULL,
  `especialidad` varchar(60) NOT NULL,
  `telefono` varchar(40) DEFAULT NULL,
  `correo` varchar(150) DEFAULT NULL,
  `id_usuario` int(11) DEFAULT NULL,
  `activo` tinyint(1) NOT NULL DEFAULT 1,
  `fecha_registro` datetime NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `mantenimiento_personal`
--

INSERT INTO `mantenimiento_personal` (`id_personal`, `nombre_completo`, `especialidad`, `telefono`, `correo`, `id_usuario`, `activo`, `fecha_registro`) VALUES
(12, 'NNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNNN', 'EEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEE', 'TTTTTTTTTTTTTTTTTTTTTTTTTTTTTTTTTTTTTTTT', 'cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc@test.com', NULL, 1, '2026-12-10 11:12:27');

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `mantenimiento_seguimiento`
--

CREATE TABLE `mantenimiento_seguimiento` (
  `id_seguimiento` int(11) NOT NULL,
  `id_orden` int(11) NOT NULL,
  `id_usuario` int(11) NOT NULL,
  `estado` varchar(24) NOT NULL,
  `nota` text NOT NULL,
  `fecha_registro` datetime NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `metodos_pago`
--

CREATE TABLE `metodos_pago` (
  `id_metodo_pago` int(11) NOT NULL,
  `nombre_metodo` varchar(60) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `metodos_pago`
--

INSERT INTO `metodos_pago` (`id_metodo_pago`, `nombre_metodo`) VALUES
(1, 'Efectivo'),
(2, 'Tarjeta'),
(3, 'Transferencia'),
(4, 'Yappy');

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `pagos`
--

CREATE TABLE `pagos` (
  `id_pago` int(11) NOT NULL,
  `id_reserva` int(11) NOT NULL,
  `fecha_pago` datetime NOT NULL DEFAULT current_timestamp(),
  `monto` decimal(10,2) NOT NULL,
  `id_metodo_pago` int(11) NOT NULL,
  `id_usuario_registro` int(11) NOT NULL,
  `justificacion_excedente` varchar(255) DEFAULT NULL,
  `monto_recibido` decimal(10,2) DEFAULT NULL,
  `cambio` decimal(10,2) DEFAULT NULL,
  `tarjeta_ultimos4` char(4) DEFAULT NULL,
  `tarjeta_titular` varchar(120) DEFAULT NULL,
  `tarjeta_vencimiento` varchar(7) DEFAULT NULL,
  `tarjeta_autorizacion` varchar(100) DEFAULT NULL,
  `transferencia_banco` varchar(100) DEFAULT NULL,
  `transferencia_cuenta` varchar(80) DEFAULT NULL,
  `transferencia_referencia` varchar(100) DEFAULT NULL
) ;

--
-- Volcado de datos para la tabla `pagos`
--

INSERT INTO `pagos` (`id_pago`, `id_reserva`, `fecha_pago`, `monto`, `id_metodo_pago`, `id_usuario_registro`, `justificacion_excedente`, `monto_recibido`, `cambio`, `tarjeta_ultimos4`, `tarjeta_titular`, `tarjeta_vencimiento`, `tarjeta_autorizacion`, `transferencia_banco`, `transferencia_cuenta`, `transferencia_referencia`) VALUES
(1, 1, '2026-12-01 15:23:48', 90.00, 1, 1, NULL, 90.00, 0.00, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
(2, 10, '2026-12-02 19:54:42', 74.90, 1, 1, NULL, 600.00, 525.10, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
(3, 11, '2026-12-02 19:55:20', 577.50, 1, 1, NULL, 600.00, 22.50, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
(4, 9, '2026-12-02 20:11:29', 62.45, 3, 4, NULL, 0.00, 0.00, NULL, NULL, NULL, NULL, 'Caja de Ahooro', '18000061523', 'HOTELSAS');

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `reservas`
--

CREATE TABLE `reservas` (
  `id_reserva` int(11) NOT NULL,
  `id_cliente` int(11) NOT NULL,
  `fecha_entrada` date NOT NULL,
  `fecha_salida` date NOT NULL,
  `cantidad_huespedes` int(11) NOT NULL,
  `descuento` decimal(10,2) NOT NULL DEFAULT 0.00,
  `impuestos` decimal(10,2) NOT NULL DEFAULT 0.00,
  `subtotal` decimal(10,2) NOT NULL DEFAULT 0.00,
  `total` decimal(10,2) NOT NULL DEFAULT 0.00,
  `id_estado_reserva` int(11) NOT NULL,
  `observaciones` text DEFAULT NULL,
  `fecha_creacion` datetime NOT NULL DEFAULT current_timestamp(),
  `id_usuario_registro` int(11) DEFAULT NULL,
  `fecha_hora_checkin` datetime DEFAULT NULL,
  `id_usuario_checkin` int(11) DEFAULT NULL,
  `fecha_hora_checkout` datetime DEFAULT NULL,
  `id_usuario_checkout` int(11) DEFAULT NULL
) ;

--
-- Volcado de datos para la tabla `reservas`
--

INSERT INTO `reservas` (`id_reserva`, `id_cliente`, `fecha_entrada`, `fecha_salida`, `cantidad_huespedes`, `descuento`, `impuestos`, `subtotal`, `total`, `id_estado_reserva`, `observaciones`, `fecha_creacion`, `id_usuario_registro`, `fecha_hora_checkin`, `id_usuario_checkin`, `fecha_hora_checkout`, `id_usuario_checkout`) VALUES
(1, 1, '2026-12-05', '2026-12-07', 1, 0.00, 0.00, 90.00, 90.00, 4, 'Reserva ficticia pendiente', '2026-11-25 15:11:21', 1, '2026-12-01 15:22:56', 1, '2026-12-01 15:31:16', 1),
(2, 2, '2026-12-15', '2026-12-17', 2, 0.00, 0.00, 140.00, 140.00, 5, 'Reserva ficticia confirmada', '2026-11-25 15:11:21', 1, NULL, NULL, NULL, NULL),
(3, 3, '2026-12-01', '2026-12-02', 1, 0.00, 0.00, 0.00, 0.00, 4, NULL, '2026-12-01 15:29:14', 1, '2026-12-01 15:31:06', 1, '2026-12-02 10:05:42', 1),
(4, 5, '2026-12-01', '2026-12-30', 1, 0.00, 0.00, 0.00, 0.00, 4, NULL, '2026-12-01 15:36:05', 1, '2026-12-02 10:05:32', 1, '2026-12-02 10:05:46', 1),
(5, 3, '2026-12-02', '2026-12-03', 2, 0.00, 0.00, 0.00, 0.00, 4, 'Habitacion para Mi madre y yo', '2026-12-02 18:05:32', 8, '2026-12-02 18:05:41', 8, '2026-12-02 18:05:47', 8),
(6, 4, '2026-12-02', '2026-12-03', 1, 0.00, 0.00, 0.00, 0.00, 4, 'Yo', '2026-12-02 18:08:37', 8, '2026-12-02 18:10:09', 8, '2026-12-02 18:10:32', 8),
(7, 5, '2026-12-02', '2026-12-03', 5, 0.00, 0.00, 0.00, 0.00, 4, 'so', '2026-12-02 18:12:36', 1, '2026-12-02 18:12:46', 1, '2026-12-02 18:13:38', 1),
(9, 7, '2026-12-02', '2026-12-03', 1, 0.00, 0.00, 0.00, 0.00, 4, 'JOJOOOO', '2026-12-02 18:33:49', 1, '2026-12-02 18:34:06', 1, '2026-12-02 18:34:35', 1),
(10, 3, '2026-12-02', '2026-12-03', 2, 0.00, 0.00, 0.00, 0.00, 4, 'prueba', '2026-12-02 19:31:19', 1, '2026-12-02 19:54:09', 1, '2026-12-02 19:54:56', 1),
(11, 7, '2026-12-02', '2026-12-03', 5, 0.00, 0.00, 0.00, 0.00, 4, NULL, '2026-12-02 19:31:38', 1, '2026-12-02 19:31:46', 1, '2026-12-02 19:48:18', 1),
(12, 1, '2026-12-02', '2026-12-03', 2, 5.00, 0.00, 70.00, 69.90, 5, NULL, '2026-12-02 20:13:30', 8, NULL, NULL, NULL, NULL),
(13, 7, '2026-12-02', '2026-12-03', 4, 0.00, 0.00, 250.00, 267.50, 5, NULL, '2026-12-02 20:13:47', 8, NULL, NULL, NULL, NULL),
(14, 3, '2026-12-05', '2026-12-06', 1, 0.00, 0.00, 35.00, 37.45, 5, NULL, '2026-12-04 15:57:43', 8, NULL, NULL, NULL, NULL),
(15, 3, '2026-12-04', '2026-12-05', 1, 0.00, 0.00, 35.00, 37.45, 5, NULL, '2026-12-04 15:58:53', 8, NULL, NULL, NULL, NULL),
(16, 3, '2026-12-06', '2026-12-07', 1, 0.00, 0.00, 70.00, 74.90, 5, NULL, '2026-12-04 16:04:42', 8, NULL, NULL, NULL, NULL),
(17, 1, '2026-12-04', '2026-12-05', 4, 0.00, 0.00, 110.00, 117.70, 5, NULL, '2026-12-04 16:05:34', 8, NULL, NULL, NULL, NULL),
(18, 7, '2026-12-05', '2026-12-06', 4, 0.00, 0.00, 250.00, 267.50, 5, NULL, '2026-12-04 16:07:03', 8, NULL, NULL, NULL, NULL),
(19, 3, '2026-12-07', '2026-12-08', 1, 0.00, 0.00, 35.00, 37.45, 5, 'oooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooooo', '2026-12-04 16:08:00', 8, NULL, NULL, NULL, NULL),
(20, 7, '2026-12-06', '2026-12-07', 1, 0.00, 0.00, 35.00, 37.45, 5, 'NO SEEEEEEEE SI VUELVAA  VERTE DESPUES NOOOOOOOOOOOOOOOOOOOOOOOOO SEEEEEEEEEEEEE QUE DE MI VIDA SERAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA SI EL LUCERO AZUL DE TU SEEEEEEEEEEEER QUE YA NO ALUMBRARAAAAAAAAAAAAAA', '2026-12-04 16:38:13', 8, NULL, NULL, NULL, NULL),
(21, 2, '2026-12-04', '2026-12-05', 4, 0.00, 0.00, 250.00, 267.50, 2, NULL, '2026-12-04 16:39:08', 8, NULL, NULL, NULL, NULL),
(22, 3, '2026-12-04', '2026-12-05', 1, 0.00, 0.00, 70.00, 74.90, 1, NULL, '2026-12-04 16:46:16', 8, NULL, NULL, NULL, NULL),
(23, 3, '2026-12-05', '2026-12-06', 1, 0.00, 0.00, 70.00, 74.90, 1, NULL, '2026-12-04 16:46:30', 8, NULL, NULL, NULL, NULL),
(24, 3, '2027-02-05', '2027-02-07', 1, 0.00, 0.00, 140.00, 149.80, 1, NULL, '2026-12-04 17:47:27', 1, NULL, NULL, NULL, NULL),
(25, 3, '2027-02-14', '2027-02-16', 1, 0.00, 0.00, 140.00, 149.80, 1, 'AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA', '2026-12-04 17:47:28', 1, NULL, NULL, NULL, NULL),
(36, 8, '2026-12-04', '2026-12-10', 1, 0.00, 0.00, 210.00, 224.70, 3, NULL, '2026-12-04 18:35:20', 1, '2026-12-04 18:35:25', 1, NULL, NULL),
(37, 1, '2026-12-05', '2026-12-06', 4, 0.00, 0.00, 250.00, 267.50, 1, NULL, '2026-12-05 12:39:03', 1, NULL, NULL, NULL, NULL),
(38, 7, '2026-12-06', '2026-12-07', 2, 0.00, 0.00, 70.00, 74.90, 5, NULL, '2026-12-05 22:30:33', 1, NULL, NULL, NULL, NULL),
(39, 7, '2026-12-06', '2026-12-07', 2, 0.00, 0.00, 80.00, 85.60, 1, NULL, '2026-12-05 22:33:08', 1, NULL, NULL, NULL, NULL),
(40, 7, '2027-01-04', '2027-01-07', 2, 0.00, 0.00, 210.00, 224.70, 5, NULL, '2026-12-05 22:43:30', 1, NULL, NULL, NULL, NULL),
(41, 8, '2027-01-04', '2027-01-07', 4, 0.00, 0.00, 330.00, 353.10, 1, NULL, '2026-12-05 22:53:21', 1, NULL, NULL, NULL, NULL),
(42, 2, '2027-01-04', '2027-01-07', 1, 0.00, 0.00, 210.00, 224.70, 1, 'prueba', '2026-12-07 10:19:22', 1, NULL, NULL, NULL, NULL);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `roles`
--

CREATE TABLE `roles` (
  `id_rol` int(11) NOT NULL,
  `nombre_rol` varchar(50) NOT NULL,
  `descripcion` varchar(255) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `roles`
--

INSERT INTO `roles` (`id_rol`, `nombre_rol`, `descripcion`) VALUES
(1, 'Administrador', 'Acceso administrativo'),
(2, 'Recepcionista', 'Operación de recepción'),
(3, 'Consultor', NULL),
(4, 'Cliente', NULL),
(5, 'Limpieza', NULL),
(6, 'Cajero', NULL),
(8, 'MANTENIMIENTO', NULL);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `servicios`
--

CREATE TABLE `servicios` (
  `id_servicio` int(11) NOT NULL,
  `nombre_servicio` varchar(120) NOT NULL,
  `descripcion` varchar(255) DEFAULT NULL,
  `precio` decimal(10,2) NOT NULL,
  `activo` tinyint(1) NOT NULL DEFAULT 1
) ;

--
-- Volcado de datos para la tabla `servicios`
--

INSERT INTO `servicios` (`id_servicio`, `nombre_servicio`, `descripcion`, `precio`, `activo`) VALUES
(1, 'Desayuno', 'Desayuno de demostración', 8.00, 1),
(2, 'Lavandería', 'Servicio de lavandería', 12.00, 1),
(3, 'Penalización salida mismo día', 'Cargo automático de demostración', 25.00, 1),
(4, 'Recargo early check-in', 'Cargo automático de demostración', 1.00, 1),
(5, 'Recargo late check-out', 'Cargo automático de demostración', 1.00, 1),
(6, 'Cena', NULL, 20.00, 1);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `tipos_habitacion`
--

CREATE TABLE `tipos_habitacion` (
  `id_tipo_habitacion` int(11) NOT NULL,
  `nombre_tipo` varchar(80) NOT NULL,
  `descripcion` varchar(255) DEFAULT NULL,
  `capacidad_maxima` int(11) NOT NULL,
  `precio_base` decimal(10,2) NOT NULL DEFAULT 0.00
) ;

--
-- Volcado de datos para la tabla `tipos_habitacion`
--

INSERT INTO `tipos_habitacion` (`id_tipo_habitacion`, `nombre_tipo`, `descripcion`, `capacidad_maxima`, `precio_base`) VALUES
(1, 'Individual', 'Habitación para una persona', 1, 45.00),
(2, 'Doble', 'Habitación con cama doble', 2, 70.00),
(3, 'Familiar', 'Habitación amplia para familia', 4, 110.00);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `usuarios`
--

CREATE TABLE `usuarios` (
  `id_usuario` int(11) NOT NULL,
  `nombre_usuario` varchar(50) NOT NULL,
  `contrasena_hash` varchar(255) NOT NULL,
  `primer_nombre` varchar(80) NOT NULL,
  `segundo_nombre` varchar(80) DEFAULT NULL,
  `primer_apellido` varchar(80) NOT NULL,
  `segundo_apellido` varchar(80) DEFAULT NULL,
  `correo_electronico` varchar(150) DEFAULT NULL,
  `id_rol` int(11) NOT NULL,
  `activo` tinyint(1) NOT NULL DEFAULT 1,
  `fecha_creacion` datetime NOT NULL DEFAULT current_timestamp(),
  `ultimo_acceso` datetime DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `usuarios`
--

INSERT INTO `usuarios` (`id_usuario`, `nombre_usuario`, `contrasena_hash`, `primer_nombre`, `segundo_nombre`, `primer_apellido`, `segundo_apellido`, `correo_electronico`, `id_rol`, `activo`, `fecha_creacion`, `ultimo_acceso`) VALUES
(1, 'admin', '$2a$11$BHBTAERSKFET3J9ErzB4IeSvmVGBZYdthNapkYBFDT7nCU7/t7UNm', 'Administrador', NULL, 'Sistema', NULL, NULL, 1, 1, '2026-11-25 15:11:21', '2026-12-09 14:28:56'),
(2, 'ammy.m', '$2a$11$/hPsheuMBGQBtIAduRXjG.bUHZ5qaCI04WFfuBNvAhzO2GwBreYI.', 'Ammy', NULL, 'Murillo', NULL, 'ammyajimena@outlook.com', 1, 1, '2026-12-01 15:58:57', NULL),
(3, 'VanixCsg2120', '$2a$11$iXTpaZGtuVykqLR7/pGM/.tjYLbcc96nZ80ocnQhXl29X0Xn6BkFa', 'Ivan', NULL, 'Coronado', NULL, 'ivangustavo.cs@outlook.com', 1, 1, '2026-12-01 16:00:07', NULL),
(4, 'cajero01', '$2a$11$NahCdLQMdyLs2xApdCYrqeVrEs2scOpYKQIulR13qzvN4eWAidwa2', 'luisacajera', NULL, '', NULL, 'luisacajera@gmail.com', 6, 1, '2026-12-02 17:42:37', '2026-12-02 20:10:17'),
(5, 'Cliente01', '$2a$11$7ypWwFHxJkT3l8dXshazMOuxs6VLijdn4wO/2psZkAA3yNGd5H6Qa', 'Rodrigo', NULL, 'Cliente', NULL, 'RodrigoCliente01@gmail.com', 4, 1, '2026-12-02 17:43:56', '2026-12-04 18:29:58'),
(6, 'Consulto01', '$2a$11$0SCP.LpCWG4HnFZnXHaRJ.P4Jb5M3rfgjSCfpyZ81276I4IwglCW.', 'Manuel', NULL, 'Consultor', NULL, 'Consultor01@gmail.com', 3, 1, '2026-12-02 17:45:23', '2026-12-02 20:11:44'),
(7, 'Limpieza01', '$2a$11$AEenssd.haLidPqQJm1VmOqCLAeE.PZbnV7F4WsrUUUiJa/vozRda', 'Señora', NULL, 'Limpieza', NULL, 'SeñoraLimpieza01@gmail.com', 5, 1, '2026-12-02 17:45:59', '2026-12-02 20:09:46'),
(8, 'Recepcionista01', '$2a$11$IpVvJWzKtvIGTnB7UJnPJ.n3sLPIWIBWQiGNqateUji6S0sxcm8ZC', 'Carla', NULL, 'Recepcionista', NULL, 'CarlaRecepcionista01@gmail.com', 2, 1, '2026-12-02 17:46:41', '2026-12-04 16:33:10'),
(9, 'JOJO', '$2a$10$iqXryJSB2RfGKlbLY6F.ROGqHUtN3/BiBlxFiMUhs8c6PuKgz.cPe', 'JOSE', NULL, 'JOSE', NULL, 'JOSEJOSE@GMAIL.COM', 4, 1, '2026-12-02 18:30:59', '2026-12-02 20:14:06'),
(10, 'APEDRA', '$2a$10$r6wB4nnaOWtRJQ1o7havb.Mj6Nau7RxBpKsk7jKpBRUDQbS1u2D5.', 'PEDRO', NULL, 'APEDRA', NULL, 'APEDRA@GMAIL.COM', 4, 1, '2026-12-04 18:36:26', '2026-12-04 18:36:35');

-- --------------------------------------------------------

--
-- Estructura Stand-in para la vista `vista_resumen_habitaciones`
-- (Véase abajo para la vista actual)
--
CREATE TABLE `vista_resumen_habitaciones` (
`nombre_estado` varchar(50)
,`cantidad` bigint(21)
);

-- --------------------------------------------------------

--
-- Estructura Stand-in para la vista `vista_saldo_reservas`
-- (Véase abajo para la vista actual)
--
CREATE TABLE `vista_saldo_reservas` (
`id_reserva` int(11)
,`nombre` varchar(100)
,`apellido` varchar(100)
,`total` decimal(10,2)
,`total_pagado` decimal(32,2)
,`saldo_pendiente` decimal(33,2)
,`estado_reserva` varchar(50)
);

--
-- Índices para tablas volcadas
--

--
-- Indices de la tabla `auditoria`
--
ALTER TABLE `auditoria`
  ADD PRIMARY KEY (`id_auditoria`),
  ADD KEY `ix_auditoria_fecha` (`fecha_hora`),
  ADD KEY `ix_auditoria_usuario` (`id_usuario`);

--
-- Indices de la tabla `clientes`
--
ALTER TABLE `clientes`
  ADD PRIMARY KEY (`id_cliente`),
  ADD UNIQUE KEY `uq_clientes_documento` (`documento_identidad`),
  ADD KEY `ix_clientes_nombre` (`apellido`,`nombre`),
  ADD KEY `idx_clientes_id_usuario` (`id_usuario`);

--
-- Indices de la tabla `cuentas_banco`
--
ALTER TABLE `cuentas_banco`
  ADD PRIMARY KEY (`id_cuenta`);

--
-- Indices de la tabla `detalle_reserva`
--
ALTER TABLE `detalle_reserva`
  ADD PRIMARY KEY (`id_detalle_reserva`),
  ADD UNIQUE KEY `uq_reserva_habitacion` (`id_reserva`,`id_habitacion`),
  ADD KEY `ix_detalle_habitacion` (`id_habitacion`);

--
-- Indices de la tabla `detalle_servicios`
--
ALTER TABLE `detalle_servicios`
  ADD PRIMARY KEY (`id_detalle_servicio`),
  ADD KEY `ix_ds_reserva` (`id_reserva`),
  ADD KEY `ix_ds_servicio` (`id_servicio`);

--
-- Indices de la tabla `estados_habitacion`
--
ALTER TABLE `estados_habitacion`
  ADD PRIMARY KEY (`id_estado_habitacion`),
  ADD UNIQUE KEY `uq_estado_habitacion` (`nombre_estado`);

--
-- Indices de la tabla `estados_reserva`
--
ALTER TABLE `estados_reserva`
  ADD PRIMARY KEY (`id_estado_reserva`),
  ADD UNIQUE KEY `uq_estado_reserva` (`nombre_estado`);

--
-- Indices de la tabla `habitaciones`
--
ALTER TABLE `habitaciones`
  ADD PRIMARY KEY (`id_habitacion`),
  ADD UNIQUE KEY `uq_habitacion_numero` (`numero_habitacion`),
  ADD KEY `ix_habitacion_tipo` (`id_tipo_habitacion`),
  ADD KEY `fk_habitacion_estado` (`id_estado_habitacion`);

--
-- Indices de la tabla `mantenimiento_activos`
--
ALTER TABLE `mantenimiento_activos`
  ADD PRIMARY KEY (`id_activo`),
  ADD KEY `idx_mant_activo_ubicacion` (`zona`,`ubicacion`),
  ADD KEY `idx_mant_activo_activo` (`activo`);

--
-- Indices de la tabla `mantenimiento_mediciones`
--
ALTER TABLE `mantenimiento_mediciones`
  ADD PRIMARY KEY (`id_medicion`),
  ADD KEY `idx_mant_medicion_orden_fecha` (`id_orden`,`fecha_registro`),
  ADD KEY `fk_mant_medicion_usuario` (`id_usuario`);

--
-- Indices de la tabla `mantenimiento_ordenes`
--
ALTER TABLE `mantenimiento_ordenes`
  ADD PRIMARY KEY (`id_orden`),
  ADD KEY `idx_mant_orden_estado_fecha` (`estado`,`fecha_programada`),
  ADD KEY `idx_mant_orden_responsable` (`id_responsable`,`estado`),
  ADD KEY `idx_mant_orden_activo` (`id_activo`,`estado`),
  ADD KEY `fk_mant_orden_registro` (`id_usuario_registro`);

--
-- Indices de la tabla `mantenimiento_personal`
--
ALTER TABLE `mantenimiento_personal`
  ADD PRIMARY KEY (`id_personal`),
  ADD UNIQUE KEY `uq_mant_personal_usuario` (`id_usuario`),
  ADD KEY `idx_mant_personal_especialidad` (`especialidad`,`activo`);

--
-- Indices de la tabla `mantenimiento_seguimiento`
--
ALTER TABLE `mantenimiento_seguimiento`
  ADD PRIMARY KEY (`id_seguimiento`),
  ADD KEY `idx_mant_seguimiento_orden_fecha` (`id_orden`,`fecha_registro`),
  ADD KEY `fk_mant_seguimiento_usuario` (`id_usuario`);

--
-- Indices de la tabla `metodos_pago`
--
ALTER TABLE `metodos_pago`
  ADD PRIMARY KEY (`id_metodo_pago`),
  ADD UNIQUE KEY `uq_metodo_pago` (`nombre_metodo`);

--
-- Indices de la tabla `pagos`
--
ALTER TABLE `pagos`
  ADD PRIMARY KEY (`id_pago`),
  ADD KEY `ix_pagos_reserva` (`id_reserva`),
  ADD KEY `ix_pagos_fecha` (`fecha_pago`),
  ADD KEY `fk_pago_metodo` (`id_metodo_pago`),
  ADD KEY `fk_pago_usuario` (`id_usuario_registro`);

--
-- Indices de la tabla `reservas`
--
ALTER TABLE `reservas`
  ADD PRIMARY KEY (`id_reserva`),
  ADD KEY `ix_reserva_fechas` (`fecha_entrada`,`fecha_salida`),
  ADD KEY `ix_reserva_cliente` (`id_cliente`),
  ADD KEY `ix_reserva_estado` (`id_estado_reserva`),
  ADD KEY `fk_reserva_usuario` (`id_usuario_registro`),
  ADD KEY `fk_reserva_checkin_usuario` (`id_usuario_checkin`),
  ADD KEY `fk_reserva_checkout_usuario` (`id_usuario_checkout`);

--
-- Indices de la tabla `roles`
--
ALTER TABLE `roles`
  ADD PRIMARY KEY (`id_rol`),
  ADD UNIQUE KEY `uq_roles_nombre` (`nombre_rol`);

--
-- Indices de la tabla `servicios`
--
ALTER TABLE `servicios`
  ADD PRIMARY KEY (`id_servicio`),
  ADD UNIQUE KEY `uq_servicio_nombre` (`nombre_servicio`);

--
-- Indices de la tabla `tipos_habitacion`
--
ALTER TABLE `tipos_habitacion`
  ADD PRIMARY KEY (`id_tipo_habitacion`),
  ADD UNIQUE KEY `uq_tipo_nombre` (`nombre_tipo`);

--
-- Indices de la tabla `usuarios`
--
ALTER TABLE `usuarios`
  ADD PRIMARY KEY (`id_usuario`),
  ADD UNIQUE KEY `uq_usuarios_nombre` (`nombre_usuario`),
  ADD UNIQUE KEY `uq_usuarios_correo` (`correo_electronico`),
  ADD KEY `fk_usuarios_rol` (`id_rol`);

--
-- AUTO_INCREMENT de las tablas volcadas
--

--
-- AUTO_INCREMENT de la tabla `auditoria`
--
ALTER TABLE `auditoria`
  MODIFY `id_auditoria` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=5;

--
-- AUTO_INCREMENT de la tabla `clientes`
--
ALTER TABLE `clientes`
  MODIFY `id_cliente` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=9;

--
-- AUTO_INCREMENT de la tabla `cuentas_banco`
--
ALTER TABLE `cuentas_banco`
  MODIFY `id_cuenta` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=3;

--
-- AUTO_INCREMENT de la tabla `detalle_reserva`
--
ALTER TABLE `detalle_reserva`
  MODIFY `id_detalle_reserva` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT de la tabla `detalle_servicios`
--
ALTER TABLE `detalle_servicios`
  MODIFY `id_detalle_servicio` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT de la tabla `estados_habitacion`
--
ALTER TABLE `estados_habitacion`
  MODIFY `id_estado_habitacion` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=6;

--
-- AUTO_INCREMENT de la tabla `estados_reserva`
--
ALTER TABLE `estados_reserva`
  MODIFY `id_estado_reserva` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=6;

--
-- AUTO_INCREMENT de la tabla `habitaciones`
--
ALTER TABLE `habitaciones`
  MODIFY `id_habitacion` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT de la tabla `mantenimiento_activos`
--
ALTER TABLE `mantenimiento_activos`
  MODIFY `id_activo` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=87;

--
-- AUTO_INCREMENT de la tabla `mantenimiento_mediciones`
--
ALTER TABLE `mantenimiento_mediciones`
  MODIFY `id_medicion` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT de la tabla `mantenimiento_ordenes`
--
ALTER TABLE `mantenimiento_ordenes`
  MODIFY `id_orden` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT de la tabla `mantenimiento_personal`
--
ALTER TABLE `mantenimiento_personal`
  MODIFY `id_personal` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=33;

--
-- AUTO_INCREMENT de la tabla `mantenimiento_seguimiento`
--
ALTER TABLE `mantenimiento_seguimiento`
  MODIFY `id_seguimiento` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=36;

--
-- AUTO_INCREMENT de la tabla `metodos_pago`
--
ALTER TABLE `metodos_pago`
  MODIFY `id_metodo_pago` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=5;

--
-- AUTO_INCREMENT de la tabla `pagos`
--
ALTER TABLE `pagos`
  MODIFY `id_pago` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT de la tabla `reservas`
--
ALTER TABLE `reservas`
  MODIFY `id_reserva` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT de la tabla `roles`
--
ALTER TABLE `roles`
  MODIFY `id_rol` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=9;

--
-- AUTO_INCREMENT de la tabla `servicios`
--
ALTER TABLE `servicios`
  MODIFY `id_servicio` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT de la tabla `tipos_habitacion`
--
ALTER TABLE `tipos_habitacion`
  MODIFY `id_tipo_habitacion` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT de la tabla `usuarios`
--
ALTER TABLE `usuarios`
  MODIFY `id_usuario` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=80;

-- --------------------------------------------------------

--
-- Estructura para la vista `vista_resumen_habitaciones`
--
DROP TABLE IF EXISTS `vista_resumen_habitaciones`;

CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `vista_resumen_habitaciones`  AS SELECT `eh`.`nombre_estado` AS `nombre_estado`, count(`h`.`id_habitacion`) AS `cantidad` FROM (`estados_habitacion` `eh` left join `habitaciones` `h` on(`h`.`id_estado_habitacion` = `eh`.`id_estado_habitacion`)) GROUP BY `eh`.`id_estado_habitacion`, `eh`.`nombre_estado` ;

-- --------------------------------------------------------

--
-- Estructura para la vista `vista_saldo_reservas`
--
DROP TABLE IF EXISTS `vista_saldo_reservas`;

CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `vista_saldo_reservas`  AS SELECT `r`.`id_reserva` AS `id_reserva`, `c`.`nombre` AS `nombre`, `c`.`apellido` AS `apellido`, `r`.`total` AS `total`, coalesce(sum(`p`.`monto`),0.00) AS `total_pagado`, greatest(`r`.`total` - coalesce(sum(`p`.`monto`),0.00),0.00) AS `saldo_pendiente`, `er`.`nombre_estado` AS `estado_reserva` FROM (((`reservas` `r` join `clientes` `c` on(`c`.`id_cliente` = `r`.`id_cliente`)) join `estados_reserva` `er` on(`er`.`id_estado_reserva` = `r`.`id_estado_reserva`)) left join `pagos` `p` on(`p`.`id_reserva` = `r`.`id_reserva`)) GROUP BY `r`.`id_reserva`, `c`.`nombre`, `c`.`apellido`, `r`.`total`, `er`.`nombre_estado` ;

--
-- Restricciones para tablas volcadas
--

--
-- Filtros para la tabla `auditoria`
--
ALTER TABLE `auditoria`
  ADD CONSTRAINT `fk_auditoria_usuario` FOREIGN KEY (`id_usuario`) REFERENCES `usuarios` (`id_usuario`) ON DELETE SET NULL;

--
-- Filtros para la tabla `detalle_reserva`
--
ALTER TABLE `detalle_reserva`
  ADD CONSTRAINT `fk_detalle_habitacion` FOREIGN KEY (`id_habitacion`) REFERENCES `habitaciones` (`id_habitacion`),
  ADD CONSTRAINT `fk_detalle_reserva` FOREIGN KEY (`id_reserva`) REFERENCES `reservas` (`id_reserva`) ON DELETE CASCADE;

--
-- Filtros para la tabla `detalle_servicios`
--
ALTER TABLE `detalle_servicios`
  ADD CONSTRAINT `fk_ds_reserva` FOREIGN KEY (`id_reserva`) REFERENCES `reservas` (`id_reserva`) ON DELETE CASCADE,
  ADD CONSTRAINT `fk_ds_servicio` FOREIGN KEY (`id_servicio`) REFERENCES `servicios` (`id_servicio`);

--
-- Filtros para la tabla `habitaciones`
--
ALTER TABLE `habitaciones`
  ADD CONSTRAINT `fk_habitacion_estado` FOREIGN KEY (`id_estado_habitacion`) REFERENCES `estados_habitacion` (`id_estado_habitacion`),
  ADD CONSTRAINT `fk_habitacion_tipo` FOREIGN KEY (`id_tipo_habitacion`) REFERENCES `tipos_habitacion` (`id_tipo_habitacion`);

--
-- Filtros para la tabla `mantenimiento_mediciones`
--
ALTER TABLE `mantenimiento_mediciones`
  ADD CONSTRAINT `fk_mant_medicion_orden` FOREIGN KEY (`id_orden`) REFERENCES `mantenimiento_ordenes` (`id_orden`) ON DELETE CASCADE ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_mant_medicion_usuario` FOREIGN KEY (`id_usuario`) REFERENCES `usuarios` (`id_usuario`) ON UPDATE CASCADE;

--
-- Filtros para la tabla `mantenimiento_ordenes`
--
ALTER TABLE `mantenimiento_ordenes`
  ADD CONSTRAINT `fk_mant_orden_activo` FOREIGN KEY (`id_activo`) REFERENCES `mantenimiento_activos` (`id_activo`) ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_mant_orden_registro` FOREIGN KEY (`id_usuario_registro`) REFERENCES `usuarios` (`id_usuario`) ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_mant_orden_responsable` FOREIGN KEY (`id_responsable`) REFERENCES `mantenimiento_personal` (`id_personal`) ON DELETE SET NULL ON UPDATE CASCADE;

--
-- Filtros para la tabla `mantenimiento_personal`
--
ALTER TABLE `mantenimiento_personal`
  ADD CONSTRAINT `fk_mant_personal_usuario` FOREIGN KEY (`id_usuario`) REFERENCES `usuarios` (`id_usuario`) ON DELETE SET NULL ON UPDATE CASCADE;

--
-- Filtros para la tabla `mantenimiento_seguimiento`
--
ALTER TABLE `mantenimiento_seguimiento`
  ADD CONSTRAINT `fk_mant_seguimiento_orden` FOREIGN KEY (`id_orden`) REFERENCES `mantenimiento_ordenes` (`id_orden`) ON DELETE CASCADE ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_mant_seguimiento_usuario` FOREIGN KEY (`id_usuario`) REFERENCES `usuarios` (`id_usuario`) ON UPDATE CASCADE;

--
-- Filtros para la tabla `pagos`
--
ALTER TABLE `pagos`
  ADD CONSTRAINT `fk_pago_metodo` FOREIGN KEY (`id_metodo_pago`) REFERENCES `metodos_pago` (`id_metodo_pago`),
  ADD CONSTRAINT `fk_pago_reserva` FOREIGN KEY (`id_reserva`) REFERENCES `reservas` (`id_reserva`),
  ADD CONSTRAINT `fk_pago_usuario` FOREIGN KEY (`id_usuario_registro`) REFERENCES `usuarios` (`id_usuario`);

--
-- Filtros para la tabla `reservas`
--
ALTER TABLE `reservas`
  ADD CONSTRAINT `fk_reserva_checkin_usuario` FOREIGN KEY (`id_usuario_checkin`) REFERENCES `usuarios` (`id_usuario`) ON DELETE SET NULL,
  ADD CONSTRAINT `fk_reserva_checkout_usuario` FOREIGN KEY (`id_usuario_checkout`) REFERENCES `usuarios` (`id_usuario`) ON DELETE SET NULL,
  ADD CONSTRAINT `fk_reserva_cliente` FOREIGN KEY (`id_cliente`) REFERENCES `clientes` (`id_cliente`),
  ADD CONSTRAINT `fk_reserva_estado` FOREIGN KEY (`id_estado_reserva`) REFERENCES `estados_reserva` (`id_estado_reserva`),
  ADD CONSTRAINT `fk_reserva_usuario` FOREIGN KEY (`id_usuario_registro`) REFERENCES `usuarios` (`id_usuario`) ON DELETE SET NULL;

--
-- Filtros para la tabla `usuarios`
--
ALTER TABLE `usuarios`
  ADD CONSTRAINT `fk_usuarios_rol` FOREIGN KEY (`id_rol`) REFERENCES `roles` (`id_rol`);
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
