# ADR-006 Product 생명주기

## 상태

승인

## 배경

Product 공개 여부와 제거 정책을 명확히 하면서 기존 주문과 운영 이력의 참조를 유지해야 한다.

## 결정

- Product는 항상 `DRAFT`로 생성한다.
- 상태는 `DRAFT`, `ON_SALE`, `STOPPED`를 사용한다.
- `DRAFT`에서 `ON_SALE` 또는 `STOPPED`로 전환할 수 있다.
- `ON_SALE`과 `STOPPED`는 서로 전환할 수 있다.
- `ON_SALE` 또는 `STOPPED`에서 `DRAFT`로 돌아갈 수 없다.
- 이미 목표 상태인 판매 시작·중지 명령은 멱등 성공한다.
- `SOLD_OUT`은 Product 상태에 포함하지 않고 Inventory가 담당한다.
- Product Hard Delete와 Soft Delete를 제공하지 않는다.
- 상품 제거는 판매 중지 명령으로 표현한다.
- 일반 사용자는 `ON_SALE` 상품만 조회할 수 있다.
- 공개 상세 조회에서 비공개 상태는 `PRODUCT_NOT_FOUND` 404로 숨긴다.
- 첫 버전의 판매 시작은 Inventory 등록 여부를 확인하지 않는다.

## 대안

- Product Hard Delete
- 별도 Soft Delete 필드
- `SOLD_OUT`을 ProductStatus에 포함
- 판매 시작 시 Inventory 등록 강제
- 동일 상태 명령을 오류로 처리

## 결과

- Product 이력을 보존하면서 판매 노출을 통제할 수 있다.
- 판매 시작과 중지 재요청이 안전하다.
- 첫 버전에는 Product가 판매 중이지만 Inventory가 준비되지 않은 운영 상태가 존재할 수 있다.
- Inventory 준비 검증은 Inventory 설계 이후 별도 ADR에서 결정한다.
