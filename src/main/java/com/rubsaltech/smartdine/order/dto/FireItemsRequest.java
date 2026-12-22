package com.rubsaltech.smartdine.order.dto;

import java.util.List;
import java.util.UUID;

/** null/empty itemIds means "fire every NOT_FIRED item" - the common case for a new round. */
public record FireItemsRequest(List<UUID> itemIds) {
}
