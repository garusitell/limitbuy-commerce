# Product·Category API 명세 및 구현 현황

## 공통 규칙

- 모든 응답은 프로젝트 공통 `ApiResponse<T>`로 감싼다.
- 일반 사용자 상품 API는 `ON_SALE` 상품만 공개한다.
- `GET /api/products`와 그 하위 경로는 Access Token 쿠키가 없으면 익명으로 접근할 수 있다. 잘못된 `accessToken` 쿠키를 제출하면 401 응답을 반환한다.
- `/api/admin/products`와 그 하위 경로의 모든 HTTP 메서드는 `ROLE_ADMIN` 권한이 필요하다. 익명 요청은 401, `ROLE_USER` 요청은 403 응답을 반환한다.
- 인증·인가 실패 응답은 `CommonErrorCode`를 사용한 공통 `ApiResponse` JSON 형식이다.
- HTTP Request DTO, Application Command와 Response DTO를 분리한다.
- Application Command의 non-null은 내부 계약이며 공개 Business 오류로 정의하지 않는다.
- Product HTTP Controller, Request DTO, Application Command와 Response DTO가 구현됐다.
- 가격은 KRW 원 단위 정수로 전달한다.
- 재고 정보는 이번 API 응답에 포함하지 않는다.

## 일반 사용자 Product API

### 상품 목록

```http
GET /api/products?categoryId={categoryId}&keyword={keyword}&page={page}&size={size}
```

- `ON_SALE` 상품만 조회한다.
- Category와 상품명 키워드로 필터링할 수 있다.
- 검색어는 앞뒤 공백을 제거하고, 빈 값은 필터 없음으로 처리하며, 정규화 후 최대 200자까지 허용한다.
- 기본 정렬은 `createdAt DESC, id DESC`다.
- `Slice` 기반 응답을 사용하며 전체 건수는 제공하지 않는다.
- Product 목록을 조회한 뒤 Category 식별자를 모아 한 번에 조회하고 `Map`으로 결과를 조립한다. Testcontainers MySQL 검증에서 공개 `Slice`는 Product와 Category 총 2개 SQL을 사용했고 N+1이 발생하지 않았다.
- 가격 범위와 가격순 정렬은 첫 구현 이후 확장한다.

응답 항목:

- `id`
- `productNumber`
- `name`
- `price`
- `category`
- `representativeImageUrl`

### 상품 상세

```http
GET /api/products/{productId}
```

- `ON_SALE` 상품만 반환한다.
- `DRAFT`, `STOPPED` 또는 존재하지 않는 상품은 모두 `PRODUCT_NOT_FOUND` 404로 처리한다.
- 이미지가 없으면 `representativeImageUrl`은 `null`, 이미지 목록은 빈 목록이다.

응답 항목:

- `id`
- `productNumber`
- `name`
- `description`
- `price`
- `category`
- `representativeImageUrl`
- `images`

## 일반 사용자 Category API

현재 Category HTTP API는 구현되지 않았다.

### Category 목록

```http
GET /api/categories
```

- Category를 이름 오름차순으로 반환한다.

## 관리자 Product API

### Product 등록

```http
POST /api/admin/products
```

Request: `ProductCreateRequest`

- `name`
- `description`
- `price`
- `categoryId`

규칙:

- 상태를 입력받지 않는다.
- 생성 상태는 항상 `DRAFT`다.
- `description`은 앞뒤 공백을 제거하고 빈 문자열은 `null`로 정규화하며, 정규화 후 최대 10,000자까지 허용한다.
- 응답 HTTP 상태는 `201 Created`다.

Application Service 등록 결과: `ProductCreateResult`

- `id`
- `productNumber`
- `status`

`productNumber`는 DB 저장 후 할당된 `id`에서 `PRD-{id}` 형식으로 파생한 화면 표시용 번호다.

### 관리자 Product 목록

```http
GET /api/admin/products?status={status}&page={page}&size={size}
```

- 모든 상태를 조회할 수 있다.
- 상태 필터를 지원한다.
- `Page`를 사용하고 전체 건수를 제공한다.
- 기본 정렬은 `createdAt DESC, id DESC`다.
- Product의 Category 식별자를 모아 한 번에 조회하고 `Map`으로 결과를 조립한다. Testcontainers MySQL 검증에서 관리자 `Page`는 Product, count, Category 총 3개 SQL을 사용했고 N+1이 발생하지 않았다.

### 관리자 Product 상세

```http
GET /api/admin/products/{productId}
```

- 모든 상태를 조회할 수 있다.

### Product 전체 수정

```http
PUT /api/admin/products/{productId}
```

Request: `ProductUpdateRequest`

- `name`
- `description`
- `price`
- `categoryId`

