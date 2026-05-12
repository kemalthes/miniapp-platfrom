package com.kemaless.kemalessbank.sso;

import java.util.List;

public record MiniappTicketExchangeResponse(
        String accessToken,
        String refreshToken,
        int expiresIn,
        SsoUserInfo user,
        SsoRealmInfo realm,
        SsoMiniAppInfo miniApp) {}
