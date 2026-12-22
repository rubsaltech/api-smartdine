package com.rubsaltech.smartdine.payment;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import com.rubsaltech.smartdine.order.Order;
import com.rubsaltech.smartdine.platform.Branch;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/** BO-12: corrections are linked to the document they correct, never silently overwritten. */
@Getter
@Setter
@Entity
@Table(name = "fiscal_document")
public class FiscalDocument extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "branch_id", nullable = false, updatable = false)
    private Branch branch;

    @ManyToOne(optional = false)
    @JoinColumn(name = "order_id", nullable = false, updatable = false)
    private Order order;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private FiscalDocumentType documentType;

    @Column(nullable = false, updatable = false)
    private String series;

    @Column(nullable = false, updatable = false)
    private Long number;

    @ManyToOne
    @JoinColumn(name = "original_document_id")
    private FiscalDocument originalDocument;

    @Column(nullable = false)
    private Instant issuedAt = Instant.now();

    private String payloadUrl;
}
