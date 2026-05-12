package com.kemaless.core.auth.repository;

import com.kemaless.core.auth.entity.PlatformUser;
import java.util.Optional;
import java.util.UUID;

import com.kemaless.core.auth.enums.GlobalRole;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlatformUserRepository extends JpaRepository<PlatformUser, UUID> {

    Optional<PlatformUser> findByUsername(String username);

    boolean existsByGlobalRole(GlobalRole role);
}
