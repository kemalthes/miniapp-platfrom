package com.kemaless.core.dto.request;

import java.util.List;

public record UpdateHostRequest(
        String name,
        String description,
        List<String> allowedOrigins,
        List<String> allowedRedirectUrls,
        List<String> allowedPackageNames
) {}
