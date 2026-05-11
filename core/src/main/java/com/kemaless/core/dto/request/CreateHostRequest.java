package com.kemaless.core.dto.request;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record CreateHostRequest(
        @NotBlank String name,
        String description,
        List<String> allowedOrigins,
        List<String> allowedRedirectUrls,
        List<String> allowedPackageNames
) {}
