package ru.maisonparfums.offer;

import org.springframework.stereotype.Component;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;

@Component
public class PriceFeedParser {

    public record FeedProduct(String url, BigDecimal price, boolean available, Map<String, String> fields) { }

    public List<FeedProduct> parse(InputStream input) throws XMLStreamException {
        XMLInputFactory factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        XMLStreamReader reader = factory.createXMLStreamReader(input);
        List<FeedProduct> products = new ArrayList<>();
        String url = null;
        String price = null;
        String currency = null;
        Map<String, String> fields = new HashMap<>();
        boolean inOffer = false;
        boolean available = true;

        try {
            while (reader.hasNext()) {
                int event = reader.next();
                if (event == XMLStreamConstants.START_ELEMENT && reader.getLocalName().equals("offer")) {
                    inOffer = true;
                    fields = new HashMap<>();
                    url = null;
                    price = null;
                    currency = null;
                    available = !"false".equalsIgnoreCase(reader.getAttributeValue(null, "available"));
                } else if (event == XMLStreamConstants.START_ELEMENT && inOffer) {
                    switch (reader.getLocalName()) {
                        case "url" -> url = reader.getElementText().trim();
                        case "price" -> price = reader.getElementText().trim();
                        case "currencyId" -> currency = reader.getElementText().trim();
                        case "vendor", "model", "name", "typePrefix" ->
                                fields.put(reader.getLocalName(), reader.getElementText().trim());
                        case "param" -> {
                            String name = reader.getAttributeValue(null, "name");
                            String unit = reader.getAttributeValue(null, "unit");
                            String value = reader.getElementText().trim();
                            if (name != null) {
                                String key = name.trim().toLowerCase(Locale.ROOT);
                                if (key.equals("объем") || key.equals("объём") || key.equals("volume")) {
                                    if (unit != null && !unit.isBlank()) value += " " + unit;
                                }
                                fields.merge(key, value, (a, b) -> a.equals(b) ? a : "?");
                            }
                        }
                        default -> { }
                    }
                } else if (event == XMLStreamConstants.END_ELEMENT && reader.getLocalName().equals("offer")) {
                    inOffer = false;
                    if (!available && url != null) {
                        products.add(new FeedProduct(url, null, false, fields));
                    } else if (available && url != null && price != null && "RUB".equals(currency)) {
                        try {
                            BigDecimal amount = new BigDecimal(price);
                            if (amount.signum() > 0) products.add(new FeedProduct(url, amount, true, fields));
                        } catch (NumberFormatException ignored) {
                            // Некорректная цена не должна обновлять предложение.
                        }
                    }
                    if (products.size() > 50_000) throw new XMLStreamException("Слишком много товаров в фиде");
                }
            }
        } finally {
            reader.close();
        }
        return products;
    }
}
