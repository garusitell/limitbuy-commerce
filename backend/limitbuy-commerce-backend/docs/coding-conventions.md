# 코딩 규칙

## 기본 언어 규칙

- Java 21을 사용한다.
- 현재 Java 코드 스타일에 맞춰 들여쓰기는 공백 2칸을 사용한다.
- 클래스, 메서드, 변수는 Java camelCase를 따른다.

## Controller

- Controller는 HTTP 요청 검증과 응답 구성을 담당한다.
- 비즈니스 유스케이스는 Service를 통해 호출한다.
- Repository를 직접 호출하거나 주입하지 않는다.
- 쿠키 생성과 HTTP 응답 처리를 위한 컴포넌트는 사용할 수 있다.
- 비즈니스 규칙은 작성하지 않는다.

## Service

- 명령 메서드는 `create`, `update`, `delete`, `issue`, `confirm` 등 동사를 사용한다.
- 단건 조회는 `getXxx` 형식을 사용한다.
- 조회 전용 메서드는 필요한 경우 `@Transactional(readOnly = true)`를 사용한다.
- 여러 모듈의 협력과 트랜잭션은 Application Service가 조율한다.
- 모듈 간 협력에는 상대 모듈이 외부 공개용으로 지정한 Application Service 또는 Facade만 사용한다.
- 공개되지 않은 내부 Service와 다른 모듈의 Repository에 접근하지 않는다.
- 모듈 간 입력과 출력에는 식별자, 값 객체 또는 전용 DTO를 사용하며 JPA Entity를 전달하지 않는다.
- 순환 의존이 발생할 가능성이 있으면 구현하지 말고 먼저 보고한다.

## Exception

- 민감한 내부 오류 내용을 API에 노출하지 않는다.

## Test

- Given / When / Then 구조를 사용한다.
- 테스트 이름으로 시나리오와 기대 결과를 알 수 있어야 한다.
- 정상, 실패, 경계값을 함께 검증한다.

## 기존 개발 스타일에서 유지할 원칙

- Request DTO와 Response DTO는 분리한다.
- DTO는 가능한 경우 Java `record`를 사용한다.
- Entity 또는 도메인 객체에서 Response DTO로 변환할 때 `from()` 또는 `of()` 정적 팩토리를 우선 사용한다.
- 단순 값 전달처럼 생성자 사용이 더 명확한 경우에는 정적 팩토리를 강제하지 않는다.
- 동일한 DTO 안에서는 변환 방식을 일관되게 유지한다.
- 의존성은 생성자 주입을 사용한다.
- Lombok을 사용할 경우 `@RequiredArgsConstructor`를 허용한다.
- 의존성 필드는 `final`로 선언한다.
- API 응답은 프로젝트의 공통 응답 객체로 감싼다.
- JPA Entity를 API 응답으로 직접 반환하지 않는다.
- 상태 변경은 공개 Setter보다 의미 있는 도메인 메서드로 표현한다.
- 단일 도메인의 불변식과 상태 전이는 가능한 경우 해당 도메인 객체 내부에서 검증한다.
- 외부 Repository 조회나 여러 도메인의 협력이 필요한 로직은 Application Service 또는 Domain Service에서 처리한다.
- 모든 로직을 Entity에 몰아넣지 않는다.
- 목록 조회는 데이터 규모와 정렬 조건에 따라 `Slice` 또는 커서 기반 페이지네이션을 고려한다.
- 성능 개선은 문제를 먼저 재현한 뒤 쿼리 수, 응답 시간, p95, 처리량 등의 수치로 검증한다.
- 테스트는 구현 세부사항보다 비즈니스 규칙과 외부 동작을 검증한다.

## 반복하지 않을 과거 패턴

- Controller에서 여러 Repository를 직접 호출하거나 주입하지 않는다.
- Controller에서 여러 조회 결과를 조합하는 복잡한 DTO 매핑 로직을 작성하지 않는다.
- 일반 `RuntimeException`이나 `IllegalArgumentException`을 도메인 오류 표현으로 직접 사용하지 않는다.
- 도메인별 `ErrorCode`와 `CustomException`을 사용한다.
- 변수와 메서드 이름에 `snake_case`를 사용하지 않는다.
- 폐기된 코드를 주석 블록으로 남기지 않고 삭제한다.
- 다른 모듈의 Repository를 현재 모듈에 중복 선언하지 않는다.
- 테스트를 통과시키기 위해 실패한 테스트를 삭제하거나 기대값을 약화하지 않는다.
- 성능 근거 없이 복잡한 최적화를 미리 적용하지 않는다.
