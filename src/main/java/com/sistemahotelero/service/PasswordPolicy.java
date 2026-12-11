package com.sistemahotelero.service;

import java.nio.charset.StandardCharsets;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;

/** Shared password rules for newly created credentials and password changes. */
public final class PasswordPolicy {
    public static final int MIN_LENGTH = 12;
    public static final int MAX_LENGTH = 72;

    private PasswordPolicy() {}

    public static String problem(char[] password) {
        if (password == null || password.length < MIN_LENGTH || password.length > MAX_LENGTH
                || utf8Length(password) > MAX_LENGTH) {
            return "La contraseña debe tener al menos 12 caracteres y un máximo de 72 bytes UTF-8.";
        }
        boolean letter = false;
        boolean number = false;
        for (char character : password) {
            letter |= Character.isLetter(character);
            number |= Character.isDigit(character);
        }
        return letter && number ? null : "Incluye al menos una letra y un número.";
    }

    private static int utf8Length(char[] password) {
        ByteBuffer encoded = null;
        try {
            encoded = StandardCharsets.UTF_8.newEncoder().encode(CharBuffer.wrap(password));
            return encoded.remaining();
        } catch (CharacterCodingException invalidUnicode) {
            return MAX_LENGTH + 1;
        } finally {
            if (encoded != null && encoded.hasArray()) java.util.Arrays.fill(encoded.array(), (byte) 0);
        }
    }
}
