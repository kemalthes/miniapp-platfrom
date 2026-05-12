package io.kemalthes.core.auth.dto;

public record RealmClientJwtPrincipal(
        String clientId,
        String realmCode
) {
}
