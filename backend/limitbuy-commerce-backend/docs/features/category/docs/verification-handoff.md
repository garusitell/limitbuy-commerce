# Category API 독립 검증 인수인계

[기획서](../plan.md)의 CA-01~CA-04를 검증한다. [구현 보고서](implementation-report.md)는 코드 흐름을 파악하는 참고 자료다.

## 체크포인트

- 카테고리 PR 작업 트리의 기준 HEAD는 `11ff54da112a000d27dbef36425473aab3dc2c11`(develop)다. 독립 검증 당시 기준 HEAD는 `1f34f2a04ac3c68378dade024f250cf5bf6f3461`이며, 두 기준 커밋의 파일 내용과 옮긴 제품 코드·테스트는 동일하다. PR 준비 중인 카테고리 변경은 미커밋 파일을 포함한다.
- 제품 소스·Gradle 입력 식별값은 `a757883da2689c848fe5c8602c1ceac34f9aa903`다. 저장소 루트에서 다음 명령을 실행해 검증 전후 같은 값인지 확인한다.

```sh
set -o pipefail
git ls-files --cached --others --exclude-standard -- backend/limitbuy-commerce-backend/src/main backend/limitbuy-commerce-backend/build.gradle backend/limitbuy-commerce-backend/settings.gradle backend/limitbuy-commerce-backend/gradle backend/limitbuy-commerce-backend/gradlew | LC_ALL=C sort -u | while IFS= read -r file; do git hash-object -- "$file" && printf '%s\n' "$file" || exit 1; done | git hash-object --stdin
```

## 실행 기준

- Java 21과 Docker/Testcontainers MySQL에서 검증한다. 실제 운영 DB를 사용하지 않는다.
- 검증에 필요한 변경은 `src/test/**/product/CategoryVerificationIntegrationTest.java`로 제한한다. 기존 테스트 기대값과 프로덕션·설정 파일은 유지한다.
- CA-01은 익명 `GET /api/categories`의 200과 빈 목록을 확인하고, 이름을 순서와 반대로 넣어 응답 정렬을 확인한다.
- CA-02는 관리자 `POST /api/admin/categories`에 `{"name":"  신발  "}`을 보내 201과 정규화된 응답을 확인한다. 빈 이름·길이 초과는 400, 동일한 이름을 공백을 달리해 다시 등록하면 409이고 DB 상태는 그대로여야 한다.
- CA-03은 익명·일반 사용자 등록 요청의 401·403과 DB 상태 보존을 확인한다.
- CA-04는 독립된 요청 두 개를 동시에 보내 같은 이름을 등록한다. HTTP 201과 409가 한 번씩 나오고, 두 요청이 끝난 뒤 DB에 한 건만 저장되는지 확인한다.
- 백엔드 디렉터리에서 관련 테스트를 먼저 실행한 뒤 `./gradlew check`를 실행한다. CA-01~CA-04의 결과와 명령·종료 코드·보고서 경로를 기록한다. 증거가 없는 필수 시나리오는 미실행으로 보고한다.

Codex 컴파일 참고 결과는 `./gradlew compileJava` 종료 코드 0이다. 독립 검증은 인수인계 시점에 미실행이다. [공용 검증 반환 양식](../../../../prompts/antigravity-verification-handoff.md)
