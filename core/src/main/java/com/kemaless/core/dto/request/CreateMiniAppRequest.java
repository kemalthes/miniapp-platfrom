package com.kemaless.core.dto.request;

import jakarta.validation.constraints.NotBlank;

import java.util.Map;

public record CreateMiniAppRequest(
        @NotBlank String code,
        @NotBlank String name,
        String description,
        @NotBlank String entryUrl,
        String backendUrl,
        Map<String, Object> metadata
) {}
