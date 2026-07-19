# 개발 환경 실행 가이드

## 설정 책임

| 구분 | 파일 | 책임 |
|---|---|---|
| 공통 | `src/main/resources/application.yml` | DB와 JWT 환경변수 계약 및 공통 Spring 설정 |
| 로컬 | `src/main/resources/application-local.yml` | 개발자별 실제 로컬 값. Git에서 제외되며 `local` 프로필에서 사용 |
| 테스트 | `src/test/resources/application-test.yml` | 테스트 전용 JWT 설정, JPA `create-drop`, Flyway 비활성화. Context 테스트 DB는 Testcontainers가 제공 |

실제 비밀번호와 JWT 비밀값은 문서, Git 추적 파일이나 명령 예시에 기록하지 않는다.

## 환경변수

필수 환경변수:

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `JWT_SECRET`

선택 환경변수:

- `JWT_ACCESS_EXPIRATION`: 기본값 `1800000`ms
- `JWT_REFRESH_EXPIRATION`: 기본값 `1209600000`ms

`.env.example`에는 위 여섯 키의 비밀값이 아닌 예시만 둔다. 로컬 설정 파일과 `.env`, `.env.*`는 Git에서 제외되지만 `.env.example`은 추적할 수 있다.

## 로컬 실행

### `application-local.yml` 사용

로컬 설정 파일을 사용할 때는 `local` 프로필로 실행한다.

```bash
SPRING_PROFILES_ACTIVE=local ./gradlew bootRun
```

### `.env` 환경변수 사용

`.env.example`을 복사해 `.env`를 사용하는 경우 먼저 예시 값을 자신의 로컬 값으로 교체한다. Spring Boot는 `.env`를 자동으로 읽지 않으므로, Bash 또는 Zsh에서 검토한 파일을 명시적으로 export한 뒤 실행한다.

```bash
cp -n .env.example .env
set -a
. ./.env
set +a
./gradlew bootRun
```

이 방식은 `local` 프로필을 활성화하지 않으며, export한 환경변수가 공통 `application.yml`의 placeholder를 채운다.

IDE에서도 `local` 프로필과 `application-local.yml`을 함께 사용하거나, 기본 프로필에 환경변수를 설정하는 방식 중 하나를 선택한다. `.env`와 `application-local.yml`은 커밋하지 않는다.

## 테스트 실행

```bash
./gradlew test
./gradlew check
```

두 명령은 Docker를 사용할 수 있는 환경에서 실행해야 한다. 빌드는 Spring Boot 연동, JUnit Jupiter와 MySQL용 Testcontainers 의존성 세 개를 포함한다. Spring Context 테스트는 `test` 프로필과 Testcontainers의 `mysql:8.4` 임시 컨테이너를 사용한다.

- MySQL 포트는 호스트의 랜덤 포트에 매핑되므로 로컬 MySQL과 격리된다.
- 테스트는 로컬 DB나 로컬 DB 자격증명을 사용하지 않는다.
- 최초 실행에는 `mysql:8.4` 이미지 다운로드 시간이 추가될 수 있다.
- 검증 당시 Context 테스트는 약 38~39초가 걸렸다.
- 테스트가 끝나면 임시 컨테이너는 정리된다.

## CI와 배포

- CI 테스트에는 실제 DB 또는 JWT 비밀값 대신 Docker daemon 접근 권한과 컨테이너 이미지를 받을 수 있는 네트워크가 필요하다.
- 애플리케이션 배포에는 필수 환경변수 네 개가 필요하며, 선택 만료 시간 두 개를 지정하지 않으면 공통 기본값을 사용한다.
- CI 테스트용 설정을 배포 환경의 비밀값으로 재사용하지 않는다.

## 문제 해결

### Docker daemon 또는 socket 오류

Docker Desktop 또는 Docker daemon이 실행 중인지 `docker info`로 확인한다. daemon이 실행 중인데 접근이 거부되면 현재 사용자나 CI runner에 Docker socket 접근 권한을 부여한다.

### 컨테이너 이미지 다운로드 실패

네트워크, 프록시, 방화벽과 registry 인증 상태를 확인한다. 필요하면 `docker pull mysql:8.4`로 이미지 다운로드 문제를 먼저 재현한다.

### 로컬 프로필 또는 placeholder 오류

`SPRING_PROFILES_ACTIVE=local`이 설정됐는지 확인한다. `application-local.yml`을 사용하지 않는다면 필수 환경변수 네 개가 현재 shell 또는 IDE 실행 구성에 모두 설정됐는지 확인한다.

## 근거 파일

- `src/main/resources/application.yml`
- `src/main/resources/application-local.yml`
- `.gitignore`
- `.env.example`
- `build.gradle`
- `src/test/resources/application-test.yml`
- `src/test/java/io/garusitell/limitbuycommercebackend/LimitbuyCommerceBackendApplicationTests.java`
