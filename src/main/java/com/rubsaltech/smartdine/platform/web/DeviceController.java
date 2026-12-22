package com.rubsaltech.smartdine.platform.web;

import com.rubsaltech.smartdine.platform.dto.DeviceRegisterRequest;
import com.rubsaltech.smartdine.platform.dto.DeviceRegisterResponse;
import com.rubsaltech.smartdine.platform.dto.DeviceResponse;
import com.rubsaltech.smartdine.platform.service.DeviceService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/devices")
public class DeviceController {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DeviceRegisterResponse register(@Valid @RequestBody DeviceRegisterRequest request) {
        return deviceService.register(request);
    }

    @PostMapping("/{id}/revoke")
    public DeviceResponse revoke(@PathVariable UUID id) {
        return DeviceResponse.from(deviceService.revoke(id));
    }

    @GetMapping
    public List<DeviceResponse> list(@RequestParam UUID branchId) {
        return deviceService.listForBranch(branchId).stream().map(DeviceResponse::from).toList();
    }
}
