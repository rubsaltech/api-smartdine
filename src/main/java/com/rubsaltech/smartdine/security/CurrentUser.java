package com.rubsaltech.smartdine.security;

import com.rubsaltech.smartdine.common.exception.ForbiddenException;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentUser {

    private CurrentUser() {
    }

    public static AuthenticatedPrincipal get() {
        Object principal = SecurityContextHolder.getContext().getAuthentication() != null
                ? SecurityContextHolder.getContext().getAuthentication().getPrincipal()
                : null;
        if (!(principal instanceof AuthenticatedPrincipal authenticated)) {
            throw new ForbiddenException("Not authenticated");
        }
        return authenticated;
    }
}
