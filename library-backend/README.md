# 📚 도서관리 시스템 (mini_proj_4)

도서 관리와 사용자 서비스를 한 프로젝트로 제공하는 웹 애플리케이션입니다.
React(Vite) 프론트엔드와 Spring Boot 백엔드로 구성되며, 로그인 사용자와 권한에 따라 도서 조회·등록·수정·삭제, 대여·반납, 즐겨찾기, 좋아요, 후기, 마이페이지, 관리자 기능을 사용할 수 있습니다.

- 프론트엔드: `library-manager`
- 백엔드: `library-backend`
- 프로젝트 문서: [Notion 도서관리](https://experienced-bergamot-d5d.notion.site/41ed06ed7e2c810591c8c7557187d81c?source=copy_link)
- 데이터베이스: H2 인메모리 데이터베이스
- 인증 방식: Spring Security 세션 + 쿠키(`JSESSIONID`)
- 개발 환경 연동: Vite의 `/api` 요청을 Spring Boot `8080` 포트로 프록시

---

## 목차

1. [프로젝트 개요](#프로젝트-개요)
2. [기술 스택](#기술-스택)
3. [빠른 실행](#빠른-실행)
4. [계정 및 권한](#계정-및-권한)
5. [주요 기능](#주요-기능)
6. [화면 구성](#화면-구성)
7. [REST API](#rest-api)
8. [데이터 구조](#데이터-구조)
9. [프론트엔드 연동](#프론트엔드-연동)
10. [예외 및 상태 코드](#예외-및-상태-코드)
11. [백엔드 구현 구조](#백엔드-구현-구조)
12. [테스트와 검증](#테스트와-검증)
13. [전체 폴더 구조](#전체-폴더-구조)
14. [담당 구현 범위](#담당-구현-범위)
15. [스크린샷](#스크린샷)
16. [주의 사항](#주의-사항)

---

## 프로젝트 개요

본 프로젝트는 다음 흐름을 지원합니다.

- 비로그인 사용자는 도서 목록, 검색, 상세 조회와 후기 목록을 확인할 수 있습니다.
- 일반 회원(`USER`)은 로그인 후 도서 대여·반납, 즐겨찾기, 좋아요, 후기 작성·수정·삭제, 마이페이지를 이용할 수 있습니다.
- 관리자(`ADMIN`)는 도서 등록·수정·삭제, AI 표지 생성·저장, 전체 대여 현황과 요약 통계를 관리할 수 있습니다.
- 프론트엔드의 모든 백엔드 요청은 공통 `apiClient`를 통해 세션 쿠키를 포함합니다.
- 백엔드 오류는 `{ status, code, message }` 형식으로 응답하며 프론트엔드에서 사용자 안내로 변환합니다.

---

## 기술 스택

### Frontend

- React 19
- React Router 7
- Vite 8
- JavaScript ES Modules
- OpenAI Images API
- Browser `localStorage`는 보기 형식 등 화면 설정에 사용

### Backend

- Java 17
- Spring Boot 4.2.0
- Spring Data JPA
- Spring Security
- H2 Database
- Gradle
- Lombok
- JUnit 5

### 개발 및 운영 보조

- Vite `/api` 프록시
- H2 콘솔
- Spring JPA Auditing
- BCrypt 비밀번호 암호화

---

## 빠른 실행

### 사전 요구 사항

- JDK 17 이상
- Node.js와 npm

### 1. 백엔드 실행

프로젝트 루트에서 실행합니다.

**Windows PowerShell**

```powershell
cd library-backend
.\gradlew.bat bootRun
```

**macOS / Linux**

```bash
cd library-backend
./gradlew bootRun
```

백엔드 기본 주소:

- API: `http://localhost:8080`
- H2 콘솔: `http://localhost:8080/h2-console`

IntelliJ IDEA에서는 `LibraryBackendApplication`을 직접 실행할 수도 있습니다.

### 2. 프론트엔드 실행

별도 터미널에서 실행합니다.

```powershell
cd library-manager
npm install
npm run dev
```

프론트엔드 기본 주소는 `http://localhost:5173`입니다.
Vite가 `/api` 요청을 `http://localhost:8080`으로 전달하므로 브라우저에는 프론트엔드 주소로 접속합니다.

### 3. 빌드 및 검증

```powershell
cd library-manager
npm run build
npm run lint
```

```powershell
cd library-backend
.\gradlew.bat test
```

---

## 계정 및 권한

애플리케이션 시작 시 아래 계정과 초기 도서 데이터가 H2 메모리 데이터베이스에 적재됩니다.

| 권한 | 이메일 | 비밀번호 | 설명 |
|---|---|---|---|
| `ADMIN` | `admin@example.com` | `1234` | 도서 관리 및 관리자 페이지 |
| `USER` | `red_barn@naver.com` | `1234` | 김연신 계정 |
| `USER` | `behoney1111@gmail.com` | `1234` | 김병헌 계정 |

로그인과 세션 상태는 프론트엔드 진입 시 `GET /users/me`로 확인합니다.

| 기능 | 비로그인 | `USER` | `ADMIN` |
|---|:-:|:-:|:-:|
| 도서 목록·검색·상세 조회 | O | O | O |
| 좋아요 수·후기 목록 조회 | O | O | O |
| 도서 대여·반납·내 대여 목록 | X | O | X |
| 즐겨찾기 등록·해제·목록 | X | O | X |
| 좋아요 등록·취소 | X | O | X |
| 후기 작성 | X | O | X |
| 본인 후기 수정·삭제 | X | O | 본인도 해당 |
| 모든 후기 삭제 | X | X | O |
| 도서 등록·수정·삭제 | X | X | O |
| AI 표지 생성 및 저장 | X | X | O |
| 관리자 요약·대여 현황 | X | X | O |
| 마이페이지 | X | O | 화면 직접 접근 제한 가능 |

마이페이지는 로그인 사용자 공통 화면이지만, 마이페이지 대여 메뉴는 일반 회원 기준으로 구성되며 관리자 직접 접근은 프론트엔드 라우트 정책에 따라 제한됩니다.

---

## 주요 기능

### 도서 목록 및 검색

- 카드형과 목록형 보기 전환
- 보기 형식은 `localStorage`의 `viewMode`에 저장
- 페이지당 8·12·16·20권 선택
- 이전·페이지 번호·다음 페이지네이션
- 최신 등록순, 최근 수정순, 제목순, 좋아요순 정렬
- 제목·저자·내용 키워드 검색
- 검색어는 URL 쿼리 `/?q=검색어`로 유지
- 검색어 2자 미만은 안내 표시
- 즐겨찾기 필터는 로그인 사용자의 즐겨찾기 목록으로 조회
- 빈 검색어는 전체 목록으로 이동

백엔드 목록 조회는 `page`, `size`, `sort`, `keyword`, `favoriteOnly` 쿼리 파라미터를 사용합니다.

### 도서 상세

- 표지, 제목, 저자, 등록일, 수정일, 본문 표시
- 표지가 없거나 이미지 로딩 실패 시 기본 표지 표시
- 좋아요 수와 사용자의 좋아요 상태 표시
- 즐겨찾기 상태 표시
- 후기 수와 후기 목록 표시
- 대여 가능 여부 표시
- 권한에 따라 대여, 수정, 삭제, 표지 생성 버튼을 표시
- 요청 이탈 시 이전 요청을 취소해 오래된 결과가 반영되지 않도록 처리

### 도서 등록·수정·삭제

- 도서 등록은 관리자만 가능합니다.
- 제목은 최대 100자, 저자는 최대 50자입니다.
- 제목·저자·내용은 공백만 입력할 수 없습니다.
- 제목과 내용이 모두 같은 도서는 중복으로 차단합니다.
- 변경 사항이 없는 수정은 요청하지 않습니다.
- 도서 삭제는 소프트 삭제 방식으로 `deletedAt`을 기록합니다.
- 대여 중인 도서는 삭제할 수 없습니다.
- 삭제된 도서는 목록, 검색, 상세, 수정, 대여, 좋아요, 즐겨찾기 및 후기 대상에서 제외합니다.

### AI 표지 생성

- 상세 또는 신규 등록 흐름에서 표지 생성 화면으로 이동
- OpenAI API Key를 화면에서 직접 입력
- API Key는 서버나 `localStorage`에 저장하지 않고 컴포넌트 상태로만 사용
- 품질 `low`, `medium`, `high` 선택
- 세로형 표지 후보 3장 생성
- 기존 표지와 생성 후보를 함께 비교할 수 있습니다.
- 선택한 표지만 `PATCH /books/{id}`로 저장
- 생성 중과 저장 중에는 중복 요청을 차단

모델과 크기 설정은 프론트엔드의 `coverApi.js`에서 관리합니다.

### 회원 인증

- 회원가입과 로그인은 `/login` 화면의 한 화면에서 전환
- 회원가입 시 이름, 이메일, 비밀번호를 입력
- 비밀번호는 BCrypt로 암호화
- 로그인 성공 시 세션에 `SecurityContext` 저장
- `JSESSIONID` 쿠키와 세션을 사용해 인증 유지
- 로그아웃 시 세션 무효화와 쿠키 삭제
- 세션 만료 시 프론트엔드에서 로그인 안내 및 사용자 상태 초기화

### 마이페이지

- 내 대여 현황
- 대여 중·연체·반납 완료 요약
- 도서 반납 처리
- 비밀번호 변경
- 회원 탈퇴
- 기존 `/rentals` 경로는 `/mypage/rentals`로 리다이렉트

회원 탈퇴는 대여 중인 도서가 있으면 제한되며, 탈퇴한 회원은 행을 삭제하지 않고 `deletedAt`과 익명화된 계정 정보로 소프트 삭제합니다.

### 좋아요

- 일반 회원만 좋아요 등록과 취소 가능
- 한 사용자는 한 도서에 좋아요를 한 번만 누름
- 좋아요 수는 별도 컬럼이 아니라 테이블 집계로 계산
- 도서 목록과 상세 응답에 좋아요 수 및 로그인 사용자의 좋아요 여부 포함

### 즐겨찾기

- 일반 회원만 즐겨찾기 등록·해제·목록 조회 가능
- 서버의 `favorites` 테이블에 사용자와 도서 ID로 저장
- 사용자·도서 조합은 UNIQUE로 중복 방지
- 즐겨찾기 목록은 사용자별로 분리
- 기존 브라우저 `localStorage` 즐겨찾기는 서버로 자동 이전하지 않음
- 삭제된 도서와 탈퇴한 사용자의 즐겨찾기는 정책에 따라 정리

### 후기

- 도서별 후기 목록 조회
- 일반 회원만 후기 작성 가능
- 후기 내용은 1~2000자
- 후기 작성 시 로그인한 사용자 ID를 세션 인증 정보에서 자동으로 가져옴
- 후기 작성자의 회원가입 이름과 작성일 표시
- 작성자는 본인 후기만 수정 가능
- 본인 또는 관리자만 후기 삭제 가능
- 탈퇴한 회원의 후기는 작성자 이름을 탈퇴한 회원으로 표시

### 대여와 반납

- 일반 회원만 대여 가능
- 한 사용자는 동시에 최대 3권 대여 가능
- 기본 대여 기간은 14일
- 한 도서는 동시에 한 명만 대여 가능
- 반납 시 실제 반납 시각을 기록하고 활성 도서 ID를 해제
- 반납 기한을 넘겼고 아직 반납하지 않은 대여는 연체로 표시
- 대여 중인 도서는 관리자도 삭제할 수 없음

### 관리자 페이지

- 전체 도서 수
- 현재 대여 중인 도서 수
- 연체 도서 수
- 탈퇴하지 않은 활성 회원 수
- 대여 상태별 전체 대여 현황
- 상태는 `RENTED`, `OVERDUE`, `RETURNED`, `ALL`
- 삭제된 도서가 포함된 대여 이력은 "삭제된 도서"로 안전하게 표시

---

## 화면 구성

| 경로 | 화면 | 접근 권한 |
|---|---|---|
| `/` | 도서 목록, 검색, 정렬, 카드·목록 보기 | 전체 |
| `/login` | 로그인 및 회원가입 전환 | 비로그인 |
| `/books/:id` | 도서 상세, 좋아요, 즐겨찾기, 후기, 대여 | 전체 |
| `/books/new` | 도서 등록 | `ADMIN` |
| `/books/:id/edit` | 도서 수정 | `ADMIN` |
| `/books/cover` | AI 표지 생성 및 저장 | `ADMIN` |
| `/mypage` | 마이페이지 레이아웃 | 로그인 사용자 |
| `/mypage/rentals` | 내 대여 현황 | 로그인 사용자 |
| `/mypage/password` | 비밀번호 변경 | 로그인 사용자 |
| `/mypage/withdrawal` | 회원 탈퇴 | 로그인 사용자 |
| `/rentals` | `/mypage/rentals` 리다이렉트 | 로그인 사용자 |
| `/admin` | 관리자 요약과 대여 현황 | `ADMIN` |

그 외 경로는 도서 목록(`/`)으로 리다이렉트됩니다.

---

## REST API

프론트엔드 기준 베이스 경로는 `/api`입니다.
Vite 프록시는 `/api` 접두사를 제거하고 요청을 Spring Boot로 전달합니다.

예:

```text
프론트 요청: GET /api/books
백엔드 경로: GET /books
실제 서버:  http://localhost:8080/books
```

### 인증

| 기능 | 메서드 | 경로 |
|---|---|---|
| 회원가입 | `POST` | `/auth/signup` |
| 로그인 | `POST` | `/auth/login` |
| 로그아웃 | `POST` | `/auth/logout` |
| 내 정보 조회 | `GET` | `/users/me` |
| 내 정보 수정 | `PATCH` | `/users/me` |
| 비밀번호 변경 | `PATCH` | `/users/me/password` |
| 회원 탈퇴 | `DELETE` | `/users/me` |

로그인 성공 응답 예시:

```json
{
  "id": 2,
  "email": "red_barn@naver.com",
  "name": "김연신",
  "role": "USER"
}
```

로그인 요청:

```json
{
  "email": "red_barn@naver.com",
  "password": "1234"
}
```

회원가입 요청:

```json
{
  "name": "홍길동",
  "email": "hong@example.com",
  "password": "12345678"
}
```

### 도서

| 기능 | 메서드 | 경로 | 권한 |
|---|---|---|---|
| 목록·검색·정렬 | `GET` | `/books` | 전체 |
| 중복 검사 | `GET` | `/books?title={title}&content={content}` | 전체 |
| 상세 조회 | `GET` | `/books/{id}` | 전체 |
| 도서 등록 | `POST` | `/books` | `ADMIN` |
| 도서 수정 및 표지 저장 | `PATCH` | `/books/{id}` | `ADMIN` |
| 도서 삭제 | `DELETE` | `/books/{id}` | `ADMIN` |

도서 목록 쿼리:

| 파라미터 | 기본값 | 설명 |
|---|---|---|
| `page` | `0` | 페이지 번호 (0부터 시작) |
| `size` | `8` | 페이지당 도서 수, 최대 50 |
| `sort` | `latest` | 정렬 기준 |
| `keyword` | 없음 | 제목·저자·내용 검색어 |
| `favoriteOnly` | `false` | 로그인 사용자의 즐겨찾기만 조회 |
| `title`, `content` | 없음 | 둘 다 전달하면 중복 검사 |

도서 등록 요청:

```json
{
  "title": "별빛 아래의 서점",
  "author": "홍길동",
  "content": "작은 서점에서 시작되는 이야기"
}
```

도서 수정 또는 표지 저장 요청:

```json
{
  "title": "별빛 아래의 서점 (개정판)",
  "author": "홍길동",
  "content": "수정된 내용",
  "coverImageUrl": "data:image/png;base64,iVBORw0KGgo..."
}
```

### 좋아요와 즐겨찾기

| 기능 | 메서드 | 경로 | 권한 |
|---|---|---|---|
| 내 즐겨찾기 목록 | `GET` | `/users/me/favorites` | `USER` |
| 즐겨찾기 추가 | `POST` | `/books/{bookId}/favorites` | `USER` |
| 즐겨찾기 삭제 | `DELETE` | `/books/{bookId}/favorites` | `USER` |
| 좋아요 등록 | `POST` | `/books/{bookId}/likes` | `USER` |
| 좋아요 취소 | `DELETE` | `/books/{bookId}/likes` | `USER` |

### 후기

| 기능 | 메서드 | 경로 | 권한 |
|---|---|---|---|
| 도서 후기 목록 | `GET` | `/books/{bookId}/reviews` | 전체 |
| 후기 작성 | `POST` | `/books/{bookId}/reviews` | `USER` |
| 후기 수정 | `PATCH` | `/reviews/{reviewId}` | 작성자 |
| 후기 삭제 | `DELETE` | `/reviews/{reviewId}` | 작성자 또는 `ADMIN` |

후기 요청 예시:

```json
{
  "content": "편지를 따라가는 구성이 좋았어요."
}
```

### 대여와 반납

| 기능 | 메서드 | 경로 | 권한 |
|---|---|---|---|
| 내 대여 목록 | `GET` | `/users/me/rentals` | `USER` |
| 도서 대여 | `POST` | `/books/{bookId}/rentals` | `USER` |
| 대여 반납 | `PATCH` | `/rentals/{rentalId}/return` | 대여자 |

대여 응답에는 대여 ID, 도서 요약, 대여자 ID, 대여일, 반납 기한, 반납일 상태가 포함됩니다.

### 관리자

| 기능 | 메서드 | 경로 | 권한 |
|---|---|---|---|
| 요약 통계 | `GET` | `/admin/summary` | `ADMIN` |
| 대여 현황 | `GET` | `/admin/rentals?status={status}` | `ADMIN` |

대여 현황 상태:

| 상태 | 설명 |
|---|---|
| `RENTED` | 대여 중 (기본값) |
| `OVERDUE` | 연체 중 |
| `RETURNED` | 반납 완료 |
| `ALL` | 전체 대여 기록 |

### OpenAI 표지 생성

표지 후보 생성은 프론트엔드에서 OpenAI API를 직접 호출합니다.

- 엔드포인트: `https://api.openai.com/v1/images/generations`
- 인증: `Authorization: Bearer {API Key}`
- 모델: `gpt-image-2`
- 후보 수: `3`
- 크기: `1024x1536`
- 품질: `low`, `medium`, `high`
- 출력 형식: `png`

생성된 이미지는 바로 저장되지 않습니다.
사용자가 후보를 선택하고 적용할 때 `PATCH /books/{id}`로 `coverImageUrl`을 백엔드에 저장합니다.

---

## 데이터 구조

### Book

| 필드 | 타입 | 설명 |
|---|---|---|
| `id` | `Long` | 도서 고유 ID |
| `title` | `String` | 제목, 최대 100자 |
| `author` | `String` | 저자, 최대 50자 |
| `content` | `String` | 도서 설명 |
| `coverImageUrl` | `String` | 표지 URL 또는 Base64 Data URL |
| `createdAt` | `Instant` | 등록 시각 |
| `updatedAt` | `Instant` | 수정 시각 |
| `deletedAt` | `Instant` | 소프트 삭제 시각 |

### User

| 필드 | 타입 | 설명 |
|---|---|---|
| `id` | `Long` | 사용자 고유 ID |
| `email` | `String` | 이메일, UNIQUE |
| `password` | `String` | BCrypt 해시 |
| `name` | `String` | 이름 |
| `role` | `Role` | `USER` 또는 `ADMIN` |
| `createdAt` | `LocalDateTime` | 가입 시각 |
| `updatedAt` | `LocalDateTime` | 수정 시각 |
| `deletedAt` | `LocalDateTime` | 탈퇴 시각 |

### Favorite

| 필드 | 타입 | 설명 |
|---|---|---|
| `id` | `Long` | 즐겨찾기 ID |
| `userId` | `Long` | 사용자 ID |
| `bookId` | `Long` | 도서 ID |
| `createdAt` | `Instant` | 추가 시각 |

### Like

| 필드 | 타입 | 설명 |
|---|---|---|
| `id` | `Long` | 좋아요 ID |
| `userId` | `Long` | 사용자 ID |
| `bookId` | `Long` | 도서 ID |
| `createdAt` | `Instant` | 좋아요 시각 |

사용자와 도서 조합은 UNIQUE로 중복 좋아요를 방지합니다.

### Review

| 필드 | 타입 | 설명 |
|---|---|---|
| `id` | `Long` | 후기 ID |
| `userId` | `Long` | 작성자 ID |
| `bookId` | `Long` | 도서 ID |
| `content` | `String` | 후기 내용, 1~2000자 |
| `createdAt` | `Instant` | 작성 시각 |
| `updatedAt` | `Instant` | 수정 시각 |

### Rental

| 필드 | 타입 | 설명 |
|---|---|---|
| `id` | `Long` | 대여 기록 ID |
| `userId` | `Long` | 대여자 ID |
| `bookId` | `Long` | 도서 ID |
| `rentedAt` | `Instant` | 대여 시각 |
| `dueAt` | `Instant` | 반납 기한 |
| `returnedAt` | `Instant` | 반납 시각, 대여 중이면 `null` |
| `activeBookId` | `Long` | 대여 중인 도서 ID, 반납 시 `null` |

`rentals.active_book_id`에는 유니크 제약이 적용됩니다.
반납하지 않은 도서의 동시 대여를 데이터베이스 수준에서 차단합니다.

### ERD 관계 요약

```mermaid
erDiagram
    USERS ||--o{ LIKES : 누른다
    BOOKS ||--o{ LIKES : 받는다
    USERS ||--o{ FAVORITES : 담는다
    BOOKS ||--o{ FAVORITES : 담긴다
    USERS ||--o{ REVIEWS : 작성한다
    BOOKS ||--o{ REVIEWS : 달린다
    USERS ||--o{ RENTALS : 빌린다
    BOOKS ||--o{ RENTALS : 대여된다

    USERS {
        bigint id PK
        varchar email UK
        varchar password
        varchar name
        varchar role
        datetime deleted_at
    }

    BOOKS {
        bigint id PK
        varchar title
        varchar author
        text content
        longtext cover_image_url
        datetime deleted_at
    }

    LIKES {
        bigint id PK
        bigint user_id FK
        bigint book_id FK
    }

    FAVORITES {
        bigint id PK
        bigint user_id FK
        bigint book_id FK
    }

    REVIEWS {
        bigint id PK
        bigint user_id FK
        bigint book_id FK
        text content
    }

    RENTALS {
        bigint id PK
        bigint user_id FK
        bigint book_id FK
        datetime rented_at
        datetime due_at
        datetime returned_at
    }
```

---

## 프론트엔드 연동

프론트엔드의 모든 백엔드 요청은 `src/services/apiClient.js`를 통과합니다.

- 베이스 경로: `/api`
- 쿠키 포함: `credentials: 'include'`
- JSON 요청 시 `Content-Type: application/json`
- 성공 본문이 없으면 `null`
- 실패 응답을 `ApiError`로 변환
- 세션 만료는 `401 UNAUTHORIZED` 코드로 감지
- 권한 부족은 `403 FORBIDDEN`으로 감지
- 네트워크 오류는 `NETWORK_ERROR`로 감지

Vite 프록시 설정:

```js
proxy: {
  '/api': {
    target: 'http://localhost:8080',
    changeOrigin: true,
    rewrite: path => path.replace(/^\/api/, ''),
  },
}
```

배포 환경에서는 프론트엔드 서버 또는 리버스 프록시가 `/api`를 백엔드로 전달하도록 별도 설정해야 합니다.
프론트와 백엔드 도메인이 분리되면 세션 쿠키의 SameSite와 CORS 설정도 함께 확인해야 합니다.

---

## 예외 및 상태 코드

백엔드 예외는 공통 형식으로 응답합니다.

```json
{
  "status": 404,
  "code": "BOOK_NOT_FOUND",
  "message": "도서를 찾을 수 없습니다."
}
```

주요 상태 코드:

| 코드 | 설명 |
|---|---|
| `200` | 조회 또는 수정 성공 |
| `201` | 등록 성공 |
| `204` | 삭제 또는 본문 없는 성공 |
| `400` | 잘못된 요청 본문 또는 입력값 |
| `401` | 로그인 필요 또는 세션 만료 |
| `403` | 권한 부족 |
| `404` | 사용자·도서·대여 기록 없음 |
| `409` | 중복 좋아요·즐겨찾기, 이미 대여 중인 도서, 대여 한도 초과, 대여 중 도서 삭제·회원 탈퇴 |
| `500` | 서버 내부 오류 |

서버 내부 오류는 자세한 예외 내용을 프론트엔드에 노출하지 않고 일반 안내 메시지를 반환합니다.

---

## 백엔드 구현 구조

```text
library-backend/src/main/java/com/aivle/library_backend/
├── LibraryBackendApplication.java
├── config/
│   ├── SecurityConfig.java
│   └── WebConfig.java
├── controller/
│   ├── AdminController.java
│   ├── BookController.java
│   ├── FavoriteController.java
│   ├── LikeController.java
│   ├── RentalController.java
│   ├── ReviewController.java
│   └── UserController.java
├── domain/
│   ├── Book.java
│   ├── Favorite.java
│   ├── Like.java
│   ├── Rental.java
│   ├── Review.java
│   ├── Role.java
│   └── User.java
├── dto/
│   ├── admin/
│   ├── book/
│   ├── rental/
│   └── user/
├── exception/
├── repository/
├── security/
└── service/
```

`application.yaml` 설정:

- 서버 포트: `8080`
- H2 JDBC URL: `jdbc:h2:mem:bookdb`
- DDL 생성 전략: `create`
- H2 콘솔 경로: `/h2-console`

애플리케이션 시작 시 `db.json`의 도서와 기본 테스트 계정을 메모리 데이터베이스에 적재합니다.

---

## 테스트와 검증

### 실행

```powershell
cd library-backend
.\gradlew.bat test
```

`build.gradle`은 테스트 데이터와 표지 이미지가 메모리를 많이 사용할 수 있어 테스트 최대 힙을 `1GB`로 설정합니다.

### 주요 검증 항목

- 도서 상세 조회와 수정 링크
- 도서 등록·수정·삭제
- 중복 도서 차단
- 삭제 확인 취소와 중복 삭제 방지
- 삭제 후 목록 재조회
- 서버 오류와 재시도 처리
- 카드형·목록형 전환
- 즐겨찾기 등록·해제와 새로고침 유지
- 사용자별 즐겨찾기 분리
- 로그인·로그아웃 세션 처리
- 비로그인 `401`과 권한 부족 `403`
- 대여 중복 차단과 최대 대여 한도
- 반납 처리와 연체 계산
- 관리자 요약 통계와 대여 현황
- 마이페이지 대여·비밀번호·탈퇴 화면

QA에서 실제 OpenAI 유료 이미지 생성을 직접 반복하지는 않으며, API Key 누락과 오류 응답에 대한 프론트 처리는 별도로 검증합니다.

---

## 전체 폴더 구조

```text
mini_proj_4/
├── README.md
├── docs/
│   ├── ERD.md
│   └── FAVORITES_INTEGRATION.md
├── images/
│   ├── Main.png
│   ├── BookList.png
│   ├── BookCreate.png
│   ├── BookEdit.png
│   └── CoverGenerate.png
├── library-backend/
│   ├── build.gradle
│   ├── settings.gradle
│   ├── gradlew
│   ├── gradlew.bat
│   ├── README.md
│   └── src/
│       ├── main/
│       │   ├── java/com/aivle/library_backend/
│       │   └── resources/
│       │       ├── application.yaml
│       │       └── db.json
│       └── test/java/com/aivle/library_backend/
└── library-manager/
    ├── db.json
    ├── index.html
    ├── package.json
    ├── package-lock.json
    ├── vite.config.js
    ├── public/
    └── src/
        ├── App.jsx
        ├── components/
        ├── css/
        ├── pages/
        │   └── mypage/
        ├── services/
        └── assets/
```

---

## 담당 구현 범위

### 양태호

- 도서 상세 조회와 삭제
- 존재하지 않는 도서와 서버 오류 처리
- 상세 페이지에서 수정과 삭제 이동
- 삭제 확인 모달과 중복 요청 방지
- 삭제 후 목록 재조회와 안내

### 김병헌

- 공통 Header/Footer와 반응형 레이아웃
- AI 표지 생성 페이지
- 표지 품질 선택, 후보 생성, 후보 선택과 저장
- 카드형/목록형 전환
- 목록형 화면의 즐겨찾기 동기화

### 양채훈

- 도서 등록 페이지
- 도서 수정 페이지
- 공백·글자 수·중복 검사
- 등록·수정 폼과 반응형 스타일
- 등록 후 목록 이동 및 수정 후 상세 이동

### 김연신

- 도서 목록 카드와 목록형 화면
- 서버 페이지 조회와 페이지네이션
- 검색어 URL 관리
- 최신순·수정순·제목순 정렬
- 결과 없음 안내와 이전 요청 취소

### 김은서

- 즐겨찾기 상태 관리
- 즐겨찾기 필터링
- 카드형과 상세형 즐겨찾기 동기화
- 목록에서 즐겨찾기 해제 시 페이지 보정

### 조대희

- 도서별 후기 목록 조회
- 후기 등록·수정·삭제 기능 구현
- 로그인 사용자 인증 및 후기 작성·수정·삭제 권한 처리
- 후기 작성자 이름과 작성일 표시

### 백엔드 공통

- Spring Security 세션 로그인
- 회원가입·내 정보·비밀번호·탈퇴
- 도서 JPA 연동
- 즐겨찾기와 좋아요
- 대여·반납과 연체 계산
- 관리자 요약 및 대여 현황

---

## 스크린샷

| 목록형 보기 | 카드형 보기 |
|---|---|
| <img src="../images/BookList.png" alt="목록형 보기 페이지" width="400" /> | <img src="../images/Main.png" alt="카드형 보기 페이지" width="400" /> |

| 도서 등록 | 도서 수정 |
|---|---|
| <img src="../images/BookCreate.png" alt="도서 등록 페이지" width="400" /> | <img src="../images/BookEdit.png" alt="도서 수정 페이지" width="400" /> |

| AI 표지 생성 |
|---|
| <img src="../images/CoverGenerate.png" alt="AI 표지 생성 페이지" width="400" /> |

---

## 주의 사항

- H2 데이터베이스는 메모리 방식이므로 백엔드를 재시작하면 데이터가 초기화됩니다.
- 서버 시작 시 기본 계정과 `db.json` 도서가 다시 적재될 수 있습니다.
- 실제 거래나 운영 환경용 영구 데이터 저장소가 아닙니다.
- 개발 중에는 백엔드와 프론트엔드를 모두 실행해야 합니다.
- OpenAI 이미지 생성은 유료 API 사용이므로 API Key를 직접 관리해야 합니다.
- API Key는 저장하지 않지만 브라우저 메모리에 입력되는 동안만 유지됩니다.
- 기존 `json-server`와 `localStorage` 기반 구현에서 Spring Boot와 서버 테이블 기반 기능으로 전환된 내용이 있으므로 다른 README의 과거 실행 설명보다 현재 백엔드 구현을 기준으로 확인해야 합니다.
