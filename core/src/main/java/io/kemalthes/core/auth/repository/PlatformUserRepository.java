package io.kemalthes.core.auth.repository;

import io.kemalthes.core.auth.entity.PlatformUser;
import java.util.Optional;
import java.util.UUID;

import io.kemalthes.core.auth.enums.GlobalRole;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlatformUserRepository extends JpaRepository<PlatformUser, UUID> {

    Optional<PlatformUser> findByUsername(String username);

    boolean existsByGlobalRole(GlobalRole role);
}
