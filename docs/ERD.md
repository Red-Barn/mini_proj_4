# 도서관리 시스템 ERD (5차: 사용자·관리자)

현재 구현(`db.json`의 `books`, localStorage 즐겨찾기)과 Notion **2. API 엔드포인트 목록**을 바탕으로,
사용자와 관리자 기능을 아래처럼 나눴을 때의 데이터 구조입니다.

| 역할 | 기능 |
|---|---|
| 사용자 (USER) | 도서 좋아요(좋아요 수 확인), 즐겨찾기, 후기 작성·수정·삭제, 대여·반납 |
| 관리자 (ADMIN) | 도서 등록·수정·삭제, AI 표지 생성·적용, 후기 삭제 (별도 관리자 페이지 없이 도서 상세 화면에서) |

## 설계 방향

| 결정 | 이유 |
|---|---|
| 사용자와 관리자를 **한 테이블(`users`)** 에 두고 `role`로 구분 | 로그인 로직이 같고, 로그인 API가 하나로 끝납니다. |
| **좋아요(`likes`)와 즐겨찾기(`favorites`)를 별도 테이블**로 분리 | 좋아요는 "도서의 인기(수)", 즐겨찾기는 "내가 모아 보는 목록"으로 쓰임이 다릅니다. 한 테이블에 `type`으로 합치면 집계·조회 조건이 매번 붙습니다. |
| 좋아요 수는 **저장하지 않고 `COUNT`로 계산** | `books`에 `like_count`를 두면 좋아요/취소 때마다 두 곳을 맞춰야 합니다. 데이터가 적은 미니 프로젝트에서는 계산으로 충분합니다. |
| 대여는 **도서 1권 = 실물 1권**으로 단순화 | `returned_at`이 비어 있는 대여 기록이 있으면 "대여 중"입니다. 재고 수량 컬럼이 필요 없습니다. |
| AI 표지 후보 3장은 **저장하지 않음** | 선택한 1장만 `books.cover_image_url`에 저장하는 현재 방식을 유지합니다. |
| 회원 탈퇴는 **행을 지우지 않고 탈퇴 처리**(소프트 삭제) | 탈퇴해도 좋아요 수와 후기가 남아야 합니다. `deleted_at`을 기록하고 이메일·이름·비밀번호를 지워 개인정보만 없앱니다. |
| 도서 삭제도 **행을 지우지 않고 삭제 처리**(소프트 삭제) | 삭제된 도서의 대여 이력·후기·좋아요 기록을 남깁니다. `deleted_at`을 기록하고, 목록·상세·검색·대여·좋아요·즐겨찾기·후기 작성에서는 없는 도서로 취급합니다. |
| 후기에는 **별점이 없고**, 한 사람이 같은 도서에 **여러 개** 쓸 수 있음 | 팀 결정. 후기는 내용(2000자 이내)만 가집니다. |
| **관리자 페이지를 따로 두지 않음** | 관리자도 일반 화면을 그대로 쓰고, 권한이 있는 버튼만 더 보입니다. 후기 삭제는 도서 상세의 후기 목록에서 모든 후기에 삭제 버튼을 보여 주는 방식이라, 전체 후기 관리 API(`/admin/reviews`)가 필요 없습니다. |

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
        longtext cover_image_url "표지 (base64), null 허용"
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
        text     content "후기 내용, 2000자 이내"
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
| `users.role` | `USER`, `ADMIN` 중 하나, 기본값 `USER` |
| `likes (user_id, book_id)` | UNIQUE: 한 도서에 좋아요 한 번 |
| `favorites (user_id, book_id)` | UNIQUE: 같은 도서 중복 즐겨찾기 방지 |
| `reviews.content` | 1 ~ 2000자 (공백만 입력 불가) |
| `rentals` | 한 도서에 `returned_at IS NULL`인 기록은 최대 1개 (이미 대여 중이면 대여 불가). 서버에서 검사 |
| `rentals` | 사용자당 동시 대여 최대 3권 (팀 결정 필요) |
| `rentals.due_at` | 대여일 + 14일. `returned_at IS NULL AND due_at < 지금`이면 연체로 표시 |
| 도서 삭제 | 대여 중이면 삭제 불가(409). `books` 행은 남기고 `deleted_at` 기록 (소프트 삭제) |
| 도서 삭제 후 데이터 | rentals·reviews·likes **유지** (대여 이력에서 도서 정보 표시). favorites 삭제 |
| 삭제된 도서 | 목록·검색·상세 조회, 수정, 대여, 좋아요, 즐겨찾기, 후기 작성 불가 (`deleted_at IS NOT NULL`이면 없는 도서로 취급, 404). 중복 검사에서도 제외 |
| 회원 탈퇴 | 대여 중이면 탈퇴 불가(409). `users` 행은 남기고 `deleted_at` 기록, 이메일은 `deleted_{id}@withdrawn.local`, 이름은 `탈퇴한 회원`, 비밀번호는 임의 값으로 교체 (같은 이메일로 재가입 가능) |
| 회원 탈퇴 후 데이터 | likes·reviews **유지** (좋아요 수 유지, 후기 작성자는 "탈퇴한 회원"으로 표시). favorites 삭제. 반납 완료된 rentals 이력 유지 |
| 탈퇴한 회원 | 로그인·내 정보 조회 불가 (`deleted_at IS NOT NULL`이면 없는 사용자로 취급) |

