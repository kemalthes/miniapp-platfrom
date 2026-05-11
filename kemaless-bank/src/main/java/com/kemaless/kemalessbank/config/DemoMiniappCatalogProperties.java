package com.kemaless.kemalessbank.config;

import java.util.List;
import java.util.Optional;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "bank.demo-miniapps")
public record DemoMiniappCatalogProperties(boolean enabled, List<Item> items) {

    public DemoMiniappCatalogProperties {
        items = items == null ? List.of() : List.copyOf(items);
    }

    public Optional<Item> findByCode(String miniAppCode) {
        if (miniAppCode == null || miniAppCode.isBlank()) {
            return Optional.empty();
        }
        return items.stream().filter(i -> miniAppCode.equals(i.code())).findFirst();
    }

    public record Item(
            String code,
            String name,
            String description,
            String iconUrl,
            String launchBaseUrl) {}
}
