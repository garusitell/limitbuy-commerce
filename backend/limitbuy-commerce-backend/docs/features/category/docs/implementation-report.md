# Category API 구현 보고서

**구현 완료 · 검증 통과 · 코드 리뷰 완료**

확정한 [기획](../plan.md)에 맞춰 공개 카테고리 목록과 관리자 등록을 구현했다.

## 코드 동작과 선택 이유

- **공개 목록** — 컨트롤러가 서비스에서 이름 오름차순의 카테고리를 받아 공통 응답으로 감싼다. 상품 응답에서 이미 쓰는 `CategorySummaryResult`와 `CategorySummaryResponse`를 재사용해 같은 `id`·`name` 계약을 유지한다. 데이터가 없으면 `data`는 빈 배열이다. [목록 컨트롤러](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/controller/CategoryController.java#L22) · [정렬 조회](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/service/CategoryApplicationService.java#L26)
- **관리자 등록** — 요청 이름을 기존 `Category.create()`에 전달한다. 앞뒤 공백 제거와 1~100자 검증을 기존 도메인에 두어, HTTP 경로에서 별도의 기준을 만들지 않았다. 성공 시 생성된 `id`·`name`과 201을 반환한다. [등록 컨트롤러](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/controller/CategoryController.java#L29) · [이름 검증](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/domain/Category.java#L70)
- **중복 방지** — 기존 DB 유일성 제약으로 동시에 도착한 등록도 판정한다. 서비스가 저장을 즉시 플러시해 MySQL 중복 키 오류 `1062`를 등록 처리 안에서 409로 변환한다. 다른 무결성 오류는 공통 오류 처리로 전달한다. [저장과 중복 처리](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/service/CategoryApplicationService.java#L32)
- **접근 권한** — 승인 범위에 맞게 GET 공개 규칙과 POST 관리자 규칙을 추가했다. 기존 JWT 필터 및 다른 상품 경로의 규칙을 사용한다. [카테고리 권한 규칙](../../../../src/main/java/io/garusitell/limitbuycommercebackend/global/config/SecurityConfig.java#L44)

## 검증과 리뷰 결과

- 검증 전후 제품 체크포인트 `a757883da2689c848fe5c8602c1ceac34f9aa903`가 동일하며, 최종 리뷰에서도 현재 코드와 일치했다.
- 별도 Codex CLI가 테스트를 검토했다. 실제 Gradle 실행은 CLI의 캐시 접근 제한으로 승인된 로컬 세션에서 수행했다. Testcontainers MySQL 8.4에서 CA-01~CA-04 4건과 전체 `./gradlew check` 206건을 통과했다. 실패·오류·건너뜀은 각 0건이다. [카테고리 통합 테스트](../../../../src/test/java/io/garusitell/limitbuycommercebackend/product/CategoryVerificationIntegrationTest.java)
- 실제 HTTP 응답과 DB 조회로 익명 목록의 정렬, 관리자 등록과 입력 오류, 익명·일반 사용자의 등록 거부 후 상태 보존을 확인했다. 동시 중복 등록은 201과 409가 각각 한 번 반환됐고 DB에는 한 건만 저장됐다. [검증 시나리오](verification-handoff.md)
- 최종 리뷰에서 요청 경로의 역할 제한, 기존 도메인 이름 검증, DB 제약 기반 중복 처리를 확인했다. 승인 범위 내 추가 코드 수정 사항은 발견되지 않았다.
