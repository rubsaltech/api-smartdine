package com.rubsaltech.smartdine.order.dto;

import jakarta.validation.constraints.NotBlank;

public record RejectOrderRequest(@NotBlank String reason) {
}
