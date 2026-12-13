package ru.maisonparfums;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import ru.maisonparfums.user.User;
import ru.maisonparfums.user.UserRepository;

import java.util.Map;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Обязательные API-проверки по ТЗ, раздел 15.
 * Каждый тест приводит: URL, метод, тело запроса, статус ответа и проверку результата.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiTests {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    // ---------- Вспомогательные методы ----------

    private String json(Map<String, Object> body) throws Exception {
        return objectMapper.writeValueAsString(body);
    }

    private String registerCustomer(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", "strong-password",
                                "displayName", "Учебный клиент"))))
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("token").asText();
    }

    private String managerToken() throws Exception {
        if (!userRepository.existsByEmail("manager@test.local")) {
            userRepository.save(new User("manager@test.local", passwordEncoder.encode("manager-pass"),
                    "Тестовый менеджер", User.Role.MANAGER));
        }
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "manager@test.local", "password", "manager-pass"))))
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private Long createDelivery(String token, String number, long perfumeId, int quantity,
                                String deliveredAt, int shelfLifeDays) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/deliveries")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("supplierId", 1, "deliveryNumber", number,
                                "deliveredAt", deliveredAt,
                                "items", java.util.List.of(Map.of("perfumeId", perfumeId,
                                        "quantity", quantity, "unitCost", 1000.00,
                                        "shelfLifeDays", shelfLifeDays))))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("items").get(0).get("batchId").asLong();
    }

    // ---------- 1. Успешная регистрация ----------

    @Test
    void register_success() throws Exception {
        // POST /api/v1/auth/register, тело: email/password/displayName
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "new@customer.test", "password", "strong-password",
                                "displayName", "Учебный клиент"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("new@customer.test"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    // ---------- 2. Регистрация с занятым email ----------

    @Test
    void register_duplicateEmail() throws Exception {
        registerCustomer("dup@customer.test");
        // Повторный POST /api/v1/auth/register с тем же email -> 409 AUTH_EMAIL_EXISTS
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "dup@customer.test", "password", "strong-password",
                                "displayName", "Дубль"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("AUTH_EMAIL_EXISTS"));
    }

    // ---------- 3. Успешный вход ----------

    @Test
    void login_success() throws Exception {
        registerCustomer("login@customer.test");
        // POST /api/v1/auth/login, тело: email/password
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "login@customer.test", "password", "strong-password"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.email").value("login@customer.test"));
    }

    // ---------- 4. Вход с неправильным паролем ----------

    @Test
    void login_wrongPassword() throws Exception {
        registerCustomer("wrong@customer.test");
        // POST /api/v1/auth/login с неверным паролем -> 401 AUTH_INVALID_CREDENTIALS
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "wrong@customer.test", "password", "bad-password"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_CREDENTIALS"));
    }

    // ---------- 5. Каталог без фильтров ----------

    @Test
    void catalog_noFilters() throws Exception {
        // GET /api/v1/perfumes
        mockMvc.perform(get("/api/v1/perfumes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.content[0].availableQuantity").exists())
                .andExpect(jsonPath("$.content[0].isStopListed").exists());
    }

    // ---------- 6. Поиск по названию ----------

    @Test
    void catalog_searchByName() throws Exception {
        // GET /api/v1/perfumes?query=bleu
        mockMvc.perform(get("/api/v1/perfumes").param("query", "bleu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Bleu de Chanel"));
    }

    // ---------- 7. Несуществующий аромат ----------

    @Test
    void perfume_notFound() throws Exception {
        // GET /api/v1/perfumes/999999 -> 404 PERFUME_NOT_FOUND
        mockMvc.perform(get("/api/v1/perfumes/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PERFUME_NOT_FOUND"));
    }

    // ---------- 8. Создание заказа при достаточном остатке ----------

    @Test
    void order_success() throws Exception {
        String manager = managerToken();
        String customer = registerCustomer("order-ok@customer.test");
        // POST /api/v1/deliveries: 5 шт аромата 1 со сроком годности 365 дней
        createDelivery(manager, "DEL-TEST-100", 1, 5, "2026-12-07", 365);

        // POST /api/v1/orders, тело: items [{perfumeId:1, quantity:2}]
        MvcResult createdOrder = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + customer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("items", java.util.List.of(
                                Map.of("perfumeId", 1, "quantity", 2))))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.totalAmount").value(25980.00))
                .andReturn();
        long orderId = objectMapper.readTree(createdOrder.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/v1/inventory/movements")
                        .header("Authorization", "Bearer " + manager))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.reference == 'DEL-TEST-100' && @.quantityChange == 5)]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.type == 'ORDER' && @.quantityChange == -2)]").isNotEmpty());

        mockMvc.perform(patch("/api/v1/orders/{id}/status", orderId)
                        .header("Authorization", "Bearer " + manager)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "CANCELLED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        mockMvc.perform(get("/api/v1/perfumes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableQuantity").value(5));
        mockMvc.perform(get("/api/v1/inventory/movements")
                        .header("Authorization", "Bearer " + manager))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.type == 'RESTOCK' && @.quantityChange == 2)]").isNotEmpty());
    }

    @Test
    void priceSync_recordsManualRun() throws Exception {
        String manager = managerToken();
        mockMvc.perform(post("/api/v1/offers/sync")
                        .header("Authorization", "Bearer " + manager))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configuredStores").value(0));
        mockMvc.perform(get("/api/v1/offers/sync-runs")
                        .header("Authorization", "Bearer " + manager))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].triggerType").value("MANUAL"))
                .andExpect(jsonPath("$[0].updatedOffers").value(0));
    }

    @Test
    void offer_updateDoesNotDuplicate_andOrderNeedsPrice() throws Exception {
        String manager = managerToken();
        String customer = registerCustomer("offer-check@customer.test");
        createDelivery(manager, "DEL-OFFER-100", 10, 2, "2026-12-07", 365);

        String orderBody = json(Map.of("items", java.util.List.of(Map.of("perfumeId", 10, "quantity", 1))));
        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + customer)
                        .contentType(MediaType.APPLICATION_JSON).content(orderBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRICE_UNAVAILABLE"));

        mockMvc.perform(get("/api/v1/perfumes/1/offers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].demo").value(true))
                .andExpect(jsonPath("$[0].source").value("DEMO"));
        mockMvc.perform(post("/api/v1/offers")
                        .header("Authorization", "Bearer " + manager)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("perfumeId", 10, "storeId", 2, "volumeMl", 100,
                                "price", 11000, "currency", "RUB", "productUrl", "https://goldapple.ru/"))))
                .andExpect(status().isBadRequest());

        String url = "https://goldapple.ru/test/ganymede-100";
        Long firstId = null;
        for (int price : new int[]{11000, 12000}) {
            MvcResult result = mockMvc.perform(post("/api/v1/offers")
                            .header("Authorization", "Bearer " + manager)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("perfumeId", 10, "storeId", 2, "volumeMl", 100,
                                    "price", price, "currency", "RUB", "productUrl", url,
                                    "priceCondition", "По карте магазина"))))
                    .andExpect(status().isCreated())
                    .andReturn();
            long id = objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
            if (firstId == null) firstId = id;
            else org.junit.jupiter.api.Assertions.assertEquals(firstId, id);
        }

        mockMvc.perform(get("/api/v1/perfumes/10/offers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].price").value(12000))
                .andExpect(jsonPath("$[0].priceCondition").value("По карте магазина"));
        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + customer)
                        .contentType(MediaType.APPLICATION_JSON).content(orderBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRICE_UNAVAILABLE"));
        mockMvc.perform(put("/api/v1/perfumes/10/shop-price")
                        .header("Authorization", "Bearer " + manager)
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("price", 13500))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopPrice").value(13500))
                .andExpect(jsonPath("$.shopPriceDemo").value(false));
        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + customer)
                        .contentType(MediaType.APPLICATION_JSON).content(orderBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(13500));
    }

    @Test
    void priceFeedSync_requiresManager() throws Exception {
        mockMvc.perform(post("/api/v1/offers/sync"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/offers/sync")
                        .header("Authorization", "Bearer " + managerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configuredStores").value(0));
    }

    // ---------- 9. Отказ заказа при недостаточном остатке ----------

    @Test
    void order_insufficientStock() throws Exception {
        String manager = managerToken();
        String customer = registerCustomer("order-low@customer.test");
        // POST /api/v1/deliveries: всего 1 шт аромата 2
        createDelivery(manager, "DEL-TEST-200", 2, 1, "2026-12-07", 365);

        // POST /api/v1/orders на 5 шт -> 409 STOCK_INSUFFICIENT
        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + customer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("items", java.util.List.of(
                                Map.of("perfumeId", 2, "quantity", 5))))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STOCK_INSUFFICIENT"));
    }

    // ---------- 10. FEFO на двух партиях ----------

    @Test
    void order_fefo_twoBatches() throws Exception {
        String manager = managerToken();
        String customer = registerCustomer("order-fefo@customer.test");
        // Две партии аромата 3: старая (30 дней) 3 шт, новая (365 дней) 5 шт.
        Long oldBatchId = createDelivery(manager, "DEL-TEST-300", 3, 3, "2026-12-07", 30);
        Long newBatchId = createDelivery(manager, "DEL-TEST-301", 3, 5, "2026-12-07", 365);

        // Заказ на 4 шт: должны списаться 3 из старой партии и 1 из новой.
        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + customer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("items", java.util.List.of(
                                Map.of("perfumeId", 3, "quantity", 4))))))
                .andExpect(status().isCreated());

        // GET /api/v1/inventory/expiring?days=365: старая партия списана в ноль, новая — 4 шт.
        MvcResult result = mockMvc.perform(get("/api/v1/inventory/expiring")
                        .param("days", "365")
                        .header("Authorization", "Bearer " + manager))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode batches = objectMapper.readTree(result.getResponse().getContentAsString());
        Long seenOld = null;
        Long seenNew = null;
        for (JsonNode b : batches) {
            if (b.get("batchId").asLong() == oldBatchId) {
                seenOld = b.get("quantityAvailable").asLong();
            }
            if (b.get("batchId").asLong() == newBatchId) {
                seenNew = b.get("quantityAvailable").asLong();
            }
        }
        // Старая партия списана полностью и потому отсутствует в выдаче (quantityAvailable = 0);
        // с новой партии по FEFO списан только недостающий 1 шт -> осталось 4.
        org.junit.jupiter.api.Assertions.assertNull(seenOld, "Старая партия должна быть списана полностью (FEFO)");
        org.junit.jupiter.api.Assertions.assertEquals(4L, seenNew, "С новой партии списан только недостающий 1 шт");
    }

    @Test
    void expiredBatch_isNotAvailableOrExpiring() throws Exception {
        String manager = managerToken();
        String deliveredAt = java.time.LocalDate.now().minusDays(10).toString();
        Long batchId = createDelivery(manager, "DEL-TEST-EXPIRED-400", 4, 3, deliveredAt, 1);

        mockMvc.perform(get("/api/v1/perfumes/4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableQuantity").value(0))
                .andExpect(jsonPath("$.isStopListed").value(true));

        MvcResult expiring = mockMvc.perform(get("/api/v1/inventory/expiring")
                        .header("Authorization", "Bearer " + manager))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode batches = objectMapper.readTree(expiring.getResponse().getContentAsString());
        for (JsonNode batch : batches) {
            org.junit.jupiter.api.Assertions.assertNotEquals(batchId, batch.get("batchId").asLong());
        }
    }

    // ---------- 11. Запрет менеджерского метода для CUSTOMER ----------

    @Test
    void managerEndpoint_forbiddenForCustomer() throws Exception {
        String customer = registerCustomer("forbid@customer.test");
        // POST /api/v1/deliveries от CUSTOMER -> 403 FORBIDDEN
        mockMvc.perform(post("/api/v1/deliveries")
                        .header("Authorization", "Bearer " + customer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("supplierId", 1, "deliveryNumber", "DEL-X",
                                "deliveredAt", "2026-12-07",
                                "items", java.util.List.of(Map.of("perfumeId", 1, "quantity", 1,
                                        "unitCost", 100.00, "shelfLifeDays", 30))))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    // ---------- 12. Добавление и удаление избранного ----------

    @Test
    void favorites_addAndRemove() throws Exception {
        String customer = registerCustomer("fav@customer.test");

        // PUT /api/v1/favorites/1 -> 200
        mockMvc.perform(put("/api/v1/favorites/1")
                        .header("Authorization", "Bearer " + customer))
                .andExpect(status().isOk());

        // GET /api/v1/favorites -> список содержит аромат 1
        mockMvc.perform(get("/api/v1/favorites")
                        .header("Authorization", "Bearer " + customer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1));

        // DELETE /api/v1/favorites/1 -> 200, список пуст
        mockMvc.perform(delete("/api/v1/favorites/1")
                        .header("Authorization", "Bearer " + customer))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/favorites")
                        .header("Authorization", "Bearer " + customer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
