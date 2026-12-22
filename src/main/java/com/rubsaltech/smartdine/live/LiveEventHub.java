package com.rubsaltech.smartdine.live;

import com.rubsaltech.smartdine.events.EventType;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import tools.jackson.databind.ObjectMapper;

/**
 * Pushes order events to the open screens (POS and admin panel) of the branch they belong to,
 * instead of those screens asking the server every few seconds.
 *
 * <p>A screen subscribes to one branch, or (owners) to every branch of its business. Events are
 * sent only after the database transaction commits, so a screen that reloads on the event sees the change.
 */
@Component
public class LiveEventHub {

    private static final Logger log = LoggerFactory.getLogger(LiveEventHub.class);

    /** Who a connection listens for: one branch, or every branch of the business when branchId is null. */
    record Subscription(UUID tenantId, UUID branchId, ConcurrentWebSocketSessionDecorator session) {
    }


    private final Map<String, Subscription> subscriptions = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> branchTenant = new ConcurrentHashMap<>();
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    public LiveEventHub(JdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    void add(WebSocketSession session, UUID tenantId, UUID branchId) {
        // Decorator: thread-safe sends, and a slow client can't block the others (10 s / 64 KB buffer).
        var safe = new ConcurrentWebSocketSessionDecorator(session, 10_000, 64 * 1024);
        subscriptions.put(session.getId(), new Subscription(tenantId, branchId, safe));
    }

    void remove(WebSocketSession session) {
        subscriptions.remove(session.getId());
    }

    int connections() {
        return subscriptions.size();
    }

    /** Called with every recorded order event; delivered once the current transaction has committed. */
    public void publish(EventType type, String aggregateType, UUID aggregateId, UUID branchId, Map<String, Object> payload) {
        if (branchId == null || subscriptions.isEmpty()) {
            return;
        }
        Runnable send = () -> deliver(type, aggregateType, aggregateId, branchId, payload);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send.run();
                }
            });
        } else {
            send.run();
        }
    }

    private void deliver(EventType type, String aggregateType, UUID aggregateId, UUID branchId, Map<String, Object> payload) {
        try {
            UUID tenantId = tenantOf(branchId);
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("type", type.name());
            body.put("entity", aggregateType);
            body.put("id", aggregateId);
            body.put("branchId", branchId);
            if (payload != null && !payload.isEmpty()) {
                body.put("data", payload);
            }
            TextMessage message = new TextMessage(json.writeValueAsString(body));
            for (Subscription s : subscriptions.values()) {
                boolean wanted = s.branchId() != null ? s.branchId().equals(branchId) : s.tenantId().equals(tenantId);
                if (!wanted) {
                    continue;
                }
                try {
                    if (s.session().isOpen()) {
                        s.session().sendMessage(message);
                    }
                } catch (IOException | RuntimeException e) {
                    log.debug("Live event not delivered to {}: {}", s.session().getId(), e.getMessage());
                    subscriptions.remove(s.session().getId());
                }
            }
        } catch (RuntimeException e) {
            // Never let a notification problem affect the order itself.
            log.warn("Could not push live event {} for branch {}: {}", type, branchId, e.getMessage());
        }
    }

    /** A branch never changes business, so the lookup is cached. */
    UUID tenantOf(UUID branchId) {
        return branchTenant.computeIfAbsent(branchId,
                id -> jdbc.queryForObject("select tenant_id from branch where id = ?", UUID.class, id));
    }
}
