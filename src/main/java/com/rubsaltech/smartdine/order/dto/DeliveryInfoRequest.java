package com.rubsaltech.smartdine.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DeliveryInfoRequest(@NotBlank @Size(max = 500) String address, @NotBlank @Size(max = 200) String contactName,
                                   @NotBlank @Size(max = 50) String contactPhone, @Size(max = 20) String postalCode,
                                   @Size(max = 300) String notes) {
}
