이커머스 백엔드 포트폴리오 계획서 v2

문서 성격과 구현 규칙 우선순위

이 문서의 모듈명, 패키지 구조와 처리 흐름은 프로젝트 초기 계획을 위한 예시다.
실제 구현 규칙이 충돌할 경우 다음 순서로 우선 적용한다.

1. `AGENTS.md`
2. `docs/architecture.md`
3. 승인된 ADR
4. 각 도메인 문서
5. `project-plan.md`

1. 프로젝트 한 줄 정의

OAuth2 인증, 결제 검증, Redis 캐싱, Kafka 이벤트 처리, 재고 동시성, 관리자 기능, 성능 모니터링을 포함한 한정 수량 이커머스 백엔드 프로젝트

프로젝트 방향은 단순 쇼핑몰이 아니라 이커머스 회사에서 실제로 중요하게 보는 백엔드 문제를 해결하는 쪽으로 갑니다.

⸻

2. 프로젝트 목표

핵심 목표

1. Java/Spring Boot 백엔드 역량 회복 및 강화
2. 이커머스 도메인 이해도 증명
3. 인증/인가, 결제, 주문, 재고, 쿠폰, 관리자 기능 구현
4. Redis, Kafka, Flyway, Nginx, Docker 기반 운영 환경 구성
5. k6 + Prometheus + Grafana로 성능 테스트와 모니터링 결과 확보
6. README, 트러블슈팅, 성능 리포트까지 포트폴리오화

최종적으로 면접에서 이렇게 말할 수 있어야 합니다.

이커머스 서비스에서 발생할 수 있는 결제 위변조, 재고 초과 판매, 쿠폰 중복 발급, 인증 보안, 조회 성능 문제를 Spring Boot 기반으로 설계하고 검증했습니다.

⸻

3. 프로젝트 컨셉

서비스명 예시

LimitBuy Commerce
FlashCart
Dealight Commerce
OneDeal

서비스 시나리오

사용자는 한정 수량 상품을 조회하고, 장바구니에 담은 뒤 주문과 결제를 진행한다.
관리자는 상품, 재고, 주문, 결제, 쿠폰, 회원을 관리한다.
특정 이벤트 상품은 정해진 재고만 판매되며, 동시에 여러 사용자가 구매해도 재고 초과 판매가 발생하지 않는다.
선착순 쿠폰은 Redis를 활용해 중복 발급과 초과 발급을 방지한다.
주문/결제 완료 이후 알림, 통계, 랭킹 갱신은 Kafka 이벤트 기반으로 비동기 처리한다.
운영 환경은 미니컴퓨터 서버에 Nginx Reverse Proxy와 Docker Compose 기반으로 배포한다.

⸻

4. 전체 기술 스택

Backend

Java 21
Spring Boot 3.x
Spring Security
Spring Data JPA
QueryDSL
MySQL
Redis
Kafka
JWT
OAuth2 Client
Flyway
Spring Actuator
Micrometer

Payment

TossPayments 또는 PortOne Sandbox

처음에는 TossPayments를 추천합니다.
문서가 비교적 친절하고, 포트폴리오에서 결제 검증 흐름을 보여주기 좋습니다.

Infra

미니컴퓨터 서버
Docker Compose
Nginx Reverse Proxy
MySQL
Redis
Kafka
Prometheus
Grafana

Performance Test

k6
Prometheus
Grafana
Spring Actuator
Micrometer

Frontend

프론트는 AI에게 맡기는 기준으로 갑니다.

React 또는 Next.js
TypeScript
Tailwind CSS
Axios
TanStack Query

프론트는 포트폴리오 핵심이 아니므로, 목표는 예쁜 UI보다 백엔드 기능 검증 가능한 화면입니다.

⸻

5. 최종 아키텍처

[User Browser]
      ↓ HTTPS
[Nginx Reverse Proxy]
      ↓
[Spring Boot Backend]
 ├── User Module
 ├── Product Module
 ├── Inventory Module
 ├── Cart Module
 ├── Order Module
 ├── Payment Module
 ├── Coupon Module
 ├── Admin Module
 ├── Notification Module
 └── Global Module
      ↓
[MySQL]
[Redis]
[Kafka]
      ↓
[Prometheus]
      ↓
[Grafana]

