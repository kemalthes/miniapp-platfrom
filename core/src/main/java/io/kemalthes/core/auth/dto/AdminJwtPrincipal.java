package io.kemalthes.core.auth.dto;

import io.kemalthes.core.auth.enums.GlobalRole;

import java.util.UUID;

public record AdminJwtPrincipal(
        UUID userId,
        String username,
        GlobalRole globalRole,
        String realmCode
) {
}
