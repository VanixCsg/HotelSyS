package com.sistemahotelero.dao;

import com.sistemahotelero.model.Habitacion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ReportePruebasExtension.class)
class CrearReservaTest extends ReservasTestBase {
    private final HotelOperationsDao dao = new HotelOperationsDao();
    private LocalDate hoy;

    @BeforeEach
    void limpiarReservasQa() throws SQLException {
        hoy = LocalDate.now();
        try (Connection connection = abrirConexionPruebas()) {
            connection.setAutoCommit(false);
            try {
                String qaClients = "SELECT id_cliente FROM clientes WHERE documento_identidad IN ('QA-RES-0001','QA-RES-0002')";
                try (PreparedStatement deleteDetails = connection.prepareStatement(
                        "DELETE dr FROM detalle_reserva dr JOIN reservas r ON r.id_reserva=dr.id_reserva " +
                                "WHERE r.id_cliente IN (" + qaClients + ")")) {
                    deleteDetails.executeUpdate();
                }
                try (PreparedStatement deleteReservations = connection.prepareStatement(
                        "DELETE FROM reservas WHERE id_cliente IN (" + qaClients + ")")) {
                    deleteReservations.executeUpdate();
                }
                try (PreparedStatement restoreRooms = connection.prepareStatement(
                        "UPDATE habitaciones SET id_estado_habitacion=(SELECT id_estado_habitacion FROM estados_habitacion " +
                                "WHERE nombre_estado='Disponible') WHERE numero_habitacion IN ('QA-SEN-01','QA-DOB-01','QA-FAM-01')")) {
                    restoreRooms.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        }
    }

    @Test
    @DisplayName("TC-001 Crear reserva válida")
    @CasoPrueba(id="TC-001", tecnica="Clase de equivalencia")
    void tc001CrearReservaValida() throws SQLException {
        int id = dao.crearReserva(clienteId("QA-RES-0001"), hoy.plusDays(1), hoy.plusDays(3), 2,
                new BigDecimal("0.00"), "Prueba", room("QA-DOB-01").id(), userId());
        assertTrue(id > 0, "crearReserva debe devolver un ID positivo");
        assertEquals("Pendiente", reservationStatus(id));
        assertEquals("Reservada", roomStatus("QA-DOB-01"));
    }

    @Test
    @DisplayName("TC-003 Entrada igual a hoy aceptada")
    @CasoPrueba(id="TC-003", tecnica="Valor límite")
    void tc003EntradaHoy() {
        var estimate = dao.estimarReserva(hoy, hoy.plusDays(1), room("QA-DOB-01"), new BigDecimal("0.00"));
        assertEquals(1, estimate.noches());
        assertMoney("85.60", estimate.total());
    }

    @Test
    @DisplayName("TC-004 Entrada anterior a hoy rechazada")
    @CasoPrueba(id="TC-004", tecnica="Valor límite")
    void tc004EntradaAyer() {
        assertThrows(IllegalArgumentException.class,
                () -> dao.estimarReserva(hoy.minusDays(1), hoy.plusDays(1), room("QA-DOB-01"), new BigDecimal("0.00")));
    }

    @Test
    @DisplayName("TC-005 Salida igual a entrada rechazada")
    @CasoPrueba(id="TC-005", tecnica="Valor límite")
    void tc005FechasIguales() {
        assertThrows(IllegalArgumentException.class,
                () -> dao.estimarReserva(hoy.plusDays(1), hoy.plusDays(1), room("QA-DOB-01"), new BigDecimal("0.00")));
    }

    @Test
    @DisplayName("TC-008 Familiar rechaza menos de cuatro huéspedes")
    @CasoPrueba(id="TC-008", tecnica="Valor límite")
    void tc008FamiliarMinimoHuespedes() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> crear("QA-RES-0001", "QA-FAM-01", hoy.plusDays(40), hoy.plusDays(42), 3, "0.00", "TC-008"));
        assertEquals("Este tipo de habitación requiere un mínimo de 4 huéspedes.", error.getMessage());
    }

