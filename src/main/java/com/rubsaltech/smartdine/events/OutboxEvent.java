package com.rubsaltech.smartdine.events;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Written in the same transaction as the domain mutation that caused it (the
 * transactional outbox pattern), then relayed to WebSocket/webhook
 * subscribers by a separate publisher - see SRS §259/§261: "Persist events
 * and outbox atomically ... WebSocket is notification transport, not durable
 * storage."
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "outbox_event")
public class OutboxEvent extends TenantScopedEntity {

    /** Populated by the DB's bigserial default; not a JPA @Id so it's read back via Hibernate's @Generated, not @GeneratedValue. */
    @Generated(event = org.hibernate.generator.EventType.INSERT)
    @Column(name = "sequence", insertable = false, updatable = false)
    private Long sequence;

    private UUID branchId;

    @Column(nullable = false, updatable = false)
    private String aggregateType;

    @Column(nullable = false, updatable = false)
    private UUID aggregateId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private EventType eventType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false, columnDefinition = "jsonb")
    private Map<String, Object> payload = new HashMap<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OutboxEventStatus status = OutboxEventStatus.PENDING;

    private Instant publishedAt;

    public static OutboxEvent of(String aggregateType, UUID aggregateId, EventType eventType,
                                  UUID branchId, Map<String, Object> payload) {
        OutboxEvent event = new OutboxEvent();
        event.setAggregateType(aggregateType);
        event.setAggregateId(aggregateId);
        event.setEventType(eventType);
        event.setBranchId(branchId);
        event.setPayload(payload);
        return event;
    }
}
