package com.supermarket;

import com.supermarket.model.Product;
import com.supermarket.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class PosIntegrationTests {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    private MockHttpSession loginAs(String username, String password) throws Exception {
        String body = objectMapper.writeValueAsString(java.util.Map.of(
                "username", username,
                "password", password
        ));
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated", is(true)))
                .andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertNotNull(session);
        return session;
    }

    @Test
    void shouldServeStaticPageAndEnforceRoleBasedAuth() throws Exception {
        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Supermarket POS")));

        mockMvc.perform(get("/api/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.storeName", is("Supermarket POS")))
                .andExpect(jsonPath("$.storeGstin", is("29ABCDE1234F1Z5")));

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated", is(false)));

        // Unauthenticated API access must return 401
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized());

        // Cashier can read and add products, but cannot edit/restock products or view admin reports (403)
        MockHttpSession cashierSession = loginAs("cashier", "cashier123");
        mockMvc.perform(get("/api/products").session(cashierSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/reports/summary").session(cashierSession))
                .andExpect(status().isForbidden());
        String cashierSku = "CSH-" + UUID.randomUUID().toString().substring(0, 8);
        MvcResult cashierCreated = mockMvc.perform(post("/api/products")
                        .session(cashierSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Cashier Added Item\",\"sku\":\"" + cashierSku + "\",\"barcode\":\"998" + cashierSku + "\",\"sellingPrice\":10,\"unit\":\"pcs\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long cashierProductId = objectMapper.readTree(cashierCreated.getResponse().getContentAsString()).get("id").asLong();
        mockMvc.perform(patch("/api/products/{id}/stock", cashierProductId)
                        .session(cashierSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":5}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void productCrudSearchAndStockEndpointsWork() throws Exception {
        MockHttpSession admin = loginAs("admin", "admin123");

        mockMvc.perform(get("/api/products").param("q", "Basmati").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[0].name", containsString("Basmati")));

        String uniqueSuffix = UUID.randomUUID().toString().substring(0, 8);
        String createPayload = """
                {
                  "name": "Organic Honey 500g",
                  "sku": "TST-%s",
                  "barcode": "999%s",
                  "sellingPrice": 225.50,
                  "availableStock": 12,
                  "unit": "jar",
                  "hsnCode": "0409",
                  "gstRate": 5.00,
                  "isActive": true
                }
                """.formatted(uniqueSuffix, uniqueSuffix);

        MvcResult created = mockMvc.perform(post("/api/products")
                        .session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name", is("Organic Honey 500g")))
                .andExpect(jsonPath("$.availableStock", is(12)))
                .andExpect(jsonPath("$.hsnCode", is("0409")))
                .andExpect(jsonPath("$.gstRate", is(5.00)))
                .andReturn();

        JsonNode createdNode = objectMapper.readTree(created.getResponse().getContentAsString());
        long productId = createdNode.get("id").asLong();

        mockMvc.perform(post("/api/products")
                        .session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isConflict());

        String updatePayload = """
                {
                  "name": "Organic Honey 500g Premium",
                  "sku": "TST-%s",
                  "barcode": "999%s",
                  "sellingPrice": 240.00,
                  "availableStock": 12,
                  "unit": "jar",
                  "hsnCode": "0409",
                  "gstRate": 5.00,
                  "isActive": true
                }
                """.formatted(uniqueSuffix, uniqueSuffix);

        mockMvc.perform(put("/api/products/{id}", productId)
                        .session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Organic Honey 500g Premium")))
                .andExpect(jsonPath("$.sellingPrice", is(240.00)));

        mockMvc.perform(patch("/api/products/{id}/stock", productId)
                        .session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 8}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableStock", is(20)));
    }

    @Test
    void saleCreationIdempotencyReturnsShiftsAndReportsWorkEndToEnd() throws Exception {
        MockHttpSession admin = loginAs("admin", "admin123");
        MockHttpSession cashier = loginAs("cashier", "cashier123");

        // Open a shift for cashier on Counter #1
        MvcResult countersRes = mockMvc.perform(get("/api/counters").session(cashier))
                .andExpect(status().isOk())
                .andReturn();
        long counterId = objectMapper.readTree(countersRes.getResponse().getContentAsString()).get(0).get("id").asLong();

        MvcResult openShiftRes = mockMvc.perform(post("/api/shifts/open")
                        .session(cashier)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"counterId\": %d, \"openingCash\": 500.00}".formatted(counterId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("OPEN")))
                .andReturn();
        long shiftId = objectMapper.readTree(openShiftRes.getResponse().getContentAsString()).get("id").asLong();

        Product oil = createTempProductWithGst("GST Five Oil", 105.00, 10, "1512", 5.00);
        Product soap = createTempProductWithGst("GST Eighteen Soap", 118.00, 10, "3401", 18.00);

        UUID idempotencyKey = UUID.randomUUID();
        String salePayload = """
                {
                  "idempotencyKey": "%s",
                  "items": [
                    { "productId": %d, "quantity": 2 },
                    { "productId": %d, "quantity": 1 }
                  ],
                  "discount": 0.00,
                  "cashReceived": 400.00,
                  "customerName": "Fresh Mart Traders",
                  "customerGstin": "29abcde1234f1z5"
                }
                """.formatted(idempotencyKey, oil.getId(), soap.getId());

        // 2 * 105 (5% GST -> 200+10) + 1 * 118 (18% GST -> 100+18) = 328.00 total, 300.00 taxable, 28.00 tax
        MvcResult saleRes = mockMvc.perform(post("/api/sales")
                        .session(cashier)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(salePayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalPayable", is(328.00)))
                .andExpect(jsonPath("$.taxableAmount", is(300.00)))
                .andExpect(jsonPath("$.cgstAmount", is(14.00)))
                .andExpect(jsonPath("$.sgstAmount", is(14.00)))
                .andExpect(jsonPath("$.totalTax", is(28.00)))
                .andExpect(jsonPath("$.changeAmount", is(72.00)))
                .andExpect(jsonPath("$.customerGstin", is("29ABCDE1234F1Z5")))
                .andReturn();

        JsonNode saleNode = objectMapper.readTree(saleRes.getResponse().getContentAsString());
        long saleId = saleNode.get("id").asLong();
        long oilSaleItemId = saleNode.get("items").get(0).get("id").asLong();

        assertEquals(8, productRepository.findById(oil.getId()).orElseThrow().getAvailableStock());
        assertEquals(9, productRepository.findById(soap.getId()).orElseThrow().getAvailableStock());

        // Idempotent replay does not re-deduct stock
        mockMvc.perform(post("/api/sales")
                        .session(cashier)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(salePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) saleId)));
        assertEquals(8, productRepository.findById(oil.getId()).orElseThrow().getAvailableStock());

        // Process partial return (1 unit of oil = 105.00 refund, 5.00 GST reversal, stock restored 8 -> 9)
        String returnPayload = """
                {
                  "idempotencyKey": "%s",
                  "saleId": %d,
                  "reason": "Damaged bottle",
                  "items": [
                    { "saleItemId": %d, "quantity": 1 }
                  ]
                }
                """.formatted(UUID.randomUUID(), saleId, oilSaleItemId);

        mockMvc.perform(post("/api/returns")
                        .session(cashier)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(returnPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalRefund", is(105.00)))
                .andExpect(jsonPath("$.taxableRefund", is(100.00)))
                .andExpect(jsonPath("$.totalTaxRefund", is(5.00)));

        assertEquals(9, productRepository.findById(oil.getId()).orElseThrow().getAvailableStock());

        // Returning 2 more when only 1 remains must fail cleanly
        String excessReturnPayload = """
                {
                  "idempotencyKey": "%s",
                  "saleId": %d,
                  "items": [{ "saleItemId": %d, "quantity": 2 }]
                }
                """.formatted(UUID.randomUUID(), saleId, oilSaleItemId);

        mockMvc.perform(post("/api/returns")
                        .session(cashier)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(excessReturnPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("remaining returnable: 1")));

        // Close shift: opening 500 + sale 328 - refund 105 = expected 723.00; actual 723.00 -> variance 0.00
        mockMvc.perform(post("/api/shifts/{id}/close", shiftId)
                        .session(cashier)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"actualCash\": 723.00, \"notes\": \"Balanced drawer\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CLOSED")))
                .andExpect(jsonPath("$.expectedCash", is(723.00)))
                .andExpect(jsonPath("$.cashVariance", is(0.00)));

        // Admin reports summary & CSV exports
        mockMvc.perform(get("/api/reports/summary").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.invoiceCount", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.returnCount", greaterThanOrEqualTo(1)));

        mockMvc.perform(get("/api/reports/sales.csv").session(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Invoice Number")));

        mockMvc.perform(get("/api/reports/gst.csv").session(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("GST Rate (%)")));
    }

    @Test
    void saleRejectsInvalidInputsAndInsufficientStockAtomically() throws Exception {
        MockHttpSession admin = loginAs("admin", "admin123");

        Product available = createTempProductWithGst("Test Soap", 40.00, 10, null, 0.00, true);
        Product scarce = createTempProductWithGst("Test Butter", 60.00, 1, null, 0.00, true);
        Product inactive = createTempProductWithGst("Old Stock", 30.00, 5, null, 0.00, false);

        // Insufficient stock leaves first product untouched
        String insufficientPayload = """
                {
                  "idempotencyKey": "%s",
                  "items": [
                    { "productId": %d, "quantity": 3 },
                    { "productId": %d, "quantity": 2 }
                  ],
                  "discount": 0.00,
                  "cashReceived": 500.00
                }
                """.formatted(UUID.randomUUID(), available.getId(), scarce.getId());

        mockMvc.perform(post("/api/sales")
                        .session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(insufficientPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Insufficient stock")));

        assertEquals(10, productRepository.findById(available.getId()).orElseThrow().getAvailableStock());

        // Invalid GSTIN rejected
        String invalidGstinPayload = """
                {
                  "idempotencyKey": "%s",
                  "items": [{ "productId": %d, "quantity": 1 }],
                  "discount": 0.00,
                  "cashReceived": 50.00,
                  "customerGstin": "BADGSTIN"
                }
                """.formatted(UUID.randomUUID(), available.getId());

        mockMvc.perform(post("/api/sales")
                        .session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidGstinPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("GSTIN")));

        // Walk-in without GSTIN succeeds with null customerGstin
        String walkInPayload = """
                {
                  "idempotencyKey": "%s",
                  "items": [{ "productId": %d, "quantity": 1 }],
                  "discount": 0.00,
                  "cashReceived": 50.00
                }
                """.formatted(UUID.randomUUID(), available.getId());

        mockMvc.perform(post("/api/sales")
                        .session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(walkInPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerGstin", nullValue()));

        // Inactive product rejected
        String inactivePayload = """
                {
                  "idempotencyKey": "%s",
                  "items": [{ "productId": %d, "quantity": 1 }],
                  "discount": 0.00,
                  "cashReceived": 50.00
                }
                """.formatted(UUID.randomUUID(), inactive.getId());

        mockMvc.perform(post("/api/sales")
                        .session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inactivePayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("inactive")));
    }

    private Product createTempProductWithGst(String name, double price, int stock, String hsnCode, double gstRate) {
        return createTempProductWithGst(name, price, stock, hsnCode, gstRate, true);
    }

    private Product createTempProductWithGst(String name, double price, int stock, String hsnCode, double gstRate, boolean active) {
        String code = UUID.randomUUID().toString().substring(0, 8);
        Product p = new Product();
        p.setName(name + " " + code);
        p.setSku("SKU-" + code);
        p.setBarcode("BRC-" + code);
        p.setSellingPrice(BigDecimal.valueOf(price));
        p.setAvailableStock(stock);
        p.setUnit("pcs");
        p.setHsnCode(hsnCode);
        p.setGstRate(BigDecimal.valueOf(gstRate));
        p.setIsActive(active);
        return productRepository.save(p);
    }
}
