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

@Component
public class PriceFeedParser {

    public record FeedProduct(String url, BigDecimal price, boolean available) { }

    public List<FeedProduct> parse(InputStream input) throws XMLStreamException {
        XMLInputFactory factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        XMLStreamReader reader = factory.createXMLStreamReader(input);
        List<FeedProduct> products = new ArrayList<>();
        String url = null;
        String price = null;
        String currency = null;
        boolean inOffer = false;
        boolean available = true;

        try {
            while (reader.hasNext()) {
                int event = reader.next();
                if (event == XMLStreamConstants.START_ELEMENT && reader.getLocalName().equals("offer")) {
                    inOffer = true;
                    url = null;
                    price = null;
                    currency = null;
                    available = !"false".equalsIgnoreCase(reader.getAttributeValue(null, "available"));
                } else if (event == XMLStreamConstants.START_ELEMENT && inOffer) {
                    switch (reader.getLocalName()) {
                        case "url" -> url = reader.getElementText().trim();
                        case "price" -> price = reader.getElementText().trim();
                        case "currencyId" -> currency = reader.getElementText().trim();
                        default -> { }
                    }
                } else if (event == XMLStreamConstants.END_ELEMENT && reader.getLocalName().equals("offer")) {
                    inOffer = false;
                    if (!available && url != null) {
                        products.add(new FeedProduct(url, null, false));
                    } else if (available && url != null && price != null && "RUB".equals(currency)) {
                        try {
                            BigDecimal amount = new BigDecimal(price);
                            if (amount.signum() > 0) products.add(new FeedProduct(url, amount, true));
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
