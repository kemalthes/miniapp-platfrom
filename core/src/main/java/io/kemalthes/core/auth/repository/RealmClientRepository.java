package io.kemalthes.core.auth.repository;

import io.kemalthes.core.auth.entity.Realm;
import io.kemalthes.core.auth.entity.RealmClient;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RealmClientRepository extends JpaRepository<RealmClient, UUID> {

    Optional<RealmClient> findByRealmAndClientId(Realm realm, String clientId);
}
