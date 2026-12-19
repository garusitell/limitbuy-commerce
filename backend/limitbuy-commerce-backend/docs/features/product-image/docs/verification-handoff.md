# ProductImage 독립 검증

기능 목표와 승인 범위는 [ProductImage 기획](../plan.md)에서 확인한다.
코드 동작과 설계 이유는 [구현 보고서](implementation-report.md)를 참고한다. 검증 판정에는 아래 확정 기준과 실제 실행 결과를 사용한다.

## 구현 전 확정 범위

외부 HTTP(S) 이미지 URL의 등록·삭제·전체 순서 변경과 기존 상품 API에서의 조회다.
URL은 서버에서 요청하지 않는다. 파일 업로드, 스토리지 연동, 원본 파일 삭제는 후속 범위다.
공개 API는 판매 중 상품만 조회하며 관리자 API는 기존 관리자 권한 정책을 따른다.

| ID | 시나리오 | 기대 결과 | 필수 |
| --- | --- | --- | --- |
| PI-01 | 이미지 없는 상품을 공개·관리자 목록과 상세에서 조회 | 대표 URL은 null, 상세 이미지 목록은 빈 배열 | 예 |
| PI-02 | 유효한 URL 두 개를 서로 다른 순서로 등록 | 각 등록은 201과 이미지 ID 반환. 상세는 순서대로 반환하고 목록과 상세의 대표 URL은 최저 순서 이미지 | 예 |
| PI-03 | 기존 0과 1의 순서를 한 번에 교환 | 200. 재조회에서 새 순서와 대표 URL 확인 | 예 |
| PI-04 | 순서 변경에서 누락·중복·없는 ID·다른 상품 ID·중복 순서·음수 순서를 각각 제출 | 유효하지 않은 요청은 400, 순서 중복은 409. 대상과 다른 상품의 기존 순서·대표 URL 유지 | 예 |
| PI-05 | 익명·일반 사용자가 등록·삭제·순서 변경 요청 | 각각 401·403. 저장 상태 유지 | 예 |
| PI-06 | 대표 이미지를 삭제한 뒤 마지막 이미지도 삭제 | 각 삭제는 200. 다음 이미지가 대표로 바뀌고 마지막 삭제 후 null·빈 배열. 외부 파일에는 접근하지 않음 | 예 |
| PI-07 | 잘못된 URL, 중복 순서 등록, 존재하지 않는 상품, 다른 상품의 이미지 삭제 | 각각 400·409·404·404. 기존 이미지 유지 | 예 |
| PI-08 | 판매 중이 아닌 상품을 공개·관리자 API에서 조회 | 공개 목록에 미노출, 공개 상세 404, 관리자 조회에서는 이미지 확인 가능 | 예 |
| PI-09 | 여러 상품을 포함한 페이지와 빈 페이지 조회 | 상품 수에 비례해 이미지 쿼리가 증가하지 않음. 빈 페이지에서는 이미지 쿼리 없음 | 예 |
| PI-10 | 등록에 소수 표시 순서, 순서 변경에 소수 표시 순서와 소수 이미지 ID를 각각 제출 | 모두 400. DB의 이미지 ID·URL·순서 및 개수가 같고, 공개·관리자 조회의 순서와 대표 URL도 그대로다. | 예 |

## 검증 대상 체크포인트

- 기준 HEAD는 `e46718fc87377f80cfd53596b9cf1051ac920dfc`다. 구현은 이 HEAD 위의 미커밋 변경이며, 신규 파일도 포함한다.
- 별도 Antigravity CLI 세션에서 현재 동일 작업 트리를 열고 아래 식별값을 확인한다. 별도 작업 트리를 쓰는 경우 미커밋 변경과 신규 파일을 함께 옮긴 뒤 같은 값인지 확인한다.
- 소수 입력 거부 수정 후 제품 소스 및 Gradle 입력의 식별값은 `cc4833f7187782450c6974c4872d895f4797db2d`다. 이전에 독립 검증을 통과한 식별값은 `9e4ba8a188d113bcedacef76c0394cb6c938ead9`다. 저장소 루트에서 검증 전후에 다음 명령을 실행한다.