위 모듈명과 구조는 초기 아키텍처 예시다.
현재는 별도 auth 모듈을 만들지 않으며 인증 책임을 다음과 같이 구분한다.

- user: 회원가입, 로그인, OAuth 회원 매핑
- global.security: JWT, Security Filter, SecurityConfig, 쿠키 보안

⸻

6. 개발 방식

구조는 MSA가 아니라 Modular Monolith

처음부터 MSA로 가지 않습니다.

이번 프로젝트에서는 다음 방식이 더 좋습니다.

Modular Monolith
+ Redis
+ Kafka
+ Outbox Pattern
+ Docker Compose
+ Nginx Proxy

이유는 명확합니다.

혼자 개발하는 프로젝트에서 풀 MSA는 복잡도가 너무 큼
분산 트랜잭션, 서비스 간 인증, 장애 전파까지 감당해야 함
대신 모듈 경계를 명확히 나누면 실무적인 설계 의도를 보여줄 수 있음
Kafka로 이벤트 기반 구조는 경험할 수 있음

면접 답변용으로는 이렇게 가져가면 좋습니다.

초기 서비스 규모에서는 MSA보다 Modular Monolith가 적합하다고 판단했습니다.
도메인 경계를 user, product, order, payment, coupon 등으로 명확히 나누고,
인증 인프라는 global.security에 배치하며,
이후 트래픽 증가 시 notification, payment, coupon 모듈을 독립 서비스로 분리할 수 있도록 설계했습니다.

⸻

7. 백엔드 패키지 구조

아래 구조는 초기 예시를 현재 규칙에 맞춰 정리한 것이다.
`com.example.commerce`는 실제 패키지 규칙이 아니며, 실제 루트 패키지는 `io.garusitell.limitbuycommercebackend`다.

io.garusitell.limitbuycommercebackend
 ├── global
 │    ├── config
 │    ├── exception
 │    ├── response
 │    ├── security
 │    ├── util
 │    └── metrics
 │
 ├── user
 ├── product
 ├── inventory
 ├── cart
 ├── order
 ├── payment
 ├── coupon
 ├── admin
 ├── notification
 ├── event
 └── outbox

⸻

8. 주요 기능 범위

사용자 기능

영역	기능
회원	회원가입, 로그인, 로그아웃
OAuth2	Google/Kakao/Naver 중 1~2개 연동
인증	Access Token, Refresh Token
상품	상품 목록, 상품 상세, 카테고리 조회
장바구니	상품 담기, 수량 변경, 삭제
주문	주문 생성, 주문 상세, 내 주문 목록
결제	결제 요청, 결제 승인 검증, 결제 실패 처리
쿠폰	선착순 쿠폰 발급, 쿠폰 사용
리뷰	구매자 리뷰 작성
마이페이지	주문 내역, 보유 쿠폰, 내 정보

⸻

관리자 기능

영역	기능
상품 관리	상품 등록, 수정, 삭제
재고 관리	재고 등록, 재고 변경
주문 관리	주문 목록, 주문 상세, 주문 상태 변경
결제 관리	결제 내역 조회, 환불 처리
쿠폰 관리	쿠폰 생성, 발급 현황 조회
회원 관리	회원 목록 조회
통계	일별 매출, 인기 상품
로그	관리자 작업 Audit Log

⸻

9. 핵심 도메인

주요 Entity

User
Role
RefreshToken
Product
ProductImage
Category
Inventory
Cart
CartItem
Order
OrderItem
Payment
Coupon
UserCoupon
Review
AdminAuditLog
OutboxEvent
ProcessedEvent

주문 상태

public enum OrderStatus {
    CREATED,
    PAYMENT_PENDING,
    PAYMENT_COMPLETED,
    ORDER_CONFIRMED,
    CANCELLED,
    REFUNDED
}

결제 상태

public enum PaymentStatus {
    READY,
    APPROVED,
    FAILED,
    CANCELLED,
    REFUNDED
}

쿠폰 상태

public enum CouponStatus {
    ACTIVE,
    EXPIRED,
    SOLD_OUT
}

⸻

10. 인증/보안 계획

인증 구조

일반 로그인
OAuth2 로그인
JWT Access Token
Refresh Token
HttpOnly Cookie
Redis Blacklist
Role 기반 접근 제어

