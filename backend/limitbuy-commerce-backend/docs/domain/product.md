# 상품 도메인

## 책임

- 상품 식별자와 화면 표시용 번호
- 상품명과 설명
- 가격
- 판매 상태
- 카테고리 소속
- 상품 이미지

## 포함하지 않는 책임

- 재고 수량과 재고 변경
- 주문
- 결제
- 쿠폰 발급
- 상품 옵션과 ProductVariant
- 판매자 SKU
- 브랜드와 출시일

## Product 필드

- `id`
- `name`
- `description`
- `price`
- `status`
- `category`
- `createdAt`
- `updatedAt`

`createdAt`과 `updatedAt`은 JPA Auditing으로 관리한다.

## 상품 식별자

- `id`는 IDENTITY 전략으로 생성하는 `Long` 타입의 기술 식별자다.
- 화면 표시용 `productNumber`는 DB 저장 후 할당된 `id`에서 `PRD-{id}` 형식으로 파생하며 저장하지 않는다.
- 전역 수동 `productCode`는 사용하지 않는다.
- Category는 변경될 수 있으므로 `productNumber`에 포함하지 않는다.
- 판매자 SKU는 향후 Store와 ProductVariant를 설계할 때 별도로 결정한다.

## 상품 기본 정보

- 상품명은 필수이며, 앞뒤 공백을 제거한 뒤 1자 이상 200자 이하여야 한다.
- 상품명 중복은 허용한다.
- 설명은 선택값이며 DB에 `null`을 허용한다.
- 설명은 앞뒤 공백을 제거하고, 빈 설명은 `null`로 정규화한다.
- 설명은 정규화 후 최대 10,000자다.
- Product는 Category 하나에 반드시 소속된다.
- 판매 상태와 관계없이 Category를 변경할 수 있으며, `null`로 변경할 수 없다.
- Product와 Category의 연관관계는 LAZY로 조회한다.
- Product는 Category 생명주기를 관리하지 않으며 Cascade를 사용하지 않는다.

## 가격

- 도메인 내부에서는 `long` 값을 가지는 `Money` 값 객체를 사용한다.
- 통화는 KRW로 고정한다.
- `Money`는 0 이상을 허용한다.
- Product의 생성 가격과 변경 가격은 1원 이상이어야 한다.
- API에서는 정수 금액을 사용하고 DB에는 `BIGINT`로 저장한다.

## 판매 상태

Product는 항상 `DRAFT` 상태로 생성한다. 생성 요청에서 상태를 받지 않는다.

상태는 다음 세 가지다.

- `DRAFT`
- `ON_SALE`
- `STOPPED`

허용하는 상태 전이는 다음과 같다.

- `DRAFT` → `ON_SALE`
- `DRAFT` → `STOPPED`
- `ON_SALE` → `STOPPED`
- `STOPPED` → `ON_SALE`

허용하지 않는 상태 전이는 다음과 같다.

- `ON_SALE` → `DRAFT`
- `STOPPED` → `DRAFT`

동일 상태 명령은 멱등하게 처리한다.

- 이미 `ON_SALE`인 상품의 판매 시작 요청은 성공한다.
- 이미 `STOPPED`인 상품의 판매 중지 요청은 성공한다.

`SOLD_OUT`은 ProductStatus에 포함하지 않는다. 품절 여부는 Inventory가 담당한다.

## 조회 규칙

- 일반 사용자 목록에는 `ON_SALE` 상품만 노출한다.
- 일반 사용자가 `DRAFT` 또는 `STOPPED` 상품 상세를 요청하면 `PRODUCT_NOT_FOUND`와 같은 404 응답을 반환한다.
- 관리자는 모든 상태의 상품을 조회할 수 있다.
- 검색어는 앞뒤 공백을 제거하고, 빈 값은 필터 없음으로 처리하며, 정규화 후 최대 200자다.
- 공개 목록은 `Slice`, 관리자 목록은 선택적 상태 필터와 `Page`를 사용한다.
- 목록 조회에서 Product의 Category 식별자를 모아 한 번에 조회한 뒤 `Map`으로 조립한다. Testcontainers MySQL 기준 공개 `Slice`는 2개, 관리자 `Page`는 3개 SQL을 사용하며 N+1이 발생하지 않았다.

## 변경 규칙

- 전체 수정은 상품명, 설명, 가격, Category를 하나의 요청으로 받는다.
- 모든 변경값을 검증·정규화한 후 대입하며, 검증이 실패하면 기존 상태를 유지한다.
- 현재는 단일 관리자를 기준으로 동시성 버전 검사 없이 마지막 요청 우선 방식을 사용한다.

## 삭제 정책

- Product Hard Delete API를 제공하지 않는다.
- 첫 버전에서는 Soft Delete 필드를 사용하지 않는다.
- 상품 제거 요구는 `STOPPED` 상태 변경으로 표현한다.
- API와 화면에서는 이를 삭제가 아니라 판매 중지로 표현한다.

## ProductImage

ProductImage는 Product와 JPA 연관관계를 가지는 별도 Entity로 설계한다.

현재 ProductImage Entity와 API는 구현되지 않았다. Product 조회 응답에서는 대표 이미지 URL을 `null`, 이미지 목록을 빈 목록으로 반환하는 placeholder만 제공한다.

필드는 다음과 같다.

- `id`
- `product`
- `imageUrl`
- `displayOrder`
- `createdAt`

규칙은 다음과 같다.

- 이미지 파일은 DB에 저장하지 않고 URL만 저장한다.
- `imageUrl`은 URL 형식만 검증한다.
- 같은 Product 내부에서 `displayOrder`는 중복될 수 없다.
- 가장 낮은 `displayOrder`의 이미지를 대표 이미지로 사용한다.
- 이미지 순서 변경 요청은 해당 Product의 전체 이미지와 전체 순서를 한 번에 전달한다.
- 이미지가 없어도 Product 등록과 판매를 허용한다.
- 이미지가 없으면 대표 이미지 URL은 `null`이다.
- 외부 스토리지 파일 삭제 정합성은 첫 버전 범위에서 제외한다.

## Inventory 경계

- Product에 `stock` 필드를 두지 않는다.
- Product는 상품 기본 정보, 가격, 상태와 Category를 소유한다.
- Inventory는 재고 수량과 재고 변경을 소유한다.
- 첫 버전의 판매 시작에서는 Inventory 등록 여부를 검증하지 않는다.
- Product 구현 과정에서 Inventory 프로덕션 코드를 생성하거나 수정하지 않는다.
- Inventory 공개 인터페이스와 판매 준비 검증은 Inventory 설계 이후 별도 ADR에서 결정한다.
