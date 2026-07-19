# Product·Category API 명세 초안

## 공통 규칙

- 모든 응답은 프로젝트 공통 `ApiResponse<T>`로 감싼다.
- 일반 사용자 상품 API는 `ON_SALE` 상품만 공개한다.
- 관리자 API는 ADMIN 권한을 요구한다.
- HTTP Request DTO, Application Command와 Response DTO를 분리한다.
- Application Command의 non-null은 내부 계약이며 공개 Business 오류로 정의하지 않는다.
- 현재 Product Application Service와 Command는 구현됐지만 HTTP Controller와 Request DTO는 아직 구현되지 않았다.
- 가격은 KRW 원 단위 정수로 전달한다.
- 재고 정보는 이번 API 응답에 포함하지 않는다.

## 일반 사용자 Product API

### 상품 목록

```http
GET /api/products?categoryId={categoryId}&keyword={keyword}&page={page}&size={size}
```

- `ON_SALE` 상품만 조회한다.
- Category와 상품명 키워드로 필터링할 수 있다.
- 기본 정렬은 `createdAt DESC, id DESC`다.
- `Slice` 기반 응답을 사용하며 전체 건수는 제공하지 않는다.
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

Application Service 등록 결과: `ProductCreateResult`

- `id`
- `productNumber`
- `status`

`productNumber`는 생성된 `id`에서 `PRD-{id}` 형식으로 파생한 화면 표시용 번호다.

### 관리자 Product 목록

```http
GET /api/admin/products?status={status}&page={page}&size={size}
```

- 모든 상태를 조회할 수 있다.
- 상태 필터를 지원한다.
- `Page`를 사용하고 전체 건수를 제공한다.
- 기본 정렬은 `createdAt DESC, id DESC`다.

### 관리자 Product 상세

```http
GET /api/admin/products/{productId}
```

- 모든 상태를 조회할 수 있다.

### Product 기본 정보 수정

```http
PATCH /api/admin/products/{productId}
```

Request: `ProductUpdateRequest`

- `name`
- `description`
- `categoryId`

가격은 이 API에서 변경하지 않는다.

### 가격 변경

```http
PATCH /api/admin/products/{productId}/price
```

Request: `ProductPriceUpdateRequest`

- `price`

가격은 1원 이상이어야 한다.

### 판매 시작

```http
POST /api/admin/products/{productId}/sales/start
```

- `DRAFT` 또는 `STOPPED` 상품을 `ON_SALE`로 전환한다.
- 이미 `ON_SALE`이면 멱등 성공한다.
- 첫 버전에서는 Inventory 등록 여부를 확인하지 않는다.

### 판매 중지

```http
POST /api/admin/products/{productId}/sales/stop
```

- `DRAFT` 또는 `ON_SALE` 상품을 `STOPPED`로 전환한다.
- 이미 `STOPPED`이면 멱등 성공한다.

Product Hard Delete API는 제공하지 않는다.

## 관리자 ProductImage API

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

## 예상 DTO

Request:

- `ProductCreateRequest`
- `ProductUpdateRequest`
- `ProductPriceUpdateRequest`
- `ProductImageCreateRequest`
- `ProductImageOrderUpdateRequest`
- `ProductImageOrderItem`
- `CategoryCreateRequest`
- `CategoryUpdateRequest`

Response:

- `ProductListResponse`
- `ProductDetailResponse`
- `AdminProductListResponse`
- `AdminProductDetailResponse`
- `ProductImageResponse`
- `CategoryResponse`
- `SliceResponse<T>`
- `PageResponse<T>`

Application Result:

- `ProductCreateResult`

## 예상 오류

- `PRODUCT_NOT_FOUND`: 404
- `INVALID_PRODUCT_NAME`: 400
- `INVALID_PRODUCT_PRICE`: 400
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