### 화면에 보여 줄 계산 값 (컬럼이 아님)

| 값 | 계산 |
|---|---|
| 좋아요 수 `likeCount` | `COUNT(likes WHERE book_id = ?)` |
| 내가 좋아요 했는지 `liked` | 로그인 사용자의 `likes` 존재 여부 |
| 즐겨찾기 여부 `favorited` | 로그인 사용자의 `favorites` 존재 여부 |
| 후기 수 `reviewCount` | `COUNT(reviews WHERE book_id = ?)` |
| 대여 가능 여부 `rentable` | 해당 도서에 `returned_at IS NULL` 대여가 없으면 true |

### 현재 필드와의 대응

| 현재 (`db.json`, camelCase) | ERD (snake_case) | 변경 |
|---|---|---|
| `books.id` ~ `updatedAt` | 동일 (snake_case) | 없음 |
| localStorage `library_favorites` | `favorites` 테이블 | **이동** |
| (없음) | `users`, `likes`, `reviews`, `rentals` | **추가** |

> json-server를 계속 쓴다면 `db.json`에 `users`, `likes`, `favorites`, `reviews`, `rentals` 배열을 추가하고
> 각 항목에 `userId`, `bookId`를 넣으면 같은 구조입니다. 예: `GET /likes?bookId=1` (응답 개수 = 좋아요 수), `GET /reviews?bookId=1&_expand=user`.
> 단, json-server는 권한·UNIQUE 검사를 하지 않으므로 화면에서 막아야 합니다.

## 권한 표

| 기능 | 비로그인 | USER | ADMIN |
|---|:-:|:-:|:-:|
| 도서 목록·검색·상세, 좋아요 수·후기 보기 | O | O | O |
| 좋아요 누르기·취소 | X | O | X |
| 즐겨찾기 추가·삭제·목록 | X | O | X |
| 후기 작성 | X | O | X |
| 후기 수정·삭제 | X | 본인 후기만 | O (전체) |
| 대여·반납·내 대여 목록 | X | O | X |
| 도서 등록·수정·삭제 | X | X | O |
| AI 표지 생성·적용 | X | X | O |

## API 엔드포인트

기존 Notion 문서의 도서 API(목록·상세·등록·수정·삭제·표지·중복 검사)는 URL을 유지하고, 등록·수정·삭제·표지를 **ADMIN 전용**으로 바꿉니다.

