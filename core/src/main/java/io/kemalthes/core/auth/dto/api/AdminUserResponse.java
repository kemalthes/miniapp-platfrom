package io.kemalthes.core.auth.dto.api;

import io.kemalthes.core.auth.enums.GlobalRole;

import java.util.UUID;

public record AdminUserResponse(
        UUID id,
        String username,
        GlobalRole globalRole,
        String realmCode
) {
}
