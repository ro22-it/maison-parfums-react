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
}
