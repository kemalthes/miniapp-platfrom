package io.kemalthes.core.auth.dto;

import java.util.Map;

public record AccessContext(
        String externalUserId,
        String email,
        String realmRole,
        Map<String, Object> attributes
) {
}
