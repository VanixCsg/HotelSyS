package com.sistemahotelero.dao;

import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestWatcher;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class ReportePruebasExtension implements TestWatcher, AfterAllCallback {
    private static final ExtensionContext.Namespace NAMESPACE = ExtensionContext.Namespace.create(ReportePruebasExtension.class);
    private static final String RESULTS_KEY = "casos";
    private static final List<String> TECNICAS = List.of("Clase de equivalencia", "Valor límite", "Tabla de decisión");

    private record Resultado(String id, String tecnica, String estado, String detalle) {
        boolean ejecutado() { return estado.equals("APROBADO") || estado.equals("FALLIDO"); }
        double porcentaje() { return estado.equals("APROBADO") ? 100.0 : 0.0; }
    }

    @Override public void testSuccessful(ExtensionContext context) { registrar(context, "APROBADO", ""); }

    @Override public void testFailed(ExtensionContext context, Throwable cause) {
        registrar(context, "FALLIDO", cause == null ? "Fallo sin detalle" : cause.getClass().getSimpleName() + ": " + safeMessage(cause));
    }

    @Override public void testAborted(ExtensionContext context, Throwable cause) {
        registrar(context, "ABORTADO", cause == null ? "Prueba abortada" : safeMessage(cause));
    }

    @Override public void testDisabled(ExtensionContext context, Optional<String> reason) {
        registrar(context, "NO EJECUTADO", reason.orElse("Deshabilitado"));
    }

    @SuppressWarnings("unchecked")
    private void registrar(ExtensionContext context, String estado, String detalle) {
        CasoPrueba caso = context.getRequiredTestMethod().getAnnotation(CasoPrueba.class);
        if (caso == null) return;
        List<Resultado> results = (List<Resultado>) context.getRoot().getStore(NAMESPACE)
                .getOrComputeIfAbsent(RESULTS_KEY, key -> new ArrayList<Resultado>(), List.class);
        Resultado result = new Resultado(caso.id(), caso.tecnica(), estado, detalle.replace('\n', ' ').replace('\r', ' '));
        synchronized (results) { results.add(result); }
        System.out.printf("%s | %s | %s%s%n", result.id(), result.tecnica(), result.estado(),
                result.detalle().isBlank() ? "" : " | " + result.detalle());
    }

    @SuppressWarnings("unchecked")
    @Override public void afterAll(ExtensionContext context) throws IOException {
        List<Resultado> stored = (List<Resultado>) context.getRoot().getStore(NAMESPACE).get(RESULTS_KEY);
        List<Resultado> results = stored == null ? List.of() : new ArrayList<>(stored);
        results.sort((a, b) -> a.id().compareTo(b.id()));

        Map<String, List<Resultado>> byTechnique = new LinkedHashMap<>();
        for (String technique : TECNICAS) byTechnique.put(technique, new ArrayList<>());
        for (Resultado result : results) byTechnique.computeIfAbsent(result.tecnica(), key -> new ArrayList<>()).add(result);

        System.out.println();
        System.out.println("RESUMEN DE PRUEBAS POR TÉCNICA");
        System.out.printf("%-25s | %-10s | %-10s | %-12s%n", "Técnica", "Ejecutados", "Aprobados", "Aprobación");
        System.out.println("-".repeat(67));
        for (Map.Entry<String, List<Resultado>> entry : byTechnique.entrySet()) {
            List<Resultado> executed = entry.getValue().stream().filter(Resultado::ejecutado).toList();
            long passed = executed.stream().filter(r -> r.estado().equals("APROBADO")).count();
            System.out.printf("%-25s | %-10d | %-10d | %-12s%n", entry.getKey(), executed.size(), passed,
                    porcentaje(passed, executed.size()));
        }
        long executed = results.stream().filter(Resultado::ejecutado).count();
        long passed = results.stream().filter(r -> r.estado().equals("APROBADO")).count();
        System.out.printf("PROM-GENERAL: %s (%d aprobados de %d ejecutados)%n", porcentaje(passed, executed), passed, executed);

        String cycleText = System.getProperty("ciclo", "1").trim();
        if (!cycleText.matches("[1-9][0-9]*")) throw new IllegalArgumentException("-Dciclo debe ser un entero positivo.");
        Path output = Path.of("target", "resultados_ciclo" + cycleText + ".csv");
        Files.createDirectories(output.getParent());
        StringBuilder csv = new StringBuilder("id,técnica,resultado,porcentaje,detalle\r\n");
        for (Resultado result : results) {
            String percent = result.ejecutado() ? String.format(Locale.ROOT, "%.2f%%", result.porcentaje()) : "";
            csv.append(csv(result.id())).append(',').append(csv(result.tecnica())).append(',')
                    .append(csv(result.estado())).append(',').append(csv(percent)).append(',')
                    .append(csv(result.detalle())).append("\r\n");
        }
        Files.writeString(output, csv, StandardCharsets.UTF_8);
        System.out.println("CSV generado: " + output);
    }

    private static String porcentaje(long aprobados, long ejecutados) {
        return ejecutados == 0 ? "N/A" : String.format(Locale.ROOT, "%.2f%%", aprobados * 100.0 / ejecutados);
    }

    private static String csv(String value) {
        String safe = value == null ? "" : value;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    private static String safeMessage(Throwable cause) {
        String message = cause.getMessage();
        return (message == null || message.isBlank() ? cause.toString() : message).replace('\n', ' ').replace('\r', ' ');
    }
}
