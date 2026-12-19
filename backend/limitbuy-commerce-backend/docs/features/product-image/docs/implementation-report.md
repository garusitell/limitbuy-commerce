# ProductImage 구현 보고서

**Antigravity 독립 재검증 통과 · 최종 코드 리뷰 완료**

관리자는 외부 이미지 URL을 등록·삭제하고 상품 단위로 전체 순서를 변경할 수 있다. 공개·관리자 상품 목록은 대표 이미지를, 상세는 대표 이미지와 정렬된 갤러리를 반환하도록 연결했다. 승인한 기능 범위는 [ProductImage 기획](../plan.md)에 있다.

## 코드 동작과 선택 이유

### 관리자 요청과 권한

이미지 등록·삭제·순서 변경을 `/api/admin/products/{productId}/images` 아래에 두었다. 컨트롤러는 입력을 검증하고 서비스에 위임한 뒤 등록은 201, 삭제와 순서 변경은 200을 반환한다. 기존 관리자 상품 경로에 붙여 별도 권한 체계 없이 같은 `ADMIN` 규칙을 적용했다. [이미지 컨트롤러](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/controller/AdminProductImageController.java#L22) · [기존 권한 설정](../../../../src/main/java/io/garusitell/limitbuycommercebackend/global/config/SecurityConfig.java#L43)

### 등록과 삭제

등록할 때 상품을 찾고 음수가 아닌 순서와 HTTP(S) URL 형식을 검증한 뒤, 같은 상품에 같은 표시 순서가 있으면 거부한다. 이미지가 여러 장이고 각각 삭제·정렬될 수 있으므로 `ProductImage`를 상품을 참조하는 별도 엔티티로 뒀다. 서비스 검증에 더해 DB 매핑에도 상품별 순서 유일성과 음수 금지를 선언했다. [등록 처리](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/service/ProductImageApplicationService.java#L29) · [엔티티와 제약](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/domain/ProductImage.java#L24) · [URL 검증](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/domain/ProductImage.java#L66)

삭제는 상품 ID와 이미지 ID를 함께 사용해 레코드를 찾고 지운다. 다른 상품의 이미지 ID를 전달해도 그 상품 경로에서 삭제할 수 없도록 조회 범위를 제한했다. URL 문자열만 소유하므로 외부 파일에는 접근하지 않는다. [삭제 처리](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/service/ProductImageApplicationService.java#L38)

### 전체 순서 변경

먼저 해당 상품의 전체 이미지 목록과 요청을 비교해 누락·중복·다른 상품의 ID·중복 순서를 거부한다. 검증을 통과한 변경만 같은 트랜잭션에서 임시 순서로 옮겨 DB에 반영한 뒤 최종 순서를 적용한다. 예를 들어 `0`번과 `1`번을 한 행씩 바로 교환하면 첫 갱신에서 중복 순서로 거부될 수 있다. 기존 순서와 최종 순서 양쪽에서 비어 있는 임시 값을 써서 이 중간 충돌을 피한다. [순서 변경](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/service/ProductImageApplicationService.java#L45) · [전체 요청 검증](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/service/ProductImageApplicationService.java#L73)

등록·삭제·순서 변경은 공통으로 상품 행에 쓰기 잠금을 건다. 같은 상품에 대한 두 변경 요청이 한 시점의 이미지 상태를 동시에 읽고 변경 결정을 내리는 것을 막기 위해서다. [상품 행 잠금 호출](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/service/ProductImageApplicationService.java#L100) · [저장소 잠금 쿼리](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/repository/ProductRepository.java#L43)

### 대표 이미지와 갤러리 조회

목록에서는 현재 페이지의 상품 ID를 모아, 상품마다 표시 순서가 가장 낮은 이미지 URL만 한 번에 조회한다. 카드별로 이미지를 따로 조회하는 방식은 상품 수만큼 쿼리가 늘 수 있어서 일괄 조회를 사용했다. 상세는 한 상품의 이미지 전체를 표시 순서대로 읽어 첫 번째를 대표 이미지로 삼는다. 이렇게 하면 이미지가 없는 기존 상품의 대표 URL `null`과 상세의 빈 배열도 유지된다. [목록 및 상세 조회](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/service/ProductQueryService.java#L52) · [대표 이미지 일괄 조회](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/repository/ProductRepository.java#L53) · [대표 URL 결정](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/application/result/ProductImageResult.java#L16)

## 발견한 결함과 수정

### 첫 독립 검증에서 발견한 상세 조회 오류

이전 체크포인트의 `./gradlew check`는 201건 중 7건이 실패했다. 공개·관리자 상세 조회에서 `ProductRepository`가 반환하는 `ProductImage`를 Spring Data JPA가 생성자 프로젝션으로 재작성하면서 HTTP 500이 발생했다.

상세 쿼리가 필요한 세 값(ID, URL, 표시 순서)으로 기존 `ProductImageResult`를 직접 생성하도록 JPQL에 명시했다. 프레임워크의 암묵적 재작성에 기대지 않고 응답에 필요한 값만 조회하며, 서비스는 정렬된 결과를 그대로 사용한다. [명시적 프로젝션](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/repository/ProductRepository.java#L65) · [상세 조회의 이미지 로딩](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/service/ProductQueryService.java#L111)

### 코드 리뷰에서 발견한 소수 입력 변환

등록·순서 변경의 `displayOrder`와 순서 변경의 `imageId`에만 Jackson 역직렬화 검사를 적용했다. 원본 JSON이 소수 토큰이면 정수로 잘리기 전에 입력 오류를 발생시킨다. 예를 들어 `-0.5`가 `0`으로 바뀌어 음수 검사를 통과하는 상황을 막는다. 정수 처리는 기존 역직렬화에 위임하며 다른 API의 Jackson 설정에는 영향을 주지 않는다. 입력 오류는 기존 HTTP 요청 오류 처리로 400을 반환하도록 연결된다. [필드별 검사](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/dto/request/ProductImageIntegerDeserializers.java#L17) · [등록 요청](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/dto/request/ProductImageCreateRequest.java#L7) · [순서 변경 요청](../../../../src/main/java/io/garusitell/limitbuycommercebackend/product/dto/request/ProductImageOrderUpdateRequest.java#L11) · [공통 요청 오류 처리](../../../../src/main/java/io/garusitell/limitbuycommercebackend/global/exception/GlobalExceptionHandler.java#L40)

## 최종 검증 결과

- 체크포인트 `cc4833f7187782450c6974c4872d895f4797db2d`가 Antigravity 실행 전후와 최종 리뷰 시점에 일치했다.
- MySQL 8.4 Testcontainers에서 PI-10을 단독 실행해 등록·순서 변경의 소수 입력 5종 모두 400을 반환하고 DB 이미지 ID·URL·순서·개수와 공개·관리자 조회 상태가 유지됨을 확인했다. [PI-10 통합 테스트](../../../../src/test/java/io/garusitell/limitbuycommercebackend/product/ProductImageVerificationIntegrationTest.java#L593)
- PI-01~PI-10 관련 테스트 31건과 전체 `./gradlew check` 202건이 통과했다. 전체 실행의 실패·오류·건너뜀은 모두 0건이었다. [검증 기준과 실행 환경](verification-handoff.md)
- 최종 코드 리뷰에서 승인 범위 내 추가 코드 수정 사항은 발견되지 않았다. Flyway 마이그레이션은 별도 작업이며, 이번 검증은 JPA가 스키마를 생성하는 MySQL 테스트 환경을 기준으로 했다.
