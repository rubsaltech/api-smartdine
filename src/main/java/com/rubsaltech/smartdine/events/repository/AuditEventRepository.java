package com.rubsaltech.smartdine.events.repository;

import com.rubsaltech.smartdine.events.AuditEvent;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditEventRepository extends JpaRepository<AuditEvent, UUID> {

    List<AuditEvent> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
