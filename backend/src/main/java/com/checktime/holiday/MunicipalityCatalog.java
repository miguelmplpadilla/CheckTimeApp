package com.checktime.holiday;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Catalogo en memoria de los municipios de Espana (fichero del INE en {@code data/municipios.tsv}). */
@Component
public class MunicipalityCatalog {

    /** El INE pone el articulo al final: "Rozas de Madrid, Las", "Coruña, A", "Ametlla del Vallès, L'". */
    private static final Pattern TRAILING_ARTICLE = Pattern.compile("^(.*), (\\S{1,4})$");

    private final Map<String, Municipality> byCode = new LinkedHashMap<>();
    private final Map<String, String> searchKeys = new HashMap<>();

    public MunicipalityCatalog() {
        var resource = new ClassPathResource("data/municipios.tsv");
        try (var reader = new BufferedReader(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] f = line.split("\t");
                var m = new Municipality(f[0], displayName(f[1]), f[2], f[3], f[4]);
                byCode.put(m.code(), m);
                searchKeys.put(m.code(), normalize(m.name() + " " + f[1]));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("No se ha podido leer el catalogo de municipios", e);
        }
    }

    public Optional<Municipality> find(String code) {
        return Optional.ofNullable(byCode.get(code));
    }

    /** Busca por nombre sin distinguir mayusculas ni tildes. Primero los que empiezan por el texto. */
    public List<Municipality> search(String query, int limit) {
        String q = normalize(query == null ? "" : query.trim());
        if (q.isEmpty()) return List.of();
        return byCode.values().stream()
                .filter(m -> searchKeys.get(m.code()).contains(q))
                .sorted(Comparator
                        .comparing((Municipality m) -> !normalize(m.name()).startsWith(q))
                        .thenComparing(m -> m.name().length())
                        .thenComparing(Municipality::name))
                .limit(limit)
                .toList();
    }

    public int size() {
        return byCode.size();
    }

    static String displayName(String ineName) {
        // Nombres bilingues ("Alicante/Alacant") se tratan por partes.
        String[] parts = ineName.split("/");
        for (int i = 0; i < parts.length; i++) {
            Matcher m = TRAILING_ARTICLE.matcher(parts[i].trim());
            if (m.matches()) {
                String article = m.group(2);
                parts[i] = article.endsWith("'") ? article + m.group(1) : article + " " + m.group(1);
            }
        }
        return String.join("/", parts);
    }

    static String normalize(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }
}
