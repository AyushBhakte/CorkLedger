package com.wineshop;

import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Collections;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Uses its own in-memory database. Your MySQL data is never touched. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:wineshop_security;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityHardeningIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void healthChecksTheDatabase() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.database", is("UP")));
    }

    @Test
    void repeatedWrongPasswordsAreBlocked() throws Exception {
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(loginRequest("admin@test.local", "wrong-password").with(address("10.0.0.1")))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(loginRequest("admin@test.local", "AdminPass@123").with(address("10.0.0.1")))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
        // Another computer is not locked out
        mockMvc.perform(loginRequest("admin@test.local", "AdminPass@123").with(address("10.0.0.2")))
                .andExpect(status().isOk());
    }

    @Test
    void recoveryCodeCannotBeGuessedForever() throws Exception {
        Map<String, String> body = Map.of(
                "email", "admin@test.local", "recoveryCode", "guess", "newPassword", "Another@123");
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(jsonPost("/api/auth/reset-admin-password", body).with(address("10.0.0.3")))
                    .andExpect(status().isForbidden());
        }
        mockMvc.perform(jsonPost("/api/auth/reset-admin-password", body).with(address("10.0.0.3")))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void forgedAndMissingTokensAreRejected() throws Exception {
        String token = token("admin@test.local", "AdminPass@123", "10.0.0.4");
        String forged = token.substring(0, token.length() - 4) + (token.endsWith("aaaa") ? "bbbb" : "aaaa");
        mockMvc.perform(get("/api/admin/brands").header("Authorization", "Bearer " + forged))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/brands").header("Authorization", "Bearer not.a.token"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/settings"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void passwordResetEndsOldSessions() throws Exception {
        String admin = token("admin@test.local", "AdminPass@123", "10.0.0.5");
        String created = mockMvc.perform(jsonPost("/api/admin/sellers", Map.of(
                        "fullName", "Session Seller", "email", "session@test.local", "password", "Seller@123"))
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long sellerId = objectMapper.readTree(created).get("id").asLong();

        String seller = token("session@test.local", "Seller@123", "10.0.0.5");
        mockMvc.perform(get("/api/seller/dashboard").header("Authorization", "Bearer " + seller))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.todayPersonalTransactions", is(0)));
        // A seller cannot reach admin actions, even on their own account
        mockMvc.perform(patch("/api/admin/sellers/" + sellerId + "/reset-password")
                        .header("Authorization", "Bearer " + seller)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newPassword\":\"Hijack@123\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/admin/sellers/" + sellerId + "/reset-password")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newPassword\":\"Changed@123\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/seller/dashboard").header("Authorization", "Bearer " + seller))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void badInputGivesAClearErrorNotACrash() throws Exception {
        String admin = "Bearer " + token("admin@test.local", "AdminPass@123", "10.0.0.6");
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{broken"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.trace").doesNotExist());
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(""))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.TEXT_PLAIN).content("hi"))
                .andExpect(status().isUnsupportedMediaType());
        mockMvc.perform(delete("/api/admin/brands").header("Authorization", admin))
                .andExpect(status().isMethodNotAllowed());
        mockMvc.perform(get("/api/admin/nothing-here").header("Authorization", admin))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/admin/bottles/check-qr").header("Authorization", admin))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/admin/bottles").param("status", "NOPE").header("Authorization", admin))
                .andExpect(status().isBadRequest());
        mockMvc.perform(jsonPost("/api/admin/sellers", Map.of(
                        "fullName", "Long", "email", "long@test.local", "password", "x".repeat(90)))
                        .header("Authorization", admin))
                .andExpect(status().isBadRequest());
        mockMvc.perform(jsonPost("/api/admin/bottles/bulk", Map.of(
                        "productId", 1, "qrCodes", Collections.nCopies(501, "q")))
                        .header("Authorization", admin))
                .andExpect(status().isBadRequest());
    }

    @Test
    void injectionTextIsTreatedAsPlainText() throws Exception {
        String admin = "Bearer " + token("admin@test.local", "AdminPass@123", "10.0.0.7");
        mockMvc.perform(get("/api/admin/bottles").param("search", "' OR '1'='1").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", is(0)));
    }

    @Test
    void unknownWebsitesAreNotAllowedByCors() throws Exception {
        String allowed = mockMvc.perform(options("/api/auth/login")
                        .header("Origin", "https://evil.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden())
                .andReturn().getResponse().getHeader("Access-Control-Allow-Origin");
        assertFalse("https://evil.example".equals(allowed));
    }

    private RequestPostProcessor address(String ip) {
        return request -> {
            request.setRemoteAddr(ip);
            return request;
        };
    }

    private MockHttpServletRequestBuilder jsonPost(String url, Object body) throws Exception {
        return post(url).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
    }

    private MockHttpServletRequestBuilder loginRequest(String email, String password) throws Exception {
        return jsonPost("/api/auth/login", Map.of("email", email, "password", password));
    }

    private String token(String email, String password, String ip) throws Exception {
        String body = mockMvc.perform(loginRequest(email, password).with(address(ip)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("token").asText();
    }
}
