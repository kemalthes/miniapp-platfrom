package io.kemalthes.core.auth.repository;

import io.kemalthes.core.auth.entity.Realm;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RealmRepository extends JpaRepository<Realm, UUID> {

    Optional<Realm> findByCode(String code);
}
