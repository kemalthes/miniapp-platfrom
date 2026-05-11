package com.kemaless.paymentminiapp;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PaymentMiniappApplicationTests {

    static final MockWebServer PLATFORM = new MockWebServer();
    static final MockWebServer BANK = new MockWebServer();

    static {
        try {
            PLATFORM.start();
            BANK.start();
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    @DynamicPropertySource
    static void platformAndBankUrls(DynamicPropertyRegistry registry) {
        registry.add("miniapp.platform.base-url", () -> "http://127.0.0.1:" + PLATFORM.getPort());
        registry.add("miniapp.bank.base-url", () -> "http://127.0.0.1:" + BANK.getPort());
    }

    @AfterAll
    static void shutdown() throws IOException {
        PLATFORM.shutdown();
        BANK.shutdown();
    }

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void drainBankMock() throws Exception {
        while (BANK.takeRequest(1, TimeUnit.MILLISECONDS) != null) {}
    }

    @Test
    void contextLoads() {
        assertThat(rest.getForEntity("/api/health", String.class).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void demoTicketReturnsSessionShape() {
        ResponseEntity<String> res = rest.postForEntity(
                "/api/session/exchange",
                java.util.Map.of("ticket", "demo:alice", "miniAppCode", "payment-service"),
                String.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode root = readTree(res.getBody());
        assertThat(root.path("user").path("externalUserId").asText()).isEqualTo("alice");
        assertThat(root.path("miniApp").path("code").asText()).isEqualTo("payment-service");
    }

    @Test
    void realTicketCallsPlatformExchange() throws Exception {
        String platformJson =
                """
                {
                  "accessToken": "m-at",
                  "refreshToken": "m-rt",
                  "expiresIn": 900,
                  "user": { "externalUserId": "u1", "email": "u1@mail.com", "realmRoles": ["USER"] },
                  "realm": { "code": "bank-mobile" },
                  "miniApp": { "code": "payment-service" }
                }
                """;
        PLATFORM.enqueue(new MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(platformJson));

        ResponseEntity<String> res = rest.postForEntity(
                "/api/session/exchange",
                java.util.Map.of("ticket", "one-time-abc", "miniAppCode", "payment-service"),
                String.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode root = readTree(res.getBody());
        assertThat(root.path("accessToken").asText()).isEqualTo("m-at");
        assertThat(PLATFORM.getRequestCount()).isEqualTo(1);
        assertThat(PLATFORM.takeRequest().getPath()).isEqualTo("/api/realms/bank-mobile/sso/exchange");
    }

    @Test
    void paymentAccountsProxiesToBankWithAuthorization() throws Exception {
        BANK.enqueue(new MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody("[{\"id\":7,\"title\":\"Main\",\"status\":\"ACTIVE\"}]"));

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth("bank-jwt-xyz");
        ResponseEntity<String> res = rest.exchange(
                "/api/payment/accounts", HttpMethod.GET, new HttpEntity<>(headers), String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(BANK.takeRequest().getHeader("Authorization")).isEqualTo("Bearer bank-jwt-xyz");
        JsonNode arr = readTree(res.getBody());
        assertThat(arr.isArray()).isTrue();
        assertThat(arr.get(0).path("id").asInt()).isEqualTo(7);
    }

    @Test
    void paymentAccountsWithoutTokenReturns401() {
        ResponseEntity<String> res = rest.getForEntity("/api/payment/accounts", String.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(BANK.getRequestCount()).isEqualTo(0);
    }

    private JsonNode readTree(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }
}
