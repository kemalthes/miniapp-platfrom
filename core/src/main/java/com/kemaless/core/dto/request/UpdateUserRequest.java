package com.kemaless.core.dto.request;

import com.kemaless.core.enums.UserStatus;
import jakarta.validation.constraints.Email;

public record UpdateUserRequest(
        @Email String email,
        UserStatus status
) {}
