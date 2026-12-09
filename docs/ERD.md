# 도서관리 시스템 ERD (5차: 사용자·관리자)

Spring Boot 백엔드(`library-backend`) 기준의 데이터 구조와 API입니다. 처음에는 4차(json-server) 구조를 바탕으로 설계했고,
이후 팀 결정에 따라 갱신했습니다(최종 갱신 2026-12-09).

| 역할 | 기능 |
|---|---|
| 사용자 (USER) | 도서 좋아요(좋아요 수 확인), 즐겨찾기, 후기 작성·수정·삭제, 대여·반납 |
| 관리자 (ADMIN) | 도서 등록·수정·삭제, AI 표지 생성·적용, 모든 후기 수정·삭제(도서 상세 화면에서), 관리자 페이지(요약 통계·전체 대여 현황) |

## 설계 방향

| 결정 | 이유 |
|---|---|
| 사용자와 관리자를 **한 테이블(`users`)** 에 두고 `role`로 구분 | 로그인 로직이 같고, 로그인 API가 하나로 끝납니다. |
| **좋아요(`likes`)와 즐겨찾기(`favorites`)를 별도 테이블**로 분리 | 좋아요는 "도서의 인기(수)", 즐겨찾기는 "내가 모아 보는 목록"으로 쓰임이 다릅니다. 한 테이블에 `type`으로 합치면 집계·조회 조건이 매번 붙습니다. |
| 좋아요 수는 **저장하지 않고 `COUNT`로 계산** | `books`에 `like_count`를 두면 좋아요/취소 때마다 두 곳을 맞춰야 합니다. 데이터가 적은 미니 프로젝트에서는 계산으로 충분합니다. |
| 대여는 **도서 1권 = 실물 1권**으로 단순화 | `returned_at`이 비어 있는 대여 기록이 있으면 "대여 중"입니다. 재고 수량 컬럼이 필요 없습니다. |
| AI 표지 후보 3장은 **저장하지 않음** | 선택한 1장만 `books.cover_image_url`에 저장하는 현재 방식을 유지합니다. |
| 회원 탈퇴는 **행을 지우지 않고 탈퇴 처리**(소프트 삭제) | 탈퇴해도 좋아요 수와 후기가 남아야 합니다. `deleted_at`을 기록하고 이메일·이름·비밀번호를 지워 개인정보만 없앱니다. |
| 도서 삭제도 **행을 지우지 않고 삭제 처리**(소프트 삭제) | 삭제된 도서의 대여 이력·후기·좋아요 기록을 남깁니다. `deleted_at`을 기록하고, 목록·검색에서는 빼고 대여·좋아요·즐겨찾기·새 후기 작성은 막습니다. 상세 페이지는 "삭제된 도서"로 표시해 남은 기록을 볼 수 있게 합니다. |
| 후기에는 **별점이 없고**, 한 사람이 같은 도서에 **여러 개** 쓸 수 있음 | 팀 결정. 후기는 내용(2000자 이내)만 가집니다. |
| 후기 관리는 **도서 상세 화면에서** | 관리자는 도서 상세의 후기 목록에서 모든 후기에 수정·삭제 버튼이 보입니다. 그래서 전체 후기 관리 API(`/admin/reviews`)는 만들지 않았습니다. |
| **관리자 페이지는 대시보드 용도** | 처음에는 관리자 페이지를 두지 않기로 했으나, 이후 요약 통계(전체 도서·대여 중·연체·활성 회원 수)와 전체 대여 현황을 보는 관리자 페이지를 추가했습니다. 도서 관리는 일반 화면에서 권한 있는 버튼으로 합니다. |
| 도서 목록은 **서버에서 페이지 단위로** 조회 | 표지(base64)가 목록 응답에 들어 있어 전체를 받으면 매우 무겁습니다. 정렬·검색·즐겨찾기 필터·페이지 자르기를 모두 서버가 합니다. |
| 에러 응답은 **`{ status, code, message }` 한 가지 형식** | 화면은 `message`를 그대로 보여 주고, 분기는 문구가 아니라 `code`로 합니다. 문구를 바꿔도 프론트 분기가 깨지지 않습니다. |

## ERD

