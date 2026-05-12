package com.kemaless.paymentminiapp.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "miniapp")
public record MiniappPlatformProperties(
        String realmCode,
        String defaultMiniAppCode,
        Platform platform,
        Sso sso) {

    public MiniappPlatformProperties {
        realmCode = blankToDefault(realmCode, "bank-mobile");
        defaultMiniAppCode = blankToDefault(defaultMiniAppCode, "payment-service");
        if (platform == null) {
            platform = new Platform("");
        }
        if (sso == null) {
            sso = new Sso(true, Duration.ofSeconds(5), Duration.ofSeconds(30));
        }
    }

    public record Platform(String baseUrl) {
        public Platform {
            baseUrl = baseUrl == null ? "" : baseUrl.replaceAll("/$", "");
        }
    }

    public record Sso(boolean acceptDemoTickets, Duration connectTimeout, Duration readTimeout) {
        public Sso {
            connectTimeout = connectTimeout == null ? Duration.ofSeconds(5) : connectTimeout;
            readTimeout = readTimeout == null ? Duration.ofSeconds(30) : readTimeout;
        }
    }

    private static String blankToDefault(String v, String d) {
        return v == null || v.isBlank() ? d : v.trim();
    }
}
