package com.sistemahotelero.dao;

import com.sistemahotelero.config.Database;
import com.sistemahotelero.model.DashboardResumen;
import com.sistemahotelero.model.OcupacionActual;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class DashboardDao {
    public DashboardResumen obtenerResumen() throws SQLException {
        int total = 0, disponibles = 0, ocupadas = 0, mantenimiento = 0;
        String habitacionesSql = "SELECT nombre_estado, cantidad FROM vista_resumen_habitaciones";
        String reservasSql = "SELECT (SELECT COUNT(*) FROM reservas WHERE DATE(fecha_creacion)=CURDATE()) hoy, " +
                "(SELECT COUNT(*) FROM reservas r INNER JOIN estados_reserva er ON er.id_estado_reserva=r.id_estado_reserva WHERE er.nombre_estado='Pendiente') pendientes, " +
                "(SELECT COUNT(*) FROM reservas r INNER JOIN estados_reserva er ON er.id_estado_reserva=r.id_estado_reserva WHERE er.nombre_estado='Confirmada') confirmadas";
        String ingresosSql = "SELECT IFNULL((SELECT SUM(monto) FROM pagos WHERE DATE(fecha_pago)=CURDATE()),0) dia, " +
                "IFNULL((SELECT SUM(monto) FROM pagos WHERE YEARWEEK(fecha_pago,1)=YEARWEEK(CURDATE(),1)),0) semana, " +
                "IFNULL((SELECT SUM(monto) FROM pagos WHERE YEAR(fecha_pago)=YEAR(CURDATE()) AND MONTH(fecha_pago)=MONTH(CURDATE())),0) mes";
        try (Connection connection = Database.getConnection(); Statement statement = connection.createStatement()) {
            try (ResultSet rs = statement.executeQuery(habitacionesSql)) {
                while (rs.next()) {
                    int cantidad = rs.getInt("cantidad");
                    total += cantidad;
                    switch (rs.getString("nombre_estado")) {
                        case "Disponible" -> disponibles = cantidad;
                        case "Ocupada" -> ocupadas = cantidad;
                        case "En mantenimiento", "Pendiente de limpieza" -> mantenimiento += cantidad;
                    }
                }
            }
            int hoy, pendientes, confirmadas;
            try (ResultSet rs = statement.executeQuery(reservasSql)) {
                rs.next(); hoy = rs.getInt("hoy"); pendientes = rs.getInt("pendientes"); confirmadas = rs.getInt("confirmadas");
            }
            BigDecimal dia, semana, mes;
            try (ResultSet rs = statement.executeQuery(ingresosSql)) {
                rs.next(); dia = rs.getBigDecimal("dia"); semana = rs.getBigDecimal("semana"); mes = rs.getBigDecimal("mes");
            }
            return new DashboardResumen(total, disponibles, ocupadas, mantenimiento, hoy, pendientes, confirmadas, dia, semana, mes);
        }
    }

    public List<OcupacionActual> obtenerOcupacionActual() throws SQLException {
        String sql = "SELECT h.numero_habitacion, th.nombre_tipo, CONCAT(c.nombre,' ',c.apellido) nombre_cliente, r.fecha_salida " +
                "FROM reservas r INNER JOIN detalle_reserva dr ON dr.id_reserva=r.id_reserva " +
                "INNER JOIN habitaciones h ON h.id_habitacion=dr.id_habitacion " +
                "INNER JOIN tipos_habitacion th ON th.id_tipo_habitacion=h.id_tipo_habitacion " +
                "INNER JOIN clientes c ON c.id_cliente=r.id_cliente " +
                "INNER JOIN estados_reserva er ON er.id_estado_reserva=r.id_estado_reserva " +
                "WHERE er.nombre_estado='En curso' ORDER BY r.fecha_salida";
        List<OcupacionActual> ocupaciones = new ArrayList<>();
        try (Connection connection = Database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) ocupaciones.add(new OcupacionActual(rs.getString("numero_habitacion"), rs.getString("nombre_tipo"),
                    rs.getString("nombre_cliente"), rs.getDate("fecha_salida").toLocalDate()));
        }
        return ocupaciones;
    }
}
