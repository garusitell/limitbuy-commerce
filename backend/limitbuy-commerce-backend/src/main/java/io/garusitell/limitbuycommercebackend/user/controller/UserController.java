package io.garusitell.limitbuycommercebackend.user.controller;

import io.garusitell.limitbuycommercebackend.global.response.ApiResponse;
import io.garusitell.limitbuycommercebackend.global.security.jwt.JwtCookieProvider;
import io.garusitell.limitbuycommercebackend.user.dto.request.UserLoginRequest;
import io.garusitell.limitbuycommercebackend.user.dto.request.UserSignUpRequest;
import io.garusitell.limitbuycommercebackend.user.dto.response.UserLoginResponse;
import io.garusitell.limitbuycommercebackend.user.dto.response.UserLoginResult;
import io.garusitell.limitbuycommercebackend.user.dto.response.UserSignUpResponse;
import io.garusitell.limitbuycommercebackend.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class UserController {

  private final UserService userService;
  private final JwtCookieProvider jwtCookieProvider;

  @PostMapping("/api/users/signup")
  public ApiResponse<UserSignUpResponse> signup(@Valid @RequestBody UserSignUpRequest request){
    UserSignUpResponse response = userService.signUp(request);

    return ApiResponse.ok("회원가입이 완료되었습니다.",response);
  }

  @PostMapping("/api/users/login")
  public ResponseEntity<ApiResponse<UserLoginResponse>> login(@Valid @RequestBody UserLoginRequest request){
    UserLoginResult result = userService.login(request);

    ResponseCookie accessTokenCookie = jwtCookieProvider.createAccessTokenCookie(result.accessToken());
    ResponseCookie refreshTokenCookie = jwtCookieProvider.createRefreshTokenCookie(result.refreshToken());


    ApiResponse<UserLoginResponse> body = ApiResponse.ok(
        "로그인되었습니다.",
        new UserLoginResponse(result.name())
    );

    return ResponseEntity.ok()
        .header(HttpHeaders.SET_COOKIE, accessTokenCookie.toString())
        .header(HttpHeaders.SET_COOKIE,refreshTokenCookie.toString())
        .body(body);

  }

}
