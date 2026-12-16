package com.acme.loanplatform.auth;

import com.acme.loanplatform.auth.dto.*;
import com.acme.loanplatform.common.ConflictException;
import com.acme.loanplatform.common.ResourceNotFoundException;
import com.acme.loanplatform.security.JwtService;
import com.acme.loanplatform.user.AppUser;
import com.acme.loanplatform.user.AppUserRepository;
import com.acme.loanplatform.user.Role;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final LoginAttemptService loginAttemptService;
    private final RefreshTokenService refreshTokenService;
    private final JwtService jwtService;

    public AuthService(
            AppUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            LoginAttemptService loginAttemptService,
            RefreshTokenService refreshTokenService,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.loginAttemptService = loginAttemptService;
        this.refreshTokenService = refreshTokenService;
        this.jwtService = jwtService;
    }

    @Transactional
    public RegisteredUserResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());

        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("An account with this email already exists.");
        }

        AppUser user = new AppUser(
                request.fullName().trim(),
                email,
                passwordEncoder.encode(request.password()),
                Role.CUSTOMER
        );

        AppUser saved = userRepository.save(user);
        return new RegisteredUserResponse(
                saved.getId(),
                saved.getFullName(),
                saved.getEmail(),
                saved.getRole().name(),
                saved.getCreatedAt()
        );
    }

    public AuthResponse login(LoginRequest request, String clientIp) {
        loginAttemptService.assertAllowed(clientIp);
        String email = normalizeEmail(request.email());

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.password())
            );
        } catch (AuthenticationException exception) {
            loginAttemptService.recordFailure(clientIp);
            throw new BadCredentialsException("Invalid email or password.");
        }

        loginAttemptService.reset(clientIp);
        AppUser user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password."));

        return issueTokens(user);
    }

    public AuthResponse refresh(String oldRefreshToken) {
        String email = refreshTokenService.consume(oldRefreshToken)
                .orElseThrow(() -> new BadCredentialsException("Refresh token is invalid or already used."));

        AppUser user = userRepository.findByEmail(email)
                .filter(AppUser::isEnabled)
                .orElseThrow(() -> new BadCredentialsException("Refresh token is invalid."));

        return issueTokens(user);
    }

    public void logout(String accessToken, String refreshToken) {
        jwtService.revoke(accessToken);
        refreshTokenService.revoke(refreshToken);
    }

    private AuthResponse issueTokens(AppUser user) {
        String accessToken = jwtService.createAccessToken(user);
        String refreshToken = refreshTokenService.issue(user.getEmail());

        return new AuthResponse(
                accessToken,
                refreshToken,
                "Bearer",
                jwtService.getAccessTokenTtlSeconds()
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
