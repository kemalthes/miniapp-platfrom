package io.kemalthes.core.auth.service;

import io.kemalthes.core.auth.dto.RealmClientJwtPrincipal;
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
public class RealmClientTokenValidationService {

    private final RealmRepository realmRepository;
    private final RealmClientRepository realmClientRepository;

    @Transactional(readOnly = true)
    public void validateActiveClient(RealmClientJwtPrincipal principal) {
        Realm realm = realmRepository.findByCode(principal.realmCode())
                .orElseThrow(() -> new AuthException("Invalid host service token"));
        if (realm.getStatus() != RealmStatus.ACTIVE) {
            throw new AuthException("Invalid host service token");
        }
        RealmClient client = realmClientRepository.findByRealmAndClientId(realm, principal.clientId())
                .orElseThrow(() -> new AuthException("Invalid host service token"));
        if (client.getStatus() != RealmClientStatus.ACTIVE) {
            throw new AuthException("Invalid host service token");
        }
    }
}
