package com.sistemahotelero.service;

public final class LoginRateLimitException extends RuntimeException {
    public LoginRateLimitException(int seconds) {
        super("Por seguridad, espera " + seconds + " segundos antes de volver a intentarlo.");
    }
}
