package com.sistemahotelero.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Base común para pruebas de integración. La URL puede apuntar al esquema local del proyecto o a uno de pruebas. */
public abstract class ReservasTestBase {
    private static final String URL = testUrl();
    private static final String USER = requerido("HOTEL_DB_USER");
    private static final String PASSWORD = passwordFromEnvironment();

    protected Connection abrirConexionPruebas() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    private static String testUrl() {
        String url = requerido("HOTEL_DB_URL");
        String jdbcPrefix = "jdbc:mysql://";
        int databaseStart = url.indexOf('/', jdbcPrefix.length());
        int queryStart = url.indexOf('?', databaseStart + 1);
        String database = databaseStart < 0 ? "" : url.substring(databaseStart + 1,
                queryStart < 0 ? url.length() : queryStart);
        if (!url.startsWith(jdbcPrefix) || database.isBlank()) {
            throw new IllegalStateException("HOTEL_DB_URL debe ser una URL JDBC de MySQL que indique la base de datos.");
        }
        if (!database.matches("(?i)^(?:sistema_hotelero|[a-z0-9_]+_(?:test|pruebas)|(?:test|pruebas)_[a-z0-9_]+|hotelsys_qa_reserva_codex_20261204)$")) {
            throw new IllegalStateException("Pruebas bloqueadas: HOTEL_DB_URL debe apuntar a sistema_hotelero o a una BD de pruebas autorizada.");
        }
        return url;
    }

    private static String requerido(String variable) {
        String value = System.getenv(variable);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Define la variable de entorno " + variable + " para ejecutar pruebas de integración.");
        }
        return value.trim();
    }

    private static String passwordFromEnvironment() {
        String value = System.getenv("HOTEL_DB_PASSWORD");
        return value == null ? "" : value;
    }
}
