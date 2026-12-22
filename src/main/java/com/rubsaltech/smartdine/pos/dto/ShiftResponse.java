package com.rubsaltech.smartdine.pos.dto;

import com.rubsaltech.smartdine.pos.Shift;
import com.rubsaltech.smartdine.pos.ShiftStatus;
import java.time.Instant;
import java.util.UUID;

public record ShiftResponse(
        UUID id,
        UUID branchId,
        UUID registerDeviceId,
        UUID openedBy,
        Long openingFloatMinor,
        Instant openedAt,
        Instant closedAt,
        Long expectedCashMinor,
        Long countedCashMinor,
        Long varianceMinor,
        ShiftStatus status) {

    public static ShiftResponse from(Shift shift) {
        return new ShiftResponse(
                shift.getId(),
                shift.getBranch().getId(),
                shift.getRegisterDevice() != null ? shift.getRegisterDevice().getId() : null,
                shift.getOpenedBy().getId(),
                shift.getOpeningFloatMinor(),
                shift.getOpenedAt(),
                shift.getClosedAt(),
                shift.getExpectedCashMinor(),
                shift.getCountedCashMinor(),
                shift.getVarianceMinor(),
                shift.getStatus());
    }
}
