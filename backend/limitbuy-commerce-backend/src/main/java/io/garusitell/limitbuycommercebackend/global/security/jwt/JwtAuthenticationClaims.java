package io.garusitell.limitbuycommercebackend.global.security.jwt;

public record JwtAuthenticationClaims(
    String subject,
    String role
) {
}
