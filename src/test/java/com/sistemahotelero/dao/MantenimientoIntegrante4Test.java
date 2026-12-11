package com.sistemahotelero.dao;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ReportePruebasExtension.class)
class MantenimientoIntegrante4Test extends MantenimientoTestBase {

    @Test @DisplayName("TM-046 Rechaza especialidad vacía en la orden") @CasoPrueba(id="TM-046", tecnica="Clase de equivalencia")
    void tm046() throws SQLException {
        int asset = crearActivo("EspecialidadVacia");
        assertThrows(IllegalArgumentException.class, () -> crearOrden(asset, "Reparación", "CORRECTIVO", " ", "MEDIA", "BAJO", false,
                "Descripción", "Método", null, "NO_APLICA", BigDecimal.ZERO, null, usuarioCreador()));
    }

    @Test @DisplayName("TM-047 Rechaza prioridad fuera del catálogo") @CasoPrueba(id="TM-047", tecnica="Clase de equivalencia")
    void tm047() throws SQLException {
        int asset = crearActivo("PrioridadInvalida");
        assertThrows(IllegalArgumentException.class, () -> crearOrden(asset, "Reparación", "CORRECTIVO", "Plomería", "URGENTE", "BAJO", false,
                "Descripción", "Método", null, "NO_APLICA", BigDecimal.ZERO, null, usuarioCreador()));
    }

    @Test @DisplayName("TM-048 Rechaza nivel de riesgo fuera del catálogo") @CasoPrueba(id="TM-048", tecnica="Clase de equivalencia")
    void tm048() throws SQLException {
        int asset = crearActivo("RiesgoInvalido");
        assertThrows(IllegalArgumentException.class, () -> crearOrden(asset, "Reparación", "CORRECTIVO", "Plomería", "MEDIA", "EXTREMO", false,
                "Descripción", "Método", null, "NO_APLICA", BigDecimal.ZERO, null, usuarioCreador()));
    }

