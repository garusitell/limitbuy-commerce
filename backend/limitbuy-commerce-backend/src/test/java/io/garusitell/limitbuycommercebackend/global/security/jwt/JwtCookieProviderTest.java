package io.garusitell.limitbuycommercebackend.global.security.jwt;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;

class JwtCookieProviderTest {

  private JwtCookieProvider provider;

  @BeforeEach
  void setUp(){
    provider = new JwtCookieProvider(1800000, 1209600000);
  }

  @Test
  void access_token_cookie를_생성한다(){
    //given
    ResponseCookie cookie = provider.createAccessTokenCookie("access-token");
    //when&then
    assertThat(cookie.getName()).isEqualTo("accessToken");
    assertThat(cookie.getValue()).isEqualTo("access-token");
    assertThat(cookie.isHttpOnly()).isTrue();
    assertThat(cookie.isSecure()).isFalse();
    assertThat(cookie.getSameSite()).isEqualTo("Lax");
    assertThat(cookie.getPath()).isEqualTo("/");
    assertThat(cookie.getMaxAge().getSeconds()).isEqualTo(1800);
  }

  @Test
  void refresh_token_cookie를_생성한다(){
    //given
    ResponseCookie cookie = provider.createRefreshTokenCookie("refresh-token");
    //when
    //then

    assertThat(cookie.getName()).isEqualTo("refreshToken");
    assertThat(cookie.getValue()).isEqualTo("refresh-token");
    assertThat(cookie.isHttpOnly()).isTrue();
    assertThat(cookie.isSecure()).isFalse();
    assertThat(cookie.getSameSite()).isEqualTo("Lax");
    assertThat(cookie.getPath()).isEqualTo("/api/users/reissue");
    assertThat(cookie.getMaxAge().getSeconds()).isEqualTo(1209600);
  }

  @Test
  void delete_access_cookie_테스트(){
    //given
    ResponseCookie cookie = provider.deleteAccessTokenCookie();
    //when
    //then
    assertThat(cookie.getName()).isEqualTo("accessToken");
    assertThat(cookie.getValue()).isEqualTo("");
    assertThat(cookie.getMaxAge().getSeconds()).isZero();
  }

  @Test
  void delete_refresh_cookie_테스트(){
    //given
    ResponseCookie cookie = provider.deleteRefreshTokenCookie();
    //when
    //then
    assertThat(cookie.getName()).isEqualTo("refreshToken");
    assertThat(cookie.getValue()).isEqualTo("");
    assertThat(cookie.getMaxAge().getSeconds()).isZero();
  }

}