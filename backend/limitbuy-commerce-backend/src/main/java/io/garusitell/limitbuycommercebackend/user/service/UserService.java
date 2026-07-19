package io.garusitell.limitbuycommercebackend.user.service;

import io.garusitell.limitbuycommercebackend.global.exception.BusinessException;
import io.garusitell.limitbuycommercebackend.global.security.jwt.JwtTokenProvider;
import io.garusitell.limitbuycommercebackend.user.domain.User;
import io.garusitell.limitbuycommercebackend.user.domain.UserRole;
import io.garusitell.limitbuycommercebackend.user.dto.request.UserLoginRequest;
import io.garusitell.limitbuycommercebackend.user.dto.request.UserSignUpRequest;
import io.garusitell.limitbuycommercebackend.user.dto.response.UserLoginResponse;
import io.garusitell.limitbuycommercebackend.user.dto.response.UserLoginResult;
import io.garusitell.limitbuycommercebackend.user.dto.response.UserSignUpResponse;
import io.garusitell.limitbuycommercebackend.user.exception.UserErrorCode;
import io.garusitell.limitbuycommercebackend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtTokenProvider jwtTokenProvider;

  @Transactional
  public UserSignUpResponse signUp(UserSignUpRequest request){
    if(userRepository.existsByEmail(request.email())){
      throw new BusinessException(UserErrorCode.DUPLICATE_EMAIL);
    }

    String encodePassword = passwordEncoder.encode(request.password());

    User user = User.builder()
        .email(request.email())
        .password(encodePassword)
        .name(request.name())
        .role(UserRole.USER)
        .build();

    User savedUser = userRepository.save(user);

    return new UserSignUpResponse(savedUser.getName());
  }

  @Transactional(readOnly = true)
  public UserLoginResult login(UserLoginRequest request){
    User user = userRepository.findByEmail(request.email())
        .orElseThrow(() -> new BusinessException(UserErrorCode.INVALID_LOGIN));

    if(!passwordEncoder.matches(request.password(), user.getPassword())){
      throw new BusinessException(UserErrorCode.INVALID_LOGIN);
    }

    String accessToken = jwtTokenProvider.createAccessToken(user.getEmail(),user.getRole());
    String refreshToken = jwtTokenProvider.createRefreshToken(user.getEmail());

    return new UserLoginResult(user.getName(),accessToken,refreshToken);


  }

}
