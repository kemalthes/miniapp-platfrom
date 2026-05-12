package com.kemaless.paymentminiapp.sso;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SsoSessionResponse(
        String accessToken,
        String refreshToken,
        Integer expiresIn,
        SsoUserInfo user,
        SsoRealmInfo realm,
        SsoMiniAppInfo miniApp) {

    public static SsoSessionResponse forDemoTicket(String externalUserId, String realmCode, String miniAppCode) {
        return new SsoSessionResponse(
                "demo-miniapp-access-token",
                "demo-miniapp-refresh-token",
                900,
                new SsoUserInfo(externalUserId, "", List.of("USER")),
                new SsoRealmInfo(realmCode),
                new SsoMiniAppInfo(miniAppCode));
    }
}
