package com.kemaless.core.dto.request;

import com.kemaless.core.dto.response.AccessPolicyResponse;
import jakarta.validation.Valid;

import java.util.Map;

public record UpdateRealmMiniAppRequest(
        String entryUrl,
        String backendUrl,
        Map<String, Object> settings,
        @Valid AccessPolicyResponse accessPolicy
) {}
