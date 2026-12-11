package com.sistemahotelero.ui;

import java.sql.SQLException;
import java.util.Locale;

/** Convierte detalles técnicos en mensajes breves y claros para el usuario. */
final class UiMessages {
    private UiMessages() {}

    static String forProblem(Throwable problem) {
        if (problem instanceof NumberFormatException) {
            return "Revisa los campos numéricos. Escribe números válidos e inténtalo de nuevo.";
        }
        if (problem instanceof IllegalArgumentException && problem.getMessage() != null && !problem.getMessage().isBlank()) {
            return problem.getMessage();
        }
        if (problem instanceof SQLException sql) {
            String details = sqlDetails(sql);
            String state = sql.getSQLState() == null ? "" : sql.getSQLState();
            int code = sql.getErrorCode();
            if (state.startsWith("08") || code == 0 || code == 1042
                    || containsAny(details, "communications link failure", "connection refused", "no packets from the server", "connection timed out", "unknown host")) {
                return "No se pudo conectar con MySQL. Revisa que XAMPP esté iniciado y vuelve a intentarlo.";
            }
            if (code == 1045 || "28000".equals(state) || containsAny(details, "access denied", "authentication failed")) {
                return "No se pudo acceder a la base de datos. Revisa la configuración de conexión.";
            }
            if (code == 1049 || containsAny(details, "unknown database", "doesn't exist")) {
                return "No se encontró la base de datos configurada. Revisa su nombre e inténtalo de nuevo.";
            }
            return "No se pudo completar la operación con la base de datos. Inténtalo de nuevo.";
        }
        return "No se pudo completar la acción. Revisa los datos e inténtalo de nuevo.";
    }

    private static String sqlDetails(SQLException sql) {
        StringBuilder details = new StringBuilder();
        for (SQLException current = sql; current != null; current = current.getNextException()) {
            if (current.getMessage() != null) details.append(' ').append(current.getMessage());
            if (current.getCause() != null && current.getCause().getMessage() != null) {
                details.append(' ').append(current.getCause().getMessage());
            }
        }
        return details.toString().toLowerCase(Locale.ROOT);
    }

    private static boolean containsAny(String text, String... fragments) {
        for (String fragment : fragments) if (text.contains(fragment)) return true;
        return false;
    }
}
