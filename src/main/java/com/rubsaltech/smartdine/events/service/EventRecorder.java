package com.rubsaltech.smartdine.events.service;

import com.rubsaltech.smartdine.events.AuditEvent;
import com.rubsaltech.smartdine.events.EventType;
import com.rubsaltech.smartdine.events.OutboxEvent;
import com.rubsaltech.smartdine.events.repository.AuditEventRepository;
import com.rubsaltech.smartdine.events.repository.OutboxEventRepository;
import com.rubsaltech.smartdine.live.LiveEventHub;
import com.rubsaltech.smartdine.security.AuthenticatedPrincipal;
import com.rubsaltech.smartdine.security.CurrentUser;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Thin wrapper so callers never forget: both calls must run inside the same
 * {@code @Transactional} boundary as the domain mutation they describe, per
 * SRS §259's "persist events and outbox atomically."
 */
@Service
public class EventRecorder {

    private final OutboxEventRepository outboxEventRepository;
    private final AuditEventRepository auditEventRepository;
    private final LiveEventHub liveEventHub;

    public EventRecorder(OutboxEventRepository outboxEventRepository, AuditEventRepository auditEventRepository,
                         LiveEventHub liveEventHub) {
        this.outboxEventRepository = outboxEventRepository;
        this.auditEventRepository = auditEventRepository;
        this.liveEventHub = liveEventHub;
    }

    public void emit(String aggregateType, UUID aggregateId, EventType eventType, UUID branchId, Map<String, Object> payload) {
        outboxEventRepository.save(OutboxEvent.of(aggregateType, aggregateId, eventType, branchId, payload));
        // Tell the branch's open screens right away (after commit) instead of them polling.
        liveEventHub.publish(eventType, aggregateType, aggregateId, branchId, payload);
    }

    public void audit(String action, String entityType, UUID entityId, UUID branchId, String reason, Map<String, Object> metadata) {
        UUID actorUserId = null;
        UUID actorDeviceId = null;
        try {
            AuthenticatedPrincipal principal = CurrentUser.get();
            actorUserId = principal.userId();
            actorDeviceId = principal.deviceId();
        } catch (RuntimeException ignored) {
            // Unauthenticated/public flows (e.g. guest checkout) still get an audit row, just without an actor.
        }
        auditEventRepository.save(AuditEvent.of(action, entityType, entityId, branchId, actorUserId, actorDeviceId, reason, metadata));
    }
}
