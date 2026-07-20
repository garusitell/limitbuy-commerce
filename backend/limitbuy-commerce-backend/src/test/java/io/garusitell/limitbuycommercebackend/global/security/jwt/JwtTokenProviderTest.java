package io.garusitell.limitbuycommercebackend.global.security.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.garusitell.limitbuycommercebackend.user.domain.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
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
  void 유효한_USER_Access_Token을_인증_정보로_파싱한다() {
    // given
    String accessToken = jwtTokenProvider.createAccessToken(
        "user@example.com",
        UserRole.USER
    );

    // when
    JwtAuthenticationClaims claims = jwtTokenProvider.parseAccessToken(accessToken);

    // then
    assertThat(claims.subject()).isEqualTo("user@example.com");
    assertThat(claims.role()).isEqualTo("USER");
  }

  @Test
  void 유효한_ADMIN_Access_Token을_인증_정보로_파싱한다() {
    // given
    String accessToken = jwtTokenProvider.createAccessToken(
        "admin@example.com",
        UserRole.ADMIN
    );

    // when
    JwtAuthenticationClaims claims = jwtTokenProvider.parseAccessToken(accessToken);

    // then
    assertThat(claims.subject()).isEqualTo("admin@example.com");
    assertThat(claims.role()).isEqualTo("ADMIN");
  }

  @Test
  void 변조되거나_만료된_Access_Token은_인증_정보로_파싱할_수_없다() {
    // given
    String validToken = jwtTokenProvider.createAccessToken(
        "user@example.com",
        UserRole.USER
    );
    String expiredToken = signedToken(
        "user@example.com", "access", "USER", new Date(System.currentTimeMillis() - 1_000L), true);

    // when & then
    assertThatThrownBy(() -> jwtTokenProvider.parseAccessToken(tamperSignature(validToken)))
        .isInstanceOf(JwtException.class);
    assertThatThrownBy(() -> jwtTokenProvider.parseAccessToken(expiredToken))
        .isInstanceOf(ExpiredJwtException.class);
  }

  @Test
  void exp가_없는_Access_Token은_인증_정보로_파싱할_수_없다() {
    // given
    String tokenWithoutExpiration = signedToken(
        "user@example.com", "access", "USER", null, false);

    // when & then
    assertThatThrownBy(() -> jwtTokenProvider.parseAccessToken(tokenWithoutExpiration))
        .isInstanceOf(RuntimeException.class);
  }

  @Test
  void Refresh_Token은_Access_Token으로_파싱할_수_없다() {
    // given
    String refreshToken = jwtTokenProvider.createRefreshToken("user@example.com");

    // when & then
    assertThatThrownBy(() -> jwtTokenProvider.parseAccessToken(refreshToken))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void subject가_null이거나_공백이면_Access_Token으로_파싱할_수_없다() {
    // given
    Date expiration = new Date(System.currentTimeMillis() + 60_000L);
    String nullSubject = signedToken(null, "access", "USER", expiration, true);
    String blankSubject = signedToken("   ", "access", "USER", expiration, true);

    // when & then
    assertThatThrownBy(() -> jwtTokenProvider.parseAccessToken(nullSubject))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> jwtTokenProvider.parseAccessToken(blankSubject))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void role은_USER와_ADMIN_대문자_문자열만_허용한다() {
    // given
    Date expiration = new Date(System.currentTimeMillis() + 60_000L);
    String missingRole = signedToken("user@example.com", "access", null, expiration, true);
    String lowerCaseRole = signedToken("user@example.com", "access", "user", expiration, true);
    String prefixedRole = signedToken(
        "user@example.com", "access", "ROLE_USER", expiration, true);
    String unknownRole = signedToken("user@example.com", "access", "MANAGER", expiration, true);

    // when & then
    assertThatThrownBy(() -> jwtTokenProvider.parseAccessToken(missingRole))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> jwtTokenProvider.parseAccessToken(lowerCaseRole))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> jwtTokenProvider.parseAccessToken(prefixedRole))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> jwtTokenProvider.parseAccessToken(unknownRole))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void type은_access_대문자_소문자_정확한_문자열만_허용한다() {
    // given
    Date expiration = new Date(System.currentTimeMillis() + 60_000L);
    String missingType = signedToken("user@example.com", null, "USER", expiration, true);
    String upperCaseType = signedToken("user@example.com", "ACCESS", "USER", expiration, true);

    // when & then
    assertThatThrownBy(() -> jwtTokenProvider.parseAccessToken(missingType))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> jwtTokenProvider.parseAccessToken(upperCaseType))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void claim_타입이_문자열이_아니면_Access_Token으로_파싱할_수_없다() {
    // given
    Date expiration = new Date(System.currentTimeMillis() + 60_000L);
    String numericRole = signedToken("user@example.com", "access", 1, expiration, true);
    String numericType = signedToken("user@example.com", 1, "USER", expiration, true);

    // when & then
    assertThatThrownBy(() -> jwtTokenProvider.parseAccessToken(numericRole))
        .isInstanceOf(JwtException.class);
    assertThatThrownBy(() -> jwtTokenProvider.parseAccessToken(numericType))
        .isInstanceOf(JwtException.class);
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

  private String signedToken(
      String subject,
      Object type,
      Object role,
      Date expiration,
      boolean includeExpiration
  ) {
    JwtBuilder builder = Jwts.builder().issuedAt(new Date());
    if (subject != null) {
      builder.subject(subject);
    }
    if (type != null) {
      builder.claim("type", type);
    }
    if (role != null) {
      builder.claim("role", role);
    }
    if (includeExpiration) {
      builder.expiration(expiration);
    }
    return builder.signWith(secretKey).compact();
  }
}