- 상품명, 설명, 가격, Category를 하나의 요청으로 전체 변경한다.
- 모든 입력을 검증·정규화한 후 대입하여, 검증 실패 시 기존 값을 부분적으로 변경하지 않는다.
- 동시성 버전 검사는 사용하지 않으며, 단일 관리자 기준의 마지막 요청 우선 방식이다.

### 판매 상태 변경

```http
POST /api/admin/products/{productId}/sales
```

Request: `ProductSalesRequest`

- `action`: `START` 또는 `STOP`
- `START`는 `DRAFT` 또는 `STOPPED`를 `ON_SALE`로 변경하고, 이미 `ON_SALE`이면 멱등 성공한다.
- `STOP`은 `DRAFT` 또는 `ON_SALE`을 `STOPPED`로 변경하고, 이미 `STOPPED`이면 멱등 성공한다.
- 첫 버전에서는 Inventory 등록 여부를 확인하지 않는다.

Product Hard Delete API는 제공하지 않는다.

## 관리자 ProductImage API

현재 ProductImage API와 영속화는 구현되지 않았다. Product 목록·상세 응답은 대표 이미지 URL을 `null`, 이미지 목록을 빈 목록으로 반환한다.

### 이미지 추가

```http
POST /api/admin/products/{productId}/images
```

Request: `ProductImageCreateRequest`

- `imageUrl`
- `displayOrder`

### 이미지 삭제

```http
DELETE /api/admin/products/{productId}/images/{imageId}
```

- DB의 ProductImage만 삭제한다.
- 외부 스토리지 파일 삭제는 수행하지 않는다.

### 이미지 전체 순서 변경

```http
PUT /api/admin/products/{productId}/images/order
```

Request: `ProductImageOrderUpdateRequest`

- 해당 Product의 모든 `imageId`와 변경할 `displayOrder`를 전달한다.
- 누락되거나 중복된 이미지 ID가 있으면 거부한다.
- 중복된 `displayOrder`가 있으면 거부한다.
- 다른 Product의 이미지가 포함되면 거부한다.

## 관리자 Category API

현재 관리자 Category HTTP API는 구현되지 않았다.

### Category 등록

```http
POST /api/admin/categories
```

Request: `CategoryCreateRequest`

- `name`

### Category 이름 수정

```http
PATCH /api/admin/categories/{categoryId}
```

Request: `CategoryUpdateRequest`

- `name`

### Category 삭제

```http
DELETE /api/admin/categories/{categoryId}
```

- 소속 Product가 없을 때만 Hard Delete한다.
- 소속 Product가 있으면 `CATEGORY_HAS_PRODUCTS`로 실패한다.

## Product DTO

Request:

- `ProductCreateRequest`
- `ProductUpdateRequest`
- `ProductSalesRequest`

Response:

- `ProductCreateResponse`
- `ProductListResponse`
- `ProductListItemResponse`
- `ProductDetailResponse`
- `AdminProductListResponse`
- `AdminProductListItemResponse`
- `AdminProductDetailResponse`
- `CategorySummaryResponse`
- `ProductImageResponse`

Application Result:

- `ProductCreateResult`

아래 ProductImage·Category DTO는 해당 API를 구현할 때 추가할 예정이다.

- `ProductImageCreateRequest`
- `ProductImageOrderUpdateRequest`
- `ProductImageOrderItem`
- `CategoryCreateRequest`
- `CategoryUpdateRequest`
- `CategoryResponse`

## 예상 오류

- `PRODUCT_NOT_FOUND`: 404
- `INVALID_PRODUCT_NAME`: 400
- `INVALID_PRODUCT_DESCRIPTION`: 400
- `INVALID_PRODUCT_PRICE`: 400
- `INVALID_PRODUCT_CATEGORY`: 400
- `INVALID_PRODUCT_SEARCH_KEYWORD`: 400
- `CATEGORY_NOT_FOUND`: 404
- `DUPLICATE_CATEGORY_NAME`: 409
- `INVALID_CATEGORY_NAME`: 400
- `CATEGORY_HAS_PRODUCTS`: 409
- `PRODUCT_IMAGE_NOT_FOUND`: 404
- `INVALID_PRODUCT_IMAGE_URL`: 400
- `INVALID_IMAGE_DISPLAY_ORDER`: 400
- `DUPLICATE_IMAGE_DISPLAY_ORDER`: 409
- `INVALID_IMAGE_ORDER_REQUEST`: 400
- `IMAGE_NOT_BELONG_TO_PRODUCT`: 400

## 첫 버전 제외 범위

- Product Hard Delete
- 가격 범위 필터와 가격순 정렬
- 커서 기반 페이지네이션
- 상품 옵션과 ProductVariant
- 재고 수량 응답
- 판매 시작 시 Inventory 준비 검증
- 관리자 Audit Log
- 외부 이미지 스토리지 정합성
