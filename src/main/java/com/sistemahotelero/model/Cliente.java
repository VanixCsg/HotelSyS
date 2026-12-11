package com.sistemahotelero.model;

public record Cliente(int id, String nombre, String apellido, String documento, String nacionalidad,
                     String telefono, String correo, String direccion) {
    public String nombreCompleto() { return (nombre + " " + apellido).trim(); }
}
