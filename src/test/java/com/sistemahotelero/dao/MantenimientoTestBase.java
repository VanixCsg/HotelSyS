package com.sistemahotelero.dao;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.UUID;

/** Fixtures QA aislados para mantenimiento; limpia únicamente filas con prefijo QA-TM. */
abstract class MantenimientoTestBase extends ReservasTestBase {
    protected final MantenimientoDao dao = new MantenimientoDao();
    private int creatorId;

    @BeforeEach
    void limpiarDatosMantenimientoAntes() throws SQLException {
        creatorId = 0;
        limpiarDatosMantenimiento();
    }

    @AfterEach
    void limpiarDatosMantenimientoDespues() throws SQLException {
        limpiarDatosMantenimiento();
    }

    private void limpiarDatosMantenimiento() throws SQLException {
        try (Connection c = abrirConexionPruebas()) {
            asegurarBaseDePruebas(c);
            c.setAutoCommit(false);
            try (Statement s = c.createStatement()) {
                s.executeUpdate("DELETE m FROM mantenimiento_mediciones m JOIN mantenimiento_ordenes o ON o.id_orden=m.id_orden JOIN mantenimiento_activos a ON a.id_activo=o.id_activo WHERE a.nombre LIKE 'QA-TM-%'");
                s.executeUpdate("DELETE sg FROM mantenimiento_seguimiento sg JOIN mantenimiento_ordenes o ON o.id_orden=sg.id_orden JOIN mantenimiento_activos a ON a.id_activo=o.id_activo WHERE a.nombre LIKE 'QA-TM-%'");
                s.executeUpdate("DELETE o FROM mantenimiento_ordenes o JOIN mantenimiento_activos a ON a.id_activo=o.id_activo WHERE a.nombre LIKE 'QA-TM-%'");
                s.executeUpdate("DELETE FROM mantenimiento_personal WHERE nombre_completo LIKE 'QA-TM-%'");
                s.executeUpdate("DELETE FROM mantenimiento_activos WHERE nombre LIKE 'QA-TM-%'");
                s.executeUpdate("DELETE FROM usuarios WHERE nombre_usuario LIKE 'qa_tm_%'");
                c.commit();
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    private void asegurarBaseDePruebas(Connection c) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT DATABASE()")) {
            if (!r.next() || !r.getString(1).toLowerCase().matches("(sistema_hotelero|[a-z0-9_]+_(test|pruebas)|test_[a-z0-9_]+|pruebas_[a-z0-9_]+|hotelsys_qa_reserva_codex_20261204)")) {
                throw new SQLException("Base no autorizada. Usa sistema_hotelero o una base de pruebas reconocida.");
            }
        }
    }

    protected int nuevoUsuario(String sufijo, String rol, boolean activo) throws SQLException {
        String username = "qa_tm_" + sufijo + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        String sql = "INSERT INTO usuarios(nombre_usuario,contrasena_hash,primer_nombre,primer_apellido,correo_electronico,id_rol,activo) " +
                "SELECT ?, 'hash_solo_pruebas', 'QA', 'Mantenimiento', ?, id_rol, ? FROM roles WHERE UPPER(nombre_rol)=UPPER(?) LIMIT 1";
        try (Connection c = abrirConexionPruebas(); PreparedStatement s = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            s.setString(1, username);
            s.setString(2, username + "@example.test");
            s.setBoolean(3, activo);
            s.setString(4, rol);
            if (s.executeUpdate() != 1) throw new SQLException("No existe el rol requerido para fixture: " + rol);
            try (ResultSet keys = s.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("No se generó el usuario de prueba.");
                return keys.getInt(1);
            }
        }
    }

    protected int usuarioCreador() throws SQLException {
        if (creatorId == 0) creatorId = nuevoUsuario("admin", "ADMINISTRADOR", true);
        return creatorId;
    }

    protected int crearActivo(String sufijo) throws SQLException {
        return crearActivo(sufijo, "AREA", "INTERIOR", "QA-TM ubicación " + sufijo, "QA-TM descripción " + sufijo);
    }

    protected int crearActivo(String sufijo, String categoria, String zona, String ubicacion, String descripcion) throws SQLException {
        String nombre = "QA-TM-" + sufijo;
        dao.guardarActivo(nombre, categoria, zona, ubicacion, descripcion);
        try (Connection c = abrirConexionPruebas(); PreparedStatement s = c.prepareStatement("SELECT id_activo FROM mantenimiento_activos WHERE nombre=?")) {
            s.setString(1, nombre);
            try (ResultSet r = s.executeQuery()) {
                if (!r.next()) throw new SQLException("No se encontró el activo de prueba recién creado.");
                return r.getInt(1);
            }
        }
    }

    protected void activarActivo(int activoId, boolean activo) throws SQLException {
        try (Connection c = abrirConexionPruebas(); PreparedStatement s = c.prepareStatement("UPDATE mantenimiento_activos SET activo=? WHERE id_activo=?")) {
            s.setBoolean(1, activo);
            s.setInt(2, activoId);
            s.executeUpdate();
        }
    }

    protected int crearProfesional(String sufijo, String especialidad, Integer usuarioId) throws SQLException {
        dao.guardarProfesional("QA-TM-" + sufijo, especialidad, "6000-0000", sufijo + "@example.test", usuarioId);
        try (Connection c = abrirConexionPruebas(); PreparedStatement s = c.prepareStatement("SELECT id_personal FROM mantenimiento_personal WHERE nombre_completo=?")) {
            s.setString(1, "QA-TM-" + sufijo);
            try (ResultSet r = s.executeQuery()) {
                if (!r.next()) throw new SQLException("No se encontró el profesional de prueba recién creado.");
                return r.getInt(1);
            }
        }
    }

    protected void activarProfesional(int profesionalId, boolean activo) throws SQLException {
        try (Connection c = abrirConexionPruebas(); PreparedStatement s = c.prepareStatement("UPDATE mantenimiento_personal SET activo=? WHERE id_personal=?")) {
            s.setBoolean(1, activo);
            s.setInt(2, profesionalId);
            s.executeUpdate();
        }
    }

    protected int crearOrdenValida(int activoId) throws SQLException {
        return crearOrden(activoId, "Reparación preventiva", "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "QA-TM descripción de orden", "QA-TM procedimiento de trabajo", null, "NO_APLICA", new BigDecimal("12.00"), null, usuarioCreador());
    }

    protected int crearOrden(int activoId, String tipoTrabajo, String plan, String especialidad, String prioridad,
                             String riesgo, boolean critica, String descripcion, String metodo, LocalDate fecha,
                             String frecuencia, BigDecimal costo, Integer responsable, int creador) throws SQLException {
        return dao.crearOrden(activoId, tipoTrabajo, plan, especialidad, prioridad, riesgo, critica,
                descripcion, metodo, fecha, frecuencia, costo, responsable, creador);
    }

    protected MantenimientoDao.Orden orden(int id) throws SQLException {
        return dao.listarOrdenes(0, true, "", "").stream().filter(o -> o.id() == id).findFirst()
                .orElseThrow(() -> new AssertionError("No aparece la orden creada: " + id));
    }

    protected static String repetir(char c, int count) {
        return String.valueOf(c).repeat(count);
    }
}
