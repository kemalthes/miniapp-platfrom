package com.kemaless.kemalessbank.miniapp;

import com.kemaless.kemalessbank.common.BadRequestException;
import com.kemaless.kemalessbank.config.DemoMiniappCatalogProperties;
import com.kemaless.kemalessbank.platform.PlatformApiClient;
import com.kemaless.kemalessbank.security.JwtService;
import com.kemaless.kemalessbank.user.BankUser;
import com.kemaless.kemalessbank.user.UserService;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class MiniappService {

    private final UserService userService;
    private final PlatformApiClient platformApiClient;
    private final DemoMiniappCatalogProperties demoMiniappCatalog;
    private final JwtService jwtService;

    public MiniappService(
            UserService userService,
            PlatformApiClient platformApiClient,
            DemoMiniappCatalogProperties demoMiniappCatalog,
            JwtService jwtService) {
        this.userService = userService;
        this.platformApiClient = platformApiClient;
        this.demoMiniappCatalog = demoMiniappCatalog;
        this.jwtService = jwtService;
    }

    public List<MiniappCatalogItem> catalog() {
        if (platformApiClient.enabled()) {
            return platformApiClient.getCatalog();
        }
        if (!demoMiniappCatalog.enabled() || demoMiniappCatalog.items().isEmpty()) {
            return List.of();
        }
        return demoMiniappCatalog.items().stream()
                .map(i -> new MiniappCatalogItem(
                        i.code(),
                        i.name(),
                        i.description() != null ? i.description() : "",
                        i.iconUrl() != null && !i.iconUrl().isBlank() ? i.iconUrl() : null,
                        "PUBLISHED",
                        Map.of("demo", true, "kind", "payments")))
                .toList();
    }

    public MiniappLaunchSessionResponse launch(String username, String miniAppCode, MiniappLaunchOverrides overrides) {
        BankUser user = userService.requireByUsername(username);
        if (!platformApiClient.enabled()) {
            return launchDemo(user, miniAppCode);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        Map<String, Object> userPayload = new LinkedHashMap<>();
        userPayload.put("externalUserId", user.getUsername());
        userPayload.put("email", user.getEmail() != null ? user.getEmail() : "");
        userPayload.put("roles", user.roles());
        userPayload.put("groups", List.of());
        userPayload.put("attributes", Map.of());
        body.put("user", userPayload);
        if (overrides != null && overrides.device() != null) {
            body.put(
                    "device",
                    Map.of(
                            "deviceId",
                            nullToDefault(overrides.device().deviceId(), "host-web"),
                            "platform",
                            nullToDefault(overrides.device().platform(), "web")));
        } else {
            body.put("device", Map.of("deviceId", "host-web", "platform", "web"));
        }
        body.put("context", overrides != null ? overrides.context() : Map.of());
        MiniappLaunchSessionResponse session = platformApiClient.launch(miniAppCode, body);
        log.info("Miniapp launch session created: username={}, miniAppCode={}", username, miniAppCode);
        return session;
    }

    private MiniappLaunchSessionResponse launchDemo(BankUser user, String miniAppCode) {
        if (!demoMiniappCatalog.enabled()) {
            throw new BadRequestException(
                    "Интеграция с платформой miniapp отключена. Включите bank.platform.enabled или bank.demo-miniapps.enabled=true.");
        }
        DemoMiniappCatalogProperties.Item item = demoMiniappCatalog
                .findByCode(miniAppCode)
                .orElseThrow(() -> new BadRequestException("Неизвестный miniapp: " + miniAppCode));
        String base = item.launchBaseUrl();
        if (base == null || base.isBlank()) {
            throw new BadRequestException("Для miniapp не задан launch-base-url (демо-каталог)");
        }
        String ticket = jwtService.createMiniappExchangeTicket(user, miniAppCode).token();
        String mini = URLEncoder.encode(miniAppCode, StandardCharsets.UTF_8);
        String sep = base.contains("?") ? "&" : "?";
        String launchUrl = base + sep + "ticket=" + URLEncoder.encode(ticket, StandardCharsets.UTF_8) + "&miniAppCode=" + mini;
        log.info("Demo miniapp launch ticket issued: username={}, miniAppCode={}, expiresInSeconds=60", user.getUsername(), miniAppCode);
        return new MiniappLaunchSessionResponse(launchUrl, 3600);
    }

    public void notifyPlatformUserLogout(String username) {
        platformApiClient.logoutUserSessions(username);
    }

    private static String nullToDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
