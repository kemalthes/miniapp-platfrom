package com.kemaless.core.dto.response;

import com.kemaless.core.enums.GlobalRole;
import lombok.Builder;

import java.util.UUID;

@Builder
public record AdminUserResponse(
        UUID id,
        String username,
        GlobalRole globalRole,
        String realmCode
) {}
