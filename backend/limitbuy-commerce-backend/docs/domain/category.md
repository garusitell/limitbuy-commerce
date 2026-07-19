# 카테고리 도메인

## 책임과 위치

- Category는 `product` 모듈 내부 도메인이다.
- 첫 버전에서는 단층 구조만 사용한다.
- 부모·자식 관계는 두지 않는다.
- 계층형 Category가 필요해지면 별도 ADR을 작성한다.

## Product와의 관계

- Category 하나에는 여러 Product가 속할 수 있다.
- Product 하나는 Category 하나에 반드시 속한다.
- 미분류 Product는 허용하지 않는다.
- 다중 분류는 Category가 아니라 향후 Tag, Collection, Promotion 등으로 확장한다.

## 필드

- `id`
- `name`
- `createdAt`
- `updatedAt`

`createdAt`과 `updatedAt`은 JPA Auditing으로 관리한다.

## 이름 규칙

- Category 이름은 필수이며 비어 있을 수 없다.
- Category 이름은 전체 시스템에서 유일하다.
- Category 목록은 이름 오름차순으로 정렬한다.

## 삭제 정책

- 소속 Product가 없을 때만 Hard Delete를 허용한다.
- 소속 Product가 있으면 `CATEGORY_HAS_PRODUCTS` 오류로 삭제를 거부한다.
- Product 이동과 Category 삭제는 별도 유스케이스로 처리한다.
- 첫 버전에서는 Category 비활성 상태와 Soft Delete를 사용하지 않는다.
- DB 외래 키도 Category가 참조 중일 때 삭제되지 않도록 제한한다.