```mermaid
erDiagram
    USERS ||--o{ LIKES : "누른다"
    BOOKS ||--o{ LIKES : "받는다"
    USERS ||--o{ FAVORITES : "담는다"
    BOOKS ||--o{ FAVORITES : "담긴다"
    USERS ||--o{ REVIEWS : "작성한다"
    BOOKS ||--o{ REVIEWS : "달린다"
    USERS ||--o{ RENTALS : "빌린다"
    BOOKS ||--o{ RENTALS : "대여된다"

    USERS {
        bigint   id PK "사용자 id"
        varchar  email UK "로그인 아이디"
        varchar  password "비밀번호 해시"
        varchar  name "이름, 50자 이내"
        varchar  role "USER | ADMIN (기본 USER)"
        datetime created_at "가입일"
        datetime updated_at "수정일"
        datetime deleted_at "탈퇴일 (NULL이면 활성 회원)"
    }

    BOOKS {
        bigint   id PK "도서 id"
        varchar  title "제목, 100자 이내"
        varchar  author "저자, 50자 이내"
        text     content "도서 내용"
        text     cover_image_url "표지 (base64 data URL), null 허용"
        datetime created_at "등록일"
        datetime updated_at "수정일"
        datetime deleted_at "삭제일 (NULL이면 활성 도서)"
    }

    LIKES {
        bigint   id PK "좋아요 id"
        bigint   user_id FK "users.id"
        bigint   book_id FK "books.id"
        datetime created_at "누른 시각"
    }

    FAVORITES {
        bigint   id PK "즐겨찾기 id"
        bigint   user_id FK "users.id"
        bigint   book_id FK "books.id"
        datetime created_at "담은 시각"
    }

    REVIEWS {
        bigint   id PK "후기 id"
        bigint   user_id FK "작성자 (users.id)"
        bigint   book_id FK "books.id"
        varchar  content "후기 내용, varchar(2000)"
        datetime created_at "작성일"
        datetime updated_at "수정일"
    }

    RENTALS {
        bigint   id PK "대여 id"
        bigint   user_id FK "빌린 사람 (users.id)"
        bigint   book_id FK "books.id"
        datetime rented_at "대여일"
        datetime due_at "반납 예정일 (대여일 + 14일)"
        datetime returned_at "실제 반납일, null이면 대여 중"
        bigint   active_book_id UK "대여 중일 때만 book_id, 반납하면 null"
    }
```

### 관계

| 관계 | 카디널리티 | 설명 |
|---|---|---|
| USERS – LIKES – BOOKS | N : M | 사용자는 여러 도서에 좋아요, 도서는 여러 사용자에게 좋아요를 받음 |
| USERS – FAVORITES – BOOKS | N : M | 즐겨찾기 연결 테이블 |
| USERS – REVIEWS – BOOKS | N : M | 후기는 사용자·도서를 잇고 내용을 가짐. 같은 사용자가 같은 도서에 여러 개 작성 가능 |
| USERS – RENTALS – BOOKS | N : M | 대여 이력. 같은 사용자가 같은 도서를 여러 번 빌릴 수 있음 |

### 제약 조건과 규칙

| 대상 | 규칙 |
|---|---|
| `users.email` | UNIQUE |
| 외래키(FK) | `likes`만 JPA 연관관계(`@ManyToOne`)라 DB에 FK 제약이 생김. `favorites`·`reviews`·`rentals`의 `user_id`·`book_id`는 id 값만 저장하는 논리적 FK(DB 제약 없음, 서비스에서 존재 여부 검사) |
| `users.role` | `USER`, `ADMIN` 중 하나, 기본값 `USER` |
| `likes (user_id, book_id)` | UNIQUE: 한 도서에 좋아요 한 번 |
| `favorites (user_id, book_id)` | UNIQUE: 같은 도서 중복 즐겨찾기 방지 |
| `reviews.content` | 1 ~ 2000자 (공백만 입력 불가) |
| `rentals` | 한 도서에 `returned_at IS NULL`인 기록은 최대 1개 (이미 대여 중이면 대여 불가). 서버에서 먼저 검사하고, 동시 요청은 DB의 `active_book_id` UNIQUE 제약으로 막음(대여 중에만 값이 있고 반납하면 null이라 반납된 기록은 여러 개 가능) |
| `rentals` | 사용자당 동시 대여 최대 3권. 대여는 USER만 가능 |
| `rentals.due_at` | 대여일 + 14일. `returned_at IS NULL AND due_at < 지금`이면 연체로 표시 |
| 도서 삭제 | 대여 중이면 삭제 불가(409). `books` 행은 남기고 `deleted_at` 기록 (소프트 삭제) |
| 도서 삭제 후 데이터 | rentals·reviews·likes **유지** (대여 이력에서 도서 정보 표시). favorites 삭제 |
| 삭제된 도서 | 목록·검색·좋아요순·즐겨찾기 보기에서 제외. 상세 조회는 가능(`deleted: true`, `rentable: false`), 후기 목록도 그대로 보임. 수정·삭제·대여·좋아요·즐겨찾기·새 후기 작성은 404(`BOOK_NOT_FOUND`). 기존 후기 수정·삭제는 가능. 중복 검사와 관리자 "전체 도서" 수에서 제외 |
| 회원 탈퇴 | 대여 중이면 탈퇴 불가(409). `users` 행은 남기고 `deleted_at` 기록, 이메일은 `deleted_{id}@withdrawn.local`, 이름은 `탈퇴한 회원`, 비밀번호는 임의 값으로 교체 (같은 이메일로 재가입 가능) |
| 회원 탈퇴 후 데이터 | likes·reviews **유지** (좋아요 수 유지, 후기 작성자는 "탈퇴한 회원"으로 표시). favorites 삭제. 반납 완료된 rentals 이력 유지 |
| 탈퇴한 회원 | 로그인·내 정보 조회 불가 (`deleted_at IS NOT NULL`이면 없는 사용자로 취급) |

