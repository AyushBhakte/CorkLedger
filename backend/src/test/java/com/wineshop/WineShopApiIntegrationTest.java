package com.wineshop;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wineshop.entity.enums.BottleStatus;
import com.wineshop.repository.BottleRepository;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WineShopApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BottleRepository bottleRepository;

    @Test
    void fullEndToEndWorkflowAndSecurityRules() throws Exception {
        // 1. Public health check works; protected endpoints return 401
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("UP")));

        mockMvc.perform(get("/api/admin/brands"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/seller/dashboard"))
                .andExpect(status().isUnauthorized());

        // 2. Specific login error messages + Admin login
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "nobody@test.local", "password", "AdminPass@123"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", containsString("Incorrect email")));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "admin@test.local", "password", "WrongPwd"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", containsString("Incorrect password")));

        String adminToken = login("admin@test.local", "AdminPass@123", "ADMIN");

        // 3. Configure tax rate 18% (inclusive MRP mode)
        mockMvc.perform(put("/api/admin/settings")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "shopName", "Heritage Wines",
                                "address", "MG Road, Pune",
                                "phone", "9876543210",
                                "exciseLicenseNo", "MH-EXC-2026-01",
                                "taxId", "27ABCDE1234F1Z5",
                                "taxRatePercent", 18.00,
                                "invoicePrefix", "HW",
                                "defaultLowStockThreshold", 3
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.invoicePrefix", is("HW")));

        // 4. Create 2 sellers
        long seller1Id = createSeller(adminToken, "Rahul Seller", "rahul@test.local", "Seller@123");
        long seller2Id = createSeller(adminToken, "Priya Seller", "priya@test.local", "Seller@123");
        String seller1Token = login("rahul@test.local", "Seller@123", "SELLER");
        String seller2Token = login("priya@test.local", "Seller@123", "SELLER");

        // 5. RBAC: Seller calling Admin APIs directly MUST get 403 Forbidden
        mockMvc.perform(get("/api/admin/brands").header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/brands")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Hacked"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/reports/by-brand").header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isForbidden());

        // 6. Admin creates Brand & Product
        MvcResult brandRes = mockMvc.perform(post("/api/admin/brands")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Sula Vineyards", "description", "Nashik winery"))))
                .andExpect(status().isCreated())
                .andReturn();
        long brandId = readJson(brandRes).get("id").asLong();

        MvcResult prodRes = mockMvc.perform(post("/api/admin/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "brandId", brandId,
                                "name", "Shiraz Red Wine",
                                "category", "WINE",
                                "volumeMl", 750,
                                "purchasePrice", 850.00,
                                "mrpPrice", 1180.00,
                                "lowStockThreshold", 2
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long productId = readJson(prodRes).get("id").asLong();

        // 7. Single QR bottle registration + duplicate detection
        mockMvc.perform(post("/api/admin/bottles")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("productId", productId, "qrCode", "QR-MFR-001"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.qrSource", is("MANUFACTURER")));

        mockMvc.perform(get("/api/admin/bottles/check-qr")
                        .param("qr", "QR-MFR-001")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exists", is(true)))
                .andExpect(jsonPath("$.message", containsString("already registered")));

        mockMvc.perform(post("/api/admin/bottles")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("productId", productId, "qrCode", "QR-MFR-001"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("This bottle is already registered")));

        // 8. Bulk registration rejects intra-batch dupes (400) and DB dupes (409), succeeds for unique
        mockMvc.perform(post("/api/admin/bottles/bulk")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("productId", productId, "qrCodes", List.of("QR-DUP-1", "QR-DUP-1")))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/admin/bottles/bulk")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("productId", productId, "qrCodes", List.of("QR-NEW-1", "QR-MFR-001")))))
                .andExpect(status().isConflict());
        assertTrue(bottleRepository.findByQrCodeWithDetails("QR-NEW-1").isEmpty());

        mockMvc.perform(post("/api/admin/bottles/bulk")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("productId", productId, "qrCodes", List.of("QR-MFR-002", "QR-MFR-003")))))
                .andExpect(status().isCreated());

        // 9. Generate shop QR stickers for brands without QR codes + download PNG
        MvcResult genRes = mockMvc.perform(post("/api/admin/bottles/generate")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("productId", productId, "quantity", 2))))
                .andExpect(status().isCreated())
                .andReturn();
        long generatedBottleId = readJson(genRes).get(0).get("id").asLong();
        assertEquals("SHOP_GENERATED", readJson(genRes).get(0).get("qrSource").asText());

        mockMvc.perform(get("/api/admin/bottles/" + generatedBottleId + "/qr-image")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG));

        // 10. Seller read-only inventory MUST hide wholesale purchasePrice
        mockMvc.perform(get("/api/seller/inventory/by-product")
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].availableQuantity", is(5)))
                .andExpect(jsonPath("$[0].purchasePrice", nullValue()));

        // 11. Seller lookup valid vs unregistered QR
        mockMvc.perform(get("/api/seller/bottles/lookup")
                        .param("qr", "QR-MFR-001")
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mrpPrice", is(1180.0)));

        mockMvc.perform(get("/api/seller/bottles/lookup")
                        .param("qr", "NO-SUCH-QR")
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isNotFound());

        // 12. Seller 1 checks out QR-MFR-001 (MRP 1180 @ 18% inclusive -> 1000 base + 180 tax)
        MvcResult saleRes = mockMvc.perform(post("/api/seller/sales")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "qrCodes", List.of("QR-MFR-001"),
                                "paymentMethod", "UPI"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalMrpAmount", is(1180.0)))
                .andExpect(jsonPath("$.subtotalBase", is(1000.0)))
                .andExpect(jsonPath("$.taxAmount", is(180.0)))
                .andReturn();
        long saleId = readJson(saleRes).get("id").asLong();

        // 13. Already sold bottle rejected on lookup AND checkout; atomic rollback preserves QR-MFR-002
        mockMvc.perform(get("/api/seller/bottles/lookup")
                        .param("qr", "QR-MFR-001")
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/seller/sales")
                        .header("Authorization", "Bearer " + seller2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "qrCodes", List.of("QR-MFR-002", "QR-MFR-001"),
                                "paymentMethod", "CASH"
                        ))))
                .andExpect(status().isConflict());

        assertEquals(BottleStatus.AVAILABLE,
                bottleRepository.findByQrCodeWithDetails("QR-MFR-002").orElseThrow().getStatus());

        // 14. Seller 2 CANNOT read Seller 1's invoice or receipt (403)
        mockMvc.perform(get("/api/seller/sales/" + saleId)
                        .header("Authorization", "Bearer " + seller2Token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/seller/sales/" + saleId + "/receipt")
                        .header("Authorization", "Bearer " + seller2Token))
                .andExpect(status().isForbidden());

        // 15. PDF receipt, PDF report & Excel report return real binary documents
        byte[] receiptPdf = mockMvc.perform(get("/api/seller/sales/" + saleId + "/receipt")
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();
        assertTrue(receiptPdf.length > 500);

        byte[] reportPdf = mockMvc.perform(get("/api/admin/reports/export/pdf")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();
        assertTrue(reportPdf.length > 500);

        byte[] reportXlsx = mockMvc.perform(get("/api/admin/reports/export/excel")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertTrue(reportXlsx.length > 1000);

        // 16. Deactivating Seller 2 immediately invalidates their existing JWT
        mockMvc.perform(patch("/api/admin/sellers/" + seller2Id + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "INACTIVE"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/seller/dashboard")
                        .header("Authorization", "Bearer " + seller2Token))
                .andExpect(status().isUnauthorized());

        // 17. Admin Forgot Password recovery code validation & reset
        mockMvc.perform(post("/api/auth/reset-admin-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "email", "admin@test.local",
                                "recoveryCode", "WRONG-CODE",
                                "newPassword", "NewAdmin@456"
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/auth/reset-admin-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "email", "rahul@test.local",
                                "recoveryCode", "TEST-RECOVERY-9988",
                                "newPassword", "NewSeller@456"
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/auth/reset-admin-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "email", "admin@test.local",
                                "recoveryCode", "TEST-RECOVERY-9988",
                                "newPassword", "NewAdmin@456"
                        ))))
                .andExpect(status().isOk());

        login("admin@test.local", "NewAdmin@456", "ADMIN");

        assertTrue(seller1Id > 0);
    }

    private String login(String email, String password, String expectedRole) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role", is(expectedRole)))
                .andReturn();
        return readJson(res).get("token").asText();
    }

    private long createSeller(String adminToken, String name, String email, String pwd) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/admin/sellers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", name,
                                "email", email,
                                "phone", "9999988888",
                                "password", pwd
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return readJson(res).get("id").asLong();
    }

    private String json(Object obj) throws Exception {
        return objectMapper.writeValueAsString(obj);
    }

    private JsonNode readJson(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
