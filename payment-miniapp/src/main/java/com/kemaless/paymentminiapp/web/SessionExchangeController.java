package com.kemaless.paymentminiapp.web;

import com.kemaless.paymentminiapp.sso.SsoExchangeRequest;
import com.kemaless.paymentminiapp.sso.SsoExchangeService;
import com.kemaless.paymentminiapp.sso.SsoSessionResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SessionExchangeController {

    private final SsoExchangeService ssoExchangeService;

    public SessionExchangeController(SsoExchangeService ssoExchangeService) {
        this.ssoExchangeService = ssoExchangeService;
    }

    @PostMapping("/api/session/exchange")
    public ResponseEntity<SsoSessionResponse> exchange(@Valid @RequestBody SsoExchangeRequest request) {
        try {
            return ResponseEntity.ok(ssoExchangeService.exchange(request.ticket(), request.miniAppCode()));
        } catch (ResourceAccessException e) {
            return ResponseEntity.noContent().build();
        } catch (RestClientResponseException e) {
            HttpStatus status = HttpStatus.resolve(e.getStatusCode().value());
            if (status == HttpStatus.UNAUTHORIZED || status == HttpStatus.NOT_FOUND) {
                return ResponseEntity.noContent().build();
            }
            throw e;
        }
    }
}
