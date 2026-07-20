package io.garusitell.limitbuycommercebackend.global.security.jwt;

import io.garusitell.limitbuycommercebackend.user.domain.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtTokenProvider {

  private final SecretKey secretKey;
  private final long accessTokenValiditySeconds;
  private final long refreshTokenValiditySeconds;

  public JwtTokenProvider(
      @Value("${jwt.secret}") String secret,
      @Value("${jwt.access-token-expiration-millis}") long accessTokenValiditySeconds,
      @Value("${jwt.refresh-token-expiration-millis}") long refreshTokenValiditySeconds

  ){
    this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    this.accessTokenValiditySeconds = accessTokenValiditySeconds;
    this.refreshTokenValiditySeconds = refreshTokenValiditySeconds;
  }

  public String createAccessToken(String email , UserRole role){
    Date now = new Date();
    Date expiration = new Date(now.getTime() + accessTokenValiditySeconds);

    return Jwts.builder()
        .subject(email)
        .claim("role",role.name())
        .claim("type","access")
        .issuedAt(now)
        .expiration(expiration)
        .signWith(secretKey)
        .compact();
  }

  public String createRefreshToken(String email){
    Date now = new Date();
    Date expiration = new Date(now.getTime() + refreshTokenValiditySeconds);

    return Jwts.builder()
        .subject(email)
        .claim("type" , "refresh")
        .issuedAt(now)
        .expiration(expiration)
        .signWith(secretKey)
        .compact();
  }

  public JwtAuthenticationClaims parseAccessToken(String token) {
    Claims claims = Jwts.parser()
        .verifyWith(secretKey)
        .build()
        .parseSignedClaims(token)
        .getPayload();

    String subject = claims.getSubject();
    String type = claims.get("type", String.class);
    String role = claims.get("role", String.class);

    if (claims.getExpiration() == null
        || subject == null || subject.isBlank()
        || !"access".equals(type)
        || !("USER".equals(role) || "ADMIN".equals(role))) {
      throw new IllegalArgumentException("Invalid access token claims");
    }

    return new JwtAuthenticationClaims(subject, role);
  }

}
