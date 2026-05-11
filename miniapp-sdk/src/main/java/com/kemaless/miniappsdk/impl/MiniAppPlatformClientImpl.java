package com.kemaless.miniappsdk.impl;

import com.kemaless.miniappsdk.api.MiniAppPlatformClient;
import com.kemaless.miniappsdk.api.dto.*;
import com.kemaless.miniappsdk.api.dto.response.HostTokenResponse;
import com.kemaless.miniappsdk.exception.RealmException;
import lombok.Builder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
public class MiniAppPlatformClientImpl implements MiniAppPlatformClient {

    private final String platformUrl;
    private final String realmCode;
    private final String clientId;
    private final String clientSecret;
    private final RestClient restClient;

    private String cacheToken;
    private Instant tokenExpirationTime;

    @Builder
    public MiniAppPlatformClientImpl(String platformUrl,
                                     String realmCode,
                                     String clientId,
                                     String clientSecret) {
        this.platformUrl = platformUrl;
        this.realmCode = realmCode;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.restClient = RestClient.builder()
                .baseUrl(platformUrl)
                .requestInterceptor(observabilityInterceptor())
                .build();

        log.info("Initialized MiniAppPlatformClient for realm: {}", realmCode);
    }

    @Override
    public synchronized HostToken getToken() {
        if (cacheToken != null && Instant.now().plusSeconds(10).isBefore(tokenExpirationTime)) {
            log.debug("Using cached host service token for realm: {}. Expires in {} seconds",
                    realmCode, ChronoUnit.SECONDS.between(Instant.now(), tokenExpirationTime));

            long remainingSeconds = ChronoUnit.SECONDS.between(Instant.now(), tokenExpirationTime);
            return HostToken.builder()
                    .accessToken(cacheToken)
                    .expiresIn(remainingSeconds)
                    .tokenType("Bearer")
                    .build();
        }

        log.info("Requesting new host service token for realm: {}", realmCode);

        HostTokenResponse response = restClient.post()
                .uri("/api/realms/{realmCode}/auth/token", realmCode)
                .body(Map.of("clientId", clientId, "clientSecret", clientSecret))
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw new RealmException(
                            "Host authorization failed. Status: " + res.getStatusCode(),
                            HttpStatus.valueOf(res.getStatusCode().value())
                    );
                })
                .body(HostTokenResponse.class);

        if (response == null || response.getAccessToken() == null) {
            throw new RealmException("Platform returned an empty token response", HttpStatus.UNAUTHORIZED);
        }

        this.cacheToken = response.getAccessToken();
        this.tokenExpirationTime = Instant.now().plusSeconds(response.getExpiresIn());

        log.debug("Successfully obtained and cached new token. Expires in {} seconds", response.getExpiresIn());

        return HostToken.builder()
                .accessToken(cacheToken)
                .expiresIn(response.getExpiresIn())
                .tokenType("Bearer")
                .build();
    }

    @Override
    public List<MiniAppInfo> getCatalog() {
        log.debug("Fetching mini-app catalog for realm: {}", realmCode);

        return restClient.get()
                .uri("/api/realms/{realmCode}/miniapps/catalog", realmCode)
                .header("Authorization", "Bearer " + getToken().getAccessToken())
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw new RealmException("Failed to fetch catalog. Status: " + res.getStatusCode(),
                            HttpStatus.valueOf(res.getStatusCode().value()));
                })
                .body(new ParameterizedTypeReference<List<MiniAppInfo>>() {});
    }

    @Override
    public LaunchResult launchMiniApp(String miniAppCode, UserContext userContext) {
        log.info("Attempting to launch mini-app '{}' for user '{}' in realm '{}'",
                miniAppCode, userContext.getExternalUserId(), realmCode);

        return restClient.post()
                .uri("/api/realms/{realmCode}/miniapps/{miniAppCode}/launch", realmCode, miniAppCode)
                .header("Authorization", "Bearer " + getToken().getAccessToken())
                .body(Map.of("user", userContext))
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw new RealmException("Failed to launch mini-app. Status: " + res.getStatusCode(),
                            HttpStatus.valueOf(res.getStatusCode().value()));
                })
                .body(LaunchResult.class);
    }

    @Override
    public void logoutUser(String externalUserId) {
        log.info("Logging out user '{}' from realm '{}'", externalUserId, realmCode);

        restClient.post()
                .uri("/api/realms/{realmCode}/sessions/logout", realmCode)
                .header("Authorization", "Bearer " + getToken().getAccessToken())
                .body(Map.of("externalUserId", externalUserId))
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw new RealmException("Failed to logout user. Status: " + res.getStatusCode(),
                            HttpStatus.valueOf(res.getStatusCode().value()));
                })
                .toBodilessEntity();
    }

    @Override
    public void trackEvent(String miniAppCode, String eventName, Map<String, Object> payload) {
        log.debug("Tracking event '{}' for mini-app '{}' in realm '{}'", eventName, miniAppCode, realmCode);

        restClient.post()
                .uri("/api/realms/{realmCode}/miniapps/{miniAppCode}/events", realmCode, miniAppCode)
                .header("Authorization", "Bearer " + getToken().getAccessToken())
                .body(Map.of("eventName", eventName, "payload", payload))
                .retrieve()
                .toBodilessEntity();
    }


    private ClientHttpRequestInterceptor observabilityInterceptor() {
        return (req, body, execution) -> {
            String requestId = UUID.randomUUID().toString();
            req.getHeaders().add("X-Request-ID", requestId);

            log.info("[RequestId: {}] Sending request: {} {}", requestId, req.getMethod(), req.getURI());

            ClientHttpResponse response = execution.execute(req, body);

            log.info("[RequestId: {}] Received response with status: {}", requestId, response.getStatusCode());

            return response;
        };
    }
}