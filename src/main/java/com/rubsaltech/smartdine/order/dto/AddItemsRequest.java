package com.rubsaltech.smartdine.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record AddItemsRequest(@NotEmpty @Valid List<OrderItemRequest> items) {
}
