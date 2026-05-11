package com.kemaless.paymentminiapp.sso;

import com.kemaless.paymentminiapp.common.BadRequestException;
import com.kemaless.paymentminiapp.config.MiniappPlatformProperties;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class SsoExchangeService {

    private final MiniappPlatformProperties properties;
    private final RestClient.Builder restClientBuilder;
    private final RestClient bank;

    public SsoExchangeService(
            MiniappPlatformProperties properties,
            RestClient.Builder restClientBuilder,
            @Qualifier("bankRestClient") RestClient bank) {
        this.properties = properties;
        this.restClientBuilder = restClientBuilder;
        this.bank = bank;
    }

    public SsoSessionResponse exchange(String ticket, String miniAppCode) {
        if (ticket == null || ticket.isBlank()) {
            throw new BadRequestException("ticket обязателен");
        }
        String code = miniAppCode != null && !miniAppCode.isBlank()
                ? miniAppCode
                : properties.defaultMiniAppCode();
        if (properties.sso().acceptDemoTickets() && ticket.startsWith("demo:")) {
            String externalUserId = URLDecoder.decode(ticket.substring("demo:".length()), StandardCharsets.UTF_8);
            return SsoSessionResponse.forDemoTicket(externalUserId, properties.realmCode(), code);
        }
        if (properties.platform().baseUrl().isBlank()) {
            SsoSessionResponse body = bank.post()
                    .uri("/api/sso/miniapp/exchange")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("ticket", ticket, "miniAppCode", code))
                    .retrieve()
                    .body(SsoSessionResponse.class);
            if (body == null) {
                throw new BadRequestException("Пустой ответ SSO от банка");
            }
            return body;
        }
        SsoSessionResponse body = restClientBuilder
                .baseUrl(properties.platform().baseUrl())
                .build()
                .post()
                .uri("/api/realms/{realmCode}/sso/exchange", properties.realmCode())
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("ticket", ticket, "miniAppCode", code))
                .retrieve()
                .body(SsoSessionResponse.class);
        if (body == null) {
            throw new BadRequestException("Пустой ответ SSO от платформы");
        }
        return body;
    }
}
