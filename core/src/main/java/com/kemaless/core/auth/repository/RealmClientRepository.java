package com.kemaless.core.auth.repository;

import com.kemaless.core.auth.entity.Realm;
import com.kemaless.core.auth.entity.RealmClient;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RealmClientRepository extends JpaRepository<RealmClient, UUID> {

    Optional<RealmClient> findByRealmAndClientId(Realm realm, String clientId);
}
