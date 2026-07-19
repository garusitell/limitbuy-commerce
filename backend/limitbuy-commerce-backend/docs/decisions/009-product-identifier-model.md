# ADR-009 Product 식별자 모델

## 상태

승인

## 배경

Product의 기술 식별자, 화면 표시용 번호와 판매자 재고 관리용 식별자는 목적이 다르다.
첫 버전에서는 Store와 ProductVariant가 없으므로 전역 수동 상품 코드를 Product가 직접 소유할 필요가 없다.

## 결정

- Product의 기술 식별자는 `Long` 타입의 `id`이며 IDENTITY 전략으로 생성한다.
- 화면 표시용 `productNumber`는 생성된 `id`로부터 `PRD-{id}` 형식으로 파생한다.
- `productNumber`는 DB에 저장하지 않는다.
- 전역 수동 `productCode`는 Product 모델과 등록 입력에서 제거한다.
- Category는 변경될 수 있으므로 `productNumber`에 포함하지 않는다.
- 판매자 SKU(`sellerSku`)는 향후 Store와 ProductVariant를 설계할 때 별도로 결정한다.

## 대안

- 전역 수동 `productCode`: 업무 의미를 담을 수 있지만 입력·정규화 정책과 전역 유일성 관리가 필요하다.
- Category와 `id` 조합: 분류를 번호에 드러낼 수 있지만 Category 변경이 식별자에 영향을 주고 두 모델을 결합한다.
- 별도 UUID/ULID 또는 영속 `productNumber`: 생성 시점을 분리하거나 독립 번호 정책을 둘 수 있지만 별도 저장·인덱스와 식별자 관리 복잡도가 생긴다.

## 결과

- Category를 변경해도 Product의 기술 식별자와 화면 표시용 번호는 유지된다.
- `productNumber`는 Product 저장 후 생성된 `id`로 만들며 등록 결과에서 제공한다.
- 첫 버전 Product는 판매자 SKU를 제공하지 않는다.