    @Test @DisplayName("TM-049 Rechaza descripción obligatoria vacía") @CasoPrueba(id="TM-049", tecnica="Clase de equivalencia")
    void tm049() throws SQLException {
        int asset = crearActivo("DescripcionVacia");
        assertThrows(IllegalArgumentException.class, () -> crearOrden(asset, "Reparación", "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                " ", "Método", null, "NO_APLICA", BigDecimal.ZERO, null, usuarioCreador()));
    }

    @Test @DisplayName("TM-050 Rechaza método de trabajo obligatorio vacío") @CasoPrueba(id="TM-050", tecnica="Clase de equivalencia")
    void tm050() throws SQLException {
        int asset = crearActivo("MetodoVacio");
        assertThrows(IllegalArgumentException.class, () -> crearOrden(asset, "Reparación", "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "Descripción", " ", null, "NO_APLICA", BigDecimal.ZERO, null, usuarioCreador()));
    }

    @Test @DisplayName("TM-051 Rechaza costo estimado negativo") @CasoPrueba(id="TM-051", tecnica="Valor límite")
    void tm051() throws SQLException {
        int asset = crearActivo("CostoNegativo");
        assertThrows(IllegalArgumentException.class, () -> crearOrden(asset, "Reparación", "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "Descripción", "Método", null, "NO_APLICA", new BigDecimal("-0.01"), null, usuarioCreador()));
    }

    @Test @DisplayName("TM-052 Rechaza costo estimado con más de dos decimales") @CasoPrueba(id="TM-052", tecnica="Valor límite")
    void tm052() throws SQLException {
        int asset = crearActivo("CostoDecimales");
        assertThrows(IllegalArgumentException.class, () -> crearOrden(asset, "Reparación", "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "Descripción", "Método", null, "NO_APLICA", new BigDecimal("1.001"), null, usuarioCreador()));
    }

    @Test @DisplayName("TM-053 Acepta costo estimado igual a cero") @CasoPrueba(id="TM-053", tecnica="Valor límite")
    void tm053() throws SQLException {
        int cero = crearOrden(crearActivo("CostoCeroAceptado"), "Inspección", "CORRECTIVO", "Plomería", "BAJA", "BAJO", false,
                "Descripción", "Método", null, "NO_APLICA", new BigDecimal("0.00"), null, usuarioCreador());
        assertEquals(0, orden(cero).costoEstimado().compareTo(BigDecimal.ZERO));
    }

    @Test @DisplayName("TM-054 Rechaza fecha faltante en mantenimiento preventivo") @CasoPrueba(id="TM-054", tecnica="Tabla de decisión")
    void tm054() throws SQLException {
        int asset = crearActivo("PreventivoSinFecha");
        assertThrows(IllegalArgumentException.class, () -> crearOrden(asset, "Inspección", "PREVENTIVO", "Piscina", "MEDIA", "BAJO", false,
                "Descripción", "Método", null, "SEMANAL", BigDecimal.ZERO, null, usuarioCreador()));
    }

    @Test @DisplayName("TM-055 Rechaza frecuencia NO_APLICA en preventivo") @CasoPrueba(id="TM-055", tecnica="Tabla de decisión")
    void tm055() throws SQLException {
        int asset = crearActivo("PreventivoFrecuenciaNA");
        assertThrows(IllegalArgumentException.class, () -> crearOrden(asset, "Inspección", "PREVENTIVO", "Piscina", "MEDIA", "BAJO", false,
                "Descripción", "Método", LocalDate.now().plusDays(2), "NO_APLICA", BigDecimal.ZERO, null, usuarioCreador()));
    }

    @Test @DisplayName("TM-056 Rechaza frecuencia recurrente en plan correctivo") @CasoPrueba(id="TM-056", tecnica="Tabla de decisión")
    void tm056() throws SQLException {
        int asset = crearActivo("CorrectivoFrecuencia");
        assertThrows(IllegalArgumentException.class, () -> crearOrden(asset, "Reparación", "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "Descripción", "Método", null, "SEMANAL", BigDecimal.ZERO, null, usuarioCreador()));
    }

    @Test @DisplayName("TM-057 Rechaza frecuencia fuera del catálogo") @CasoPrueba(id="TM-057", tecnica="Clase de equivalencia")
    void tm057() throws SQLException {
        int asset = crearActivo("FrecuenciaInvalida");
        assertThrows(IllegalArgumentException.class, () -> crearOrden(asset, "Inspección", "PREVENTIVO", "Piscina", "MEDIA", "BAJO", false,
                "Descripción", "Método", LocalDate.now().plusDays(2), "BIANUAL", BigDecimal.ZERO, null, usuarioCreador()));
    }

    @Test @DisplayName("TM-058 Rechaza responsable con especialidad distinta") @CasoPrueba(id="TM-058", tecnica="Tabla de decisión")
    void tm058() throws SQLException {
        int professional = crearProfesional("Electricista", "Electricidad", null);
        int asset = crearActivo("EspecialistaDistinto");
        assertThrows(IllegalArgumentException.class, () -> crearOrden(asset, "Reparación", "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "Descripción", "Método", null, "NO_APLICA", BigDecimal.ZERO, professional, usuarioCreador()));
    }

    @Test @DisplayName("TM-059 Rechaza profesional inactivo") @CasoPrueba(id="TM-059", tecnica="Tabla de decisión")
    void tm059() throws SQLException {
        int professional = crearProfesional("Inactivo", "Plomería", null);
        activarProfesional(professional, false);
        int asset = crearActivo("ProfesionalInactivo");
        assertThrows(IllegalArgumentException.class, () -> crearOrden(asset, "Reparación", "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "Descripción", "Método", null, "NO_APLICA", BigDecimal.ZERO, professional, usuarioCreador()));
    }

    @Test @DisplayName("TM-060 Rechaza ID de profesional inexistente") @CasoPrueba(id="TM-060", tecnica="Tabla de decisión")
    void tm060() throws SQLException {
        int asset = crearActivo("ProfesionalInexistente");
        assertThrows(IllegalArgumentException.class, () -> crearOrden(asset, "Reparación", "CORRECTIVO", "Plomería", "MEDIA", "BAJO", false,
                "Descripción", "Método", null, "NO_APLICA", BigDecimal.ZERO, Integer.MAX_VALUE, usuarioCreador()));
    }
}
