package com.rubsaltech.smartdine.live;

import com.rubsaltech.smartdine.platform.repository.TenantRepository;

import com.rubsaltech.smartdine.security.AuthenticatedPrincipal;
import com.rubsaltech.smartdine.security.JwtService;
import com.rubsaltech.smartdine.security.Role;
import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * {@code /ws/events?token=<login token>&branchId=<branch>}: browsers can't send headers on a
 * WebSocket, so the token comes in the address. Branch staff may only listen to their own branch;
 * owners may listen to any branch of their business, or leave branchId out for all of them.
 */
@Component
public class LiveEventSocketHandler extends TextWebSocketHandler {

    private static final List<Role> STAFF = List.of(Role.OWNER, Role.MANAGER, Role.CASHIER_WAITER, Role.CHEF, Role.DEVICE);

    private final JwtService jwtService;
    private final LiveEventHub hub;
    private final TenantRepository tenantRepository;

    public LiveEventSocketHandler(JwtService jwtService, LiveEventHub hub, TenantRepository tenantRepository) {
        this.jwtService = jwtService;
        this.hub = hub;
        this.tenantRepository = tenantRepository;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        URI uri = session.getUri();
        var params = uri == null ? null : UriComponentsBuilder.fromUri(uri).build().getQueryParams();
        String token = params == null ? null : params.getFirst("token");
        String branchParam = params == null ? null : params.getFirst("branchId");

        Optional<AuthenticatedPrincipal> principal = token == null ? Optional.empty() : jwtService.parse(token);
        if (principal.isEmpty() || principal.get().tenantId() == null || !STAFF.contains(principal.get().role())) {
            session.close(new CloseStatus(4401, "Not logged in"));
            return;
        }
        AuthenticatedPrincipal p = principal.get();
        if (!tenantRepository.isActive(p.tenantId())) {
            session.close(new CloseStatus(4403, "Business suspended"));
            return;
        }
        UUID branchId;
        try {
            branchId = branchParam == null || branchParam.isBlank() ? null : UUID.fromString(branchParam);
        } catch (IllegalArgumentException e) {
            session.close(new CloseStatus(4400, "Bad branchId"));
            return;
        }
        if (p.branchId() != null) {
            // Branch staff: always their own branch, whatever was asked.
            if (branchId != null && !branchId.equals(p.branchId())) {
                session.close(new CloseStatus(4403, "Not your branch"));
                return;
            }
            branchId = p.branchId();
        } else if (branchId != null) {
            UUID tenantOfBranch;
            try {
                tenantOfBranch = hub.tenantOf(branchId);
            } catch (RuntimeException e) {
                tenantOfBranch = null;
            }
            if (!p.tenantId().equals(tenantOfBranch)) {
                session.close(new CloseStatus(4403, "Not your branch"));
                return;
            }
        }
        hub.add(session, p.tenantId(), branchId);
        session.sendMessage(new TextMessage("{\"type\":\"CONNECTED\"}"));
    }

    /** The screens send "ping" every ~25 s so proxies keep the connection open. */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        if ("ping".equals(message.getPayload())) {
            session.sendMessage(new TextMessage("{\"type\":\"PONG\"}"));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        hub.remove(session);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        hub.remove(session);
    }
}
