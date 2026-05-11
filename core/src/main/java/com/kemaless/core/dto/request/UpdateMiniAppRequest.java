package com.kemaless.core.dto.request;

import java.util.Map;

public record UpdateMiniAppRequest(
        String name,
        String description,
        String entryUrl,
        String backendUrl,
        Map<String, Object> metadata
) {}