```sh
set -o pipefail
git ls-files --cached --others --exclude-standard -- backend/limitbuy-commerce-backend/src/main backend/limitbuy-commerce-backend/build.gradle backend/limitbuy-commerce-backend/settings.gradle backend/limitbuy-commerce-backend/gradle backend/limitbuy-commerce-backend/gradlew | LC_ALL=C sort -u | while IFS= read -r file; do git hash-object -- "$file" && printf '%s\n' "$file" || exit 1; done | git hash-object --stdin
```

## Antigravity CLI 실행과 반환

공통 [인수인계 템플릿](../../../../prompts/antigravity-verification-handoff.md)의 실행 지침과 반환 양식을 사용한다.

- 변경 허용 경로는 `src/test/**` 안의 ProductImage 검증 테스트와 기존 `ProductQueryServiceSqlCountTest.java`로 제한한다. 프로덕션 소스와 설정은 위 체크포인트 그대로 검증한다.
- 관리자 등록은 `POST /api/admin/products/{productId}/images`에 `{"imageUrl":"https://example.com/a.jpg","displayOrder":0}`을 전달한다. 전체 순서 변경은 같은 경로의 `/order`에 `PUT`으로 `{"images":[{"imageId":1,"displayOrder":1},{"imageId":2,"displayOrder":0}]}`을 전달한다. 삭제는 `DELETE /api/admin/products/{productId}/images/{imageId}`다.
- 공개·관리자 목록과 상세의 기존 응답에서 `representativeImageUrl`을 확인한다. 상세에서는 `images`도 확인한다. URL에 실제 요청을 보낼 필요는 없다.
- 순서 교환·실패 후 상태 보존·동일 상품 순서 유일성은 Java 21 및 Docker/Testcontainers MySQL에서 커밋 이후 재조회로 확인한다. 테스트와 요청이 동일한 미커밋 트랜잭션에 공유되지 않게 한다.
- `product_images` 테이블의 FK·순서 유일성·음수 금지 제약은 현재 JPA 스키마 생성 흐름에서 확인한다. 별도 Flyway 마이그레이션은 이번 범위에 포함하지 않았다.
- 목록의 대표 이미지 조회는 비어 있지 않은 페이지마다 일괄 SQL 한 개를 추가한다. 기존 SQL 테스트의 2/2/3개 기준은 이미지 기능 이전의 수치다. 기존 픽스처에서 3/3/4개 예상치를 직접 확인하고, 이미지가 있는 페이지에서도 상품 수가 늘 때 쿼리 수가 고정되는지 검증한다. 결과가 다르면 원인을 보고한다.
- 백엔드 루트에서 관련 테스트를 먼저 실행한 다음 `./gradlew check`를 실행한다. `build/test-results/test/` 및 `build/reports/tests/test/`를 증거로 기록하고, 실행하지 못한 시나리오는 `미실행`으로 표시한다.
- PI-10을 먼저 확인한다. 원본 JSON 숫자로 등록의 `displayOrder: -0.5`와 `displayOrder: 2.9`, 전체 순서 변경의 `displayOrder: 0.9`, 기존 이미지 ID에 소수부를 붙인 `imageId`를 각각 보낸다. 나머지 입력은 유효하게 유지하고, 정수로 잘렸다면 실제 변경이 일어날 값과 순서를 고른다. 각 요청의 400 응답과 요청 전후 DB 및 API 상태 일치를 확인한다.
- 기존 체크포인트에서는 PI-01~PI-09와 전체 `./gradlew check` 201건이 통과했다. 기존 테스트와 기대값을 유지하고, 새 체크포인트에서 PI-01~PI-10과 전체 검증을 실행한다.
- 수정 후 Codex 컴파일 결과: `./gradlew compileJava` 종료 코드 0. 새 체크포인트의 독립 검증은 미실행이다.
