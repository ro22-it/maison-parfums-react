package ru.maisonparfums.offer;

import org.springframework.stereotype.Component;
import ru.maisonparfums.perfume.PerfumeRepository;
import ru.maisonparfums.perfume.ProfileReader;

import java.net.URI;
import java.util.*;
import java.util.regex.Pattern;

@Component
class StoreCatalogImport {
    private final OfferRepository offers;
    private final StoreRepository stores;
    private final PerfumeRepository perfumes;
    private final ProfileReader profiles;
    private static final Pattern ML = Pattern.compile("([1-9][0-9]{0,3}) *(?:мл|ml)?");

    StoreCatalogImport(OfferRepository offers, StoreRepository stores, PerfumeRepository perfumes, ProfileReader profiles) {
        this.offers = offers;
        this.stores = stores;
        this.perfumes = perfumes;
        this.profiles = profiles;
    }

    private record Product(String brand, String name, String concentration) {}
    private record Variant(long id, int ml, String packaging) {}

    private static String normalize(String text) {
        return text.strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    private static String value(Map<String, String> fields, String... names) {
        for (String key : names) {
            String text = fields.get(key);
            if (text != null && !text.isBlank()) return normalize(text);
        }
        return "";
    }

    private static String concentration(String text) {
        return switch (text) {
            case "туалетная вода", "eau de toilette", "edt" -> "EDT";
            case "парфюмерная вода", "парфюмированная вода", "eau de parfum", "edp" -> "EDP";
            case "духи", "parfum" -> "Parfum";
            case "extrait", "extrait de parfum" -> "Extrait";
            case "одеколон", "eau de cologne", "edc" -> "EDC";
            default -> "";
        };
    }

    private static boolean productLink(String url, String host) {
        try {
            URI uri = URI.create(url);
            return url.length() <= 500 && "https".equals(uri.getScheme()) && uri.getUserInfo() == null
                    && uri.getPort() == -1 && (host.equalsIgnoreCase(uri.getHost()) || ("www." + host).equalsIgnoreCase(uri.getHost()))
                    && uri.getPath().matches("/product/[^/]+/?") && !uri.getPath().contains("..");
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static String packaging(Map<String, String> fields) {
        String text = normalize(String.join(" ", fields.values()));
        if (text.matches(".*(набор|gift set|отливант|распив|миниатюр|refill|дезодорант|лосьон|крем|гель).*")) return "";
        boolean tester = text.contains("тестер") || text.contains("tester");
        boolean sample = text.contains("пробник") || text.contains("sample");
        if (tester && sample) return "";
        if (tester) return "TESTER";
        if (sample) return "SAMPLE";
        return switch (value(fields, "упаковка", "формат", "packaging")) {
            case "", "флакон", "оригинал", "bottle", "стандарт" -> "BOTTLE";
            default -> "";
        };
    }

    int apply(long storeId, List<PriceFeedParser.FeedProduct> rows) {
        Store store = stores.findById(storeId).orElseThrow();
        String host = storeId == 4 ? "aroma-butik.ru" : "randewoo.ru";
        Map<String, Long> ids = new HashMap<>();
        Map<Product, Long> index = new HashMap<>();
        var catalog = perfumes.findAll();
        for (var perfume : catalog) ids.put(perfume.getExternalKey(), perfume.getId());
        Map<Long, Set<Integer>> volumes = new HashMap<>();
        Map<Long, String> concentrations = new HashMap<>();
        for (var profile : profiles.profiles()) {
            Long id = ids.get(profile.externalKey());
            if (id == null) continue;
            concentrations.put(id, concentration(normalize(profile.profile().path("conc").asText())));
            Set<Integer> sizes = new HashSet<>();
            profile.profile().path("vols").forEach(size -> sizes.add(size.asInt()));
            volumes.put(id, sizes);
        }
        for (var perfume : catalog) {
            String conc = concentrations.getOrDefault(perfume.getId(), "");
            if (conc.isEmpty()) continue;
            String brand = normalize(perfume.getBrand());
            String name = normalize(perfume.getName());
            // При совпадении нескольких выпусков не выбираем один из них произвольно.
            index.merge(new Product(brand, name, conc), perfume.getId(), (a, b) -> -1L);
            if (name.startsWith(brand + " ")) {
                index.merge(new Product(brand, name.substring(brand.length() + 1), conc), perfume.getId(), (a, b) -> -1L);
            }
            if ("frag-1834".equals(perfume.getExternalKey())) {
                index.merge(new Product(brand, "encre noire pour homme", conc), perfume.getId(), (a, b) -> -1L);
            }
        }
        Map<Variant, Offer> current = new HashMap<>();
        for (Offer offer : offers.findByStoreId(storeId)) {
            current.put(new Variant(offer.getPerfumeId(), offer.getVolumeMl(), offer.getPackaging()), offer);
        }
        Map<Variant, PriceFeedParser.FeedProduct> matched = new HashMap<>();
        Set<Variant> conflicts = new HashSet<>();
        for (var row : rows) {
            if (!productLink(row.url(), host)) continue;
            if (row.available() && (row.price().scale() > 2 || row.price().precision() - row.price().scale() > 10)) continue;
            var fields = row.fields();
            String brand = value(fields, "vendor", "бренд");
            String name = value(fields, "model", "name");
            String conc = concentration(value(fields, "концентрация", "concentration", "тип", "typePrefix"));
            var size = ML.matcher(value(fields, "объём", "объем", "объем, мл", "объём, мл", "volume"));
            String kind = packaging(fields);
            if (kind.isEmpty() || !size.matches() || conc.isEmpty() || name.isEmpty()) continue;
            int ml = Integer.parseInt(size.group(1));
            Long id = index.get(new Product(brand, name, conc));
            if (id == null || id < 0) continue;
            if (!kind.equals("SAMPLE") && !volumes.get(id).contains(ml)) continue;
            Variant key = new Variant(id, ml, kind);
            var prior = matched.putIfAbsent(key, row);
            if (prior != null && !prior.equals(row)) conflicts.add(key);
        }
        int updated = 0;
        for (var entry : matched.entrySet()) {
            Variant key = entry.getKey();
            if (conflicts.contains(key)) continue;
            var row = entry.getValue();
            Offer offer = current.get(key);
            if (offer != null && !offer.getProductUrl().equals(row.url())) continue;
            if (!row.available()) {
                if (offer == null) continue;
                offer.markUnavailable();
            } else {
                if (offer == null) {
                    offer = new Offer(key.id(), store, key.ml(), row.price(), "RUB", row.url());
                    offer.setPackaging(key.packaging());
                }
                offer.update(row.price(), "RUB", row.url(), OfferSource.FEED, concentrations.get(key.id()));
            }
            offers.save(offer);
            updated++;
        }
        return updated;
    }
}