| 번호 | 분류 | 기능 | 메서드 | URL | 사용 테이블 | 권한 |
|---|---|---|---|---|---|---|
| 1 | 인증 | 회원가입 | POST | `/auth/signup` | USERS | 누구나 |
| 2 | 인증 | 로그인 | POST | `/auth/login` | USERS | 누구나 |
| 3 | 인증 | 로그아웃 | POST | `/auth/logout` | - | 로그인 |
| 4 | 인증 | 내 정보 조회 | GET | `/users/me` | USERS | 로그인 |
| 5 | 도서 | 목록 조회·검색·정렬 (`likeCount` 포함, 좋아요순 정렬 추가) | GET | `/books` | BOOKS, LIKES | 누구나 |
| 6 | 도서 | 상세 조회 (`likeCount`, `liked`, `favorited`, `reviewCount`, `rentable`) | GET | `/books/{id}` | BOOKS 외 4개 | 누구나 |
| 7 | 도서 | 도서 등록 | POST | `/books` | BOOKS | ADMIN |
| 8 | 도서 | 도서 수정 | PATCH | `/books/{id}` | BOOKS | ADMIN |
| 9 | 도서 | 도서 삭제 (소프트 삭제) | DELETE | `/books/{id}` | BOOKS.deleted_at, FAVORITES | ADMIN |
| 10 | 도서 | 도서 중복 검사 | GET | `/books?title=&content=` | BOOKS | ADMIN |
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
| ~~22~~ | 후기 | ~~전체 후기 관리 목록~~ (삭제: 관리자 페이지 없음) | - | - | - | - |
| 23 | 대여 | 도서 대여 | POST | `/books/{id}/rentals` | RENTALS | USER |
| 24 | 대여 | 도서 반납 | PATCH | `/rentals/{id}/return` | RENTALS.returned_at | 빌린 사람 |
| 25 | 대여 | 내 대여 목록 (대여 중·반납·연체) | GET | `/users/me/rentals` | RENTALS, BOOKS | USER |

### 주요 요청·응답 예시

```json
// 6. GET /books/1 (로그인 사용자)
{
  "id": "1",
  "title": "별빛 아래의 서점",
  "author": "홍길동",
  "content": "...",
  "coverImageUrl": "data:image/png;base64,...",
  "likeCount": 12,
  "liked": true,
  "favorited": false,
  "reviewCount": 7,
  "rentable": false,
  "createdAt": "2026-11-20T09:00:00.000Z",
  "updatedAt": "2026-11-21T10:00:00.000Z"
}
```

```json
// 19. POST /books/1/reviews
{ "content": "편지를 따라가는 구성이 좋았어요." }
```

```json
// 23. POST /books/1/rentals → 201
{ "id": "31", "bookId": "1", "userId": "5", "rentedAt": "2026-12-04T09:00:00.000Z", "dueAt": "2026-12-18T09:00:00.000Z", "returnedAt": null }
```

### 상태 코드 (추가분)

| 코드 | 사용 상황 |
|---|---|
| 401 Unauthorized | 로그인 없이 좋아요·즐겨찾기·후기·대여 요청 |
| 403 Forbidden | USER가 도서 등록·수정·삭제·표지 요청, USER가 남의 후기 수정·삭제, 남의 대여 반납 |
| 409 Conflict | 이미 가입된 이메일, 이미 좋아요·즐겨찾기한 도서, 이미 대여 중인 도서, 대여 중인 도서 삭제, 대여 한도(3권) 초과, 대여 중인 회원의 탈퇴 |

## 화면 영향 (참고)

- 목록 카드: 좋아요 수 표시, 정렬에 "좋아요순" 추가
- 상세 페이지: 좋아요 버튼(수 표시), 즐겨찾기 버튼, 대여 버튼(대여 중이면 비활성), 후기 목록·작성 폼
- 관리자 로그인 시에만 등록·수정·삭제·표지 생성 버튼, 도서 상세의 후기 목록에서 **모든 후기**에 삭제 버튼 표시 (별도 관리자 페이지 없음)
- `useFavorites.js`: localStorage 대신 15~17번 API 사용
- 새 화면: 로그인, 회원가입, 마이페이지(내 즐겨찾기·내 대여·내 후기)