인증 흐름

로그인 요청
↓
사용자 검증
↓
Access Token 발급
↓
Refresh Token 발급
↓
Refresh Token은 HttpOnly Cookie 저장
↓
Access Token 만료 시 재발급
↓
Refresh Token Rotation
↓
기존 Refresh Token은 Redis Blacklist 처리

보안 기능

OAuth2 로그인
JWT 인증
Refresh Token Rotation
Redis 기반 Token Blacklist
USER / ADMIN 권한 분리
관리자 API 접근 제한
CORS 설정
Cookie SameSite 설정
로그인 Rate Limit
결제 Confirm 중복 요청 방지
본인 주문만 조회 가능
관리자 작업 Audit Log

⸻

11. 결제 기능 계획

결제 흐름

아래 결제 승인 → 재고 차감 → OutboxEvent 저장 순서는 초기 후보안이며 확정된 구현 순서가 아니다.
최종 흐름과 트랜잭션 경계는 승인된 재고·결제 ADR을 따른다.

1. 사용자가 장바구니에서 주문 생성
2. 서버가 상품 가격, 쿠폰, 재고 기준으로 최종 금액 계산
3. 주문 상태 PAYMENT_PENDING 저장
4. 프론트에서 PG 결제창 호출
5. 결제 성공 후 백엔드 confirm API 호출
6. 백엔드가 PG사에 결제 승인/조회 요청
7. 주문 금액과 실제 결제 금액 비교
8. 일치하면 결제 승인 처리
9. 재고 차감
10. 주문 상태 PAYMENT_COMPLETED 변경
11. OutboxEvent 저장
12. Kafka로 결제 완료 이벤트 발행

중요한 구현 포인트

클라이언트가 보낸 결제 성공 결과를 신뢰하지 않음
서버에서 PG사 결제 정보를 재검증
주문 금액과 결제 금액 비교
중복 confirm 요청 방지
결제 실패 시 주문 상태 처리
결제 완료 후 이벤트 발행

⸻

12. Redis 적용 계획

Redis는 단순 캐시가 아니라 성능, 보안, 동시성에 사용합니다.

기능	Redis 사용 목적
상품 상세 캐시	조회 성능 개선
Refresh Token Blacklist	로그아웃/토큰 재사용 방지
로그인 Rate Limit	무차별 대입 방지
선착순 쿠폰 발급	중복 발급/초과 발급 방지
인기 상품 랭킹	Sorted Set 활용
결제 중복 요청 방지	TTL 기반 Lock

우선순위

1. Refresh Token Blacklist
2. 상품 상세 캐시
3. 선착순 쿠폰 발급
4. 로그인 Rate Limit
5. 인기 상품 랭킹

선착순 쿠폰 시나리오

쿠폰 수량: 100개
요청 사용자: 1000명
결과:
- 정확히 100명만 발급
- 동일 사용자 중복 발급 불가
- 쿠폰 재고 음수 불가

⸻

13. Kafka 적용 계획

Kafka는 핵심 결제 처리 자체가 아니라 후처리 이벤트에 사용합니다.

Kafka 이벤트

PaymentApprovedEvent
OrderCompletedEvent
CouponIssuedEvent
ProductUpdatedEvent
ReviewCreatedEvent

Kafka Consumer

NotificationConsumer
StatisticsConsumer
RankingConsumer
AdminLogConsumer

이벤트 처리 흐름

아래 흐름도 초기 후보안이며, 결제·재고·Outbox의 실제 처리 순서는 승인된 ADR을 따른다.

결제 승인
↓
주문 상태 변경
↓
재고 차감
↓
OutboxEvent 저장
↓
Kafka 발행
↓
알림 처리
↓
통계 처리
↓
랭킹 갱신

Outbox Pattern 적용

1. 주문/결제 트랜잭션 안에서 OutboxEvent 저장
2. 트랜잭션 커밋
3. Outbox Publisher가 미발행 이벤트 조회
4. Kafka로 이벤트 발행
5. 발행 성공 시 published 처리
6. Consumer는 ProcessedEvent 기준으로 중복 처리 방지

이걸 넣으면 Kafka를 단순히 붙인 게 아니라, DB와 메시지 발행의 정합성 문제를 고민했다는 걸 보여줄 수 있습니다.

