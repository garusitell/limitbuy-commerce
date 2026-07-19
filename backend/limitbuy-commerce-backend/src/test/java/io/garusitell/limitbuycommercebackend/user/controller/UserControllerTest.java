package io.garusitell.limitbuycommercebackend.user.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;


import com.fasterxml.jackson.databind.ObjectMapper;
import io.garusitell.limitbuycommercebackend.global.config.SecurityConfig;
import io.garusitell.limitbuycommercebackend.global.security.jwt.JwtCookieProvider;
import io.garusitell.limitbuycommercebackend.global.security.jwt.JwtAccessDeniedHandler;
import io.garusitell.limitbuycommercebackend.global.security.jwt.JwtAuthenticationEntryPoint;
import io.garusitell.limitbuycommercebackend.global.security.jwt.JwtAuthenticationFilter;
import io.garusitell.limitbuycommercebackend.global.security.jwt.JwtTokenProvider;
import io.garusitell.limitbuycommercebackend.user.dto.request.UserLoginRequest;
import io.garusitell.limitbuycommercebackend.user.dto.request.UserSignUpRequest;
import io.garusitell.limitbuycommercebackend.user.dto.response.UserLoginResult;
import io.garusitell.limitbuycommercebackend.user.dto.response.UserSignUpResponse;
import io.garusitell.limitbuycommercebackend.user.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;


@WebMvcTest(UserController.class)
@Import({
    SecurityConfig.class,
    JwtAuthenticationFilter.class,
    JwtAuthenticationEntryPoint.class,
    JwtAccessDeniedHandler.class
})
class UserControllerTest {
  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper objectMapper;

  @MockitoBean
  private UserService userService;

  @MockitoBean
  private PasswordEncoder passwordEncoder;

  @MockitoBean
  private JwtCookieProvider jwtCookieProvider;

  @MockitoBean
  private JwtTokenProvider jwtTokenProvider;

  @Test
  @DisplayName("회원가입 요청에 성공한다")
  void signUpSuccess() throws Exception {
    //given
    UserSignUpRequest request = new UserSignUpRequest(
        "test@example.com",
        "password1234",
        "테스트유저"
    );

    given(userService.signUp(any(UserSignUpRequest.class))).willReturn(new UserSignUpResponse("테스트유저"));

    mockMvc.perform(post("/api/users/signup")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("회원가입이 완료되었습니다."))
        .andExpect(jsonPath("$.data.name").value("테스트유저"));
  }

  @Test
  @DisplayName("이메일 형식이 올바르지 않으면 회원가입 요청에 실패한다")
  void signUpFailByInvalidEmail() throws Exception {
    UserSignUpRequest request = new UserSignUpRequest(
        "invalid-email",
        "password1234",
        "테스트유저"
    );
    //when&then
    mockMvc.perform(post("/api/users/signup")
        .contentType(MediaType.APPLICATION_JSON)
        .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.success").value(false))
        .andExpect(jsonPath("$.message").value("올바른 이메일 형식이 아닙니다."));
  }

  @Test
  @DisplayName("로그인 요청에 성공한다")
  void loginSuccess() throws Exception{
    UserLoginRequest request = new UserLoginRequest(
        "test@example.com",
        "password1234"
    );

    UserLoginResult result = new UserLoginResult(
        "테스트유저",
        "access-token",
        "refresh-token"
    );

    ResponseCookie accessToken = ResponseCookie.from("accessToken", "access-token")
        .httpOnly(true)
        .path("/")
        .maxAge(1800)
        .build();

    ResponseCookie refreshToken = ResponseCookie.from("refreshToken","refresh-token")
        .httpOnly(true)
        .path("/api/users/reissue")
        .maxAge(1209600)
        .build();

    given(userService.login(any(UserLoginRequest.class))).willReturn(result);
    given(jwtCookieProvider.createAccessTokenCookie(any())).willReturn(accessToken);
    given(jwtCookieProvider.createRefreshTokenCookie(any())).willReturn(refreshToken);

    //when & then
    mockMvc.perform(post("/api/users/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("로그인되었습니다."))
        .andExpect(jsonPath("$.data.name").value("테스트유저"))
        .andExpect(cookie().exists("accessToken"))
        .andExpect(cookie().value("accessToken", "access-token"))
        .andExpect(cookie().httpOnly("accessToken", true))
        .andExpect(cookie().path("accessToken", "/"))
        .andExpect(cookie().maxAge("accessToken", 1800))
        .andExpect(cookie().exists("refreshToken"))
        .andExpect(cookie().value("refreshToken", "refresh-token"))
        .andExpect(cookie().httpOnly("refreshToken", true))
        .andExpect(cookie().path("refreshToken", "/api/users/reissue"))
        .andExpect(cookie().maxAge("refreshToken", 1209600));




  }

  @Test
  @DisplayName("로그인 비밀번호가 비어 있으면 실패한다")
  void loginFailByBlankPassword() throws Exception{
    //given
    UserLoginRequest request = new UserLoginRequest(
        "test@example.com",
        ""
    );

    // when&then
    mockMvc.perform(post("/api/users/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.success").value(false))
        .andExpect(jsonPath("$.message").value("비밀번호는 필수입니다."));
  }

  @Test
  @DisplayName("로그인 이메일 형식이 올바르지 않으면 실패한다")
  void loginFailByInvalidEmail() throws Exception{
    //given
    UserLoginRequest request = new UserLoginRequest(
        "invalid-email",
        "password1234"
    );

    //when&then

    mockMvc.perform(post("/api/users/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.success").value(false))
        .andExpect(jsonPath("$.message").value("올바른 이메일 형식이 아닙니다."));

  }

}
