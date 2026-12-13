package ru.maisonparfums.offer;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class PriceFeedSyncTests {

    @Autowired private OfferService offerService;
    @Autowired private OfferRepository offerRepository;
    @Autowired private PriceFeedParser parser;
    @Autowired private PriceFeedSyncService syncService;

    @Test
    @Transactional
    void updatesOnlyExactMappedProduct() throws Exception {
        OfferDto created = offerService.create(new OfferCreateRequest(8L, 3L, 100, new java.math.BigDecimal("1000"),
                "RUB", "https://rivegauche.ru/product/test-perfume", null));
        String yml = """
                <yml_catalog><shop><offers>
                  <offer id="one" available="true"><url>https://rivegauche.ru/product/test-perfume</url><price>1200.50</price><currencyId>RUB</currencyId></offer>
                  <offer id="two"><url>https://rivegauche.ru/product/other-perfume</url><price>800</price><currencyId>RUB</currencyId></offer>
                  <offer id="three" available="false"><url>https://rivegauche.ru/product/test-perfume</url><price>500</price><currencyId>RUB</currencyId></offer>
                </offers></shop></yml_catalog>
                """;
        int updated = syncService.apply(3L, parser.parse(new ByteArrayInputStream(yml.getBytes(StandardCharsets.UTF_8))));

        assertEquals(1, updated);
        Offer current = offerRepository.findCurrent(8L, 3L, 100).orElseThrow();
        assertEquals(created.id(), current.getId());
        assertEquals(0, new java.math.BigDecimal("1200.50").compareTo(current.getPrice()));
        assertEquals(OfferSource.FEED, current.getSource());
        assertEquals(OfferStatus.ACTIVE, current.getStatus());

        String unavailable = """
                <yml_catalog><shop><offers>
                  <offer id="one" available="false"><url>https://rivegauche.ru/product/test-perfume</url></offer>
                </offers></shop></yml_catalog>
                """;
        int disabled = syncService.apply(3L, parser.parse(new ByteArrayInputStream(unavailable.getBytes(StandardCharsets.UTF_8))));
        assertEquals(1, disabled);
        assertEquals(OfferStatus.UNAVAILABLE, current.getStatus());
        assertTrue(offerRepository.findLatestPrice(8L).isEmpty());
    }

    @Autowired private org.springframework.jdbc.core.JdbcTemplate jdbc;

    @Test
    @Transactional
    void matchesOnlyVerifiedVariantsAndKeepsPackagingSeparate() throws Exception {
        jdbc.update("INSERT INTO perfume_profiles VALUES (3, ?)", "{\"conc\":\"EDT\",\"vols\":[60,100]}");
        for (long storeId : new long[]{4L, 5L}) {
            String host = storeId == 4 ? "www.aroma-butik.ru" : "randewoo.ru";
            String row = """
                    <offer available="true"><vendor>Dior</vendor><model>Sauvage</model>
                    <url>https://%s/product/sauvage</url><price>5300</price><currencyId>RUB</currencyId>
                    <param name="Концентрация">EDT</param><param name="Объём" unit="мл">100</param>
                    <param name="Упаковка">Флакон</param></offer>
                    """.formatted(host);
            assertEquals(0, applyXml(storeId, row.replace("EDT", "EDP") + row.replace(">100<", ">50<")
                    + row.replace(host, "example.org") + row.replace("Sauvage", "Sauvage Elixir")));
            assertEquals(0, applyXml(storeId, row + row.replace("5300", "5301")));
            assertEquals(4, applyXml(storeId, row + row.replace(">100<", ">60<")
                    + row.replace("Флакон", "Тестер") + row.replace("Флакон", "Пробник").replace(">100<", ">2<")));
            assertEquals(1, applyXml(storeId, row.replace("5300", "5400")));
            assertEquals(4, offerRepository.findByStoreId(storeId).size());
            Offer offer = offerRepository.findCurrent(3L, storeId, 100).orElseThrow();
            assertEquals(5400, offer.getPrice().intValue());
            assertEquals(1, applyXml(storeId, row.replace("true", "false")));
            assertEquals(OfferStatus.UNAVAILABLE, offer.getStatus());
            assertEquals(OfferStatus.ACTIVE, offerRepository.findCurrent(3L, storeId, 60).orElseThrow().getStatus());
        }
    }

    private int applyXml(long store, String rows) throws Exception {
        return syncService.apply(store, parser.parse(new ByteArrayInputStream(
                ("<offers>" + rows + "</offers>").getBytes(StandardCharsets.UTF_8))));
    }
}
