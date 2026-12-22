package com.rubsaltech.smartdine.platform;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import com.rubsaltech.smartdine.security.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** branch == null means the role applies tenant-wide (e.g. Owner across all authorized branches). */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "user_role")
public class UserRoleAssignment extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private AppUser user;

    @ManyToOne
    @JoinColumn(name = "branch_id")
    private Branch branch;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    public UserRoleAssignment(AppUser user, Branch branch, Role role) {
        this.user = user;
        this.branch = branch;
        this.role = role;
    }
}
