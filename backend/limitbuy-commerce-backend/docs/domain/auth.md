# 인증 도메인

## 목표

- OAuth2 로그인
- 자체 Access Token과 Refresh Token
- Refresh Token Rotation
- Redis Blacklist
- USER와 ADMIN 권한 분리

## 개발자 직접 구현

인증의 핵심 흐름과 토큰 정책은 개발자가 직접 설계하고 구현한다.

## 현재 구현 상태

- 자체 로그인이 Access Token과 Refresh Token을 발급하고, 두 토큰을 HttpOnly 쿠키로 응답하는 흐름은 구현됐다.
- Refresh Token 쿠키의 path는 `/api/users/reissue`로 설정됐지만, 재발급 API와 Refresh Token Rotation은 아직 구현되지 않았다.
- 요청에서 JWT를 추출·파싱·검증하는 인증 필터, `SecurityContext`에 인증 정보를 설정하는 처리, 로그아웃·Redis Blacklist는 구현되지 않았다.
- Spring Security는 회원가입·로그인·Health만 `permitAll`로 설정하고 나머지 요청에 인증을 요구한다. 따라서 현재 Product GET도 인증 제외 경로가 아니며, 관리자 Product API의 ADMIN 권한 검증도 없다.
- OAuth2 Client 의존성은 추가됐지만 `oauth2Login`, Client Registration·Provider 설정, OAuth 회원 매핑 흐름은 구현되지 않았다.
