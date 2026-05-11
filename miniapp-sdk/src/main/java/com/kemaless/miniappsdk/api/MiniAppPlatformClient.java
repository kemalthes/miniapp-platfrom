package com.kemaless.miniappsdk.api;

import com.kemaless.miniappsdk.api.dto.HostToken;
import com.kemaless.miniappsdk.api.dto.LaunchResult;
import com.kemaless.miniappsdk.api.dto.MiniAppInfo;
import com.kemaless.miniappsdk.api.dto.UserContext;

import java.util.List;
import java.util.Map;

public interface MiniAppPlatformClient {

    HostToken getToken();

    List<MiniAppInfo> getCatalog();

    LaunchResult launchMiniApp(String miniAppCode, UserContext userContext);

    void logoutUser(String externalUserId);

    void trackEvent(String miniAppCode, String eventName, Map<String, Object> payload);
}