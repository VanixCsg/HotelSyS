package com.sistemahotelero.dao;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ReportePruebasExtension.class)
class MantenimientoIntegrante1Test extends MantenimientoTestBase {

    @Test @DisplayName("TM-001 Activos devuelve activos y excluye inactivos") @CasoPrueba(id="TM-001", tecnica="Clase de equivalencia")
    void tm001() throws SQLException {
        int activo = crearActivo("ListadoActivo");
        int inactivo = crearActivo("ListadoInactivo");
        activarActivo(inactivo, false);
        var resultados = dao.activos();
        assertTrue(resultados.stream().anyMatch(a -> a.id() == activo));
        assertFalse(resultados.stream().anyMatch(a -> a.id() == inactivo));
    }

    @Test @DisplayName("TM-002 Excluye todos los activos QA inactivos sin alterar el inventario del hotel") @CasoPrueba(id="TM-002", tecnica="Clase de equivalencia")
    void tm002() throws SQLException {
        int uno = crearActivo("SinActivosUno");
        int dos = crearActivo("SinActivosDos");
        activarActivo(uno, false);
        activarActivo(dos, false);
        var resultados = dao.activos();
        assertFalse(resultados.stream().anyMatch(a -> a.id() == uno || a.id() == dos),
                "Los activos QA desactivados no deben aparecer en la lista de activos disponibles.");
    }

    @Test @DisplayName("TM-003 Lista profesionales activos") @CasoPrueba(id="TM-003", tecnica="Clase de equivalencia")
    void tm003() throws SQLException {
        int activo = crearProfesional("ProfesionalActivo", "Electricidad", null);
        int inactivo = crearProfesional("ProfesionalInactivo", "Electricidad", null);
        activarProfesional(inactivo, false);
        var resultado = dao.profesionales("");
        assertTrue(resultado.stream().anyMatch(p -> p.id() == activo));
        assertFalse(resultado.stream().anyMatch(p -> p.id() == inactivo));
    }

    @Test @DisplayName("TM-004 Filtra profesionales por especialidad") @CasoPrueba(id="TM-004", tecnica="Clase de equivalencia")
    void tm004() throws SQLException {
        crearProfesional("Plomero", "Plomería", null);
        crearProfesional("Electricista", "Electricidad", null);
        var resultado = dao.profesionales("Plomería");
        assertFalse(resultado.isEmpty());
        assertTrue(resultado.stream().allMatch(p -> p.especialidad().equals("Plomería")));
    }

    @Test @DisplayName("TM-005 Especialidad sin coincidencias devuelve lista vacía") @CasoPrueba(id="TM-005", tecnica="Clase de equivalencia")
    void tm005() throws SQLException {
        crearProfesional("Plomero", "Plomería", null);
        assertTrue(dao.profesionales("Especialidad inexistente QA").isEmpty());
    }

    @Test @DisplayName("TM-006 Cuentas activas de mantenimiento sin profesional asociado") @CasoPrueba(id="TM-006", tecnica="Tabla de decisión")
    void tm006() throws SQLException {
        int uno = nuevoUsuario("cuenta1", "MANTENIMIENTO", true);
        int dos = nuevoUsuario("cuenta2", "MANTENIMIENTO", true);
        var cuentas = dao.cuentasPersonalDisponibles();
        assertTrue(cuentas.stream().anyMatch(c -> c.id() == uno));
        assertTrue(cuentas.stream().anyMatch(c -> c.id() == dos));
    }

    @Test @DisplayName("TM-007 Excluye cuentas inactivas o ya vinculadas") @CasoPrueba(id="TM-007", tecnica="Tabla de decisión")
    void tm007() throws SQLException {
        int vinculada = nuevoUsuario("vinculada", "MANTENIMIENTO", true);
        crearProfesional("Vinculado", "Plomería", vinculada);
        int inactiva = nuevoUsuario("inactiva", "MANTENIMIENTO", false);
        var cuentas = dao.cuentasPersonalDisponibles();
        assertFalse(cuentas.stream().anyMatch(c -> c.id() == vinculada));
        assertFalse(cuentas.stream().anyMatch(c -> c.id() == inactiva));
    }

    @Test @DisplayName("TM-008 Administrador consulta las órdenes de mantenimiento") @CasoPrueba(id="TM-008", tecnica="Tabla de decisión")
    void tm008() throws SQLException {
        int creator = usuarioCreador();
        int primera = crearOrdenValida(crearActivo("AdminUno"));
        int segunda = crearOrdenValida(crearActivo("AdminDos"));
        var rows = dao.listarOrdenes(creator, true, "", "");
        assertTrue(rows.stream().anyMatch(o -> o.id() == primera));
        assertTrue(rows.stream().anyMatch(o -> o.id() == segunda));
    }

