package com.kemaless.kemalessbank.sso;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MiniappSsoController {

    private final MiniappSsoService miniappSsoService;

    public MiniappSsoController(MiniappSsoService miniappSsoService) {
        this.miniappSsoService = miniappSsoService;
    }

    @PostMapping("/api/sso/miniapp/exchange")
    public MiniappTicketExchangeResponse exchange(@Valid @RequestBody MiniappTicketExchangeRequest request) {
        return miniappSsoService.exchange(request.ticket(), request.miniAppCode());
    }

    @PostMapping("/api/realms/{realmCode}/sso/exchange")
    public MiniappTicketExchangeResponse exchangeByRealm(
            @PathVariable String realmCode,
            @Valid @RequestBody MiniappTicketExchangeRequest request) {
        return miniappSsoService.exchange(realmCode, request.ticket(), request.miniAppCode());
    }
}
