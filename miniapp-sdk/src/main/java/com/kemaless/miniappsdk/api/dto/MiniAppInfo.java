package com.kemaless.miniappsdk.api.dto;


import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MiniAppInfo {
    String launchUrl;
    long ticketExpiresAt;
}
