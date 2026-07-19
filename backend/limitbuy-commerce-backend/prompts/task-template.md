# 작업 요청

## 목표

이번 작업으로 완성할 내용을 적는다.

## 사용할 에이전트

- `test_designer`: 구현 전 요구사항 기반 테스트 매트릭스 설계
- `implementer`: 프로덕션 구현만 수행
- `test_engineer`: 테스트만 작성·실행
- `reviewer`: 읽기 전용 코드·테스트·문서 정합성 검토
- `documenter`: 승인된 문서만 갱신

## 관련 문서

- `AGENTS.md`
- `docs/coding-conventions.md`
- `docs/protected-areas.md`
- `docs/domain/xxx.md`

## 허용 범위

- 생성하거나 수정해도 되는 기능
- 작업 가능한 모듈
- 작업 가능한 파일

## 금지 범위

- 수정하면 안 되는 기능
- 개발자 보호 영역
- 관련 없는 리팩터링

## 도메인 규칙

- 반드시 지켜야 하는 비즈니스 규칙

## 완료 조건

- 어떤 API가 동작해야 하는지
- 어떤 테스트가 통과해야 하는지
- 어떤 파일이 생성되어야 하는지

## 역할별 검증

| 역할 | 검증 |
|---|---|
| test_designer | 파일 수정 없이 구현 전 테스트 매트릭스와 모호한 기대 결과 정리 |
| implementer | 가능한 경우 `./gradlew compileJava` 실행 |
| test_engineer | 관련 테스트, 전체 테스트와 `./gradlew check` 실행 |
| reviewer | 파일 수정 없이 구현 diff와 승인된 요구사항을 독립 검토 |
| documenter | 최종 승인 후 허용 문서와 코드의 정합성 확인 |

쓰기 역할은 작업 전 `git status --short`를 기록하고, 완료 후
`git diff --name-only`와 `git ls-files --others --exclude-standard`로
이번 작업의 변경 경로가 역할별 허용 범위인지 확인한다.

## 작업 방식

1. 관련 코드를 읽는다.
2. 기존 패턴을 요약한다.
3. 구현 계획을 제시한다.
4. 수정 파일 목록을 제시한다.
5. 승인을 기다린다.
6. 승인 후 해당 역할의 작업만 수행한다.
7. 다음 역할이 확인해야 할 위험과 인수인계 내용을 보고한다.

## 표준 흐름

```text
test_designer → 테스트 기준 고정 → implementer → 체크포인트 → test_engineer + reviewer 병렬
→ PM 또는 메인 에이전트 종합 판단 → documenter
```

코드 수정이 필요하면 `PM 승인 → implementer → 새 체크포인트 → test_engineer + reviewer 병렬`을 거친 뒤 문서화한다.
