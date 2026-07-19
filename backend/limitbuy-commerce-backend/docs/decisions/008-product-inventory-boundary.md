# ADR-008 Product·Inventory 경계

## 상태

승인

## 배경

Product와 Inventory가 서로의 Repository나 내부 Service를 사용하면 모듈 경계가 무너지고 순환 의존이 발생할 수 있다.
Inventory 동시성과 재고 변경은 개발자가 직접 설계하는 보호 영역이다.

## 결정

- Product는 상품 기본 정보, 가격, 상태와 Category를 소유한다.
- Inventory는 재고 수량과 재고 변경을 소유한다.
- Product에 `stock` 필드를 두지 않는다.
- 두 모듈은 서로의 Repository와 공개되지 않은 내부 Service에 접근하지 않는다.
- 모듈 간 협력은 외부 공개용 Application Service 또는 Facade와 전용 DTO를 사용한다.
- 모듈 경계를 넘어 JPA Entity를 전달하지 않는다.
- Product 등록과 초기 Inventory 등록을 하나의 트랜잭션으로 묶지 않는다.
- Product는 `DRAFT`로 등록하고 Inventory는 별도로 등록한다.
- 첫 버전의 `ON_SALE` 전환에서는 Inventory 등록 여부를 검증하지 않는다.
- Product 단계에서는 Inventory 공개 인터페이스를 구현하지 않고 제안만 할 수 있다.

## 대안

- Product가 Inventory Repository를 직접 사용
- Inventory가 Product Repository를 직접 사용
- Product 등록과 초기 재고 등록을 하나의 로컬 트랜잭션으로 처리
- 판매 시작 시 Inventory 준비를 필수 검증

## 결과

- Product 1차 구현이 Inventory 보호 영역을 침범하지 않는다.
- Product와 Inventory를 독립적으로 개발하고 테스트할 수 있다.
- 초기 운영 절차는 Product 등록, Inventory 등록, 판매 준비, 판매 시작 순서다.
- 판매 준비 누락을 애플리케이션이 차단하지 못하는 한계가 있다.
- Inventory 공개 인터페이스와 판매 준비 검증은 Inventory 설계 이후 별도 ADR에서 결정한다.
