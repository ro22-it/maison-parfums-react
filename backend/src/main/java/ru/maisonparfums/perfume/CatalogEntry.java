package ru.maisonparfums.perfume;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.util.MultiValueMap;

import java.util.*;

record CatalogEntry(long id, String name, String brand, String gender, String family, Integer year,
                    JsonNode profile, List<String> notes, Map<String, Double> accords) {
    static CatalogEntry of(Perfume perfume, JsonNode data) {
        List<String> notes = new ArrayList<>();
        data.path("notes").forEach(tier -> tier.forEach(note -> notes.add(note.asText())));
        Map<String, Double> accords = new HashMap<>();
        data.path("accords").forEach(a -> accords.put(a.path("name").asText(), a.path("value").asDouble()));
        return new CatalogEntry(perfume.getId(), perfume.getName(), perfume.getBrand(), perfume.getGender().name(),
                perfume.getFamily(), perfume.getYear(), data, notes, accords);
    }

    int number(String field, int fallback) {
        return profile.path(field).asInt(fallback);
    }

    private boolean has(String field, String value) {
        for (JsonNode option : profile.path(field)) if (option.asText().equals(value)) return true;
        return false;
    }

    private boolean match(String field, String value) {
        return switch (field) {
            case "query" -> (name + " " + brand).toLowerCase(Locale.ROOT).contains(value.trim().toLowerCase(Locale.ROOT));
            case "gender" -> gender.equals(value);
            case "brands" -> brand.equals(value);
            case "family" -> value.equals(family);
            case "lon", "sil" -> {
                int score = number(field, 0);
                yield "1-2".equals(value) ? score == 1 || score == 2 : Integer.toString(score).equals(value);
            }
            case "conc" -> {
                String type = profile.path(field).asText();
                yield "P".equals(value) ? Set.of("Parfum", "Extrait").contains(type) : type.equals(value);
            }
            case "vol" -> {
                for (JsonNode size : profile.path("vols")) {
                    int ml = size.asInt();
                    if (value.equals("s") && ml <= 10 || value.equals("m") && ml >= 30 && ml <= 50
                            || value.equals("l") && ml > 50) yield true;
                }
                yield false;
            }
            default -> has(field, value);
        };
    }

    boolean matches(MultiValueMap<String, String> filters) {
        for (var pair : filters.entrySet()) {
            String field = pair.getKey();
            switch (field) {
                case "notes", "exclude" -> {
                    for (String value : pair.getValue()) {
                        String term = value.toLowerCase(Locale.ROOT);
                        boolean present = notes.stream().anyMatch(note -> note.toLowerCase(Locale.ROOT).contains(term));
                        if (present == field.equals("exclude")) return false;
                    }
                }
                case "query", "gender", "brands", "family", "times", "seasons", "occ", "lon", "sil", "conc", "vol" -> {
                    if (pair.getValue().stream().noneMatch(value -> match(field, value))) return false;
                }
            }
        }
        return true;
    }

    double similarity(CatalogEntry other) {
        if (id == other.id) return 0;
        double score = Objects.equals(family, other.family) ? 3 : 0;
        if (gender.equals(other.gender) || "UNISEX".equals(gender) || "UNISEX".equals(other.gender)) score++;
        for (var accord : accords.entrySet()) {
            score += Math.min(accord.getValue(), other.accords.getOrDefault(accord.getKey(), 0.0)) / 25;
        }
        for (String note : other.notes) if (notes.stream().anyMatch(note::equalsIgnoreCase)) score += 1.2;
        for (JsonNode season : profile.path("seasons")) if (other.has("seasons", season.asText())) score += 0.4;
        return score;
    }
}
