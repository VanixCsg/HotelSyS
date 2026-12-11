package com.sistemahotelero.model;

public record Usuario(int id, String nombreUsuario, String nombreCompleto, String nombreRol) {
    public boolean tieneRol(String rol) {
        return nombreRol != null && nombreRol.equalsIgnoreCase(rol);
    }

    @Override
    public String toString() {
        return nombreCompleto + " (" + nombreRol + ")";
    }
}
