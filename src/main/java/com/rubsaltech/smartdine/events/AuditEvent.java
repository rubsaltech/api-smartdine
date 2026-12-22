package com.rubsaltech.smartdine.events;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Immutable audit trail backing BO-12 and the cross-tenant negative tests in E2E-06. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "audit_event")
public class AuditEvent extends TenantScopedEntity {

    private UUID branchId;

    private UUID actorUserId;

    private UUID actorDeviceId;

    @Column(nullable = false, updatable = false)
    private String action;

    @Column(nullable = false, updatable = false)
    private String entityType;

    private UUID entityId;

    private String reason;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false, columnDefinition = "jsonb")
    private Map<String, Object> metadata = new HashMap<>();

    public static AuditEvent of(String action, String entityType, UUID entityId, UUID branchId,
                                 UUID actorUserId, UUID actorDeviceId, String reason, Map<String, Object> metadata) {
        AuditEvent event = new AuditEvent();
        event.setAction(action);
        event.setEntityType(entityType);
        event.setEntityId(entityId);
        event.setBranchId(branchId);
        event.setActorUserId(actorUserId);
        event.setActorDeviceId(actorDeviceId);
        event.setReason(reason);
        if (metadata != null) {
            event.setMetadata(metadata);
        }
        return event;
    }
}