⸻

14. Flyway 적용 계획

Flyway 사용 이유

DB 스키마 변경 이력을 SQL로 관리
ddl-auto update 의존 제거
운영 환경에서 안전한 DB 변경 가능
Entity와 DB 스키마 불일치 감지

JPA 설정 방향

개발/운영 모두 최종적으로는 이렇게 가는 게 좋습니다.

spring:
  jpa:
    hibernate:
      ddl-auto: validate
  flyway:
    enabled: true

마이그레이션 파일 구조

src/main/resources/db/migration
 ├── V1__init_schema.sql
 ├── V2__create_user_table.sql
 ├── V3__create_product_table.sql
 ├── V4__create_order_table.sql
 ├── V5__create_payment_table.sql
 ├── V6__create_coupon_table.sql
 ├── V7__create_outbox_event_table.sql
 ├── V8__add_indexes.sql
 └── V9__insert_initial_admin.sql

Flyway 규칙

이미 적용된 V 파일은 수정하지 않음
변경 사항은 새로운 V 파일로 추가
개발 중에도 migration SQL을 남기는 습관 유지
ddl-auto update 사용 금지

⸻

15. Nginx Reverse Proxy 계획

Nginx 역할

외부 요청 수신
Spring Boot API로 proxy_pass
HTTPS 처리
80 → 443 redirect
프록시 헤더 전달
관리자/모니터링 접근 제어

운영 구성 예시

https://api.example.com
  → Spring Boot API
https://grafana.example.com
  → Grafana
https://example.com
  → Frontend

도메인이 없으면 미니컴퓨터 IP 기반으로 먼저 구성해도 됩니다.

http://mini-server-ip
http://mini-server-ip:8080
http://mini-server-ip:3000
http://mini-server-ip:3001

Nginx에서 신경 쓸 부분

X-Forwarded-For
X-Forwarded-Proto
X-Real-IP
CORS
Cookie Secure
HTTPS 적용 시 SameSite
/actuator 외부 접근 제한
Grafana 외부 공개 여부 제한

⸻

16. Docker Compose 구성

최종 서비스 목록

spring-app
mysql
redis
kafka
prometheus
grafana
nginx

개발 단계별 추가 순서

1단계: spring-app + mysql
2단계: redis 추가
3단계: nginx 추가
4단계: prometheus + grafana 추가
5단계: kafka 추가
6단계: k6 테스트 추가

Kafka는 상대적으로 무겁기 때문에 초반부터 무리해서 붙이지 않는 게 좋습니다.

⸻

17. 성능 테스트 계획

성능 테스트는 k6 + Prometheus + Grafana로 진행합니다.

테스트 목표

Redis 캐시 적용 전/후 비교
N+1 제거 전/후 비교
재고 동시성 정합성 검증
쿠폰 선착순 발급 정합성 검증
결제 confirm 중복 요청 검증
Kafka 이벤트 처리 안정성 확인

⸻

시나리오 1. 상품 목록 조회

API:
GET /api/products
목적:
상품 목록 조회 성능 확인
페이징/정렬/카테고리 조건 성능 확인
목표:
p95 < 300ms
실패율 < 1%

⸻

시나리오 2. 상품 상세 Redis 캐시 전/후 비교

API:
GET /api/products/{productId}
비교:
Redis 캐시 미적용
Redis 캐시 적용
상품 수정 후 캐시 무효화
측정:
평균 응답 시간
p95
p99
DB Query 수
HikariCP Active Connection
Redis Hit/Miss

⸻

시나리오 3. 선착순 쿠폰 발급

API:
POST /api/coupons/{couponId}/issue
조건:
쿠폰 100개
사용자 1000명 동시 요청
성공 기준:
성공 발급 수 == 100
중복 발급 0건
쿠폰 재고 음수 없음

⸻

시나리오 4. 한정 수량 상품 주문

API:
POST /api/orders
조건:
상품 재고 10개
사용자 100명 동시 주문
성공 기준:
주문 성공 수 == 10
재고 최종 수량 == 0
초과 판매 없음

⸻

시나리오 5. 결제 Confirm 중복 요청

