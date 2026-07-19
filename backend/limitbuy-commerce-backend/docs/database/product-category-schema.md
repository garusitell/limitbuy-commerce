# Product·Category 스키마 초안

## 문서 상태

이 문서는 Flyway 파일을 만들기 전의 스키마 초안이다.
실제 Migration 버전과 아직 미확정된 문자열 길이는 구현 계획 승인 시 확정한다.
로컬 개발 DB의 `products` 테이블은 데이터가 0행인 상태에서 `product_code` 컬럼과 관련 Unique 인덱스를 제거했다.
이 변경을 위한 Flyway Migration은 아직 작성하지 않았다.

## 관계

```text
Category 1 ─── N Product 1 ─── N ProductImage
```

- Product는 Category 하나를 필수로 참조한다.
- Product와 Category의 JPA 연관관계는 LAZY다.
- Product는 Category 생명주기를 관리하지 않으며 Cascade를 사용하지 않는다.
- ProductImage는 Product와 JPA 연관관계를 가진다.
- Product에는 재고 컬럼을 두지 않는다.

## categories

```sql
CREATE TABLE categories (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_categories_name UNIQUE (name)
);
```

규칙:

- Category 이름은 시스템 전체에서 유일하다.
- 소속 Product가 존재하면 외래 키로도 삭제를 제한한다.
- Category 이름 길이 100자는 스키마 초안이며 구현 전에 최종 승인한다.

## products

```sql
CREATE TABLE products (
  id BIGINT NOT NULL AUTO_INCREMENT,
  category_id BIGINT NOT NULL,
  name VARCHAR(200) NOT NULL,
  description TEXT NULL,
  price BIGINT NOT NULL,
  status VARCHAR(20) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT fk_products_category
    FOREIGN KEY (category_id) REFERENCES categories (id)
    ON DELETE RESTRICT,
  CONSTRAINT chk_products_price CHECK (price >= 1)
);
```

규칙:

- `id`는 `BIGINT AUTO_INCREMENT`이며 Product의 `Long` IDENTITY 기술 식별자에 대응한다.
- 화면 표시용 `productNumber`는 `id`에서 `PRD-{id}` 형식으로 파생하며 별도 컬럼에 저장하지 않는다.
- `description`은 `NULL`을 허용한다.
- `price`는 Product 가격이므로 1 이상이다.
- `status`는 Enum 이름을 문자열로 저장한다.
- Product Hard Delete와 Soft Delete 컬럼은 제공하지 않는다.
- Product 이름 길이는 200자로 확정됐다.

추천 인덱스:

```sql
CREATE INDEX idx_products_status_created_id
  ON products (status, created_at DESC, id DESC);

CREATE INDEX idx_products_category_status_created_id
  ON products (category_id, status, created_at DESC, id DESC);
```

상품명 부분 검색은 데이터와 실행 계획을 측정한 뒤 별도 인덱스 또는 검색 방식을 결정한다.

## product_images

```sql
CREATE TABLE product_images (
  id BIGINT NOT NULL AUTO_INCREMENT,
  product_id BIGINT NOT NULL,
  image_url VARCHAR(2048) NOT NULL,
  display_order INT NOT NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT fk_product_images_product
    FOREIGN KEY (product_id) REFERENCES products (id)
    ON DELETE RESTRICT,
  CONSTRAINT uk_product_images_display_order
    UNIQUE (product_id, display_order),
  CONSTRAINT chk_product_images_display_order
    CHECK (display_order >= 0)
);
```

규칙:

- URL 문자열만 저장한다.
- Product 안에서 `display_order`는 유일하다.
- 가장 낮은 `display_order`가 대표 이미지다.
- ProductImage는 개별 Hard Delete를 허용한다.
- 전체 순서 변경 중 Unique 제약과 충돌하지 않도록 갱신 전략을 구현 전에 정한다.

## JPA 매핑 방향

- `Money`는 `@Embedded`로 사용하며 `amount`를 Product의 `price` 컬럼에 매핑한다.
- `ProductStatus`는 `EnumType.STRING`으로 저장한다.
- ProductImage는 Product에 대한 `ManyToOne` 연관관계를 가진다.
- Product 목록 조회에서 이미지 연관관계로 인한 N+1이 발생하지 않도록 전용 조회 쿼리를 사용한다.
- `createdAt`, `updatedAt`은 JPA Auditing으로 관리한다.

## Flyway 계획

- 실제 파일은 구현 승인 후 생성한다.
- 파일명 후보는 `V{next}__create_product_category_tables.sql`이다.
- 기존 Migration을 확인한 뒤 `{next}`를 확정한다.
- 한 번 적용된 Migration은 수정하지 않고 새로운 Migration을 추가한다.
