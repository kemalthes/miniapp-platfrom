package io.kemalthes.core.auth.controller;

import io.kemalthes.core.auth.dto.api.HostServiceTokenResponse;
import io.kemalthes.core.auth.dto.api.RealmClientTokenRequest;
import io.kemalthes.core.auth.service.RealmClientAuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/realms/{realmCode}/auth")
@RequiredArgsConstructor
public class RealmClientAuthController {

    private final RealmClientAuthService realmClientAuthService;

    @PostMapping("/token")
    public HostServiceTokenResponse token(
            @PathVariable String realmCode,
            @Valid @RequestBody RealmClientTokenRequest request
    ) {
        return realmClientAuthService.issueToken(realmCode, request);
    }
}
