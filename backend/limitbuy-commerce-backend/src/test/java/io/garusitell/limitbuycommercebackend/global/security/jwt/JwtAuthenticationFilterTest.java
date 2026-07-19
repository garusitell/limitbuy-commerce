package io.garusitell.limitbuycommercebackend.global.security.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.Cookie;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

class JwtAuthenticationFilterTest {

  private JwtTokenProvider jwtTokenProvider;
  private JwtAuthenticationFilter filter;

  @BeforeEach
  void setUp() {
    jwtTokenProvider = mock(JwtTokenProvider.class);
    filter = new JwtAuthenticationFilter(
        jwtTokenProvider,
        new JwtAuthenticationEntryPoint(new ObjectMapper())
    );
  }

  @AfterEach
  void tearDown() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void accessToken_쿠키가_없으면_인증을_만들지_않고_다음_필터로_진행한다() throws Exception {
    // given
    MockHttpServletRequest request = new MockHttpServletRequest();
    MockHttpServletResponse response = new MockHttpServletResponse();
    AtomicBoolean continued = new AtomicBoolean();

    // when
    filter.doFilter(request, response, continuingChain(continued));

    // then
    assertThat(continued).isTrue();
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    verify(jwtTokenProvider, never()).parseAccessToken(org.mockito.ArgumentMatchers.any());
  }

  @Test
  void 유효한_accessToken_쿠키는_principal과_ROLE을_SecurityContext에_설정한다()
      throws Exception {
    // given
    when(jwtTokenProvider.parseAccessToken("valid-token"))
        .thenReturn(new JwtAuthenticationClaims("user@example.com", "USER"));
    MockHttpServletRequest request = requestWithCookies(
        new Cookie("accessToken", "valid-token"));
    MockHttpServletResponse response = new MockHttpServletResponse();
    AtomicBoolean continued = new AtomicBoolean();

    // when
    filter.doFilter(request, response, continuingChain(continued));

    // then
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    assertThat(continued).isTrue();
    assertThat(authentication.getPrincipal()).isEqualTo("user@example.com");
    assertThat(authentication.getAuthorities())
        .extracting(authority -> authority.getAuthority())
        .containsExactly("ROLE_USER");
  }

  @Test
  void 빈_accessToken_쿠키는_401로_거절하고_다음_필터를_호출하지_않는다() throws Exception {
    assertRejectedUnauthorized(new Cookie("accessToken", ""));
  }

  @Test
  void 같은_이름의_accessToken_쿠키가_둘이면_401로_거절한다() throws Exception {
    assertRejectedUnauthorized(
        new Cookie("accessToken", "first"),
        new Cookie("accessToken", "second")
    );
  }

  @Test
  void 토큰_파싱_실패는_401로_거절하고_민감한_예외를_노출하지_않는다() throws Exception {
    // given
    when(jwtTokenProvider.parseAccessToken("secret-token"))
        .thenThrow(new IllegalArgumentException("signature=very-secret"));
    MockHttpServletRequest request = requestWithCookies(
        new Cookie("accessToken", "secret-token"));
    MockHttpServletResponse response = new MockHttpServletResponse();
    AtomicBoolean continued = new AtomicBoolean();

    // when
    filter.doFilter(request, response, continuingChain(continued));

    // then
    assertThat(continued).isFalse();
    assertThat(response.getStatus()).isEqualTo(401);
    assertThat(response.getCharacterEncoding()).isEqualTo("UTF-8");
    assertThat(response.getContentAsString())
        .contains("\"success\":false", "\"message\":\"인증이 필요합니다.\"")
        .doesNotContain("secret-token", "signature", "very-secret");
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
  }

  @Test
  void 예상하지_않은_RuntimeException은_401로_숨기지_않고_호출자에게_전파한다() throws Exception {
    // given
    when(jwtTokenProvider.parseAccessToken("valid-format-token"))
        .thenThrow(new IllegalStateException("unexpected infrastructure failure"));
    MockHttpServletRequest request = requestWithCookies(
        new Cookie("accessToken", "valid-format-token"));
    MockHttpServletResponse response = new MockHttpServletResponse();
    AtomicBoolean continued = new AtomicBoolean();

    // when & then
    assertThatThrownBy(() -> filter.doFilter(request, response, continuingChain(continued)))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("unexpected infrastructure failure");
    assertThat(response.getStatus()).isEqualTo(200);
    assertThat(response.getContentAsString()).isEmpty();
    assertThat(continued).isFalse();
  }

  @Test
  void 이미_인증된_context는_accessToken_쿠키와_무관하게_보존한다() throws Exception {
    // given
    Authentication existing = new UsernamePasswordAuthenticationToken(
        "existing@example.com",
        null,
        java.util.List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
    );
    SecurityContextHolder.getContext().setAuthentication(existing);
    MockHttpServletRequest request = requestWithCookies(
        new Cookie("accessToken", "invalid-token"),
        new Cookie("accessToken", "duplicate-token")
    );
    AtomicBoolean continued = new AtomicBoolean();

    // when
    filter.doFilter(request, new MockHttpServletResponse(), continuingChain(continued));

    // then
    assertThat(continued).isTrue();
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isSameAs(existing);
    verify(jwtTokenProvider, never()).parseAccessToken(org.mockito.ArgumentMatchers.any());
  }

  private void assertRejectedUnauthorized(Cookie... cookies) throws Exception {
    MockHttpServletRequest request = requestWithCookies(cookies);
    MockHttpServletResponse response = new MockHttpServletResponse();
    AtomicBoolean continued = new AtomicBoolean();

    filter.doFilter(request, response, continuingChain(continued));

    assertThat(continued).isFalse();
    assertThat(response.getStatus()).isEqualTo(401);
    assertThat(response.getContentAsString())
        .isEqualTo("{\"success\":false,\"message\":\"인증이 필요합니다.\"}");
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
  }

  private MockHttpServletRequest requestWithCookies(Cookie... cookies) {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setCookies(cookies);
    return request;
  }

  private FilterChain continuingChain(AtomicBoolean continued) {
    return (request, response) -> continued.set(true);
  }
}