API:
POST /api/payments/confirm
조건:
같은 orderId/paymentKey로 여러 번 요청
성공 기준:
결제 처리는 1회만 성공
주문 상태 변경도 1회만 발생
Payment row 중복 생성 없음

⸻

시나리오 6. 관리자 대시보드 조회

API:
GET /api/admin/dashboard
GET /api/admin/orders
GET /api/admin/sales
목적:
관리자 통계 API 성능 확인
N+1 여부 확인
집계 쿼리 최적화 확인

⸻

18. Prometheus/Grafana 모니터링 계획

Spring Boot Actuator 노출

management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus
  endpoint:
    health:
      show-details: always

주요 수집 지표

http_server_requests_seconds
jvm_memory_used_bytes
jvm_threads_live_threads
process_cpu_usage
system_cpu_usage
hikaricp_connections_active
hikaricp_connections_idle
hikaricp_connections_pending
hikaricp_connections_max

커스텀 비즈니스 메트릭

order_create_success_total
order_create_fail_total
payment_confirm_success_total
payment_confirm_fail_total
coupon_issue_success_total
coupon_issue_fail_total
kafka_event_publish_success_total
kafka_event_publish_fail_total
outbox_event_pending_count

Grafana 대시보드 구성

1. API 응답 시간
2. API 에러율
3. JVM 메모리
4. CPU 사용량
5. HikariCP 커넥션
6. 주문 성공/실패 수
7. 결제 성공/실패 수
8. 쿠폰 발급 성공/실패 수
9. Kafka 이벤트 발행 상태
10. Outbox 미발행 이벤트 수

⸻

19. 12주 개발 일정

1주차: 기획/설계/환경 구성

목표:
- 프로젝트 주제 확정
- ERD 초안 작성
- API 목록 작성
- Spring Boot 프로젝트 생성
- Docker Compose로 MySQL 구성
- Flyway 초기 설정
- 공통 응답/예외 처리 구성
산출물:
- README 초안
- ERD v1
- API 목록 v1
- Flyway V1 초기 스키마

⸻

2주차: 회원/인증/JWT

목표:
- 회원가입
- 로그인
- JWT 발급
- Refresh Token
- USER/ADMIN 권한 분리
산출물:
- Auth API
- JWT Filter
- SecurityConfig
- RefreshToken Entity
- 인증 흐름 문서

⸻

3주차: OAuth2 + Redis Blacklist

목표:
- OAuth2 로그인
- 자체 JWT 발급
- Refresh Token Rotation
- Redis Blacklist
- 로그아웃 처리
산출물:
- OAuth2SuccessHandler
- OAuth2UserInfo
- Redis Token Blacklist
- 토큰 재발급 API

⸻

4주차: 상품/카테고리/관리자 상품

목표:
- 상품 목록
- 상품 상세
- 카테고리
- 관리자 상품 등록/수정/삭제
- 재고 등록
산출물:
- Product API
- Admin Product API
- Inventory Entity
- 상품 관련 Flyway SQL

⸻

5주차: 장바구니/주문

목표:
- 장바구니 담기
- 수량 변경
- 주문 생성
- 주문 상세
- 내 주문 목록
- 관리자 주문 조회
산출물:
- Cart API
- Order API
- OrderStatus
- 본인 주문 접근 제어

⸻

6주차: 결제 연동

목표:
- TossPayments 또는 PortOne Sandbox 연동
- 결제 요청
- 결제 승인 검증
- 결제 실패 처리
- 주문 상태 변경
산출물:
- Payment API
- Payment Entity
- 결제 검증 로직
- 결제 흐름 문서

⸻

7주차: Redis 캐시/쿠폰/Rate Limit

목표:
- 상품 상세 캐시
- 상품 수정 시 캐시 무효화
- 선착순 쿠폰 발급
- 로그인 Rate Limit
산출물:
- Redis Cache Aside
- Coupon API
- RateLimit Filter 또는 Interceptor
- 쿠폰 중복 발급 방지 테스트

⸻

8주차: 재고/쿠폰 동시성

목표:
- 재고 초과 판매 방지
- 동시 주문 테스트
- 쿠폰 동시 발급 테스트
산출물:
- ADR에서 결정한 Inventory 동시성 전략 적용
- 동시성 테스트 코드
- 재고 10개/요청 100명 결과
- 쿠폰 100개/요청 1000명 결과

