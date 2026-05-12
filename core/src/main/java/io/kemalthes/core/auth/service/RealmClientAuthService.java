package io.kemalthes.core.auth.service;

import io.kemalthes.core.auth.config.PlatformAuthProperties;
import io.kemalthes.core.auth.dto.api.HostServiceTokenResponse;
import io.kemalthes.core.auth.dto.api.RealmClientTokenRequest;
import io.kemalthes.core.auth.entity.Realm;
import io.kemalthes.core.auth.entity.RealmClient;
import io.kemalthes.core.auth.enums.RealmClientStatus;
import io.kemalthes.core.auth.enums.RealmStatus;
import io.kemalthes.core.auth.exception.AuthException;
import io.kemalthes.core.auth.repository.RealmClientRepository;
import io.kemalthes.core.auth.repository.RealmRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RealmClientAuthService {

    private static final String INVALID_CLIENT_MESSAGE = "Invalid client credentials";

    private final PlatformAuthProperties properties;
    private final RealmRepository realmRepository;
    private final RealmClientRepository realmClientRepository;
    private final RealmClientSecretService realmClientSecretService;
    private final HostServiceJwtService hostServiceJwtService;

    @Transactional(readOnly = true)
    public HostServiceTokenResponse issueToken(String realmCode, RealmClientTokenRequest request) {
        Realm realm = realmRepository.findByCode(realmCode)
                .orElseThrow(() -> new AuthException(INVALID_CLIENT_MESSAGE));
        if (realm.getStatus() != RealmStatus.ACTIVE) {
            throw new AuthException(INVALID_CLIENT_MESSAGE);
        }
        RealmClient client = realmClientRepository.findByRealmAndClientId(realm, request.clientId())
                .orElseThrow(() -> new AuthException(INVALID_CLIENT_MESSAGE));
        if (client.getStatus() != RealmClientStatus.ACTIVE) {
            throw new AuthException(INVALID_CLIENT_MESSAGE);
        }
        if (!realmClientSecretService.matches(request.clientSecret(), client.getClientSecretHash())) {
            throw new AuthException(INVALID_CLIENT_MESSAGE);
        }
        String accessToken = hostServiceJwtService.createAccessToken(client);
        return HostServiceTokenResponse.bearer(accessToken, properties.accessTokenTtlSeconds());
    }
}
