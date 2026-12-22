package com.rubsaltech.smartdine.platform;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Looked up by email during login, before any {@code TenantContext} is set -
 * that pre-auth lookup resolves to {@code ROOT_TENANT} and bypasses the
 * tenant filter, so the email-uniqueness lookup stays global while every
 * other access (e.g. listing a tenant's employees) is auto-scoped.
 */
@Getter
@Setter
@Entity
@Table(name = "app_user")
public class AppUser extends TenantScopedEntity {

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AppUserStatus status = AppUserStatus.INVITED;
}
