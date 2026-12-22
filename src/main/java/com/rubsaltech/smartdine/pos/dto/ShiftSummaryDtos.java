package com.rubsaltech.smartdine.pos.dto;

import com.rubsaltech.smartdine.pos.CashMovementType;
import com.rubsaltech.smartdine.pos.ShiftCashMovement;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class ShiftSummaryDtos {

    private ShiftSummaryDtos() {
    }

    public record CashMovementRequest(@NotNull CashMovementType type, @NotNull @Positive Long amountMinor,
                                      @NotBlank @Size(max = 200) String reason) {}

    public record CashMovementView(UUID id, CashMovementType type, long amountMinor, String reason,
                                   String createdByName, Instant createdAt) {
        public static CashMovementView from(ShiftCashMovement m) {
            return new CashMovementView(m.getId(), m.getType(), m.getAmountMinor(), m.getReason(),
                    m.getCreatedBy().getFullName(), m.getCreatedAt());
        }
    }

    /**
     * POS screen 12. The cash block is this shift's drawer; the sales block is the whole branch
     * today (online/delivery orders belong to no shift, but the cashier still wants to see them).
     */
    public record ShiftSummary(
            ShiftResponse shift,
            String openedByName,
            String registerName,
            long cashSalesMinor,
            long cashInMinor,
            long cashOutMinor,
            long cashInTillMinor,
            List<CashMovementView> movements,
            long todayTotalSalesMinor,
            int todayOrders,
            long todayDineInMinor,
            long todayTakeawayMinor,
            long todayDeliveryMinor,
            long todayCashPaymentsMinor,
            long todayCardPaymentsMinor) {}
}
