package com.rubsaltech.smartdine.pos;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import com.rubsaltech.smartdine.platform.Branch;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "restaurant_table")
public class RestaurantTable extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "branch_id", nullable = false, updatable = false)
    private Branch branch;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private Integer seats = 2;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TableStatus status = TableStatus.AVAILABLE;

    /** Hall the table stands in; null = not placed on the floor plan yet. */
    @ManyToOne
    @JoinColumn(name = "area_id")
    private DiningArea area;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TableShape shape = TableShape.SQUARE;

    @Column(name = "pos_x", nullable = false)
    private Integer posX = 0;

    @Column(name = "pos_y", nullable = false)
    private Integer posY = 0;

    @Column(nullable = false)
    private Integer width = 2;

    @Column(nullable = false)
    private Integer height = 2;

    @Column(nullable = false)
    private Integer sortOrder = 0;

    /** Removed tables stay for order history but disappear from the floor plan and POS. */
    @Column(nullable = false)
    private boolean active = true;

    /** Shown on the POS for a RESERVED table, e.g. "18:00 Garcia (4)". */
    private String reservationNote;
}
