# Backend CI 학습 가이드

## 이 문서의 목적

이 문서는 `.github/workflows/backend-ci.yml`이 언제 실행되고, 각 설정이 어떤 역할을
하며, 실패했을 때 어디를 확인해야 하는지 설명한다.

현재 Backend CI의 목표는 Pull Request와 주요 브랜치의 백엔드 코드가 Java 21에서
컴파일되고 모든 테스트와 Gradle 검증을 통과하는지 자동으로 확인하는 것이다.

## 파일 위치가 중요한 이유

GitHub Actions는 저장소 루트의 다음 디렉터리에 있는 YAML 파일만 워크플로로 인식한다.

```text
.github/
└── workflows/
    └── backend-ci.yml
```

이 프로젝트는 Monorepo이므로 실제 Gradle 프로젝트는 다음 하위 경로에 있다.

```text
backend/limitbuy-commerce-backend
```

따라서 워크플로의 `defaults.run.working-directory`를 이 경로로 지정한다. `run`으로
실행하는 명령은 별도 `cd` 없이 백엔드 디렉터리에서 실행된다.

## 전체 실행 흐름

```text
백엔드 또는 Backend CI 파일 변경
    ↓
Pull Request / develop·main Push / 수동 실행
    ↓
GitHub가 새 Ubuntu 가상 머신 준비
    ↓
저장소 Checkout
    ↓
Temurin Java 21 설치
    ↓
Gradle Wrapper 검증 및 캐시 준비
    ↓
Docker 사용 가능 여부 확인
    ↓
./gradlew check --no-daemon
    ↓
성공: CI 통과
실패: 테스트 리포트 Artifact 업로드
```

GitHub-hosted runner는 실행마다 새로운 가상 머신을 제공한다. 로컬 개발 MySQL을
공유하지 않으며, 테스트가 끝나면 가상 머신과 테스트 컨테이너도 함께 제거된다.

## `name`: 워크플로 이름

```yaml
name: Backend CI
```

GitHub 저장소의 Actions 화면과 Pull Request 체크 목록에 표시되는 이름이다.

## `on`: 언제 실행할지 결정

### Pull Request

```yaml
pull_request:
  branches:
    - develop
    - main
```

`develop` 또는 `main`을 대상으로 하는 Pull Request에서 실행된다. 기능 브랜치 자체의
이름이 아니라 Pull Request가 합쳐질 대상 브랜치를 기준으로 판단한다.

### Push

```yaml
push:
  branches:
    - develop
    - main
```

Pull Request가 병합되거나 직접 Push되어 두 브랜치의 내용이 바뀌었을 때 다시
검증한다. Pull Request 시점의 검증과 실제 병합 결과의 검증을 모두 남길 수 있다.

### 경로 필터

```yaml
paths:
  - "backend/limitbuy-commerce-backend/**"
  - ".github/workflows/backend-ci.yml"
```

Frontend나 일반 문서만 변경된 경우에는 Backend CI를 실행하지 않는다. 백엔드 전체
또는 워크플로 자체가 변경된 경우에만 실행하여 불필요한 실행을 줄인다.

### 수동 실행

```yaml
workflow_dispatch:
```

GitHub의 Actions 화면에서 `Run workflow` 버튼으로 직접 실행할 수 있게 한다. 설정을
확인하거나 특정 브랜치를 다시 검증할 때 사용한다.

## 최소 권한

```yaml
permissions:
  contents: read
```

이 워크플로는 코드를 읽고 테스트하는 역할만 하므로 저장소 쓰기 권한을 주지 않는다.
Pull Request 댓글 작성, 배포, 패키지 업로드 권한도 갖지 않는다.

## 중복 실행 취소

```yaml
concurrency:
  group: backend-ci-${{ github.workflow }}-${{ github.ref }}
  cancel-in-progress: true
```

같은 브랜치나 Pull Request에 새 커밋이 Push되면 이전 실행을 취소하고 최신 실행만
유지한다. 오래된 코드의 테스트가 계속 실행되는 낭비를 줄인다.

## `jobs`: 독립 실행 작업

```yaml
jobs:
  check:
    runs-on: ubuntu-latest
    timeout-minutes: 20
```

현재는 `check` Job 하나만 사용한다. GitHub가 제공하는 Ubuntu runner에서 실행하고,
비정상적으로 멈춘 작업은 20분 후 종료한다.

## 각 Step의 역할

### 1. 저장소 Checkout

```yaml
- uses: actions/checkout@v7
```

GitHub runner는 처음에는 프로젝트 파일이 없는 빈 환경이다. Checkout Action이 현재
커밋의 저장소 파일을 runner로 가져온다.

### 2. Java 21 준비

```yaml
- uses: actions/setup-java@v5
  with:
    distribution: temurin
    java-version: "21"
```

프로젝트의 Java Toolchain과 동일한 Temurin Java 21을 준비한다. 로컬과 CI의 Java
주 버전을 맞춰 환경 차이를 줄인다.

### 3. Gradle 준비

```yaml
- uses: gradle/actions/setup-gradle@v6
```

Gradle Wrapper를 검증하고 의존성 및 Gradle 관련 파일을 캐시한다. 다음 실행에서는
변경되지 않은 의존성을 재사용하여 빌드 시간을 줄일 수 있다.

프로젝트가 저장소에 포함한 `gradlew`와 Wrapper 버전을 기준으로 실행하므로 CI가
임의의 Gradle 버전을 선택하지 않는다.

### 4. Docker 확인

