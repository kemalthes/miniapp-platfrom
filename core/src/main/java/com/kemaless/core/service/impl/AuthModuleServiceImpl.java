package com.kemaless.core.service.impl;

import com.kemaless.core.enums.ClientStatus;
import com.kemaless.core.model.Realm;
import com.kemaless.core.model.RealmClient;
import com.kemaless.core.repository.RealmClientRepository;
import com.kemaless.core.repository.RealmRepository;
import com.kemaless.core.service.auth.DefaultRealmClientCredentials;
import com.kemaless.core.service.auth.GeneratedClientSecret;
import com.kemaless.core.service.interfaces.AuthModuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthModuleServiceImpl implements AuthModuleService {

    private final RealmRepository realmRepository;
    private final RealmClientRepository realmClientRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public GeneratedClientSecret generateSecret() {
        String raw = UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "");
        return new GeneratedClientSecret(raw, passwordEncoder.encode(raw));
    }

    @Override
    @Transactional
    public DefaultRealmClientCredentials createDefaultClient(UUID realmId) {
        Realm realm = realmRepository.findById(realmId)
                .orElseThrow(() -> new IllegalStateException("Realm not found: " + realmId));

        String clientId = "default-" + realm.getCode();
        if (realmClientRepository.existsByClientId(clientId)) {
            throw new IllegalStateException("Default client already exists for realm " + realm.getCode());
        }

        GeneratedClientSecret secret = generateSecret();
        RealmClient client = RealmClient.builder()
                .realm(realm)
                .clientId(clientId)
                .clientSecretHash(secret.hashedSecret())
                .status(ClientStatus.ACTIVE)
                .build();
        realmClientRepository.save(client);

        return new DefaultRealmClientCredentials(clientId, secret.rawSecret());
    }

    @Override
    @Transactional
    public void disableAllClients(UUID realmId) {
        List<RealmClient> clients = realmClientRepository.findByRealm_Id(realmId);
        for (RealmClient client : clients) {
            client.setStatus(ClientStatus.BLOCKED);
        }
        realmClientRepository.saveAll(clients);
    }
}
