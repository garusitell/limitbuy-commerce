package io.garusitell.limitbuycommercebackend.global.security.jwt;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
public class JwtCookieProvider {

  private final Long accessTokenMaxAgeSeconds;
  private final Long refreshTokenMaxAgeSeconds;

  public JwtCookieProvider(
      @Value("${jwt.access-token-expiration-millis}") long accessTokenExpirationMills,
      @Value("${jwt.refresh-token-expiration-millis}") long refreshTokenExpirationMills
  ){
    this.accessTokenMaxAgeSeconds = accessTokenExpirationMills / 1000;
    this.refreshTokenMaxAgeSeconds = refreshTokenExpirationMills / 1000;
  }

  public ResponseCookie createAccessTokenCookie(String accessToken){
    return ResponseCookie.from("accessToken" , accessToken)
        .httpOnly(true)
        .secure(false)
        .sameSite("Lax")
        .path("/")
        .maxAge(accessTokenMaxAgeSeconds)
        .build();
  }
  public ResponseCookie createRefreshTokenCookie(String refreshToken){
    return ResponseCookie.from("refreshToken",refreshToken)
        .httpOnly(true)
        .secure(false)
        .sameSite("Lax")
        .path("/api/users/reissue")
        .maxAge(refreshTokenMaxAgeSeconds)
        .build();
  }
  public ResponseCookie deleteAccessTokenCookie(){
    return ResponseCookie.from("accessToken","")
        .httpOnly(true)
        .secure(false)
        .sameSite("Lax")
        .path("/")
        .maxAge(0)
        .build();
  }
  public ResponseCookie deleteRefreshTokenCookie(){
    return ResponseCookie.from("refreshToken","")
        .httpOnly(true)
        .secure(false)
        .sameSite("Lax")
        .path("/api/users/reissue")
        .maxAge(0)
        .build();
  }
}
