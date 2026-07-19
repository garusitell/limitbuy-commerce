# Codex Harness 사용법

## 1. 설치

이 묶음의 파일을 Spring Boot 프로젝트 루트에 복사한다. 기존 `AGENTS.md`,
`.codex/`, `prompts/`가 있다면 먼저 별도 백업하고, 사용자 변경을 덮어쓸지 직접 확인한다.

프로젝트 로컬 `.codex/config.toml`은 신뢰된 프로젝트에서만 로드된다. 복사 후 새 Codex
작업을 열어 설정을 다시 읽게 한다.

## 2. 하네스 인식 확인

첫 실행에서는 파일을 수정하지 말고 다음 요청만 보낸다.

```text
아직 파일을 수정하지 마세요.

AGENTS.md와 .codex/config.toml을 읽고 다음만 보고해주세요.

1. 등록된 에이전트 이름
2. 각 역할의 config_file
3. 각 역할이 수정할 수 있는 논리적 범위
4. test_designer → 테스트 기준 고정 → implementer → 체크포인트 → test_engineer/reviewer 병렬 → PM 승인 → documenter 순서
5. 충돌하거나 읽을 수 없는 설정

파일과 Git 상태를 변경하지 마세요.
```

다음 다섯 역할이 보여야 한다.

- `test_designer`
- `implementer`
- `test_engineer`
- `reviewer`
- `documenter`

## 3. 개별 작업 요청 작성

`prompts/task-template.md`를 기준으로 다음 항목만 매 작업마다 채운다.

- 현재 상황
- 작업 목표와 완료 조건
- 테스트 설계에 사용할 요구사항과 PM 결정
- 구현 허용 파일
- 테스트 허용 파일
- 금지 범위
- 도메인 규칙
- PM이 이미 결정한 사항

구현·테스트·리뷰·문서화를 한 프롬프트에서 요청할 수 있지만, 메인 에이전트가 다음
순서를 지키도록 명시한다.

```text
1. test_designer가 구현 전 테스트 매트릭스 작성
2. 모호한 기대 결과를 해결하고 테스트 기준 고정
3. implementer만 실행
4. implementer 종료 후 구현 상태 고정
5. 동일한 고정 상태에서 test_engineer와 reviewer 병렬 실행
6. 결과 종합 후 PM 승인을 기다림
7. 수정이 필요하면 implementer부터 반복
8. 최종 승인 후 documenter 실행
```

## 4. 구현 요청 예시

```text
이번 작업은 Product 도메인 첫 구현입니다.

[현재 상황]
- Money, ProductStatus, Category 구현이 완료되었습니다.
- 전체 테스트는 현재 통과합니다.

[PM 결정]
- Product–Category는 LAZY, Cascade 없음입니다.
- Inventory 책임은 이번 범위에서 제외합니다.

[구현 허용 파일]
- src/main/.../product/domain/Product.java
- src/main/.../product/exception/ProductErrorCode.java

[테스트 허용 파일]
- src/test/.../product/domain/ProductTest.java

[문서화 허용 파일]
- PM 승인 전에는 없음

[금지]
- Repository, Service, Controller, DTO
- Inventory, ProductImage, Flyway, Security
- 허용 목록 밖 수정

먼저 test_designer가 요구사항만으로 테스트 매트릭스를 작성하게 하세요.
모호한 기대 결과가 없거나 PM이 이를 확정하면 테스트 기준을 고정하세요.
그다음 implementer만 실행하고 compileJava 결과와 변경 경로를 보고하세요.
구현 상태가 고정되면 동일한 상태에서 test_engineer와 reviewer를 병렬 실행하세요.
두 결과를 종합해 반드시 수정할 문제와 선택적 개선을 구분하고 PM 승인을 기다리세요.
documenter는 아직 실행하지 마세요.
```

## 5. 체크포인트

test_designer의 테스트 매트릭스는 구현 전에 고정하며, 구현 결과에 맞춰 기대값을
약화하지 않는다.

테스트와 리뷰는 구현 중인 파일이 아니라 동일한 고정 상태를 봐야 한다. 가장 명확한
방법은 PM이 확인한 커밋 SHA 또는 전용 Git worktree를 기준으로 전달하는 것이다.

커밋을 만들지 않는 경우에는 구현 종료 후 더 이상 implementer가 파일을 수정하지 않게
하고, 테스트와 리뷰가 시작될 때 동일한 `git status --short` 및 diff를 확인한다.

## 6. 결과 종합

test_engineer와 reviewer의 결과를 메인 에이전트가 다음처럼 합친다.

```text
1. 테스트 성공·실패
2. Reviewer의 반드시 수정 항목
3. 이번 Sprint 개선 권장 항목
4. 현재 유지 가능한 항목
5. 역할 허용 경로 밖 변경
6. 문서 영향도
7. PM 결정이 필요한 사항
```

문제가 발견돼도 reviewer나 test_engineer가 프로덕션 코드를 고치지 않는다. PM이 수정
범위를 승인한 후 implementer를 다시 실행한다.

## 7. 문서화

최종 테스트와 리뷰가 끝난 뒤 PM이 정확한 문서 목록을 승인한다.

```text
documenter 에이전트를 사용해주세요.

[고정 구현]
- 기준 커밋 또는 diff:

[검증 결과]
- 테스트:
- 리뷰:

[허용 문서]
- docs/domain/product.md

[반영할 사실]
- 검증된 도메인 규칙과 상태 전이

허용 목록 밖 파일을 수정하지 마세요.
코드·테스트·문서가 충돌하면 수정하지 말고 보고하세요.
```

## 8. 경로 격리 수준

현재 묶음은 역할별 자연어 지침과 Git 변경 경로 검사로 범위를 통제한다.
`workspace-write` 자체는 `src/main`, `src/test`, `docs`를 구분하지 않는다.

더 강한 강제가 필요할 때는 다음 단계로 Codex permission profile 또는 역할별 Git
worktree를 도입한다. 그 전에는 쓰기 역할 완료 보고에서 작업 전·후 변경 경로를 반드시
확인한다.
