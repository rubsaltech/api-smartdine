package com.rubsaltech.smartdine.platform.service;

import com.rubsaltech.smartdine.common.exception.NotFoundException;
import com.rubsaltech.smartdine.platform.Branch;
import com.rubsaltech.smartdine.platform.Device;
import com.rubsaltech.smartdine.platform.DeviceStatus;
import com.rubsaltech.smartdine.platform.dto.DeviceRegisterRequest;
import com.rubsaltech.smartdine.platform.dto.DeviceRegisterResponse;
import com.rubsaltech.smartdine.platform.repository.BranchRepository;
import com.rubsaltech.smartdine.platform.repository.DeviceRepository;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** BO-06: unique device identity per branch; revoked device is blocked immediately (see JwtAuthenticationFilter). */
@Service
public class DeviceService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final DeviceRepository deviceRepository;
    private final BranchRepository branchRepository;
    private final PasswordEncoder passwordEncoder;

    public DeviceService(DeviceRepository deviceRepository, BranchRepository branchRepository,
                          PasswordEncoder passwordEncoder) {
        this.deviceRepository = deviceRepository;
        this.branchRepository = branchRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public DeviceRegisterResponse register(DeviceRegisterRequest request) {
        Branch branch = branchRepository.findById(request.branchId())
                .orElseThrow(() -> new NotFoundException("Branch not found"));

        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String secret = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        Device device = new Device();
        device.setBranch(branch);
        device.setDeviceType(request.deviceType());
        device.setName(request.name());
        device.setCredentialHash(passwordEncoder.encode(secret));
        device.setStatus(DeviceStatus.ACTIVE);
        device = deviceRepository.save(device);

        return new DeviceRegisterResponse(device.getId(), secret);
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public Device revoke(UUID deviceId) {
        Device device = deviceRepository.findById(deviceId)
                .orElseThrow(() -> new NotFoundException("Device not found"));
        device.setStatus(DeviceStatus.REVOKED);
        return deviceRepository.save(device);
    }

    @Transactional(readOnly = true)
    public List<Device> listForBranch(UUID branchId) {
        return deviceRepository.findAllByBranchId(branchId);
    }
}