    @Test
    @DisplayName("TC-010 Sencilla rechaza más de un huésped")
    @CasoPrueba(id="TC-010", tecnica="Valor límite")
    void tc010SencillaMaximoHuespedes() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> crear("QA-RES-0001", "QA-SEN-01", hoy.plusDays(50), hoy.plusDays(52), 2, "0.00", "TC-010"));
        assertTrue(error.getMessage().contains("La capacidad máxima de esta habitación es de 1 huésped"), error.getMessage());
    }

    @Test
    @DisplayName("TC-012 Descuento con tres decimales rechazado")
    @CasoPrueba(id="TC-012", tecnica="Valor límite")
    void tc012DescuentoTresDecimales() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> dao.estimarReserva(hoy.plusDays(1), hoy.plusDays(2), room("QA-SEN-01"), new BigDecimal("1.001")));
        assertEquals("El descuento solo acepta hasta 2 decimales.", error.getMessage());
    }

    @Test
    @DisplayName("TC-013 Descuento igual al estimado aceptado")
    @CasoPrueba(id="TC-013", tecnica="Valor límite")
    void tc013DescuentoIgualEstimado() {
        var estimate = dao.estimarReserva(hoy.plusDays(1), hoy.plusDays(2), room("QA-SEN-01"), new BigDecimal("53.50"));
        assertMoney("0.00", estimate.total());
    }

    @Test
    @DisplayName("TC-014 Descuento superior al estimado rechazado")
    @CasoPrueba(id="TC-014", tecnica="Valor límite")
    void tc014DescuentoMayorEstimado() {
        assertThrows(IllegalArgumentException.class,
                () -> dao.estimarReserva(hoy.plusDays(1), hoy.plusDays(2), room("QA-SEN-01"), new BigDecimal("53.51")));
    }

    @Test
    @DisplayName("TC-015 Cálculo de tres noches e ITBMS")
    @CasoPrueba(id="TC-015", tecnica="Clase de equivalencia")
    void tc015CalculoTotal() {
        var estimate = dao.estimarReserva(hoy.plusDays(1), hoy.plusDays(4), room("QA-SEN-01"), new BigDecimal("0.00"));
        assertEquals(3, estimate.noches());
        assertMoney("150.00", estimate.subtotal());
        assertMoney("10.50", estimate.impuesto());
        assertMoney("160.50", estimate.total());
    }

    @Test
    @DisplayName("TC-016 Cliente con reserva activa superpuesta")
    @CasoPrueba(id="TC-016", tecnica="Tabla de decisión")
    void tc016SolapamientoDelCliente() throws SQLException {
        crear("QA-RES-0001", "QA-DOB-01", hoy.plusDays(60), hoy.plusDays(63), 2, "0.00", "Reserva base TC-016");
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> crear("QA-RES-0001", "QA-SEN-01", hoy.plusDays(61), hoy.plusDays(64), 1, "0.00", "TC-016"));
        assertTrue(error.getMessage().contains("ya tiene una reserva activa que se cruza"), error.getMessage());
    }

    @Test
    @DisplayName("TC-019 Habitación con reserva activa no disponible")
    @CasoPrueba(id="TC-019", tecnica="Tabla de decisión")
    void tc019HabitacionOcupadaEnFechas() throws SQLException {
        crear("QA-RES-0002", "QA-DOB-01", hoy.plusDays(80), hoy.plusDays(82), 2, "0.00", "Reserva base TC-019");
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> crear("QA-RES-0001", "QA-DOB-01", hoy.plusDays(80), hoy.plusDays(82), 2, "0.00", "TC-019"));
        assertEquals("La habitación ya no está disponible para esas fechas.", error.getMessage());
    }

    private int crear(String documento, String numeroHabitacion, LocalDate entrada, LocalDate salida,
                      int huespedes, String descuento, String observaciones) throws SQLException {
        return dao.crearReserva(clienteId(documento), entrada, salida, huespedes,
                new BigDecimal(descuento), observaciones, room(numeroHabitacion).id(), userId());
    }

    private int clienteId(String documento) throws SQLException {
        try (Connection c=abrirConexionPruebas(); PreparedStatement s=c.prepareStatement(
                "SELECT id_cliente FROM clientes WHERE documento_identidad=? AND activo=1")) {
            s.setString(1, documento);
            try (ResultSet r=s.executeQuery()) {
                assertTrue(r.next(), "No existe el cliente activo " + documento + "; prepara src/test/resources/sql/reservas_test_data.sql");
                return r.getInt(1);
            }
        }
    }

    private Habitacion room(String number) {
        try (Connection c=abrirConexionPruebas(); PreparedStatement s=c.prepareStatement(
                "SELECT h.id_habitacion,h.numero_habitacion,h.id_tipo_habitacion,t.nombre_tipo,h.capacidad,"+
                        "h.precio_noche,h.id_estado_habitacion,e.nombre_estado,h.descripcion " +
                        "FROM habitaciones h JOIN tipos_habitacion t ON t.id_tipo_habitacion=h.id_tipo_habitacion " +
                        "JOIN estados_habitacion e ON e.id_estado_habitacion=h.id_estado_habitacion WHERE h.numero_habitacion=?")) {
            s.setString(1, number);
            try (ResultSet r=s.executeQuery()) {
                if (!r.next()) throw new AssertionError("No existe la habitación " + number + "; prepara src/test/resources/sql/reservas_test_data.sql");
                return new Habitacion(r.getInt(1),r.getString(2),r.getInt(3),r.getString(4),r.getInt(5),
                        r.getBigDecimal(6),r.getInt(7),r.getString(8),r.getString(9));
            }
        } catch (SQLException ex) { throw new AssertionError("No se pudo leer la habitación de prueba " + number, ex); }
    }

    private int userId() throws SQLException {
        try (Connection c=abrirConexionPruebas(); PreparedStatement s=c.prepareStatement(
                "SELECT id_usuario FROM usuarios WHERE nombre_usuario='qa_reservas' AND activo=1")) {
            try (ResultSet r=s.executeQuery()) {
                assertTrue(r.next(), "No existe el usuario qa_reservas; prepara src/test/resources/sql/reservas_test_data.sql");
                return r.getInt(1);
            }
        }
    }

    private String reservationStatus(int id) throws SQLException {
        try (Connection c=abrirConexionPruebas(); PreparedStatement s=c.prepareStatement(
                "SELECT e.nombre_estado FROM reservas r JOIN estados_reserva e ON e.id_estado_reserva=r.id_estado_reserva WHERE r.id_reserva=?")) {
            s.setInt(1,id);
            try (ResultSet r=s.executeQuery()) { assertTrue(r.next()); return r.getString(1); }
        }
    }

    private String roomStatus(String number) throws SQLException {
        try (Connection c=abrirConexionPruebas(); PreparedStatement s=c.prepareStatement(
                "SELECT e.nombre_estado FROM habitaciones h JOIN estados_habitacion e ON e.id_estado_habitacion=h.id_estado_habitacion WHERE h.numero_habitacion=?")) {
            s.setString(1,number);
            try (ResultSet r=s.executeQuery()) { assertTrue(r.next()); return r.getString(1); }
        }
    }

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), "Importe distinto al esperado");
    }
}
