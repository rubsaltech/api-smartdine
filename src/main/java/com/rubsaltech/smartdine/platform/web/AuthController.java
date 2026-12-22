package com.rubsaltech.smartdine.platform.web;

import com.rubsaltech.smartdine.platform.dto.BusinessRegistrationRequest;
import com.rubsaltech.smartdine.platform.dto.BusinessRegistrationResponse;
import com.rubsaltech.smartdine.platform.dto.DeviceLoginRequest;
import com.rubsaltech.smartdine.platform.dto.DeviceLoginResponse;
import com.rubsaltech.smartdine.platform.dto.EmailCodeRequests;
import com.rubsaltech.smartdine.platform.dto.LoginRequest;
import com.rubsaltech.smartdine.platform.dto.LoginResponse;
import com.rubsaltech.smartdine.platform.service.AccountEmailService;
import com.rubsaltech.smartdine.platform.service.AuthService;
import com.rubsaltech.smartdine.platform.service.BusinessRegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {

    private final AuthService authService;
    private final BusinessRegistrationService businessRegistrationService;
    private final AccountEmailService accountEmailService;

    public AuthController(AuthService authService, BusinessRegistrationService businessRegistrationService,
                          AccountEmailService accountEmailService) {
        this.authService = authService;
        this.businessRegistrationService = businessRegistrationService;
        this.accountEmailService = accountEmailService;
    }

    /** POS-01: staff login; the opening of a shift is a separate step against the chosen register. */
    @PostMapping("/auth/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /** Public self-service sign-up: business + Owner (branch optional), returns an Owner token. */
    @PostMapping("/auth/register-business")
    @ResponseStatus(HttpStatus.CREATED)
    public BusinessRegistrationResponse registerBusiness(@Valid @RequestBody BusinessRegistrationRequest request) {
        return businessRegistrationService.register(request);
    }

    /** Sign-up step 1: email a 6-digit code to the new owner's address. */
    @PostMapping("/auth/register/send-code")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sendRegistrationCode(@Valid @RequestBody EmailCodeRequests.SendCode request) {
        accountEmailService.sendRegistrationCode(request.email());
    }

    /** Forgot password: email a reset code (same answer whether or not the account exists). */
    @PostMapping("/auth/password/forgot")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void forgotPassword(@Valid @RequestBody EmailCodeRequests.SendCode request) {
        accountEmailService.sendPasswordResetCode(request.email());
    }

    /** Set a new password with the emailed code. */
    @PostMapping("/auth/password/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@Valid @RequestBody EmailCodeRequests.ResetPassword request) {
        accountEmailService.resetPassword(request.email(), request.code(), request.newPassword());
    }

    @PostMapping("/auth/device-login")
    public DeviceLoginResponse deviceLogin(@Valid @RequestBody DeviceLoginRequest request) {
        return authService.deviceLogin(request);
    }
}
