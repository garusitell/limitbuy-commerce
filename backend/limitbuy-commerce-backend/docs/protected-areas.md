# 개발자 직접 구현 영역

이 문서에 지정된 보호 영역은 Codex가 읽고 분석하거나 테스트 계획과 개선 방향을 제안할 수 있다.
그러나 개발자의 명시적인 승인 없이는 기존 코드를 수정하거나 핵심 로직을 구현하지 않는다.

## 재고

개발자가 직접 결정하고 구현한다.

재고의 상세 정책은 구현 전에 ADR로 결정한다.

- 재고 차감 시점
- 재고 예약 여부
- 비관적 락 또는 낙관적 락 선택
- 트랜잭션 범위
- 결제 실패 시 재고 복구
- 동시성 테스트

재고 핵심 정책 구현에 대한 승인이 없는 경우, 개발자가 별도로 요청하면 다음 골격만 지원할 수 있다.

- Inventory Entity 골격
- DTO
- Repository 인터페이스 골격
- 테스트 Fixture
- TODO와 인터페이스

## 결제

개발자가 직접 구현한다.

결제의 상세 정책은 구현 전에 ADR로 결정한다.

- PG 승인 및 조회
- 서버 측 주문 금액 계산
- 결제 금액 비교
- 중복 Confirm 방지
- 결제 및 주문 상태 전이
- 실패·취소·환불 정책
- 결제 후 재고 처리

## 인증

개발자가 직접 구현한다.

- 기존 회원가입과 로그인
- OAuth2 로그인 성공 처리
- OAuth 회원과 내부 회원 매핑
- Access Token 발급
- JWT 검증과 Security Filter
- SecurityConfig
- 쿠키 보안
- Refresh Token Rotation
- Redis Blacklist
- 로그아웃과 재발급 정책

현재 인증 책임은 다음과 같이 구분한다.

- `user`: 회원가입, 로그인, OAuth 회원 매핑
- `global.security`: JWT, Security Filter, SecurityConfig, 쿠키 보안

현재 별도 `auth` 모듈은 생성하지 않는다.

기존 인증 코드는 개발자가 작성한 보호 코드다.
Codex는 해당 코드를 읽고 분석하거나 테스트 계획과 개선 방향을 제안할 수 있지만,
개발자의 명시적인 승인 없이 다음 작업을 하지 않는다.

- 기존 코드 수정
- 리팩터링
- 파일 또는 패키지 이동
- 인증 정책 변경
- 신규 인증 흐름 추가

## Kafka와 Outbox

개발자가 직접 구현한다.

Kafka와 Outbox의 상세 정책은 구현 전에 ADR로 결정한다.

- 이벤트 정의
- Outbox 저장 시점
- Outbox Publisher
- Kafka Producer
- Consumer 멱등성
- ProcessedEvent
- 재시도와 실패 정책