### 화면에 보여 줄 계산 값 (컬럼이 아님)

| 값 | 계산 |
|---|---|
| 좋아요 수 `likeCount` | `COUNT(likes WHERE book_id = ?)` |
| 내가 좋아요 했는지 `liked` | 로그인 사용자의 `likes` 존재 여부 |
| 대여 가능 여부 `rentable` | 삭제되지 않았고, 해당 도서에 `returned_at IS NULL` 대여가 없으면 true |
| 삭제 여부 `deleted` | `deleted_at IS NOT NULL` |
| 즐겨찾기 여부 | 응답 필드가 아니라 화면이 `GET /users/me/favorites`의 `bookId` 목록으로 판단 |
| 후기 수 | 응답 필드가 아니라 화면이 후기 목록(`GET /books/{id}/reviews`) 개수로 표시 |

### 4차(json-server)에서 바뀐 점

| 4차 | 5차 | 변경 |
|---|---|---|
| `db.json`의 `books` | `books` 테이블 (+ `deleted_at`) | 이동 |
| localStorage `library_favorites` | `favorites` 테이블 | 이동 |
| (없음) | `users`, `likes`, `reviews`, `rentals` | 추가 |

`library-backend/src/main/resources/db.json`은 이제 백엔드 첫 실행 때 도서를 채우는 시드 데이터로만 쓰입니다.

## 권한 표

| 기능 | 비로그인 | USER | ADMIN |
|---|:-:|:-:|:-:|
| 도서 목록·검색·상세, 좋아요 수·후기 보기 | O | O | O |
| 좋아요 누르기·취소 | X | O | X |
| 즐겨찾기 추가·삭제·목록 | X | O | X |
| 후기 작성 | X | O | X |
| 후기 수정·삭제 | X | 본인 후기만 | O (전체) |
| 대여·반납·내 대여 목록 | X | O | X |
| 내 정보 수정·비밀번호 변경·탈퇴 | X | O | O |
| 도서 등록·수정·삭제 | X | X | O |
| AI 표지 생성·적용 | X | X | O |
| 관리자 페이지 (요약 통계·전체 대여 현황) | X | X | O |

## API 엔드포인트

기존 Notion 문서의 도서 API(목록·상세·등록·수정·삭제·표지·중복 검사)는 URL을 유지하고, 등록·수정·삭제·표지를 **ADMIN 전용**으로 바꿉니다.

번호는 코드 주석(`// 13. 좋아요 등록` 등)과 같습니다. Notion "4. ERD"는 비밀번호 변경을 5번에 넣어 번호가 다릅니다(예: 이 문서 13번 = Notion 14번).

