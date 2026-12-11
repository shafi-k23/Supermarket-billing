package com.supermarket.security;

import com.supermarket.exception.BadRequestException;
import com.supermarket.model.AppUser;
import com.supermarket.repository.AppUserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class CurrentUserService {

    private final AppUserRepository userRepository;

    public CurrentUserService(AppUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Optional<AppUser> getOptionalCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return Optional.empty();
        }
        return userRepository.findByUsernameIgnoreCase(auth.getName());
    }

    public AppUser requireCurrentUser() {
        return getOptionalCurrentUser()
                .orElseThrow(() -> new BadRequestException("Authenticated user not found"));
    }
}
