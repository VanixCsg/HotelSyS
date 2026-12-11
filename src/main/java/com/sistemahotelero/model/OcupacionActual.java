package com.sistemahotelero.model;

import java.time.LocalDate;

public record OcupacionActual(String habitacion, String tipo, String huesped, LocalDate fechaSalida) {}
