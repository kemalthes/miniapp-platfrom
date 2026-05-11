package com.kemaless.miniappsdk.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "sdk.platform")
public class MiniAppSdkProperties {
    private String url;
    private String realmCode;
    private String clientId;
    private String clientSecret;
}
