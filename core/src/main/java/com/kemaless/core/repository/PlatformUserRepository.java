package com.kemaless.core.repository;

import com.kemaless.core.enums.GlobalRole;
import com.kemaless.core.enums.UserStatus;
import com.kemaless.core.model.PlatformUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface PlatformUserRepository extends JpaRepository<PlatformUser, UUID> {

    boolean existsByUsername(String username);
    boolean existsByEmail(String email);

    @Query("""
        SELECT u FROM PlatformUser u 
        LEFT JOIN u.realm r
        WHERE (:status IS NULL OR u.status = :status)
        AND (:role IS NULL OR u.globalRole = :role)
        AND (:realmCode IS NULL OR r.code = :realmCode)
        AND (:search IS NULL OR LOWER(u.username) LIKE LOWER(CONCAT('%', :search, '%')) 
                             OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')))
    """)
    Page<PlatformUser> findAllWithFilters(
            @Param("search") String search,
            @Param("status") UserStatus status,
            @Param("role") GlobalRole role,
            @Param("realmCode") String realmCode,
            Pageable pageable
    );
}
