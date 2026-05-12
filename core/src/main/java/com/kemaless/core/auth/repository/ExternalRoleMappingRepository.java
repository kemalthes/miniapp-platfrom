package com.kemaless.core.auth.repository;

import com.kemaless.core.auth.entity.ExternalRoleMapping;
import com.kemaless.core.auth.entity.Realm;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExternalRoleMappingRepository extends JpaRepository<ExternalRoleMapping, UUID> {

    List<ExternalRoleMapping> findByRealmAndExternalRoleIn(Realm realm, Collection<String> externalRoles);
}
