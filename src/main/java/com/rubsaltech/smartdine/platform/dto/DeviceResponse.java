package com.rubsaltech.smartdine.platform.dto;

import com.rubsaltech.smartdine.platform.Device;
import com.rubsaltech.smartdine.platform.DeviceStatus;
import com.rubsaltech.smartdine.platform.DeviceType;
import java.time.Instant;
import java.util.UUID;

public record DeviceResponse(UUID id, UUID branchId, DeviceType deviceType, String name,
                              DeviceStatus status, Instant lastHeartbeatAt) {
    public static DeviceResponse from(Device device) {
        return new DeviceResponse(device.getId(), device.getBranch().getId(), device.getDeviceType(),
                device.getName(), device.getStatus(), device.getLastHeartbeatAt());
    }
}
