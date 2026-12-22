package com.rubsaltech.smartdine.pos;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import com.rubsaltech.smartdine.platform.Branch;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** BO-06: a hall or zone of a branch (Main Hall, Terrace, Bar...) holding tables on a grid. */
@Getter
@Setter
@Entity
@Table(name = "dining_area")
public class DiningArea extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "branch_id", nullable = false, updatable = false)
    private Branch branch;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private Integer sortOrder = 0;

    /** Grid size in cells; a table occupies width x height cells starting at (posX, posY). */
    @Column(nullable = false)
    private Integer gridWidth = 12;

    @Column(nullable = false)
    private Integer gridHeight = 8;
}
