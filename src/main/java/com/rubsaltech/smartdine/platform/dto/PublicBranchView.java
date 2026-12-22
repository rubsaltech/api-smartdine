package com.rubsaltech.smartdine.platform.dto;

import com.rubsaltech.smartdine.platform.BranchStatus;
import java.util.List;
import java.util.UUID;

/**
 * A branch as the public ordering website shows it: where it is, whether it takes online orders
 * right now, and what delivery costs (zones by postal code).
 */
public record PublicBranchView(
        UUID id,
        String name,
        String address,
        String imageUrl,
        String currency,
        String timezone,
        BranchStatus status,
        /** Branch open, online ordering switched on and inside today's hours. */
        boolean acceptingOrders,
        /** Shown when not accepting orders. */
        String closedMessage,
        /** Null when the owner hasn't set opening hours. */
        TodayHours todayHours,
        boolean pickupEnabled,
        boolean deliveryEnabled,
        /** Pickup preparation time label in minutes, e.g. "20-30". */
        String prepTime,
        /** Branch-wide delivery minimum (before tax); a zone can ask for more. */
        long minimumOrderMinor,
        /** Empty = delivery anywhere, free and with no zone minimum. */
        List<Zone> deliveryZones) {

    public record TodayHours(String open, String close, boolean closed) {}

    public record Zone(String name, List<String> postalCodes, long feeMinor, long minimumOrderMinor, int etaMinutes) {}
}
