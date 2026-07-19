package io.garusitell.limitbuycommercebackend.global.security.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.garusitell.limitbuycommercebackend.user.domain.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwtTokenProviderTest {

  private static final String TEST_SECRET =
      "test-secret-key-for-jwt-provider-at-least-32-bytes";
  private static final long ACCESS_TOKEN_VALIDITY_MILLIS = 1_800_000L;
  private static final long REFRESH_TOKEN_VALIDITY_MILLIS = 1_209_600_000L;

  private JwtTokenProvider jwtTokenProvider;
  private SecretKey secretKey;

  @BeforeEach
  void setUp() {
    jwtTokenProvider = new JwtTokenProvider(
        TEST_SECRET,
        ACCESS_TOKEN_VALIDITY_MILLIS,
        REFRESH_TOKEN_VALIDITY_MILLIS
    );
    secretKey = Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));
  }

  @Test
  void Access_Token을_생성하면_사용자와_토큰_정보를_포함한다() {
    // given
    String email = "test@example.com";

    // when
    String accessToken = jwtTokenProvider.createAccessToken(email, UserRole.USER);
    Claims claims = parseClaims(accessToken);

    // then
    assertThat(accessToken).isNotBlank();
    assertThat(claims.getSubject()).isEqualTo(email);
    assertThat(claims.get("role", String.class)).isEqualTo(UserRole.USER.name());
    assertThat(claims.get("type", String.class)).isEqualTo("access");
  }

  @Test
  void Access_Token에_설정된_유효시간을_포함한다() {
    // given
    String accessToken = jwtTokenProvider.createAccessToken(
        "test@example.com",
        UserRole.USER
    );

    // when
    Claims claims = parseClaims(accessToken);
    long validityMillis = claims.getExpiration().getTime() - claims.getIssuedAt().getTime();

    // then
    assertThat(validityMillis).isEqualTo(ACCESS_TOKEN_VALIDITY_MILLIS);
  }

  @Test
  void 올바른_비밀키로_Access_Token의_서명을_검증할_수_있다() {
    // given
    String accessToken = jwtTokenProvider.createAccessToken(
        "test@example.com",
        UserRole.USER
    );

    // when & then
    assertThatCode(() -> parseClaims(accessToken)).doesNotThrowAnyException();
  }

  @Test
  void 변조된_Access_Token은_서명_검증에_실패한다() {
    // given
    String accessToken = jwtTokenProvider.createAccessToken(
        "test@example.com",
        UserRole.USER
    );
    String tamperedToken = tamperSignature(accessToken);

    // when & then
    assertThatThrownBy(() -> parseClaims(tamperedToken))
        .isInstanceOf(JwtException.class);
  }

  @Test
  void 만료된_Access_Token은_검증에_실패한다() {
    // given
    JwtTokenProvider expiredTokenProvider = new JwtTokenProvider(
        TEST_SECRET,
        -1_000L,
        REFRESH_TOKEN_VALIDITY_MILLIS
    );
    String expiredToken = expiredTokenProvider.createAccessToken(
        "test@example.com",
        UserRole.USER
    );

    // when & then
    assertThatThrownBy(() -> parseClaims(expiredToken))
        .isInstanceOf(ExpiredJwtException.class);
  }

  @Test
  void Refresh_Token을_생성하면_사용자와_토큰_정보와_유효시간을_포함한다() {
    // given
    String email = "test@example.com";

    // when
    String refreshToken = jwtTokenProvider.createRefreshToken(email);
    Claims claims = parseClaims(refreshToken);
    long validityMillis = claims.getExpiration().getTime() - claims.getIssuedAt().getTime();

    // then
    assertThat(refreshToken).isNotBlank();
    assertThat(claims.getSubject()).isEqualTo(email);
    assertThat(claims.get("type", String.class)).isEqualTo("refresh");
    assertThat(claims.get("role")).isNull();
    assertThat(validityMillis).isEqualTo(REFRESH_TOKEN_VALIDITY_MILLIS);
  }

  private Claims parseClaims(String token) {
    return Jwts.parser()
        .verifyWith(secretKey)
        .build()
        .parseSignedClaims(token)
        .getPayload();
  }

  private String tamperSignature(String token) {
    int signatureStart = token.lastIndexOf('.') + 1;
    char signatureFirstCharacter = token.charAt(signatureStart);
    char replacement = signatureFirstCharacter == 'A' ? 'B' : 'A';

    return token.substring(0, signatureStart)
        + replacement
        + token.substring(signatureStart + 1);
  }
}
