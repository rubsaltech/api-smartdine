package com.rubsaltech.smartdine.events.repository;

import com.rubsaltech.smartdine.events.OutboxEvent;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {
}
