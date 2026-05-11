package com.kemaless.kemalessbank.platform;

import com.kemaless.kemalessbank.common.BadRequestException;
import com.kemaless.kemalessbank.config.PlatformProperties;
import com.kemaless.kemalessbank.miniapp.MiniappCatalogItem;
import com.kemaless.kemalessbank.miniapp.MiniappLaunchSessionResponse;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
@Slf4j
public class PlatformApiClient {

    private final PlatformProperties properties;
    private final RestClient restClient;

    private volatile String cachedHostToken;
    private volatile Instant cachedHostTokenExpiresAt = Instant.EPOCH;

    public PlatformApiClient(PlatformProperties properties, RestClient platformRestClient) {
        this.properties = properties;
        this.restClient = platformRestClient;
    }

    public boolean enabled() {
        return properties.enabled();
    }

    public List<MiniappCatalogItem> getCatalog() {
        if (!properties.enabled()) {
            return List.of();
        }
        requireRuntimeConfig();
        try {
            List<MiniappCatalogItem> items = restClient
                    .get()
                    .uri("/api/realms/{realmCode}/miniapps/catalog", properties.realmCode())
                    .headers(h -> h.setBearerAuth(hostAccessToken()))
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return items == null ? List.of() : List.copyOf(items);
        } catch (RestClientResponseException e) {
            throw platformException("Каталог miniapp", e);
        }
    }

    public MiniappLaunchSessionResponse launch(String miniAppCode, Map<String, Object> body) {
        if (!properties.enabled()) {
            throw new BadRequestException(
                    "Интеграция с платформой miniapp отключена (bank.platform.enabled=false). Включите и задайте URL, realm и credentials.");
        }
        requireRuntimeConfig();
        try {
            MiniappLaunchSessionResponse response = restClient
                    .post()
                    .uri(
                            "/api/realms/{realmCode}/miniapps/{miniAppCode}/launch",
                            properties.realmCode(),
                            miniAppCode)
                    .headers(h -> {
                        h.setBearerAuth(hostAccessToken());
                        h.setContentType(MediaType.APPLICATION_JSON);
                    })
                    .body(body)
                    .retrieve()
                    .body(MiniappLaunchSessionResponse.class);
            if (response == null || response.launchUrl() == null || response.launchUrl().isBlank()) {
                throw new BadRequestException("Платформа не вернула launchUrl для miniapp");
            }
            return response;
        } catch (RestClientResponseException e) {
            throw platformException("Запуск miniapp", e);
        }
    }

    public void logoutUserSessions(String externalUserId) {
        if (!properties.enabled()) {
            return;
        }
        requireRuntimeConfig();
        try {
            restClient
                    .post()
                    .uri("/api/realms/{realmCode}/sessions/logout", properties.realmCode())
                    .headers(h -> {
                        h.setBearerAuth(hostAccessToken());
                        h.setContentType(MediaType.APPLICATION_JSON);
                    })
                    .body(Map.of("externalUserId", externalUserId))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException e) {
            log.warn("Platform logout failed for {}: {} {}", externalUserId, e.getStatusCode(), e.getResponseBodyAsString());
        }
    }

    private void requireRuntimeConfig() {
        if (properties.baseUrl().isBlank()) {
            throw new BadRequestException("Задайте bank.platform.base-url (URL платформы).");
        }
        if (properties.realmCode().isBlank()) {
            throw new BadRequestException("Задайте bank.platform.realm-code (код Realm, ТЗ §2.2).");
        }
        if (properties.clientId().isBlank() || properties.clientSecret().isBlank()) {
            throw new BadRequestException("Задайте bank.platform.client-id и client-secret (Realm Client, ТЗ §2.3).");
        }
    }

    private String hostAccessToken() {
        Instant now = Instant.now();
        if (cachedHostToken != null && cachedHostTokenExpiresAt.isAfter(now.plusSeconds(30))) {
            return cachedHostToken;
        }
        synchronized (this) {
            if (cachedHostToken != null && cachedHostTokenExpiresAt.isAfter(now.plusSeconds(30))) {
                return cachedHostToken;
            }
            Map<String, Object> response;
            try {
                response = restClient
                        .post()
                        .uri("/api/realms/{realmCode}/auth/token", properties.realmCode())
                        .headers(h -> h.setContentType(MediaType.APPLICATION_JSON))
                        .body(Map.of("clientId", properties.clientId(), "clientSecret", properties.clientSecret()))
                        .retrieve()
                        .body(new ParameterizedTypeReference<>() {});
            } catch (RestClientResponseException e) {
                throw platformException("Получение host service token у платформы", e);
            }
            if (response == null) {
                throw new BadRequestException("Пустой ответ при получении host service token");
            }
            String accessToken = Objects.toString(response.get("accessToken"), "").trim();
            if (accessToken.isBlank()) {
                throw new BadRequestException("Платформа не вернула accessToken");
            }
            int ttl = 900;
            Object exp = response.get("expiresIn");
            if (exp instanceof Number n && n.intValue() > 0) {
                ttl = n.intValue();
            }
            cachedHostToken = accessToken;
            cachedHostTokenExpiresAt = now.plusSeconds(ttl);
            return cachedHostToken;
        }
    }

    private BadRequestException platformException(String action, RestClientResponseException e) {
        String detail = e.getResponseBodyAsString();
        if (detail != null && detail.length() > 500) {
            detail = detail.substring(0, 500) + "...";
        }
        log.warn("{}: status={} body={}", action, e.getStatusCode(), detail);
        return new BadRequestException(action + " недоступен (" + e.getStatusCode().value() + ")"
                + (detail == null || detail.isBlank() ? "" : ": " + detail));
    }
}
