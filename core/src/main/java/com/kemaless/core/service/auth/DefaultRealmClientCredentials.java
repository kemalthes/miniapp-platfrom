package com.kemaless.core.service.auth;

/**
 * Идентификатор и секрет клиента, возвращаемые один раз при создании realm.
 */
public record DefaultRealmClientCredentials(String clientId, String clientSecret) {
}
