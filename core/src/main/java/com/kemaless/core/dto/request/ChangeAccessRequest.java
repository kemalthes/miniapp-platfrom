package com.kemaless.core.dto.request;

import com.kemaless.core.enums.GlobalRole;
import jakarta.validation.constraints.NotNull;

public record ChangeAccessRequest(
        @NotNull GlobalRole globalRole,
        String realmCode
) {}