```yaml
- run: docker info
```

Testcontainers가 MySQL 컨테이너를 만들기 전에 Docker daemon에 접근할 수 있는지
명확하게 확인한다. 이 단계가 실패하면 Java 테스트 문제가 아니라 runner의 Docker
환경 문제로 구분할 수 있다.

### 5. Gradle 검증

```yaml
- run: ./gradlew check --no-daemon
```

`check`는 컴파일과 테스트를 포함하는 Gradle 검증 생명주기 작업이다. 현재 프로젝트의
JUnit 테스트와 Spring Context 테스트가 실행된다.

`--no-daemon`은 일회성 CI 가상 머신에서 빌드 이후 남아 있을 Gradle daemon을 만들지
않도록 한다.

## Testcontainers MySQL은 어떻게 동작하는가

Spring Context 테스트는 다음 흐름으로 실행된다.

1. GitHub runner의 Docker daemon을 사용한다.
2. Testcontainers가 `mysql:8.4` 이미지를 준비한다.
3. 테스트 전용 MySQL 컨테이너를 실행한다.
4. `@ServiceConnection`이 임시 JDBC 연결 정보를 Spring에 전달한다.
5. 테스트는 로컬 DB나 운영 DB가 아닌 임시 MySQL에 연결된다.
6. 테스트가 끝나면 컨테이너가 정리된다.

따라서 Backend CI를 위해 MySQL 계정이나 `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`를
GitHub Secrets에 등록하지 않는다.

## JWT와 Secret 처리

테스트는 `application-test.yml`의 테스트 전용 JWT secret을 사용한다. 이 값은 실제
서비스에서 사용하지 않는 테스트 데이터다.

Backend CI에는 다음 값을 제공하지 않는다.

- 로컬 개발 DB 비밀번호
- 운영 DB 비밀번호
- 실제 JWT secret
- `application-local.yml`
- 로컬 `.env`

향후 배포 워크플로가 생기면 배포용 Secret은 GitHub Secrets 또는 배포 서버의 환경
설정에서 별도로 관리한다. 테스트 CI와 배포 Secret을 섞지 않는다.

## 실패 리포트 Artifact

```yaml
- uses: actions/upload-artifact@v7
  if: failure()
```

Gradle 검증이 실패하면 다음 결과를 7일 동안 Artifact로 보관한다.

```text
build/reports/tests/
build/test-results/
```

Actions 실행 상세 화면의 `Artifacts` 영역에서 내려받을 수 있다. HTML 리포트와 XML
결과를 이용하면 어떤 테스트가 어떤 예외로 실패했는지 확인할 수 있다.

Artifact 업로드 실패가 원래 테스트 실패 원인을 가리지 않도록, 결과 파일이 없으면
업로드 단계를 오류로 처리하지 않는다.

## GitHub에서 결과 확인하기

### Pull Request

1. Pull Request 화면을 연다.
2. 하단 Checks 영역에서 `Backend CI / Gradle Check`를 찾는다.
3. 실패했다면 `Details`를 눌러 실패한 Step과 로그를 확인한다.

### Actions 화면

1. 저장소 상단의 `Actions` 탭을 연다.
2. 왼쪽에서 `Backend CI`를 선택한다.
3. 실행 기록을 선택한다.
4. `Gradle Check` Job과 각 Step의 로그를 확인한다.

### 수동 실행

1. `Actions` 탭에서 `Backend CI`를 선택한다.
2. `Run workflow`를 누른다.
3. 실행할 브랜치를 선택한다.
4. 실행 후 `Gradle Check` 결과를 확인한다.

## 자주 발생할 수 있는 실패

### Java 버전 오류

- `Set up Java 21` Step이 성공했는지 확인한다.
- `build.gradle`의 Toolchain과 워크플로의 Java 버전이 같은지 확인한다.

### Gradle 의존성 다운로드 오류

- 일시적인 Maven Central 또는 네트워크 장애인지 확인한다.
- 다시 실행하기 전에 로그에서 HTTP 상태와 실패한 저장소를 확인한다.
- 테스트를 삭제하거나 의존성 버전을 임의로 낮추어 통과시키지 않는다.

### Docker 연결 오류

- `Check Docker` Step의 `docker info` 로그를 확인한다.
- Testcontainers 오류 전에 Docker daemon 접근이 성공했는지 확인한다.

### MySQL 컨테이너 시작 오류

- `mysql:8.4` 이미지 다운로드와 컨테이너 로그를 확인한다.
- 로컬 DB 설정을 CI에 복사하지 않는다.
- 테스트가 `application-test.yml`과 `@ServiceConnection`을 사용하는지 확인한다.

### 테스트 실패

- `Run Gradle checks` 로그에서 최초 실패 테스트를 확인한다.
- 업로드된 `backend-test-reports-*` Artifact를 확인한다.
- CI를 통과시키기 위해 실패 테스트를 삭제하거나 비활성화하지 않는다.

## 이후 확장 후보

Backend CI가 안정화된 뒤 다음 항목을 별도 작업으로 고려할 수 있다.

- `develop`과 `main`의 필수 상태 체크로 Backend CI 등록
- Dependabot을 통한 GitHub Action 버전 갱신
- 테스트 커버리지 리포트
- Frontend 전용 CI
- Docker 이미지 빌드 검증
- 배포 워크플로

브랜치 보호 규칙, 배포 권한과 Secret 추가는 저장소 동작과 보안 범위를 바꾸므로 별도
승인을 받은 뒤 적용한다.
