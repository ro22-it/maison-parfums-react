package ru.maisonparfums.offer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import javax.xml.stream.XMLStreamException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class PriceFeedSyncService {

    private static final Logger log = LoggerFactory.getLogger(PriceFeedSyncService.class);
    private static final int MAX_FEED_BYTES = 10_000_000;

    public record StoreResult(Long storeId, int scanned, int updated, String error) { }
    public record SyncResult(int configuredStores, List<StoreResult> stores) { }
    private record FeedConfig(Long storeId, String url) { }

    private final OfferRepository offerRepository;
    private final PriceFeedParser parser;
    private final StoreCatalogImport catalogImport;
    private final TransactionTemplate transactions;
    private final PriceSyncRunRepository runRepository;
    private final List<FeedConfig> feeds;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL).build();

    public PriceFeedSyncService(OfferRepository offerRepository, PriceFeedParser parser,
                                TransactionTemplate transactions, PriceSyncRunRepository runRepository, StoreCatalogImport catalogImport,
                                @Value("${PRICE_FEED_LETU_URL:}") String letuUrl,
                                @Value("${PRICE_FEED_GOLDAPPLE_URL:}") String goldAppleUrl,
                                @Value("${PRICE_FEED_RIVEGAUCHE_URL:}") String riveGaucheUrl,
                                @Value("${PRICE_FEED_AROMA_BUTIK_URL:}") String aromaUrl,
                                @Value("${PRICE_FEED_RANDEWOO_URL:}") String randewooUrl) {
        this.catalogImport = catalogImport;
        this.offerRepository = offerRepository;
        this.parser = parser;
        this.transactions = transactions;
        this.runRepository = runRepository;
        this.feeds = List.of(new FeedConfig(1L, letuUrl), new FeedConfig(2L, goldAppleUrl),
                new FeedConfig(3L, riveGaucheUrl), new FeedConfig(4L, aromaUrl), new FeedConfig(5L, randewooUrl));
    }

    @Scheduled(cron = "${PRICE_FEED_CRON:0 0 4 * * *}", zone = "Europe/Moscow")
    public void scheduledSync() {
        SyncResult result = syncAll("SCHEDULED");
        if (result.configuredStores() > 0) log.info("Обновление цен: {}", result.stores());
    }

    public SyncResult syncAll() {
        return syncAll("MANUAL");
    }

    private synchronized SyncResult syncAll(String triggerType) {
        Instant startedAt = Instant.now();
        List<StoreResult> results = new ArrayList<>();
        for (FeedConfig feed : feeds) {
            if (feed.url() == null || feed.url().isBlank()) continue;
            results.add(syncStore(feed));
        }
        int updated = results.stream().mapToInt(StoreResult::updated).sum();
        int failed = (int) results.stream().filter(result -> result.error() != null).count();
        runRepository.save(new PriceSyncRun(triggerType, startedAt, Instant.now(), results.size(), updated, failed));
        return new SyncResult(results.size(), results);
    }

    public List<PriceSyncRun> recentRuns() {
        return runRepository.findTop10ByOrderByStartedAtDesc();
    }

    private StoreResult syncStore(FeedConfig feed) {
        try {
            URI uri = URI.create(feed.url());
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) {
                return new StoreResult(feed.storeId(), 0, 0, "Нужен HTTPS URL товарного фида");
            }
            HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(30))
                    .header("Accept", "application/xml, text/xml").GET().build();
            HttpResponse<java.io.InputStream> response = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
            try (java.io.InputStream body = response.body()) {
                if (response.statusCode() != 200) {
                    return new StoreResult(feed.storeId(), 0, 0, "Фид вернул HTTP " + response.statusCode());
                }
                byte[] xml = body.readNBytes(MAX_FEED_BYTES + 1);
                if (xml.length > MAX_FEED_BYTES) {
                    return new StoreResult(feed.storeId(), 0, 0, "Фид больше 10 МБ");
                }
                List<PriceFeedParser.FeedProduct> products = parser.parse(new ByteArrayInputStream(xml));
                if (products.isEmpty()) return new StoreResult(feed.storeId(), 0, 0, "Нет предложений в формате YML");
                Integer updated = transactions.execute(status -> apply(feed.storeId(), products));
                return new StoreResult(feed.storeId(), products.size(), updated == null ? 0 : updated, null);
            }
        } catch (org.springframework.dao.DataAccessException exception) {
            return new StoreResult(feed.storeId(), 0, 0, "Не удалось сохранить предложения");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return new StoreResult(feed.storeId(), 0, 0, "Загрузка фида прервана");
        } catch (IOException | XMLStreamException | IllegalArgumentException exception) {
            return new StoreResult(feed.storeId(), 0, 0, "Не удалось прочитать фид: " + exception.getClass().getSimpleName());
        }
    }

    int apply(Long storeId, List<PriceFeedParser.FeedProduct> products) {
        if (storeId == 4L || storeId == 5L) return catalogImport.apply(storeId, products);
        Map<String, Offer> offersByUrl = new HashMap<>();
        Set<String> ambiguous = new HashSet<>();
        for (Offer offer : offerRepository.findByStoreId(storeId)) {
            String key = productKey(offer.getProductUrl());
            if (key == null) continue;
            if (offersByUrl.putIfAbsent(key, offer) != null) ambiguous.add(key);
        }
        int updated = 0;
        Set<String> seen = new HashSet<>();
        for (PriceFeedParser.FeedProduct product : products) {
            String key = productKey(product.url());
            if (key == null || ambiguous.contains(key) || !seen.add(key)) continue;
            Offer offer = offersByUrl.get(key);
            if (offer == null) continue;
            if (product.available()) offer.update(product.price(), "RUB", offer.getProductUrl(), OfferSource.FEED, null);
            else offer.markUnavailable();
            updated++;
        }
        return updated;
    }

    private String productKey(String url) {
        if (url == null) return null;
        try {
            URI uri = URI.create(url);
            String path = uri.getRawPath();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                    || path == null || path.isBlank() || path.equals("/")) return null;
            return uri.getHost().toLowerCase(Locale.ROOT) + path.replaceAll("/+$", "")
                    + (uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery());
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
