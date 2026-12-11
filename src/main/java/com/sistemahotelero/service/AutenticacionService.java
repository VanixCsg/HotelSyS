package com.sistemahotelero.service;

import com.sistemahotelero.dao.UsuarioDao;
import com.sistemahotelero.model.Usuario;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.SQLException;

public class AutenticacionService {
    private final UsuarioDao usuarioDao = new UsuarioDao();

    public Usuario iniciarSesion(String nombreUsuario, char[] password) throws SQLException {
        if (nombreUsuario == null || !nombreUsuario.matches("[A-Za-z0-9._-]{4,20}")
                || password == null || password.length == 0 || password.length > 100) return null;
        int seconds = LoginAttemptGuard.secondsRemaining(nombreUsuario);
        if (seconds > 0) throw new LoginRateLimitException(seconds);
        UsuarioDao.Credenciales credenciales = usuarioDao.buscarCredenciales(nombreUsuario);
        if (credenciales == null || !credenciales.activo()) {
            LoginAttemptGuard.failed(nombreUsuario);
            return null;
        }
        if (credenciales.hash() == null || credenciales.hash().isBlank()) {
            LoginAttemptGuard.failed(nombreUsuario);
            return null;
        }
        String texto = new String(password);
        try {
            if (!BCrypt.checkpw(texto, credenciales.hash())) {
                LoginAttemptGuard.failed(nombreUsuario);
                return null;
            }
        } catch (IllegalArgumentException malformedHash) {
            LoginAttemptGuard.failed(nombreUsuario);
            return null;
        }
        LoginAttemptGuard.succeeded(nombreUsuario);
        usuarioDao.actualizarUltimoAcceso(credenciales.usuario().id());
        return credenciales.usuario();
    }

    public boolean cambiarClave(int idUsuario, char[] actual, char[] nueva) throws SQLException {
        String problem = PasswordPolicy.problem(nueva);
        if (problem != null) throw new IllegalArgumentException(problem);
        String hash = usuarioDao.obtenerHash(idUsuario);
        if (hash == null || !BCrypt.checkpw(new String(actual), hash)) return false;
        usuarioDao.actualizarClave(idUsuario, BCrypt.hashpw(new String(nueva), BCrypt.gensalt(11)));
        return true;
    }
}
