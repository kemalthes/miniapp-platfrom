package io.kemalthes.core.auth.repository;

import io.kemalthes.core.auth.entity.ExternalRoleMapping;
import io.kemalthes.core.auth.entity.Realm;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExternalRoleMappingRepository extends JpaRepository<ExternalRoleMapping, UUID> {

    List<ExternalRoleMapping> findByRealmAndExternalRoleIn(Realm realm, Collection<String> externalRoles);
}
