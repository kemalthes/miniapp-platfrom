package com.kemaless.core.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/realms/{realmCode}/clients")
@RequiredArgsConstructor
public class RealmClientController {

    private final RealmClientService clientService;

    @GetMapping
    public List<RealmClientDto> getClients(@PathVariable String realmCode) {
        return clientService.findAllByRealm(realmCode);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreateRealmClientResponse createClient(
            @PathVariable String realmCode,
            @Valid @RequestBody CreateRealmClientRequest request) {
        return clientService.create(realmCode, request);
    }

    @PostMapping("/{clientId}/rotate-secret")
    public RotateSecretResponse rotateSecret(
            @PathVariable String realmCode,
            @PathVariable String clientId) {
        return clientService.rotateSecret(realmCode, clientId);
    }

    @PostMapping("/{clientId}/block")
    public void blockClient(@PathVariable String realmCode, @PathVariable String clientId) {
        clientService.changeStatus(realmCode, clientId, false);
    }

    @PostMapping("/{clientId}/unblock")
    public void unblockClient(@PathVariable String realmCode, @PathVariable String clientId) {
        clientService.changeStatus(realmCode, clientId, true);
    }
}
