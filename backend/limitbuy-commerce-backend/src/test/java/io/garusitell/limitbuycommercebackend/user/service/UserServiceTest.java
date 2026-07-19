package io.garusitell.limitbuycommercebackend.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import io.garusitell.limitbuycommercebackend.global.exception.BusinessException;
import io.garusitell.limitbuycommercebackend.global.security.jwt.JwtTokenProvider;
import io.garusitell.limitbuycommercebackend.user.domain.User;
import io.garusitell.limitbuycommercebackend.user.domain.UserRole;
import io.garusitell.limitbuycommercebackend.user.dto.request.UserLoginRequest;
import io.garusitell.limitbuycommercebackend.user.dto.request.UserSignUpRequest;
import io.garusitell.limitbuycommercebackend.user.dto.response.UserLoginResult;
import io.garusitell.limitbuycommercebackend.user.dto.response.UserSignUpResponse;
import io.garusitell.limitbuycommercebackend.user.exception.UserErrorCode;
import io.garusitell.limitbuycommercebackend.user.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

  @Mock
  private UserRepository userRepository;

  @Mock
  private PasswordEncoder passwordEncoder;

  @Mock
  private JwtTokenProvider jwtTokenProvider;

  @InjectMocks
  private UserService userService;

  private UserSignUpRequest request;

  @BeforeEach
  void setUp() {
    request = new UserSignUpRequest(
        "test@example.com",
        "password1234",
        "테스트유저"
    );
  }
  @Test
  void 회원가입에_성공한다(){
    //given
    given(userRepository.existsByEmail(request.email())).willReturn(false);
    given(passwordEncoder.encode(request.password())).willReturn("encodedPassword");

    User savedUser = User.builder()
        .email(request.email())
        .password("encodedPassword")
        .name(request.name())
        .role(UserRole.USER)
        .build();

    given(userRepository.save(any(User.class))).willReturn(savedUser);

    //when
    UserSignUpResponse response = userService.signUp(request);

    //then
    assertThat(response.name()).isEqualTo("테스트유저");

    ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
    verify(userRepository).save(userCaptor.capture());

    User capturedUser = userCaptor.getValue();

    assertThat(capturedUser.getEmail()).isEqualTo("test@example.com");
    assertThat(capturedUser.getPassword()).isEqualTo("encodedPassword");
    assertThat(capturedUser.getName()).isEqualTo("테스트유저");
    assertThat(capturedUser.getRole()).isEqualTo(UserRole.USER);
  }

  @Test
  void 이미_사용중인_이메일이면_회원가입에_실패한다(){
    //given
    given(userRepository.existsByEmail(request.email())).willReturn(true);

    //when&then
    assertThatThrownBy(() -> userService.signUp(request))
        .isInstanceOf(BusinessException.class)
        .hasMessage(UserErrorCode.DUPLICATE_EMAIL.getMessage());
    verify(passwordEncoder, never()).encode(any());
    verify(userRepository, never()).save(any());

  }

  @Test
  void 로그인에_성공한다() {
    //given
    UserLoginRequest loginRequest = new UserLoginRequest(
        "test@example.com",
        "password1234"
    );

    User user = User.builder()
        .email("test@example.com")
        .password("encodePassword")
        .name("테스트유저")
        .role(UserRole.USER)
        .build();

    given(userRepository.findByEmail(loginRequest.email()))
        .willReturn(Optional.of(user));

    given(passwordEncoder.matches(loginRequest.password(),user.getPassword()))
        .willReturn(true);

    given(jwtTokenProvider.createAccessToken(user.getEmail(),user.getRole()))
        .willReturn("accessToken");

    given(jwtTokenProvider.createRefreshToken(user.getEmail()))
        .willReturn("refreshToken");



    //when
    UserLoginResult result = userService.login(loginRequest);

    //then

    assertThat(result.name()).isEqualTo("테스트유저");
    assertThat(result.accessToken()).isEqualTo("accessToken");
    assertThat(result.refreshToken()).isEqualTo("refreshToken");
    verify(jwtTokenProvider).createAccessToken(user.getEmail(),user.getRole());
    verify(jwtTokenProvider).createRefreshToken(user.getEmail());


  }

  @Test
  void 존재하지_않는_이메일이면_로그인에_실패한다(){
    //given
    UserLoginRequest loginRequest = new UserLoginRequest(
        "unknwon@example.com",
        "password1234"
    );

    given(userRepository.findByEmail(loginRequest.email()))
        .willReturn(Optional.empty());

    //when & then

    assertThatThrownBy(() -> userService.login(loginRequest))
        .isInstanceOf(BusinessException.class)
        .hasMessage(UserErrorCode.INVALID_LOGIN.getMessage());
    verify(passwordEncoder, never()).matches(any(), any());
    verify(jwtTokenProvider, never()).createAccessToken(any(), any());
    verify(jwtTokenProvider, never()).createRefreshToken(any());



  }

  @Test
  void 비밀번호가_일치하지_않으면_로그인에_실패한다(){
    //given
    UserLoginRequest loginRequest = new UserLoginRequest(
        "test@example.com",
        "wrongPassword"
    );

    User user = User.builder()
        .email("test@example.com")
        .password("encodePassword")
        .name("테스트유저")
        .role(UserRole.USER)
        .build();

    given(userRepository.findByEmail(loginRequest.email()))
        .willReturn(Optional.of(user));

    given(passwordEncoder.matches(loginRequest.password(),user.getPassword()))
        .willReturn(false);

    //when & then
    assertThatThrownBy(() -> userService.login(loginRequest))
        .isInstanceOf(BusinessException.class)
        .hasMessage(UserErrorCode.INVALID_LOGIN.getMessage());
    verify(jwtTokenProvider, never()).createAccessToken(any(), any());
    verify(jwtTokenProvider, never()).createRefreshToken(any());

  }



}