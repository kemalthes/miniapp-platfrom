package com.kemaless.core.auth.service;

import com.kemaless.core.auth.dto.AccessContext;
import com.kemaless.core.auth.dto.LaunchUserContext;
import com.kemaless.core.auth.entity.ExternalRoleMapping;
import com.kemaless.core.auth.entity.Realm;
import com.kemaless.core.auth.entity.RealmRole;
import com.kemaless.core.auth.exception.AuthException;
import com.kemaless.core.auth.repository.ExternalRoleMappingRepository;
import com.kemaless.core.auth.repository.RealmRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ExternalRoleMappingService {

    private final RealmRepository realmRepository;
    private final ExternalRoleMappingRepository externalRoleMappingRepository;

    @Transactional(readOnly = true)
    public AccessContext map(String realmCode, LaunchUserContext launchUserContext) {
        Realm realm = realmRepository.findByCode(realmCode)
                .orElseThrow(() -> new AuthException("Realm not found"));
        List<String> externalRoles = safeList(launchUserContext.externalRoles());
        Set<String> mappedRoles = new LinkedHashSet<>();
        if (!externalRoles.isEmpty()) {
            externalRoleMappingRepository.findByRealmAndExternalRoleIn(realm, externalRoles).stream()
                    .map(ExternalRoleMapping::getRealmRole)
                    .map(RealmRole::getCode)
                    .forEach(mappedRoles::add);
        }
        if (mappedRoles.size() > 1) {
            throw new AuthException("Ambiguous realm role mapping");
        }
        return new AccessContext(
                launchUserContext.externalUserId(),
                launchUserContext.email(),
                mappedRoles.stream().findFirst().orElse(null),
                safeMap(launchUserContext.attributes())
        );
    }

    private static <T> List<T> safeList(List<T> values) {
        return values == null ? List.of() : List.copyOf(values);
    }

    private static Map<String, Object> safeMap(Map<String, Object> values) {
        return values == null ? Map.of() : Map.copyOf(values);
    }
}
