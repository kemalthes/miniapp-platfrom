package io.kemalthes.core.auth.dto.api;

import jakarta.validation.constraints.NotBlank;

public record AdminLogoutRequest(
        @NotBlank String refreshToken
) {
}
