package com.sistemahotelero.dao;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ReportePruebasExtension.class)
class MantenimientoIntegrante2Test extends MantenimientoTestBase {

    @Test @DisplayName("TM-016 Busca órdenes por profesional responsable") @CasoPrueba(id="TM-016", tecnica="Clase de equivalencia")
    void tm016() throws SQLException {
        int user = nuevoUsuario("responsable", "MANTENIMIENTO", true);
        int professional = crearProfesional("Responsable", "Plomería", user);
        int id = crearOrden(crearActivo("Responsable"), "Reparación", "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "Descripción", "Procedimiento", null, "NO_APLICA", new java.math.BigDecimal("0.00"), professional, usuarioCreador());
        assertTrue(dao.listarOrdenes(usuarioCreador(), true, "QA-TM-Responsable", "").stream().anyMatch(o -> o.id() == id));
    }

    @Test @DisplayName("TM-017 Registra activo de área interior") @CasoPrueba(id="TM-017", tecnica="Clase de equivalencia")
    void tm017() throws SQLException {
        int id = crearActivo("AreaInterior", "AREA", "INTERIOR", "Lobby", "Pisos interiores");
        var activo = dao.activos().stream().filter(a -> a.id() == id).findFirst().orElseThrow();
        assertEquals("AREA", activo.categoria()); assertEquals("INTERIOR", activo.zona());
    }

    @Test @DisplayName("TM-018 Registra activo de área exterior") @CasoPrueba(id="TM-018", tecnica="Clase de equivalencia")
    void tm018() throws SQLException {
        int id = crearActivo("AreaExterior", "AREA", "EXTERIOR", "Jardín", "Zona exterior");
        var activo = dao.activos().stream().filter(a -> a.id() == id).findFirst().orElseThrow();
        assertEquals("AREA", activo.categoria()); assertEquals("EXTERIOR", activo.zona());
    }

    @Test @DisplayName("TM-019 Registra equipo interior") @CasoPrueba(id="TM-019", tecnica="Clase de equivalencia")
    void tm019() throws SQLException {
        int id = crearActivo("EquipoInterior", "EQUIPO", "INTERIOR", "Lobby", "Aire acondicionado");
        var activo = dao.activos().stream().filter(a -> a.id() == id).findFirst().orElseThrow();
        assertEquals("EQUIPO", activo.categoria()); assertEquals("INTERIOR", activo.zona());
    }

    @Test @DisplayName("TM-020 Registra equipo exterior") @CasoPrueba(id="TM-020", tecnica="Clase de equivalencia")
    void tm020() throws SQLException {
        int id = crearActivo("EquipoExterior", "EQUIPO", "EXTERIOR", "Cuarto de bombas", "Bomba de piscina");
        var activo = dao.activos().stream().filter(a -> a.id() == id).findFirst().orElseThrow();
        assertEquals("EQUIPO", activo.categoria()); assertEquals("EXTERIOR", activo.zona());
    }

    @Test @DisplayName("TM-021 Recorta espacios de los datos del activo") @CasoPrueba(id="TM-021", tecnica="Clase de equivalencia")
    void tm021() throws SQLException {
        dao.guardarActivo("  QA-TM-Trim  ", "AREA", "INTERIOR", "  Recepción  ", "  detalle  ");
        var a = dao.activos().stream().filter(x -> x.nombre().equals("QA-TM-Trim")).findFirst().orElseThrow();
        assertEquals("Recepción", a.ubicacion());
    }

    @Test @DisplayName("TM-022 Rechaza nombre de activo vacío") @CasoPrueba(id="TM-022", tecnica="Clase de equivalencia")
    void tm022() {
        assertThrows(IllegalArgumentException.class, () -> dao.guardarActivo("   ", "AREA", "INTERIOR", "Lobby", ""));
    }

    @Test @DisplayName("TM-023 Acepta nombre de activo de 120 caracteres") @CasoPrueba(id="TM-023", tecnica="Valor límite")
    void tm023() throws SQLException {
        String name = repetir('N', 120);
        dao.guardarActivo(name, "AREA", "INTERIOR", "Lobby", "");
        assertTrue(dao.activos().stream().anyMatch(a -> a.nombre().equals(name)));
    }

    @Test @DisplayName("TM-024 Rechaza nombre de activo de 121 caracteres") @CasoPrueba(id="TM-024", tecnica="Valor límite")
    void tm024() {
        assertThrows(IllegalArgumentException.class, () -> dao.guardarActivo(repetir('N', 121), "AREA", "INTERIOR", "Lobby", ""));
    }

    @Test @DisplayName("TM-025 Rechaza categoría fuera del catálogo") @CasoPrueba(id="TM-025", tecnica="Clase de equivalencia")
    void tm025() {
        assertThrows(IllegalArgumentException.class, () -> dao.guardarActivo("QA-TM-CategoriaInvalida", "MOBILIARIO", "INTERIOR", "Lobby", ""));
    }

    @Test @DisplayName("TM-026 Rechaza zona fuera del catálogo") @CasoPrueba(id="TM-026", tecnica="Clase de equivalencia")
    void tm026() {
        assertThrows(IllegalArgumentException.class, () -> dao.guardarActivo("QA-TM-ZonaInvalida", "AREA", "SUBTERRANEO", "Lobby", ""));
    }

    @Test @DisplayName("TM-027 Rechaza ubicación vacía") @CasoPrueba(id="TM-027", tecnica="Clase de equivalencia")
    void tm027() {
        assertThrows(IllegalArgumentException.class, () -> dao.guardarActivo("QA-TM-SinUbicacion", "AREA", "INTERIOR", "  ", ""));
    }

    @Test @DisplayName("TM-028 Valida límite de 180 caracteres en ubicación") @CasoPrueba(id="TM-028", tecnica="Valor límite")
    void tm028() throws SQLException {
        String max = repetir('U', 180);
        dao.guardarActivo("QA-TM-UbicacionMax", "AREA", "EXTERIOR", max, "");
        assertTrue(dao.activos().stream().anyMatch(a -> a.ubicacion().equals(max)));
        assertThrows(IllegalArgumentException.class, () -> dao.guardarActivo("QA-TM-UbicacionExcede", "AREA", "EXTERIOR", repetir('U', 181), ""));
    }

    @Test @DisplayName("TM-029 Registra profesional sin cuenta vinculada") @CasoPrueba(id="TM-029", tecnica="Clase de equivalencia")
    void tm029() throws SQLException {
        int id = crearProfesional("SinCuenta", "Piscina", null);
        var p = dao.profesionales("Piscina").stream().filter(x -> x.id() == id).findFirst().orElseThrow();
        assertNull(p.usuarioId());
    }

    @Test @DisplayName("TM-030 Registra profesional con cuenta disponible") @CasoPrueba(id="TM-030", tecnica="Tabla de decisión")
    void tm030() throws SQLException {
        int user = nuevoUsuario("vinculable", "MANTENIMIENTO", true);
        int id = crearProfesional("ConCuenta", "Piscina", user);
        var p = dao.profesionales("Piscina").stream().filter(x -> x.id() == id).findFirst().orElseThrow();
        assertEquals(user, p.usuarioId());
        assertFalse(dao.cuentasPersonalDisponibles().stream().anyMatch(c -> c.id() == user));
    }
}
