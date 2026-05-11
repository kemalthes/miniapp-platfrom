package com.kemaless.kemalessbank.sso;

import com.kemaless.kemalessbank.common.BadRequestException;
import com.kemaless.kemalessbank.config.PlatformProperties;
import com.kemaless.kemalessbank.security.JwtService;
import io.jsonwebtoken.Claims;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class MiniappSsoService {

    private final JwtService jwtService;
    private final PlatformProperties platformProperties;
    private final Set<String> usedTicketIds = ConcurrentHashMap.newKeySet();

    public MiniappSsoService(JwtService jwtService, PlatformProperties platformProperties) {
        this.jwtService = jwtService;
        this.platformProperties = platformProperties;
    }

    public MiniappTicketExchangeResponse exchange(String ticket, String miniAppCode) {
        String realmCode = platformProperties.realmCode().isBlank() ? "bank-mobile" : platformProperties.realmCode();
        return exchange(realmCode, ticket, miniAppCode);
    }

    public MiniappTicketExchangeResponse exchange(String realmCode, String ticket, String miniAppCode) {
        Claims claims = jwtService.validate(ticket);
        if (!"miniapp_exchange".equals(claims.get("typ", String.class))) {
            throw new BadRequestException("Передан не miniapp exchange ticket");
        }
        if (!audienceMatches(claims, miniAppCode)) {
            throw new BadRequestException("Ticket выпущен для другого miniapp");
        }
        String ticketId = claims.get("jti", String.class);
        if (ticketId == null || ticketId.isBlank() || !usedTicketIds.add(ticketId)) {
            throw new BadRequestException("Ticket уже использован");
        }
        String username = claims.getSubject();
        String email = claims.get("email", String.class);
        List<String> roles = readRoles(claims);
        JwtService.TokenResponse apiToken = jwtService.createMiniappApiToken(username, roles, miniAppCode);
        int expiresIn = Math.toIntExact(Duration.between(Instant.now(), apiToken.expiresAt()).toSeconds());
        return new MiniappTicketExchangeResponse(
                apiToken.token(),
                null,
                expiresIn,
                new SsoUserInfo(username, email != null ? email : "", roles),
                new SsoRealmInfo(realmCode),
                new SsoMiniAppInfo(miniAppCode));
    }

    private static List<String> readRoles(Claims claims) {
        List<?> raw = claims.get("roles", List.class);
        if (raw == null) {
            return List.of();
        }
        return raw.stream().map(Object::toString).toList();
    }

    private static boolean audienceMatches(Claims claims, String miniAppCode) {
        Object audience = claims.get("aud");
        if (audience instanceof String value) {
            return miniAppCode.equals(value);
        }
        if (audience instanceof Collection<?> values) {
            return values.stream().map(Object::toString).anyMatch(miniAppCode::equals);
        }
        return false;
    }
}