여기까지가 1차 포트폴리오 제출 가능 버전입니다.

⸻

9주차: Kafka + Outbox

목표:
- Kafka Producer
- Kafka Consumer
- OutboxEvent
- Consumer 멱등성 처리
산출물:
- PaymentApprovedEvent
- OrderCompletedEvent
- CouponIssuedEvent
- Outbox Publisher
- ProcessedEvent

⸻

10주차: k6 성능 테스트

목표:
- k6 스크립트 작성
- 상품 조회 부하 테스트
- 쿠폰 발급 테스트
- 재고 동시성 테스트
- 결제 중복 요청 테스트
산출물:
- k6 scripts
- threshold 기준
- 성능 테스트 결과 초안

⸻

11주차: Prometheus/Grafana/Nginx 배포

목표:
- 미니컴퓨터 서버 배포
- Nginx Reverse Proxy 구성
- Prometheus 설정
- Grafana Dashboard 구성
- Actuator/Prometheus 연동
산출물:
- docker-compose.yml
- nginx.conf
- prometheus.yml
- Grafana Dashboard
- 배포 문서

⸻

12주차: 리팩토링/문서화/면접 대비

목표:
- 코드 리팩토링
- 테스트 보강
- README 고도화
- 성능 리포트 작성
- 트러블슈팅 문서 작성
- 면접 질문 대비
산출물:
- 최종 README
- ERD 이미지
- 아키텍처 다이어그램
- 성능 테스트 그래프
- 트러블슈팅 문서
- 시연 영상 또는 GIF

⸻

20. 최종 산출물

코드 산출물

Spring Boot Backend
Docker Compose 환경
Flyway Migration SQL
k6 성능 테스트 스크립트
Prometheus 설정
Grafana Dashboard
Nginx 설정
간단한 Frontend

문서 산출물

README.md
docs/auth-flow.md
docs/payment-flow.md
docs/order-flow.md
docs/redis-cache.md
docs/coupon-concurrency.md
docs/inventory-concurrency.md
docs/kafka-outbox.md
docs/performance-test.md
docs/deployment.md
docs/troubleshooting.md

⸻

21. README 최종 구성

# 프로젝트 소개
## 1. 개발 배경
## 2. 기술 스택
## 3. 아키텍처
## 4. ERD
## 5. 주요 기능
## 6. 인증/인가 설계
## 7. 주문/결제 흐름
## 8. Redis 적용 이유
## 9. Kafka + Outbox 적용 이유
## 10. Flyway 기반 DB 마이그레이션
## 11. Nginx Reverse Proxy 배포 구조
## 12. 재고 동시성 해결
## 13. 선착순 쿠폰 발급
## 14. k6 성능 테스트
## 15. Prometheus/Grafana 모니터링
## 16. 트러블슈팅
## 17. 실행 방법

⸻

22. 포트폴리오에서 강조할 핵심 문장

OAuth2 로그인 이후 자체 JWT를 발급하고, Refresh Token Rotation과 Redis Blacklist를 적용하여 토큰 재사용 위험을 줄였습니다.
결제 성공 결과를 클라이언트에서 신뢰하지 않고, 서버에서 PG사 결제 정보를 재검증한 뒤 주문 금액과 결제 금액이 일치할 때만 주문 상태를 변경했습니다.
한정 수량 상품 주문 시 동시성 문제로 인한 재고 초과 판매를 방지하기 위해 ADR에서 결정한 Inventory 동시성 전략을 적용하고, k6 테스트로 정합성을 검증했습니다.
Redis를 활용해 상품 상세 캐시, 선착순 쿠폰 발급, Rate Limit, Refresh Token Blacklist를 구현했습니다.
주문/결제 완료 후 알림, 통계, 랭킹 갱신은 Kafka 이벤트로 비동기 처리하고, DB와 Kafka 발행 정합성을 위해 Transactional Outbox Pattern을 적용했습니다.
Flyway를 사용해 DB 스키마 변경 이력을 관리하고, 운영 환경에서는 ddl-auto를 validate로 설정하여 Entity와 DB 스키마 불일치를 감지하도록 구성했습니다.
미니컴퓨터 서버에 Docker Compose 기반으로 배포하고, Nginx Reverse Proxy를 통해 외부 요청을 Spring Boot API 서버로 전달했습니다.
k6, Prometheus, Grafana를 활용하여 API 응답 시간, DB 커넥션, JVM 상태, 주문/결제/쿠폰 비즈니스 지표를 시각화했습니다.

