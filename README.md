# 도서관리 시스템 (mini_proj_4)

Spring Boot(JPA, Spring Security) 백엔드와 React(Vite) 프론트엔드로 구성된 도서 관리 및 대여 웹 애플리케이션입니다. 비로그인 사용자, 일반 회원(`USER`), 관리자(`ADMIN`) 권한에 따라 도서 조회·관리, 대여·반납, 좋아요, 즐겨찾기, 후기, 마이페이지, 관리자 대시보드 기능을 제공합니다.

- **프론트엔드**: `library-manager`
- **백엔드**: `library-backend`
- **배포 아키텍처**: Vercel(React) → Google Cloud Run(Spring Boot) → Neon(PostgreSQL)
- **로컬 개발 DB**: H2 인메모리 DB (환경변수 설정 시 PostgreSQL 연동)

---

## 목차

1. [개요](#1-개요)
2. [기술 스택](#2-기술-스택)
3. [실행 방법](#3-실행-방법)
4. [API 명세](#4-api-명세)
5. [R&R (담당 범위)](#5-rr-담당-범위)
6. [트러블슈팅](#6-트러블슈팅)
7. [주요 구현 결과](#7-주요-구현-결과)

---

## 1. 개요

기존 `json-server` 기반 프로토타입을 Spring Boot + JPA 백엔드 및 PostgreSQL(Neon) 배포 환경으로 전환하고, 회원 인증과 권한별 도서 서비스를 통합 구현했습니다.

- **권한별 서비스 분리**
    - **비로그인**: 도서 목록·검색·정렬·상세 조회, 후기 목록 조회
    - **일반 회원 (`USER`)**: 도서 대여·반납(1인 최대 3권, 14일), 좋아요, 즐겨찾기, 후기 작성·수정·삭제, 마이페이지(내 대여·비밀번호 변경·회원 탈퇴)
    - **관리자 (`ADMIN`)**: 도서 등록·수정·소프트 삭제, AI 표지 생성·저장, 전체 후기 관리, 관리자 대시보드(요약 통계·전체 대여 현황)
- **보안 및 공통 규격**
    - Spring Security 세션 + 쿠키(`JSESSIONID`) 기반 인증 및 `@AuthenticationPrincipal LoginUser` 사용자 식별
    - 백엔드 `ErrorCode` 기반 `{ status, code, message }` 에러 응답 통일 및 프론트엔드 공통 `apiClient.js` 연동
    - 회원·도서 소프트 삭제(`deletedAt`) 적용으로 기존 대여·후기 이력의 데이터 무결성 유지

---

## 2. 기술 스택

| 구분 | 기술 |
| :--- | :--- |
| **Backend** | Java 17, Spring Boot 4.2.0, Spring Web MVC, Spring Data JPA, Spring Security, Bean Validation, Jackson 3, Lombok |
| **Frontend** | React 19, React Router 7, Vite 8, JavaScript (ES Modules), CSS, Canvas API |
| **Database** | PostgreSQL (Neon, 배포), H2 Database (로컬 개발) |
| **Infra & Deploy** | Docker, Google Cloud Run, Vercel |
| **Build & Test** | Gradle, npm, JUnit 5, Mockito, Postman |

---

## 3. 실행 방법

> **사전 요구 사항**: JDK 17 이상, Node.js 및 npm
>
> Vite 개발 서버가 `/api` 요청을 Spring Boot(`8080`)로 프록시하므로 **백엔드를 먼저 실행**해야 합니다.

### 1) 백엔드 실행 (`library-backend`)

PostgreSQL(Neon)에 연결할 경우 아래 환경변수를 설정합니다. 환경변수를 설정하지 않으면 로컬 H2 인메모리 DB로 실행됩니다.

| 환경변수 | 설명 |
| :--- | :--- |
| `DB_URL` | PostgreSQL JDBC 연결 주소 (미설정 시 `jdbc:h2:mem:bookdb`) |
| `DB_USERNAME` | DB 사용자 이름 |
| `DB_PASSWORD` | DB 비밀번호 |

```powershell
# Windows PowerShell
cd library-backend
.\gradlew.bat bootRun
```

```bash
# macOS / Linux
cd library-backend
./gradlew bootRun
```

- 백엔드 API 기본 주소: `http://localhost:8080`

### 2) 프론트엔드 실행 (`library-manager`)

별도 터미널에서 실행합니다. (Windows PowerShell 실행 정책 오류 시 `npm.cmd` 사용)

```bash
cd library-manager
npm install
npm run dev
```

- 프론트엔드 접속 주소: `http://localhost:5173`

### 3) 테스트 계정 (로컬 개발 기준)

| 권한 | 이메일 | 비밀번호 | 용도 |
| :--- | :--- | :--- | :--- |
| `ADMIN` | `admin@example.com` | `1234` | 도서 등록·수정·삭제, 관리자 페이지(`/admin`), 전체 후기 관리 |
| `USER` |  회원가입 후 사용|  | 도서 대여·반납, 좋아요, 즐겨찾기, 후기, 마이페이지(`/mypage`) |

---

## 4. API 명세

- **Base URL**: `http://localhost:8080` (프론트엔드에서는 `/api` 접두사로 호출)
- **인증 방식**: Spring Security 세션 쿠키 (`JSESSIONID`, `credentials: 'include'`)
- **공통 에러 형식**: `{ "status": 401, "code": "LOGIN_FAILED", "message": "..." }`

### 1) 인증 및 회원

| 기능 | Method | Endpoint | 권한 | 결과 |
| :--- | :--- | :--- | :--- | :--- |
| 회원가입 | `POST` | `/auth/signup` | 전체 | `201`, `UserResponse` |
| 로그인 | `POST` | `/auth/login` | 전체 | `200`, `UserResponse` + `JSESSIONID` |
| 로그아웃 | `POST` | `/auth/logout` | 전체 | `204`, 세션 무효화 |
| 내 정보 조회 | `GET` | `/users/me` | 인증 사용자 | `200`, `UserResponse` |
| 내 정보 수정 | `PATCH` | `/users/me` | 인증 사용자 | `200`, `UserResponse` |
| 비밀번호 변경 | `PATCH` | `/users/me/password` | `USER` | `204` (현재 비밀번호 검증, 새 비밀번호 8자 이상, 20자 이하) |
| 회원 탈퇴 | `DELETE` | `/users/me` | 인증 사용자 | `204` (소프트 삭제, 대여 중 도서 있으면 `409`) |

### 2) 도서 (`books`)

| 기능 | Method | Endpoint | 권한 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| 목록·검색·정렬 | `GET` | `/books` | 전체 | `page`(0부터), `size`(1~50), `sort`(`latest`, `updated`, `title`, `likes`), `keyword`, `favoriteOnly` 지원 |
| 중복 검사 | `GET` | `/books?title={t}&content={c}` | 전체 | 제목·내용 동일 도서 존재 여부 확인 |
| 상세 조회 | `GET` | `/books/{id}` | 전체 | 도서 정보, 좋아요 수/여부, `rentable`, `deleted` 반환 |
| 도서 등록 | `POST` | `/books` | `ADMIN` | 제목(100자), 저자(50자), 내용 검증 후 등록 |
| 도서 수정·표지 저장 | `PATCH` | `/books/{id}` | `ADMIN` | 전달된 필드만 부분 수정 (`coverImageUrl` 포함) |
| 도서 삭제 | `DELETE` | `/books/{id}` | `ADMIN` | `deletedAt` 기록(소프트 삭제), 대여 중 도서는 `409` |

### 3) 좋아요 (`likes`) 및 즐겨찾기 (`favorites`)

| 기능 | Method | Endpoint | 권한 | 결과 |
| :--- | :--- | :--- | :--- | :--- |
| 좋아요 등록 | `POST` | `/books/{bookId}/likes` | `USER` | 중복 시 `409 Conflict` |
| 좋아요 취소 | `DELETE` | `/books/{bookId}/likes` | `USER` | `204 No Content` |
| 내 즐겨찾기 목록 | `GET` | `/users/me/favorites` | `USER` | `200`, 즐겨찾기 배열 (최신순) |
| 즐겨찾기 추가 | `POST` | `/books/{bookId}/favorites` | `USER` | `201`, 추가된 즐겨찾기 (UNIQUE 제약) |
| 즐겨찾기 삭제 | `DELETE` | `/books/{bookId}/favorites` | `USER` | `204 No Content` |

### 4) 후기 (`reviews`)

| 기능 | Method | Endpoint | 권한 | 결과 |
| :--- | :--- | :--- | :--- | :--- |
| 도서별 후기 조회 | `GET` | `/books/{bookId}/reviews` | 전체 | `200`, 작성일 내림차순 |
| 후기 등록 | `POST` | `/books/{bookId}/reviews` | `USER` | `201`, 내용 1~2,000자 |
| 후기 수정 | `PATCH` | `/reviews/{reviewId}` | 작성자 또는 `ADMIN` | `200`, 수정된 후기 |
| 후기 삭제 | `DELETE` | `/reviews/{reviewId}` | 작성자 또는 `ADMIN` | `204 No Content` |

### 5) 대여 및 반납 (`rentals`)

| 기능 | Method | Endpoint | 권한 | 결과 |
| :--- | :--- | :--- | :--- | :--- |
| 내 대여 목록 | `GET` | `/users/me/rentals` | `USER` | `200`, 대여 기록 배열 (`RENTING`, `OVERDUE`, `RETURNED`) |
| 도서 대여 | `POST` | `/books/{bookId}/rentals` | `USER` | `201` (1인 최대 3권, 14일, 중복·초과 시 `409`) |
| 도서 반납 | `PATCH` | `/rentals/{rentalId}/return` | `USER` (본인) | `200` (타인 기록 `403`, 이미 반납 `409`) |

### 6) 관리자 (`admin`)

| 기능 | Method | Endpoint | 권한 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| 요약 통계 | `GET` | `/admin/summary` | `ADMIN` | 전체 도서(삭제 제외), 현재 대여 중, 연체 중, 활성 회원 수 |
| 전체 대여 현황 | `GET` | `/admin/rentals?status={status}` | `ADMIN` | `status`: `RENTED`(기본), `OVERDUE`, `RETURNED`, `ALL` |

---

## 5. R&R (담당 범위)

| 이름 | 역할 | 주요 담당 범위 |
| :--- | :--- | :--- |
| **양태호** | PM · 조장 | **즐겨찾기 백엔드**(`Favorite` 엔티티·Repository·Service·Controller, UNIQUE 제약 및 로그인 사용자 기반 API), **마이페이지 프론트엔드**(`MyPageLayout`, `MyRentalsPage` 통합, `AccountWithdrawalPage`, 비밀번호 변경 화면 구조, `USER`/`ADMIN` 접근 분리), 팀 일정·QA 조율 |
| **김병헌** | Backend · Frontend | **도서(`books`)** 엔티티(`TEXT` 표지 컬럼, 소프트 삭제) 및 CRUD·검색 API, **좋아요(`likes`)** 엔티티·유니크 제약·실시간 집계 연동, **관리자(`admin`)** 요약·대여 현황 API 및 `/admin` 대시보드 UI·`AdminRoute` 가드·헤더 권한 분기 |
| **김연신** | Backend · Infra | **회원·로그인**(Spring Security 세션, BCrypt, `SecurityConfig`), **예외 처리 통일**(`ErrorCode`, `GlobalExceptionHandler`, 프론트 `apiClient.js`), **도서 목록 서버 페이지네이션**(`Pageable`, `BookPageResponse`), **회원·도서 소프트 삭제**, **표지 이미지 압축 및 배포**(Neon PostgreSQL, Docker, Cloud Run, Vercel) |
| **김은서** | Backend · Frontend | **비밀번호 변경** 백엔드(`PATCH /users/me/password`, 현재 비밀번호 검증·8자 이상 규칙) 및 프론트엔드(`PasswordChangePage.jsx`, 배너 알림 전환), 도서 목록·상세 카드 입체감(elevation) 및 로그인 안내 문구 UI 개선 |
| **양채훈** | Backend · Frontend | **도서 대여·반납(`rentals`)** 엔티티·API(1인 3권, 14일, 연체 상태 계산), `active_book_id` 유니크 제약 및 `PESSIMISTIC_WRITE` 행 잠금 기반 동시성 제어, 도서 상세 대여 상태·대여하기 버튼 및 초기 내 대여 화면(`MyRentalsPage`) 구현 |
| **조대희** | Backend · Frontend | **후기(`reviews`)** 엔티티·CRUD API, `@AuthenticationPrincipal LoginUser` 기반 권한 검증(작성자·`ADMIN`), 작성자 이름 연동, 프론트엔드 `ReviewSection` 컴포넌트 및 `reviewApi.js` 구현 |

---

## 6. 트러블슈팅

### 1) 보안 및 인증 구조 개선
- **사용자 ID 파라미터 위변조 방지**
    - **문제**: 초기 개발 단계에서 좋아요·후기·대여 API가 요청 파라미터나 JSON Body로 `userId`를 직접 받아 타인 명의로 요청할 수 있었고, `SecurityConfig`의 `permitAll` 규칙 순서로 인해 하위 권한 규칙이 무력화되는 문제가 있었습니다.
    - **해결**: 모든 인증 API를 `@AuthenticationPrincipal LoginUser` 기준으로 교체하고, `SecurityConfig` 규칙 순서를 재정리했으며 `/error` 경로를 허용해 실제 예외 상태 코드가 `401`로 가려지지 않도록 수정했습니다.

### 2) 동시성 제어 및 성능 최적화
- **동시 대여 및 3권 제한 초과 차단**
    - **문제**: 단순 조회 후 저장 방식에서는 두 사용자가 같은 도서를 동시에 대여하거나, 한 사용자가 동시에 여러 권을 요청해 3권 제한을 넘길 수 있었습니다.
    - **해결**: 대여 중일 때만 `book_id`를 담고 반납 시 `null`이 되는 `active_book_id` 컬럼에 유니크 제약을 걸고 `saveAndFlush()`로 중복 대여를 차단(`409`)했습니다. 3권 제한은 사용자 행에 `PESSIMISTIC_WRITE` 잠금을 적용해 순차 처리했습니다.
- **`Rental` 정규화에 따른 N+1 쿼리 및 삭제 도서 대응**
    - **문제**: `Rental` 엔티티 정규화로 `bookTitle`, `bookAuthor`가 제거되면서 관리자 대여 현황 조회 시 건별 `findById()` 호출에 따른 N+1 쿼리 위험이 발생했습니다.
    - **해결**: `AdminService.getRentals()`에서 `userId`와 `bookId`를 `Set`으로 모아 `findAllById()`로 일괄 조회한 뒤 `Map`으로 매핑하고, 삭제된 도서는 `"삭제된 도서"`로 안전하게 표시했습니다.
- **표지 이미지 대용량 통신 및 Neon 전송량 초과**
    - **문제**: 원본 Base64 표지(장당 약 3.5MB)로 인해 목록 20건 로딩에 약 27초(70MB)가 소요되고 Neon 무료 전송량(5GB)이 빠르게 소진되었습니다.
    - **해결**: Canvas API로 표지를 가로 600px JPEG(110~150KB)로 압축해 로딩 시간을 약 1.2초(2.6MB)로 단축했습니다.

### 3) 기능 오류 수정 및 프론트엔드 연동
- **로그아웃 후 화면이 로그인 상태로 남음**
    - **문제**: 로그아웃 API가 `200` + 빈 본문을 반환했는데 프론트엔드가 `response.json()`을 호출해 파싱 오류가 발생했고, 로그아웃 처리가 끝나지 않았습니다.
    - **해결**: 백엔드는 `204 No Content`로 응답하도록 바꾸고, 프론트엔드는 본문이 비어 있으면 `null`을 반환하도록 수정했습니다.
- **AI 표지가 있는 도서만 대여 실패 (`409` "이미 대여 중")**
    - **문제**: 대여 테이블에 복사해 두던 표지 컬럼이 `VARCHAR(255)`여서 AI 표지(긴 문자열)를 저장할 때 DB 오류가 발생했고, 서비스가 이 DB 예외를 모두 중복 대여로 간주해 `409`로 잘못 변환했습니다.
    - **해결**: 도서가 소프트 삭제로 남아 있어 복사본이 필요 없으므로 `Rental`의 복사 컬럼을 제거했습니다. 또한 DB 예외를 한 가지 의미로 단정해 변환하지 않도록 했습니다.
- **권한별 UI 분리 및 알림 개선**
    - **문제**: 일반 사용자 전용 마이페이지와 관리자 화면의 진입 경로가 혼재되었고, 비밀번호 변경 시 브라우저 `alert` 창이 화면 흐름을 끊었습니다.
    - **해결**: `MyPageLayout`과 `AdminRoute`로 권한별 접근을 분리하고, 공통 배너 알림으로 성공·오류 안내를 통일했습니다.

### 4) DB 마이그레이션 및 배포
- **PostgreSQL `@Lob` 매핑 및 에러 분기 깨짐**
    - **문제**: H2에서 PostgreSQL(Neon)로 전환 시 `@Lob String`이 `oid` 타입으로 생성되었고, 프론트엔드가 에러 메시지 문자열로 분기해 백엔드 문구 변경 시 오류가 발생했습니다.
    - **해결**: 표지·본문 컬럼을 `@Column(columnDefinition = "TEXT")`로 변경하고, 백엔드 `ErrorCode` enum과 프론트엔드 공통 `apiClient.js`를 도입해 모든 분기를 `err.code` 기준으로 통일했습니다.
- **Vercel 프록시 환경 CORS 403 오류**
    - **문제**: 배포 환경에서 목록 조회(`GET`)는 정상이나 로그인(`POST`) 시 `403`이 발생했습니다.
    - **해결**: Vercel이 전달하는 `Origin` 헤더를 허용하도록 `WebConfig`에서 `CORS_ALLOWED_ORIGINS` 환경변수를 `allowedOriginPatterns`로 적용했습니다.
---

## 7. 주요 구현 결과

- **회원·인증·보안**: Spring Security 세션 로그인, BCrypt 암호화, `USER`/`ADMIN` 권한 분리, 회원·도서 소프트 삭제
- **도서·좋아요·즐겨찾기·후기**: 서버 사이드 페이지네이션·검색·좋아요순 정렬, 중복 방지 좋아요·즐겨찾기, 작성자·관리자 권한 기반 후기 CRUD
- **대여·반납·마이페이지**: 동시성 제어가 적용된 대여·반납 시스템, 마이페이지 통합(내 대여·비밀번호 변경·회원 탈퇴)
- **관리자 대시보드 (`/admin`)**: 전체 도서·대여 중·연체 중·활성 회원 요약 카드 및 상태별 대여 현황 테이블
- **클라우드 배포**: Vercel(프론트) + Google Cloud Run(백엔드) + Neon PostgreSQL(DB) 기반 실서비스 배포 완료

### 주요 화면 스크린샷

| 도서 목록 (카드형) | 관리자 페이지 (`/admin`) |
| :---: | :---: |
| <img src="./images/BookCard.png" alt="도서 목록 페이지" width="400" /> | <img src="./images/adminPage.png" alt="관리자 페이지" width="400" /> |

| 마이페이지 · 내 대여 |                        도서 상세 후기 목록                        |
| :---: |:-----------------------------------------------------------------:|
| <img src="./images/MyRentals.png" alt="내 대여 화면" width="400" /> | <img src="./images/ReviewList.png" alt="후기 목록" width="400" /> |

|                             후기 작성 및 수정                             |                             삭제된 책 페이지 조회                            |
|:-------------------------------------------------------------------------:|:-------------------------------------------------------------------------:|
| <img src="./images/ReviewEdit.png" alt="후기 작성 및 수정" width="400" /> | <img src="./images/deletedBook.png" alt="삭제된 책 페이지 조회" width="400" /> |