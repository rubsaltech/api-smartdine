package com.rubsaltech.smartdine.printing;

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

/**
 * The printer of one station of a branch (KITCHEN, GRILL, BAR...). Items fired to the kitchen are
 * grouped per station (the product's default station) and each group is printed on that station's printer.
 */
@Getter
@Setter
@Entity
@Table(name = "station_printer")
public class StationPrinter extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "branch_id", nullable = false, updatable = false)
    private Branch branch;

    /** Station code, same value as a product's default station: upper case, e.g. GRILL. */
    @Column(nullable = false)
    private String station;

    @Column(nullable = false)
    private String printerName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ConnectionType connectionType = ConnectionType.NETWORK;

    /** NETWORK: IP address or host name. USB / BLUETOOTH: the device or system printer name (optional). */
    private String address;

    /** NETWORK only; raw printing port, usually 9100. */
    private Integer port;

    @Column(nullable = false)
    private Integer paperWidthMm = 80;

    @Column(nullable = false)
    private Integer copies = 1;

    /** Also prints items whose station has no printer of its own (one per branch). */
    @Column(nullable = false)
    private boolean catchAll;

    @Column(nullable = false)
    private boolean enabled = true;
}
