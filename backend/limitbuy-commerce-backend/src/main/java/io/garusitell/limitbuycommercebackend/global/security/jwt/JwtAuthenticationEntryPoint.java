package io.garusitell.limitbuycommercebackend.global.security.jwt;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.garusitell.limitbuycommercebackend.global.exception.CommonErrorCode;
import io.garusitell.limitbuycommercebackend.global.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

  private final ObjectMapper objectMapper;

  @Override
  public void commence(
      HttpServletRequest request,
      HttpServletResponse response,
      AuthenticationException authException
  ) throws IOException {
    writeUnauthorized(response);
  }

  public void writeUnauthorized(HttpServletResponse response) throws IOException {
    SecurityContextHolder.clearContext();
    CommonErrorCode errorCode = CommonErrorCode.UNAUTHORIZED;

    response.setStatus(errorCode.getStatus().value());
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
    objectMapper.writeValue(response.getWriter(), ApiResponse.fail(errorCode.getMessage()));
  }
}
