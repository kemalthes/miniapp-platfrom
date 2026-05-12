package com.kemaless.kemalessbank.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class PlatformRestClientConfig {

    @Bean
    RestClient platformRestClient(PlatformProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) properties.connectTimeout().toMillis());
        factory.setReadTimeout((int) properties.readTimeout().toMillis());
        String base = properties.baseUrl().isEmpty() ? "http://127.0.0.1:1" : properties.baseUrl();
        return RestClient.builder().baseUrl(base).requestFactory(factory).build();
    }
}
