package com.acme.loanplatform.auth.dto;

import java.time.Instant;
import java.util.UUID;

public record RegisteredUserResponse(
        UUID id,
        String fullName,
        String email,
        String role,
        Instant createdAt
) {
}
