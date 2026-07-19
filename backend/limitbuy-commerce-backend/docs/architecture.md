# 아키텍처

## 기본 구조

이 프로젝트는 Modular Monolith를 사용한다.

주요 모듈:

- user
- product
- inventory
- cart
- order
- payment
- coupon
- admin
- notification
- event
- outbox

현재는 별도 `auth` 모듈을 생성하지 않는다.
인증 책임은 다음과 같이 구분한다.

- `user`: 회원가입, 로그인, OAuth 회원 매핑
- `global.security`: JWT, Security Filter, SecurityConfig, 쿠키 보안

## 계층 책임

### Controller

- HTTP 요청과 응답 처리
- Request DTO 검증
- 인증 사용자 정보 전달
- 비즈니스 유스케이스를 위한 Service 호출
- 쿠키 생성과 HTTP 응답 처리를 위한 컴포넌트 사용
- 공통 응답 반환

Controller는 Repository를 직접 호출하지 않는다.
다만 쿠키 생성이나 HTTP 응답 처리처럼 웹 계층의 책임을 지원하는 컴포넌트는 사용할 수 있다.

### Application Service

- 유스케이스 흐름 조율
- 트랜잭션 경계
- Repository와 외부 Client 호출
- 여러 도메인 객체의 협력 조율

### Domain

- 상태와 상태 변경 규칙
- 도메인 불변식
- 상태 전이 가능 여부
- 단일 도메인 내부의 비즈니스 판단

### Repository

- 해당 모듈 Entity의 영속성
- 조회 쿼리

Repository는 자신이 속한 모듈 내부에서만 사용한다.

## 모듈 간 통신

모듈 간 협력에는 상대 모듈이 외부 공개용으로 지정한 Application Service 또는 Facade만 사용한다.
공개되지 않은 내부 Service와 다른 모듈의 Repository에는 직접 접근하지 않는다.
모듈 경계를 넘어 JPA Entity를 전달하지 않으며, 입력과 출력에는 식별자, 값 객체 또는 전용 DTO를 사용한다.
순환 의존이 발생할 가능성이 있으면 구현을 중단하고 먼저 보고한다.

후처리는 도메인 이벤트와 Kafka를 사용한다.

결제, 재고, 주문의 핵심 트랜잭션은 Kafka에 의존하지 않는다.

재고, 결제, Kafka, Outbox의 상세 정책은 해당 기능을 구현하기 전에 ADR로 결정한다.
