package com.wineshop;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class OwnerFeaturesIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void returnsProfitDayClosingBulkBeerPurchasesAndExciseRegisterWork() throws Exception {
        String adminToken = login("admin@test.local", "AdminPass@123");

        // Create seller
        mockMvc.perform(post("/api/admin/sellers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Owner Feat Seller",
                                "email", "ofseller@test.local",
                                "phone", "9876543211",
                                "password", "Seller@1234"
                        ))))
                .andExpect(status().isCreated());
        String sellerToken = login("ofseller@test.local", "Seller@1234");

        // Create brand + QR wine product + BULK_BARCODE beer product
        long brandId = createAndGetId("/api/admin/brands", adminToken, Map.of(
                "name", "OwnerTest Brand",
                "description", "Integration brand"
        ));
        long wineId = createAndGetId("/api/admin/products", adminToken, Map.of(
                "brandId", brandId,
                "name", "Reserve Wine",
                "category", "WINE",
                "volumeMl", 750,
                "purchasePrice", 800,
                "mrpPrice", 1200,
                "trackingMode", "QR_UNIT",
                "bulkQuantity", 0
        ));
        long beerId = createAndGetId("/api/admin/products", adminToken, Map.of(
                "brandId", brandId,
                "name", "Lager Beer",
                "category", "BEER",
                "volumeMl", 650,
                "eanBarcode", "8909999000012",
                "purchasePrice", 120,
                "mrpPrice", 200,
                "trackingMode", "BULK_BARCODE",
                "bulkQuantity", 10
        ));

        // 1. Supplier + Purchase adds bulk beer stock (+12 => 22)
        long supId = createAndGetId("/api/admin/suppliers", adminToken, Map.of(
                "name", "Pune Drinks Wholesale",
                "phone", "9822000011"
        ));
        mockMvc.perform(post("/api/admin/purchases")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "supplierId", supId,
                                "invoiceNumber", "SUP-001",
                                "invoiceDate", LocalDate.now().toString(),
                                "paymentStatus", "PAID",
                                "items", List.of(Map.of("productId", beerId, "quantity", 12, "unitCost", 130))
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount", is(1560.0)));

        // Register 1 QR wine bottle
        mockMvc.perform(post("/api/admin/bottles")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("productId", wineId, "qrCode", "QR-OWNER-TEST-01"))))
                .andExpect(status().isCreated());

        // 2. Unified POS lookup works for beer barcode
        mockMvc.perform(get("/api/seller/lookup").param("code", "8909999000012")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trackingMode", is("BULK_BARCODE")))
                .andExpect(jsonPath("$.availableQuantity", is(22)));

        // 3. Checkout mixes 1 QR wine (1200) + 3 bulk beers (3x200 = 600) = 1800, with WhatsApp phone
        MvcResult saleRes = mockMvc.perform(post("/api/seller/sales")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "qrCodes", List.of("QR-OWNER-TEST-01"),
                                "bulkItems", List.of(Map.of("productId", beerId, "quantity", 3)),
                                "paymentMethod", "CASH",
                                "customerPhone", "9876543210"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalBottles", is(4)))
                .andExpect(jsonPath("$.totalMrpAmount", is(1800.0)))
                .andExpect(jsonPath("$.customerPhone", is("9876543210")))
                .andReturn();
        JsonNode saleNode = objectMapper.readTree(saleRes.getResponse().getContentAsString());
        long saleId = saleNode.get("id").asLong();
        long wineItemId = -1;
        for (JsonNode it : saleNode.get("items")) {
            if ("QR-OWNER-TEST-01".equals(it.get("qrCode").asText())) {
                wineItemId = it.get("id").asLong();
            }
        }

        // Profit before return: rev 1800, cost 800 + 3*130 = 1190, profit = 610
        mockMvc.perform(get("/api/admin/reports/profit").param("groupBy", "brand")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenue", is(1800.0)))
                .andExpect(jsonPath("$.totalCost", is(1190.0)))
                .andExpect(jsonPath("$.grossProfit", is(610.0)));

        // 4. Seller requests bottle return -> Owner approves -> bottle is AVAILABLE and can be resold!
        long reqId = createAndGetId("/api/seller/returns", sellerToken, Map.of(
                "saleId", saleId,
                "saleItemId", wineItemId,
                "requestType", "RETURN_BOTTLE",
                "conditionType", "RESELLABLE",
                "reason", "Customer picked wrong wine"
        ));
        mockMvc.perform(post("/api/admin/returns/" + reqId + "/approve")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("conditionType", "RESELLABLE", "note", "Seal ok"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("APPROVED")));

        // Verify returned QR bottle can be resold!
        mockMvc.perform(get("/api/seller/lookup").param("code", "QR-OWNER-TEST-01")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trackingMode", is("QR_UNIT")));

        // Profit after wine return: only 3 beers left => rev 600, cost 390, profit 210
        mockMvc.perform(get("/api/admin/reports/profit").param("groupBy", "day")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenue", is(600.0)))
                .andExpect(jsonPath("$.totalCost", is(390.0)))
                .andExpect(jsonPath("$.grossProfit", is(210.0)));

        // 5. Day Closing preview & close (net cash = 600)
        String today = LocalDate.now().toString();
        mockMvc.perform(get("/api/admin/day-closing/preview").param("date", today)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expectedCash", is(600.0)))
                .andExpect(jsonPath("$.totalRefunds", is(1200.0)));

        mockMvc.perform(post("/api/admin/day-closing")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "closingDate", today,
                                "openingCash", 500,
                                "countedCash", 1090,
                                "settledUpi", 0,
                                "settledCard", 0,
                                "notes", "Rs 10 short"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cashVariance", is(-10.0)));

        // 6. Split payment checkout (2 beers = 400 => 150 Cash + 250 UPI) + Thermal 80mm & 58mm PDFs
        MvcResult splitRes = mockMvc.perform(post("/api/seller/sales")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "bulkItems", List.of(Map.of("productId", beerId, "quantity", 2)),
                                "paymentMethod", "SPLIT",
                                "cashAmount", 150,
                                "upiAmount", 250,
                                "cardAmount", 0
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentMethod", is("SPLIT")))
                .andExpect(jsonPath("$.cashAmount", is(150.0)))
                .andExpect(jsonPath("$.upiAmount", is(250.0)))
                .andReturn();
        long splitSaleId = objectMapper.readTree(splitRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/seller/sales/" + splitSaleId + "/receipt").param("format", "80mm")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/seller/sales/" + splitSaleId + "/receipt").param("format", "58mm")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk());

        // 7. Draft Excise Register endpoint responds
        mockMvc.perform(get("/api/admin/reports/excise-register").param("date", today)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    private String login(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    private long createAndGetId(String path, String token, Map<String, Object> body) throws Exception {
        MvcResult res = mockMvc.perform(post(path)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private String json(Object obj) throws Exception {
        return objectMapper.writeValueAsString(obj);
    }
}
