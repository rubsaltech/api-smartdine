package com.rubsaltech.smartdine.menu;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import com.rubsaltech.smartdine.platform.AppUser;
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

@Getter
@Setter
@Entity
@Table(name = "menu_version")
public class MenuVersion extends TenantScopedEntity {

    @Column(nullable = false)
    private Integer versionNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MenuVersionStatus status = MenuVersionStatus.DRAFT;

    private Instant publishedAt;

    @ManyToOne
    @JoinColumn(name = "created_by")
    private AppUser createdBy;
}