| 번호 | 분류 | 기능 | 메서드 | URL | 사용 테이블 | 권한 |
|---|---|---|---|---|---|---|
| 1 | 인증 | 회원가입 | POST | `/auth/signup` | USERS | 누구나 |
| 2 | 인증 | 로그인 | POST | `/auth/login` | USERS | 누구나 |
| 3 | 인증 | 로그아웃 | POST | `/auth/logout` | - | 누구나 (세션이 있으면 종료, 204) |
| 4 | 인증 | 내 정보 조회 | GET | `/users/me` | USERS | 로그인 |
| 5 | 도서 | 목록 조회·검색·정렬·페이지 (`?keyword=&sort=latest\|updated\|title\|likes&page=0&size=8`) | GET | `/books` | BOOKS, LIKES | 누구나 |
| 5-1 | 도서 | 즐겨찾기한 도서만 (최근 즐겨찾기순, 페이지) | GET | `/books?favoriteOnly=true&page=0&size=8` | BOOKS, FAVORITES | USER |
| 6 | 도서 | 상세 조회 (`likeCount`, `liked`, `rentable`, `deleted`) | GET | `/books/{id}` | BOOKS, LIKES, RENTALS | 누구나 |
| 7 | 도서 | 도서 등록 | POST | `/books` | BOOKS | ADMIN |
| 8 | 도서 | 도서 수정 | PATCH | `/books/{id}` | BOOKS | ADMIN |
| 9 | 도서 | 도서 삭제 (소프트 삭제) | DELETE | `/books/{id}` | BOOKS.deleted_at, FAVORITES | ADMIN |
| 10 | 도서 | 도서 중복 검사 (등록·수정 화면에서 사용, 응답 `{ "duplicate": true \| false }`, 삭제된 도서는 제외) | GET | `/books?title=&content=` | BOOKS | 누구나 |
| 11 | 표지 | AI 표지 후보 생성 | POST | OpenAI `/v1/images/generations` | (저장 없음) | ADMIN |
| 12 | 표지 | 표지 선택·적용 | PATCH | `/books/{id}` | BOOKS.cover_image_url | ADMIN |
| 13 | 좋아요 | 좋아요 | POST | `/books/{id}/likes` | LIKES | USER |
| 14 | 좋아요 | 좋아요 취소 | DELETE | `/books/{id}/likes` | LIKES | USER |
| 15 | 즐겨찾기 | 내 즐겨찾기 목록 | GET | `/users/me/favorites` | FAVORITES, BOOKS | USER |
| 16 | 즐겨찾기 | 즐겨찾기 추가 | POST | `/books/{id}/favorites` | FAVORITES | USER |
| 17 | 즐겨찾기 | 즐겨찾기 삭제 | DELETE | `/books/{id}/favorites` | FAVORITES | USER |
| 18 | 후기 | 도서 후기 목록 | GET | `/books/{id}/reviews` | REVIEWS, USERS | 누구나 |
| 19 | 후기 | 후기 작성 | POST | `/books/{id}/reviews` | REVIEWS | USER |
| 20 | 후기 | 후기 수정 | PATCH | `/reviews/{id}` | REVIEWS | 작성자, ADMIN |
| 21 | 후기 | 후기 삭제 | DELETE | `/reviews/{id}` | REVIEWS | 작성자, ADMIN |
| ~~22~~ | 후기 | ~~전체 후기 관리 목록~~ (만들지 않음: 후기 관리는 도서 상세 화면에서) | - | - | - | - |
| 23 | 대여 | 도서 대여 | POST | `/books/{id}/rentals` | RENTALS | USER |
| 24 | 대여 | 도서 반납 | PATCH | `/rentals/{id}/return` | RENTALS.returned_at | 빌린 사람 |
| 25 | 대여 | 내 대여 목록 (대여 중·반납·연체) | GET | `/users/me/rentals` | RENTALS, BOOKS | USER |
| 26 | 회원 | 내 정보 수정 (이름·이메일) | PATCH | `/users/me` | USERS | 로그인 |
| 27 | 회원 | 비밀번호 변경 | PATCH | `/users/me/password` | USERS | 로그인 |
| 28 | 회원 | 회원 탈퇴 (소프트 삭제) | DELETE | `/users/me` | USERS, FAVORITES | 로그인 |
| 29 | 관리자 | 요약 통계 (전체 도서·대여 중·연체·활성 회원 수) | GET | `/admin/summary` | BOOKS, RENTALS, USERS | ADMIN |
| 30 | 관리자 | 전체 대여 현황 (`?status=RENTED\|OVERDUE\|RETURNED\|ALL`, 기본 RENTED) | GET | `/admin/rentals` | RENTALS, USERS, BOOKS | ADMIN |

### 주요 요청·응답 예시

```json
// 5. GET /books?sort=title&page=0&size=8
{
  "content": [ { "id": 1, "title": "...", "likeCount": 12, "liked": false, "deleted": false, ... } ],
  "page": 0,
  "size": 8,
  "totalElements": 23,
  "totalPages": 3
}
```

