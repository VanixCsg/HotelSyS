package com.sistemahotelero.model;

import java.math.BigDecimal;

public record DashboardResumen(int totalHabitaciones, int disponibles, int ocupadas, int mantenimiento,
                               int reservasHoy, int pendientes, int confirmadas,
                               BigDecimal ingresosDia, BigDecimal ingresosSemana, BigDecimal ingresosMes) {}