⸻

23. 현실적인 성공 기준

이 프로젝트는 아래 조건을 만족하면 성공입니다.

상품 조회 → 장바구니 → 주문 생성 → 결제 승인 → 주문 완료 흐름이 정상 동작한다.
OAuth2 로그인과 자체 JWT 인증이 동작한다.
Refresh Token이 Redis Blacklist로 관리된다.
관리자는 상품, 재고, 주문, 결제, 쿠폰을 관리할 수 있다.
Flyway로 DB 스키마 변경 이력이 관리된다.
Nginx Reverse Proxy를 통해 미니컴퓨터 서버에서 API가 동작한다.
Redis 캐시 적용 전후 성능 차이를 측정했다.
쿠폰 100개에 1000명 동시 요청 시 정확히 100명만 발급된다.
재고 10개 상품에 100명 동시 주문 시 정확히 10건만 성공한다.
결제 Confirm 중복 요청에도 결제 처리는 한 번만 수행된다.
주문 완료 이벤트가 Kafka로 발행되고 Consumer가 중복 이벤트를 안전하게 처리한다.
Prometheus/Grafana에서 API, JVM, HikariCP, 비즈니스 지표를 볼 수 있다.
README에 설계 이유, 문제 상황, 해결 방식, 테스트 결과가 정리되어 있다.

⸻

24. 최종 추천 일정

1~2주차: 감 회복 + 프로젝트 세팅 + 인증
3~4주차: OAuth2 + 상품/관리자
5~6주차: 주문/결제
7~8주차: Redis + 동시성
9~10주차: Kafka + k6 성능 테스트
11~12주차: Nginx 배포 + Grafana + 문서화

최종 목표는 이렇게 잡으면 됩니다.

8주차: 제출 가능한 1차 버전 완성
10주차: Kafka와 성능 테스트 추가
12주차: 배포, 모니터링, 문서화까지 완료

⸻

# 25. AI Agent 확장 계획

## 프로젝트 방향

이 프로젝트의 핵심은 Spring Boot 기반의 이커머스 백엔드입니다.

주문, 결제, 재고, 쿠폰, 인증과 같은 핵심 비즈니스는
Spring Boot에서 직접 구현합니다.

AI는 핵심 비즈니스 로직을 대신하지 않습니다.

AI는 운영을 지원하는 역할을 담당합니다.

---

## 향후 AI Agent

FastAPI 기반 AI Agent를 추가합니다.

예시

- 운영 리포트 Agent
- 발주 추천 Agent
- 관리자 AI Agent
- 상품 추천 Agent
- 고객 상담 Agent

AI는 직접 DB를 수정하지 않습니다.

AI는 Spring Boot API를 Tool로 사용하여
필요한 정보를 조회하고
추천 또는 초안을 생성합니다.

실제 상태 변경은
Spring Boot가 검증한 뒤 수행합니다.

---

## AI와 Spring Boot 역할

Spring Boot

- 주문
- 결제
- 재고
- 쿠폰
- 인증
- 권한
- 트랜잭션

FastAPI Agent

- Tool Calling
- LLM
- RAG
- 운영 분석
- 추천
- Context 생성

Harness

- 권한
- 승인
- 검증
- 출력 형식
- 테스트
- 로그
- 평가

---

## 장기 목표

Spring Boot 기반의 이커머스 시스템을

AI Agent Platform으로 확장한다.



최종 결론

이번 프로젝트 방향은 이렇게 확정하면 좋습니다.

Java/Spring Boot 기반 이커머스 백엔드
+ OAuth2/JWT 인증
+ 결제 검증
+ Redis 캐시/쿠폰/보안
+ Kafka 이벤트 처리
+ Flyway DB 마이그레이션
+ Nginx Reverse Proxy
+ 미니컴퓨터 배포
+ k6/Prometheus/Grafana 성능 테스트

이 정도면 단순 CRUD 포트폴리오가 아니라, 이커머스 백엔드 실무 문제를 직접 설계하고 검증한 프로젝트로 가져갈 수 있습니다.
