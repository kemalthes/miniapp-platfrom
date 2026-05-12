package io.kemalthes.core.auth.service;

import io.kemalthes.core.auth.dto.AccessContext;
import io.kemalthes.core.auth.dto.LaunchUserContext;
import io.kemalthes.core.auth.entity.ExternalRoleMapping;
import io.kemalthes.core.auth.entity.Realm;
import io.kemalthes.core.auth.entity.RealmRole;
import io.kemalthes.core.auth.exception.AuthException;
import io.kemalthes.core.auth.repository.ExternalRoleMappingRepository;
import io.kemalthes.core.auth.repository.RealmRepository;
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