```json
// 6. GET /books/1 (로그인 사용자)
{
  "id": 1,
  "title": "별빛 아래의 서점",
  "author": "홍길동",
  "content": "...",
  "coverImageUrl": "data:image/jpeg;base64,...",
  "likeCount": 12,
  "liked": true,
  "rentable": false,
  "deleted": false,
  "createdAt": "2026-11-20T09:00:00",
  "updatedAt": "2026-11-21T10:00:00"
}
```

```json
// 19. POST /books/1/reviews
{ "content": "편지를 따라가는 구성이 좋았어요." }
```

```json
// 23. POST /books/1/rentals → 201
{
  "id": 31,
  "userId": 5,
  "bookId": 1,
  "book": { "id": 1, "title": "별빛 아래의 서점", "author": "홍길동", "coverImageUrl": "data:image/jpeg;base64,..." },
  "rentedAt": "2026-12-04T09:00:00Z",
  "dueAt": "2026-12-18T09:00:00Z",
  "returnedAt": null,
  "status": "RENTING"
}
```

### 에러 응답

모든 에러는 같은 형식입니다. Spring Security가 막은 401·403도 같은 형식으로 내려갑니다. 전체 목록은 `ErrorCode.java`가 기준입니다.

```json
{ "status": 409, "code": "BOOK_ALREADY_RENTED", "message": "이미 대여 중인 도서입니다." }
```

| 상태 | 대표 `code` | 사용 상황 |
|---|---|---|
| 400 | `INVALID_INPUT`, `INVALID_JSON`, `PASSWORD_MISMATCH`, `PASSWORD_SAME_AS_OLD`, `REVIEW_CONTENT_REQUIRED`, `REVIEW_CONTENT_TOO_LONG`, `INVALID_RENTAL_STATUS` | 입력값 검증 실패, 깨진 JSON, 현재 비밀번호 불일치, 새 비밀번호가 현재와 같음, 후기 내용 없음·2000자 초과, 관리자 대여 현황의 잘못된 `status` |
| 401 | `UNAUTHORIZED`, `LOGIN_FAILED` | 로그인 없이 요청, 로그인 실패(가입 여부를 알 수 없게 한 문구로 통일) |
| 403 | `FORBIDDEN`, `USER_ROLE_REQUIRED`, `REVIEW_FORBIDDEN`, `RENTAL_NOT_OWNER` | 권한 없는 역할, 남의 후기 수정·삭제, 남의 대여 반납 |
| 404 | `BOOK_NOT_FOUND`, `REVIEW_NOT_FOUND`, `RENTAL_NOT_FOUND`, `USER_NOT_FOUND`, `LIKE_NOT_FOUND` | 없거나 삭제된 도서에 대한 행위, 탈퇴한 사용자, 누르지 않은 좋아요 취소 등 |
| 409 | `EMAIL_DUPLICATED`, `LIKE_ALREADY_EXISTS`, `FAVORITE_ALREADY_EXISTS`, `BOOK_ALREADY_RENTED`, `RENTAL_LIMIT_EXCEEDED`, `BOOK_RENTED_CANNOT_DELETE`, `USER_HAS_ACTIVE_RENTALS`, `RENTAL_ALREADY_RETURNED` | 중복 가입·좋아요·즐겨찾기, 이미 대여 중, 대여 3권 초과, 대여 중인 도서 삭제, 대여 중인 회원의 탈퇴, 이미 반납한 대여의 반납 |
| 500 | `INTERNAL_SERVER_ERROR` | 예상하지 못한 오류(내부 메시지는 숨김) |

## 화면 영향 (참고)

- 목록: 좋아요 수 표시, 정렬에 "좋아요순"·"즐겨찾기" 포함, 서버 페이지 단위 조회
- 상세 페이지: 좋아요 버튼(수 표시), 즐겨찾기 버튼, 대여 버튼(대여 중이면 비활성), 후기 목록·작성 폼. 삭제된 도서는 "삭제된 도서"로 표시하고 좋아요 수는 읽기 전용, 즐겨찾기·대여·관리 버튼과 후기 입력칸을 숨김
- 관리자 로그인 시에만 등록·수정·삭제·표지 생성 버튼, 도서 상세의 후기 목록에서 **모든 후기**에 수정·삭제 버튼 표시
- 즐겨찾기: localStorage 대신 15~17번 API 사용
- 새 화면: 로그인·회원가입, 마이페이지(내 대여, 비밀번호 변경, 회원 탈퇴), 관리자 페이지(요약 통계, 전체 대여 현황)
