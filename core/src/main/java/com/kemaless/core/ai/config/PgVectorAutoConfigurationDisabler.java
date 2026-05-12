package com.kemaless.core.ai.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.util.HashMap;
import java.util.Map;

public class PgVectorAutoConfigurationDisabler implements EnvironmentPostProcessor {

    private static final String EXCLUDE_KEY = "spring.autoconfigure.exclude";
    private static final String PGVECTOR_AUTO_CONFIG =
            "org.springframework.ai.vectorstore.pgvector.autoconfigure.PgVectorStoreAutoConfiguration";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        boolean ragEnabled = environment.getProperty("platform.ai.rag.enabled", Boolean.class, false);
        if (ragEnabled) {
            return;
        }

        String existing = environment.getProperty(EXCLUDE_KEY, "");
        if (existing != null && existing.contains("PgVectorStoreAutoConfiguration")) {
            return;
        }

        String merged = (existing == null || existing.isBlank())
                ? PGVECTOR_AUTO_CONFIG
                : existing + "," + PGVECTOR_AUTO_CONFIG;

        Map<String, Object> map = new HashMap<>();
        map.put(EXCLUDE_KEY, merged);
        environment.getPropertySources().addFirst(new MapPropertySource("kemaless-pgvector-disable", map));
    }
}
