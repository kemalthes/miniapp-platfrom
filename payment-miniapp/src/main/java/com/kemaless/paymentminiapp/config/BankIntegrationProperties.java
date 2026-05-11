package com.kemaless.paymentminiapp.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "miniapp.bank")
public record BankIntegrationProperties(String baseUrl, Duration connectTimeout, Duration readTimeout) {

    public BankIntegrationProperties {
        baseUrl = blankToDefault(baseUrl, "http://localhost:8080");
        if (connectTimeout == null) {
            connectTimeout = Duration.ofSeconds(5);
        }
        if (readTimeout == null) {
            readTimeout = Duration.ofSeconds(30);
        }
    }

    private static String blankToDefault(String v, String d) {
        return v == null || v.isBlank() ? d : v.trim().replaceAll("/$", "");
    }
}
