package com.sistemahotelero.dao;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ComparadorCiclos {
    private static final List<String> TECNICAS = List.of("Clase de equivalencia", "Valor límite", "Tabla de decisión");
    private record Totales(long ejecutados, long aprobados) {
        String porcentaje() { return ejecutados == 0 ? "N/A" : String.format(Locale.ROOT, "%.2f%%", aprobados * 100.0 / ejecutados); }
    }

    private ComparadorCiclos() {}

    public static void main(String[] args) throws IOException {
        Map<String, Totales> first = leer(Path.of("target", "resultados_ciclo1.csv"));
        Map<String, Totales> second = leer(Path.of("target", "resultados_ciclo2.csv"));
        System.out.println("COMPARACIÓN DE CICLOS");
        System.out.printf("%-25s | %-34s | %-34s | %-14s%n", "Técnica", "1ª vez", "2ª vez", "Mejora");
        System.out.println("-".repeat(116));
        for (String tecnica : TECNICAS) {
            Totales a = first.getOrDefault(tecnica, new Totales(0, 0));
            Totales b = second.getOrDefault(tecnica, new Totales(0, 0));
            System.out.printf("%-25s | %-34s | %-34s | %-14s%n", tecnica,
                    format(a), format(b), mejora(a, b));
        }
        Totales all1 = aggregate(first.values());
        Totales all2 = aggregate(second.values());
        System.out.println("PROM-GENERAL | 1ª vez: " + all1.porcentaje() + " | 2ª vez: " + all2.porcentaje());
        System.out.println("RANGO-MEJORA (ciclo 2 menos ciclo 1): " + mejora(all1, all2));
    }

    private static String format(Totales t) {
        return t.ejecutados() + " ejecutados, " + t.aprobados() + " aprobados (" + t.porcentaje() + ")";
    }

    private static String mejora(Totales first, Totales second) {
        if (first.ejecutados() == 0 || second.ejecutados() == 0) return "N/A";
        double delta = second.aprobados() * 100.0 / second.ejecutados() - first.aprobados() * 100.0 / first.ejecutados();
        return String.format(Locale.ROOT, "%+.2f pp", delta);
    }

    private static Totales aggregate(Iterable<Totales> entries) {
        long run=0, passed=0;
        for (Totales value : entries) { run += value.ejecutados(); passed += value.aprobados(); }
        return new Totales(run, passed);
    }

    private static Map<String, Totales> leer(Path file) throws IOException {
        List<String> lines=Files.readAllLines(file, StandardCharsets.UTF_8);
        Map<String, long[]> counters=new LinkedHashMap<>();
        for (int i=1;i<lines.size();i++) {
            List<String> row=parseCsv(lines.get(i));
            if (row.size()<3) continue;
            String technique=row.get(1), status=row.get(2);
            if (!status.equals("APROBADO") && !status.equals("FALLIDO")) continue;
            long[] n=counters.computeIfAbsent(technique,key->new long[2]);
            n[0]++; if(status.equals("APROBADO")) n[1]++;
        }
        Map<String, Totales> result=new LinkedHashMap<>();
        counters.forEach((key,value)->result.put(key,new Totales(value[0],value[1])));
        return result;
    }

    private static List<String> parseCsv(String line) {
        List<String> cells=new ArrayList<>(); StringBuilder cell=new StringBuilder(); boolean quoted=false;
        for(int i=0;i<line.length();i++) {
            char ch=line.charAt(i);
            if(ch=='"') {
                if(quoted && i+1<line.length() && line.charAt(i+1)=='"') { cell.append('"'); i++; }
                else quoted=!quoted;
            } else if(ch==',' && !quoted) { cells.add(cell.toString()); cell.setLength(0); }
            else cell.append(ch);
        }
        cells.add(cell.toString()); return cells;
    }
}
