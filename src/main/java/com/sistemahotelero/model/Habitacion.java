package com.sistemahotelero.model;

import java.math.BigDecimal;

public record Habitacion(int id, String numero, int tipoId, String tipo, int capacidad, BigDecimal precio,
                         int estadoId, String estado, String descripcion) {
    @Override public String toString() { return "Hab. " + numero + " · " + tipo; }
}
