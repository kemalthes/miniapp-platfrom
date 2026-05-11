package com.kemaless.core.dto.response;

import com.kemaless.core.model.ClientStatus;
import lombok.Builder;

import java.time.OffsetDateTime;
import java.util.List;

@Builder
public record RealmClientResponse(
        String clientId,
        ClientStatus status,
        List<String> scopes,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
