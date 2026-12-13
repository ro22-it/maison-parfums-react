package ru.maisonparfums.perfume;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.MissingNode;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import ru.maisonparfums.common.BusinessException;
import ru.maisonparfums.common.ErrorCode;

import java.text.Collator;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/perfumes")
public class CatalogController {
    private final PerfumeRepository repository;
    private final ProfileReader profiles;
    private final PerfumeService service;
    private Index index;

    public CatalogController(PerfumeRepository repository, ProfileReader profiles, PerfumeService service) {
        this.repository = repository;
        this.profiles = profiles;
        this.service = service;
    }

    record Options(List<String> families, List<String> brands, List<String> notes) {}
    record Index(List<CatalogEntry> entries, Map<Long, CatalogEntry> byId, Options options) {}
    record Card(PerfumeListItem perfume, JsonNode profile) {}
    record Result(List<Card> items, int totalElements) {}

    // Справочник меняется только при миграциях. Цены и остатки в индекс не попадают.
    private synchronized Index index() {
        if (index != null) return index;
        Map<String, JsonNode> data = new HashMap<>();
        profiles.profiles().forEach(p -> data.put(p.externalKey(), p.profile()));
        var entries = repository.findAll().stream()
                .map(p -> CatalogEntry.of(p, data.getOrDefault(p.getExternalKey(), MissingNode.getInstance())))
                .sorted(order("popular")).toList();
        var counts = new HashMap<String, Integer>();
        entries.forEach(p -> p.notes().forEach(note -> counts.merge(note, 1, Integer::sum)));
        var notes = counts.keySet().stream().sorted(Comparator.<String>comparingInt(counts::get).reversed()
                .thenComparing(Collator.getInstance(Locale.forLanguageTag("ru")))).toList();
        var options = new Options(entries.stream().map(CatalogEntry::family).filter(Objects::nonNull).distinct().sorted().toList(),
                entries.stream().map(CatalogEntry::brand).distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList(), notes);
        index = new Index(entries, entries.stream().collect(Collectors.toMap(CatalogEntry::id, Function.identity())), options);
        return index;
    }

    private Comparator<CatalogEntry> order(String sort) {
        Comparator<CatalogEntry> comparator = switch (sort) {
            case "new" -> Comparator.comparing(CatalogEntry::year, Comparator.nullsLast(Comparator.reverseOrder()));
            case "old" -> Comparator.comparing(CatalogEntry::year, Comparator.nullsLast(Comparator.naturalOrder()));
            case "name" -> Comparator.comparing(CatalogEntry::name, Collator.getInstance(Locale.forLanguageTag("ru")));
            case "lon" -> Comparator.comparingInt((CatalogEntry p) -> p.number("lon", 0))
                    .thenComparingInt(p -> p.number("sil", 0)).reversed();
            default -> Comparator.comparingInt((CatalogEntry p) -> p.number("popularityRank", Integer.MAX_VALUE))
                    .thenComparingInt(p -> p.number("catalogOrder", Integer.MAX_VALUE));
        };
        return comparator.thenComparingLong(CatalogEntry::id);
    }

    @GetMapping("/options")
    public Options options() {
        return index().options();
    }

    @GetMapping("/catalog")
    public Result catalog(@RequestParam MultiValueMap<String, String> filters,
                          @RequestParam(defaultValue = "0") int page,
                          @RequestParam(defaultValue = "12") int size,
                          @RequestParam(defaultValue = "popular") String sort,
                          @RequestParam(required = false) List<Long> ids,
                          @RequestParam(required = false) Long similar) {
        if (page < 0 || size < 1 || size > 100 || ids != null && ids.size() > 100) {
            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }
        Index catalog = index();
        List<CatalogEntry> source = catalog.entries();
        if (ids != null) {
            source = ids.stream().distinct().map(catalog.byId()::get).filter(Objects::nonNull).toList();
        } else if (similar != null) {
            var current = catalog.byId().get(similar);
            if (current == null) throw new BusinessException(ErrorCode.PERFUME_NOT_FOUND);
            record Scored(CatalogEntry item, double score) {}
            source = source.stream().map(p -> new Scored(p, current.similarity(p))).filter(p -> p.score() > 0)
                    .sorted(Comparator.comparingDouble(Scored::score).reversed()).limit(12).map(Scored::item).toList();
        }
        var matches = source.stream().filter(p -> p.matches(filters));
        if (ids == null && similar == null && !"popular".equals(sort)) matches = matches.sorted(order(sort));
        var result = matches.toList();
        var keys = result.stream().skip((long) page * size).limit(size).map(CatalogEntry::id).toList();
        var cards = service.cards(keys).stream().map(p -> {
            var profile = catalog.byId().get(p.id()).profile();
            return new Card(p, profile.isMissingNode() ? null : profile);
        }).toList();
        return new Result(cards, result.size());
    }
}
