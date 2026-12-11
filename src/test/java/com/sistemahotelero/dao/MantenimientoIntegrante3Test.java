package com.sistemahotelero.dao;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ReportePruebasExtension.class)
class MantenimientoIntegrante3Test extends MantenimientoTestBase {

    @Test @DisplayName("TM-031 Rechaza nombre vacío al registrar profesional") @CasoPrueba(id="TM-031", tecnica="Clase de equivalencia")
    void tm031() { assertThrows(IllegalArgumentException.class, () -> dao.guardarProfesional("  ", "Piscina", "", "", null)); }

    @Test @DisplayName("TM-032 Rechaza especialidad vacía al registrar profesional") @CasoPrueba(id="TM-032", tecnica="Clase de equivalencia")
    void tm032() { assertThrows(IllegalArgumentException.class, () -> dao.guardarProfesional("QA-TM-Persona", " ", "", "", null)); }

    @Test @DisplayName("TM-033 Acepta límites de campos y rechaza longitudes excedidas") @CasoPrueba(id="TM-033", tecnica="Valor límite")
    void tm033() throws SQLException {
        dao.guardarProfesional(repetir('N', 150), repetir('E', 60), repetir('T', 40), repetir('c', 140) + "@test.com", null);
        assertThrows(IllegalArgumentException.class, () -> dao.guardarProfesional(repetir('N', 151), "Piscina", "", "", null));
        assertThrows(IllegalArgumentException.class, () -> dao.guardarProfesional("QA-TM-Persona", repetir('E', 61), "", "", null));
        assertThrows(IllegalArgumentException.class, () -> dao.guardarProfesional("QA-TM-Persona", "Piscina", repetir('T', 41), "", null));
        assertThrows(IllegalArgumentException.class, () -> dao.guardarProfesional("QA-TM-Persona", "Piscina", "", repetir('c', 151), null));
    }

    @Test @DisplayName("TM-034 Impide vincular una cuenta a dos profesionales") @CasoPrueba(id="TM-034", tecnica="Tabla de decisión")
    void tm034() throws SQLException {
        int user = nuevoUsuario("duplicada", "MANTENIMIENTO", true);
        crearProfesional("PrimeraCuenta", "Piscina", user);
        assertThrows(SQLException.class, () -> dao.guardarProfesional("QA-TM-SegundaCuenta", "Piscina", "", "", user));
    }

    @Test @DisplayName("TM-035 Rechaza asociación con usuario inexistente") @CasoPrueba(id="TM-035", tecnica="Tabla de decisión")
    void tm035() {
        assertThrows(SQLException.class, () -> dao.guardarProfesional("QA-TM-UsuarioInexistente", "Piscina", "", "", Integer.MAX_VALUE));
    }

    @Test @DisplayName("TM-036 Crea orden correctiva en estado REPORTADA") @CasoPrueba(id="TM-036", tecnica="Clase de equivalencia")
    void tm036() throws SQLException {
        int id = crearOrdenValida(crearActivo("Correctiva"));
        assertEquals("REPORTADA", orden(id).estado());
    }

    @Test @DisplayName("TM-037 Crea orden preventiva en estado PROGRAMADA") @CasoPrueba(id="TM-037", tecnica="Clase de equivalencia")
    void tm037() throws SQLException {
        int id = crearOrden(crearActivo("Preventiva"), "Inspección", "PREVENTIVO", "Piscina", "MEDIA", "BAJO", false,
                "Revisar nivel de agua", "Inspección visual y medición", LocalDate.now().plusDays(7), "SEMANAL", new BigDecimal("20.00"), null, usuarioCreador());
        assertEquals("PROGRAMADA", orden(id).estado());
        assertEquals(LocalDate.now().plusDays(7), orden(id).fechaProgramada());
    }

