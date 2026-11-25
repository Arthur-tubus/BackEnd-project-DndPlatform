package com.yourteam.dnd.aop;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Ім'я поточного користувача для аспектів (sub із токена або "anonymous"). */
final class CurrentPrincipal {

    private CurrentPrincipal() {
    }

    static String name() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null ? "anonymous" : authentication.getName();
    }
}