    @Test @DisplayName("TM-009 Profesional consulta su orden asignada, no las ajenas") @CasoPrueba(id="TM-009", tecnica="Tabla de decisión")
    void tm009() throws SQLException {
        int tecnico = nuevoUsuario("tecnico", "MANTENIMIENTO", true);
        int profesional = crearProfesional("Tecnico", "Plomería", tecnico);
        int asignada = crearOrden(crearActivo("Asignada"), "Reparación", "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "Descripción asignada", "Procedimiento", null, "NO_APLICA", new java.math.BigDecimal("1.00"), profesional, usuarioCreador());
        int ajena = crearOrdenValida(crearActivo("Ajena"));
        var rows = dao.listarOrdenes(tecnico, false, "", "");
        assertTrue(rows.stream().anyMatch(o -> o.id() == asignada));
        assertFalse(rows.stream().anyMatch(o -> o.id() == ajena));
    }

    @Test @DisplayName("TM-010 Usuario consulta una orden registrada por su cuenta") @CasoPrueba(id="TM-010", tecnica="Tabla de decisión")
    void tm010() throws SQLException {
        int propietario = nuevoUsuario("propietario", "MANTENIMIENTO", true);
        int order = crearOrden(crearActivo("Propia"), "Reparación", "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "Descripción propia", "Procedimiento", null, "NO_APLICA", new java.math.BigDecimal("0.00"), null, propietario);
        var rows = dao.listarOrdenes(propietario, false, "", "");
        assertTrue(rows.stream().anyMatch(o -> o.id() == order));
    }

    @Test @DisplayName("TM-011 Usuario no consulta órdenes de terceros") @CasoPrueba(id="TM-011", tecnica="Tabla de decisión")
    void tm011() throws SQLException {
        int propietario = nuevoUsuario("propietario", "MANTENIMIENTO", true);
        int tercero = nuevoUsuario("tercero", "MANTENIMIENTO", true);
        int order = crearOrden(crearActivo("Privada"), "Reparación", "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "Descripción privada", "Procedimiento", null, "NO_APLICA", new java.math.BigDecimal("0.00"), null, propietario);
        var rows = dao.listarOrdenes(tercero, false, "", "");
        assertFalse(rows.stream().anyMatch(o -> o.id() == order));
    }

    @Test @DisplayName("TM-012 Filtra órdenes por estado") @CasoPrueba(id="TM-012", tecnica="Clase de equivalencia")
    void tm012() throws SQLException {
        int reportada = crearOrdenValida(crearActivo("Reportada"));
        int profesional = crearProfesional("Asignado", "Plomería", null);
        int asignada = crearOrden(crearActivo("EstadoAsignada"), "Reparación", "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "Descripción", "Procedimiento", null, "NO_APLICA", new java.math.BigDecimal("0.00"), profesional, usuarioCreador());
        var rows = dao.listarOrdenes(usuarioCreador(), true, "", "ASIGNADA");
        assertTrue(rows.stream().anyMatch(o -> o.id() == asignada));
        assertFalse(rows.stream().anyMatch(o -> o.id() == reportada));
        assertTrue(rows.stream().allMatch(o -> o.estado().equals("ASIGNADA")));
    }

    @Test @DisplayName("TM-013 Busca órdenes por nombre del activo") @CasoPrueba(id="TM-013", tecnica="Clase de equivalencia")
    void tm013() throws SQLException {
        int id = crearOrdenValida(crearActivo("NombreBuscable"));
        assertTrue(dao.listarOrdenes(usuarioCreador(), true, "NombreBuscable", "").stream().anyMatch(o -> o.id() == id));
    }

    @Test @DisplayName("TM-014 Busca órdenes por ubicación del activo") @CasoPrueba(id="TM-014", tecnica="Clase de equivalencia")
    void tm014() throws SQLException {
        int asset = crearActivo("Ubicacion", "AREA", "EXTERIOR", "QA-TM Terraza norte", "Descripción común");
        int id = crearOrdenValida(asset);
        assertTrue(dao.listarOrdenes(usuarioCreador(), true, "Terraza norte", "").stream().anyMatch(o -> o.id() == id));
    }

    @Test @DisplayName("TM-015 Busca órdenes por descripción") @CasoPrueba(id="TM-015", tecnica="Clase de equivalencia")
    void tm015() throws SQLException {
        int asset = crearActivo("Descripcion");
        int id = crearOrden(asset, "Revisión", "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "Filtración QA-TM localizada", "Procedimiento", null, "NO_APLICA", new java.math.BigDecimal("0.00"), null, usuarioCreador());
        assertTrue(dao.listarOrdenes(usuarioCreador(), true, "Filtración QA-TM", "").stream().anyMatch(o -> o.id() == id));
    }
}
