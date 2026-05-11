package com.kemaless.core.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record CreateRealmClientRequest(
        @NotBlank(message = "clientId is required")
        String clientId,
        @NotEmpty(message = "At least one scope is required")
        List<String> scopes
) {}
