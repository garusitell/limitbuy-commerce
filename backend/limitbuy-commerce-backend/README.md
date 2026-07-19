# LimitBuy Commerce Codex Harness

이 저장소는 구현 전 테스트 설계, 구현, 테스트, 리뷰와 문서화를 서로 다른
에이전트 책임으로 분리한다.

## 역할

- `test_designer`: 구현 전에 요구사항만으로 테스트 매트릭스를 설계하며 파일을 수정하지 않는다.
- `implementer`: 승인된 `src/main/**` 프로덕션 코드만 수정하고 `compileJava`만 확인한다.
- `test_engineer`: 승인된 `src/test/**` 테스트만 작성·실행하고 프로덕션 코드를 수정하지 않는다.
- `reviewer`: 읽기 전용으로 구현·테스트·문서 정합성을 검토하고 최소 수정 지시를 제안한다.
- `documenter`: 검증과 PM 승인이 끝난 뒤 승인된 문서만 갱신한다.

## 권장 실행 순서

```text
test_designer
→ 테스트 기준 고정
→ implementer
→ test_engineer + reviewer 병렬
→ PM 승인
→ documenter
```

리뷰에서 코드 수정이 필요하면 문서화 전에 다음 루프를 반복한다.

```text
PM 승인 → implementer → 체크포인트 → test_engineer + reviewer 병렬
```

Reviewer는 독립성을 유지하기 위해 파일을 직접 수정하지 않는다. 문서 영향도를
`필수 갱신`, `ADR 필요`, `갱신 불필요`로 분류하고 documenter용 지시 초안을 만든다.

## 하네스 파일

- `AGENTS.md`: 저장소 전체 공통 규칙과 역할 경계
- `.codex/config.toml`: 에이전트 실행 설정
- `.codex/agents/*.toml`: 역할별 고정 지침과 권한
- `prompts/task-template.md`: 개별 작업 요청 템플릿
- `prompts/implementation-request.md`: 구현 요청 공통 규칙
- `prompts/test-design-request.md`: 구현 전 테스트 설계 공통 규칙
- `prompts/test-request.md`: 독립 테스트 요청 공통 규칙
- `prompts/review-request.md`: 읽기 전용 리뷰 요청 공통 규칙
- `prompts/documentation-request.md`: 검증 후 문서화 요청 공통 규칙
- `prompts/completion-report.md`: 역할별 완료 보고 형식

## 기존 docs 유지 원칙

기존 `docs/` 디렉터리의 구조와 문서는 삭제하거나 재배치하지 않는다. Documenter는
새 문서를 무조건 만들지 않고 기존 단일 기준 문서의 적절한 위치를 최소 범위로
갱신한다. 새 설계 결정이나 기존 ADR 변경은 PM 승인 전 확정하지 않는다.

## 주의

- 모든 에이전트는 사용자에게 승인받은 파일 범위만 수정한다.
- 구현 중인 작업 트리를 테스트·리뷰·문서화 대상으로 사용하지 않는다.
- 코드, 테스트와 문서가 충돌하면 임의로 맞추지 말고 작업을 멈춰 보고한다.
- `.codex`는 숨김 폴더이므로 macOS Finder에서는 `Command + Shift + .`로 표시할 수 있다.
