package com.kemaless.kemalessbank.sso;

import jakarta.validation.constraints.NotBlank;

public record MiniappTicketExchangeRequest(@NotBlank String ticket, @NotBlank String miniAppCode) {}
