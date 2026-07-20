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
- 인증 필터는 `accessToken` HttpOnly 쿠키만 사용한다. Authorization Bearer 방식은 지원하지 않는다.
- Access Token은 서명과 만료를 검증하고, `exp`가 존재하며 `type=access`, 비어 있지 않은 subject, `USER` 또는 `ADMIN` role을 가진 경우에만 인증 정보로 사용한다.
- 검증된 role은 `ROLE_USER` 또는 `ROLE_ADMIN` 권한으로 변환해 `SecurityContext`에 설정하며, 세션을 생성하지 않는 stateless 방식으로 동작한다.
- `POST /api/users/signup`, `POST /api/users/login`, `GET /api/health`, `GET /api/health/error`는 인증 필터 적용에서 제외한다. 따라서 만료되거나 잘못된 Access Token 쿠키가 남아 있어도 회원가입·재로그인·Health 요청을 차단하지 않는다.
- 인증이 필요한 요청의 인증 실패는 `UNAUTHORIZED` 401, 인증됐지만 권한이 부족한 요청은 `FORBIDDEN` 403으로 처리하며, 모두 공통 `ApiResponse` JSON 형식을 사용한다.
- Refresh Token 쿠키의 path는 `/api/users/reissue`로 설정됐지만, 재발급 API와 Refresh Token Rotation은 아직 구현되지 않았다.
- Refresh Token 재발급, 로그아웃과 Redis Blacklist는 구현되지 않았다.
- OAuth2 Client 의존성은 추가됐지만 `oauth2Login`, Client Registration·Provider 설정, OAuth 회원 매핑 흐름은 구현되지 않았다.

## 후속 보안 정책

- 쿠키 기반 인증에서 현재 비활성화된 CSRF의 방어 방식을 결정해야 한다.
- 운영 환경의 쿠키 `Secure` 설정과 환경별 SameSite 정책을 결정해야 한다. 현재 쿠키의 `Secure` 설정은 `false`다.
- 별도 Origin 프론트엔드를 위한 CORS·OPTIONS 정책은 아직 확정하지 않았다.
