package com.kemaless.core.auth.service;

import com.kemaless.core.auth.dto.AccessContext;
import com.kemaless.core.auth.dto.AccessDecision;
import com.kemaless.core.auth.dto.CreateLaunchTicketCommand;
import com.kemaless.core.auth.dto.LaunchUserContext;
import com.kemaless.core.auth.dto.RealmClientJwtPrincipal;
import com.kemaless.core.auth.dto.api.LaunchMiniAppRequest;
import com.kemaless.core.auth.dto.api.LaunchMiniAppResponse;
import com.kemaless.core.auth.dto.api.LaunchTicketResponse;
import com.kemaless.core.auth.enums.AccessDecisionStatus;
import com.kemaless.core.auth.enums.AuthErrorCode;
import com.kemaless.core.auth.exception.MiniappAccessDeniedException;
import com.kemaless.core.auth.exception.ServiceException;
import com.kemaless.core.auth.repository.MiniAppAccessPolicyAuthRepository;
import com.kemaless.core.auth.repository.RealmMiniAppAuthRepository;
import com.kemaless.core.model.MiniAppAccessPolicy;
import com.kemaless.core.model.RealmMiniApp;

import java.nio.channels.AcceptPendingException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

@Service
@RequiredArgsConstructor
public class LaunchMiniAppService {

    private final RealmMiniAppAuthRepository realmMiniAppRepository;
    private final MiniAppAccessPolicyAuthRepository accessPolicyRepository;
    private final ExternalRoleMappingService externalRoleMappingService;
    private final AccessControlService accessControlService;
    private final LaunchTicketService launchTicketService;

    @Transactional
    public LaunchMiniAppResponse launch(
            String realmCode,
            String miniAppCode,
            RealmClientJwtPrincipal clientPrincipal,
            LaunchMiniAppRequest request
    ) {
        RealmMiniApp miniApp = realmMiniAppRepository.findByRealmCodeAndMiniAppCode(realmCode, miniAppCode)
                .orElseThrow(() -> new ServiceException(AuthErrorCode.MINIAPP_NOT_FOUND.name(), 404));
        AccessContext accessContext = mapAccessContext(realmCode, request.user());
        MiniAppAccessPolicy policy = accessPolicyRepository.findByRealmMiniApp(miniApp).orElse(null);
        AccessDecision decision = accessControlService.evaluate(miniApp, policy, accessContext);
        if (decision.status() != AccessDecisionStatus.ALLOW) {
            throw new MiniappAccessDeniedException(decision.reason().name());
        }
        LaunchTicketResponse ticket = launchTicketService.createTicket(new CreateLaunchTicketCommand(
                realmCode,
                clientPrincipal.clientId(),
                miniApp.getId(),
                miniAppCode,
                accessContext,
                Map.of(
                        "device", request.device() == null ? Map.of() : request.device(),
                        "context", request.context() == null ? Map.of() : request.context()
                )
        ));
        return new LaunchMiniAppResponse(
                appendTicket(miniApp.getEntryUrl(), ticket.ticket()),
                Math.max(0, Duration.between(Instant.now(), ticket.expiresAt()).toSeconds())
        );
    }

    private AccessContext mapAccessContext(String realmCode, LaunchMiniAppRequest.User user) {
        if (user == null) {
            return new AccessContext(null, null, List.of(), List.of(), Map.of());
        }
        return externalRoleMappingService.map(
                realmCode,
                new LaunchUserContext(
                        user.externalUserId(),
                        user.email(),
                        user.roles(),
                        user.groups(),
                        user.attributes()
                )
        );
    }

    private String appendTicket(String entryUrl, String ticket) {
        return UriComponentsBuilder.fromUriString(entryUrl)
                .replaceQueryParam("ticket", ticket)
                .build()
                .toUriString();
    }
}
