package com.kemaless.kemalessbank.sso;

import java.util.List;

public record SsoUserInfo(String externalUserId, String email, List<String> realmRoles) {}
