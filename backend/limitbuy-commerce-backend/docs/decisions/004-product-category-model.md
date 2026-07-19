# ADR-004 Product·Category 모델

## 상태

승인

## 배경

Product와 Category 관계 및 Category 계층 구조는 스키마, 조회와 삭제 정책에 영향을 준다.
첫 버전에서는 핵심 이커머스 흐름에 집중하면서 미분류 Product를 방지해야 한다.

## 결정

- Category는 `product` 모듈 내부 도메인으로 둔다.
- Product와 Category는 다대일 관계다.
- Product는 Category 하나에 반드시 소속된다.
- 첫 버전의 Category는 단층 구조다.
- Category 이름은 시스템 전체에서 유일하다.
- 다중 분류는 향후 Tag, Collection, Promotion 등으로 확장한다.
- Category에 소속 Product가 있으면 삭제하지 않는다.
- 소속 Product가 없으면 Category Hard Delete를 허용한다.

## 대안

- Product와 Category 다대다 관계
- 부모·자식 계층형 Category
- Category가 없는 미분류 Product 허용
- Category Soft Delete

## 결과

- Product 테이블에 필수 `category_id` 외래 키가 생긴다.
- Category 조회와 삭제 규칙이 단순해진다.
- 여러 Category 노출이나 계층 구조가 필요하면 새 ADR과 스키마 변경이 필요하다.
