package com.sistemahotelero.dao;

import com.sistemahotelero.config.Database;
import com.sistemahotelero.model.Usuario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UsuarioDao {
    public record Credenciales(Usuario usuario, String hash, boolean activo) {}

    public Credenciales buscarCredenciales(String nombreUsuario) throws SQLException {
        String sql = "SELECT u.id_usuario, u.nombre_usuario, u.contrasena_hash, " +
                "CONCAT_WS(' ', u.primer_nombre, u.segundo_nombre, u.primer_apellido, u.segundo_apellido) AS nombre_completo, " +
                "u.activo, r.nombre_rol FROM usuarios u INNER JOIN roles r ON r.id_rol = u.id_rol " +
                "WHERE u.nombre_usuario = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, nombreUsuario);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return null;
                Usuario usuario = new Usuario(result.getInt("id_usuario"), result.getString("nombre_usuario"),
                        result.getString("nombre_completo"), result.getString("nombre_rol"));
                return new Credenciales(usuario, result.getString("contrasena_hash"), result.getBoolean("activo"));
            }
        }
    }

    public void actualizarUltimoAcceso(int idUsuario) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE usuarios SET ultimo_acceso = NOW() WHERE id_usuario = ?")) {
            statement.setInt(1, idUsuario);
            statement.executeUpdate();
        }
    }

    public String obtenerHash(int idUsuario) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT contrasena_hash FROM usuarios WHERE id_usuario=?")) {
            statement.setInt(1, idUsuario);
            try (ResultSet result = statement.executeQuery()) { return result.next() ? result.getString(1) : null; }
        }
    }

    public void actualizarClave(int idUsuario, String hash) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement("UPDATE usuarios SET contrasena_hash=? WHERE id_usuario=?")) {
            statement.setString(1, hash); statement.setInt(2, idUsuario); statement.executeUpdate();
        }
    }
}