    @Test @DisplayName("TM-038 Crea orden con responsable en estado ASIGNADA") @CasoPrueba(id="TM-038", tecnica="Tabla de decisión")
    void tm038() throws SQLException {
        int professional = crearProfesional("Asignado", "Plomería", null);
        int id = crearOrden(crearActivo("ConResponsable"), "Reparación", "CORRECTIVO", "Plomería", "ALTA", "MEDIO", false,
                "Reparar tubería", "Cambiar conexión", null, "NO_APLICA", new BigDecimal("15.00"), professional, usuarioCreador());
        assertEquals("ASIGNADA", orden(id).estado());
        assertEquals("QA-TM-Asignado", orden(id).responsable());
    }

    @Test @DisplayName("TM-039 Rechaza ID de activo cero o negativo") @CasoPrueba(id="TM-039", tecnica="Valor límite")
    void tm039() throws SQLException {
        assertThrows(IllegalArgumentException.class, () -> crearOrden(0, "Reparación", "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "Descripción", "Método", null, "NO_APLICA", BigDecimal.ZERO, null, usuarioCreador()));
        assertThrows(IllegalArgumentException.class, () -> crearOrden(-1, "Reparación", "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "Descripción", "Método", null, "NO_APLICA", BigDecimal.ZERO, null, usuarioCreador()));
    }

    @Test @DisplayName("TM-040 Rechaza ID de usuario creador no positivo") @CasoPrueba(id="TM-040", tecnica="Valor límite")
    void tm040() throws SQLException {
        int asset = crearActivo("CreadorInvalido");
        assertThrows(IllegalArgumentException.class, () -> crearOrden(asset, "Reparación", "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "Descripción", "Método", null, "NO_APLICA", BigDecimal.ZERO, null, 0));
    }

    @Test @DisplayName("TM-041 Rechaza un activo inexistente") @CasoPrueba(id="TM-041", tecnica="Clase de equivalencia")
    void tm041() throws SQLException {
        assertThrows(IllegalArgumentException.class, () -> crearOrden(Integer.MAX_VALUE, "Reparación", "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "Descripción", "Método", null, "NO_APLICA", BigDecimal.ZERO, null, usuarioCreador()));
    }

    @Test @DisplayName("TM-042 Rechaza un activo inactivo") @CasoPrueba(id="TM-042", tecnica="Tabla de decisión")
    void tm042() throws SQLException {
        int asset = crearActivo("Inactivo"); activarActivo(asset, false);
        assertThrows(IllegalArgumentException.class, () -> crearOrden(asset, "Reparación", "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "Descripción", "Método", null, "NO_APLICA", BigDecimal.ZERO, null, usuarioCreador()));
    }

    @Test @DisplayName("TM-043 Rechaza tipo de trabajo vacío") @CasoPrueba(id="TM-043", tecnica="Clase de equivalencia")
    void tm043() throws SQLException {
        int asset = crearActivo("TrabajoVacio");
        assertThrows(IllegalArgumentException.class, () -> crearOrden(asset, " ", "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "Descripción", "Método", null, "NO_APLICA", BigDecimal.ZERO, null, usuarioCreador()));
    }

    @Test @DisplayName("TM-044 Acepta 70 caracteres y rechaza 71 en tipo de trabajo") @CasoPrueba(id="TM-044", tecnica="Valor límite")
    void tm044() throws SQLException {
        int asset = crearActivo("LimiteTrabajo");
        int id = crearOrden(asset, repetir('T', 70), "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "Descripción", "Método", null, "NO_APLICA", BigDecimal.ZERO, null, usuarioCreador());
        assertEquals(70, orden(id).tipoTrabajo().length());
        assertThrows(IllegalArgumentException.class, () -> crearOrden(asset, repetir('T', 71), "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "Descripción", "Método", null, "NO_APLICA", BigDecimal.ZERO, null, usuarioCreador()));
    }

    @Test @DisplayName("TM-045 Rechaza plan fuera del catálogo") @CasoPrueba(id="TM-045", tecnica="Clase de equivalencia")
    void tm045() throws SQLException {
        int asset = crearActivo("PlanInvalido");
        assertThrows(IllegalArgumentException.class, () -> crearOrden(asset, "Revisión", "URGENTE", "Plomería", "MEDIA", "BAJO", false,
                "Descripción", "Método", null, "NO_APLICA", BigDecimal.ZERO, null, usuarioCreador()));
    }
}
