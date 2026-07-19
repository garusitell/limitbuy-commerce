package io.garusitell.limitbuycommercebackend.global.security.jwt;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

  private static final String ACCESS_TOKEN_COOKIE_NAME = "accessToken";

  private final JwtTokenProvider jwtTokenProvider;
  private final JwtAuthenticationEntryPoint authenticationEntryPoint;

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    String method = request.getMethod();
    String path = request.getRequestURI();

    return ("POST".equals(method)
        && ("/api/users/login".equals(path) || "/api/users/signup".equals(path)))
        || ("GET".equals(method)
        && ("/api/health".equals(path) || "/api/health/error".equals(path)));
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request,
      HttpServletResponse response,
      FilterChain filterChain
  ) throws ServletException, IOException {
    Authentication currentAuthentication = SecurityContextHolder.getContext().getAuthentication();
    if (currentAuthentication != null && currentAuthentication.isAuthenticated()) {
      filterChain.doFilter(request, response);
      return;
    }

    List<Cookie> accessTokenCookies = findAccessTokenCookies(request.getCookies());
    if (accessTokenCookies.isEmpty()) {
      filterChain.doFilter(request, response);
      return;
    }

    if (accessTokenCookies.size() != 1) {
      rejectUnauthorized(response);
      return;
    }

    String token = accessTokenCookies.getFirst().getValue();
    if (token == null || token.isBlank()) {
      rejectUnauthorized(response);
      return;
    }

    JwtAuthenticationClaims claims;
    try {
      claims = jwtTokenProvider.parseAccessToken(token);
    } catch (JwtException | IllegalArgumentException exception) {
      rejectUnauthorized(response);
      return;
    }

    UsernamePasswordAuthenticationToken authentication =
        new UsernamePasswordAuthenticationToken(
            claims.subject(),
            null,
            List.of(new SimpleGrantedAuthority("ROLE_" + claims.role()))
        );
    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
    SecurityContextHolder.getContext().setAuthentication(authentication);
    filterChain.doFilter(request, response);
  }

  private List<Cookie> findAccessTokenCookies(Cookie[] cookies) {
    if (cookies == null) {
      return List.of();
    }

    return Arrays.stream(cookies)
        .filter(cookie -> ACCESS_TOKEN_COOKIE_NAME.equals(cookie.getName()))
        .toList();
  }

  private void rejectUnauthorized(HttpServletResponse response) throws IOException {
    SecurityContextHolder.clearContext();
    authenticationEntryPoint.writeUnauthorized(response);
  }
}
