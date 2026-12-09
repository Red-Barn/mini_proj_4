# 도서관리 시스템 — Rentals 파트

도서관리 시스템(`mini_proj_4`) 중 **도서 대여(`rentals`)** 기능의 백엔드 API와 초기 프론트엔드(대여하기 버튼, 내 대여 화면)를 정리한 문서입니다.

## 목차

1. [개요](#1-개요)
2. [기술 스택](#2-기술-스택)
3. [실행 방법](#3-실행-방법)
4. [API 명세](#4-api-명세)
5. [R&R (담당 범위)](#5-rr-담당-범위)
6. [트러블슈팅](#6-트러블슈팅)
7. [주요 구현 결과](#7-주요-구현-결과)

## 1. 개요

ERD에 정의된 `rentals` 테이블을 기준으로 대여 기능을 새로 설계·구현했습니다. 이후 로그인 방식(Spring Security 세션)이 도입되면서 전체 코드를 로그인 사용자 기준으로 다시 정리했습니다.

- **대여**: 일반 회원(`USER`)만 대여 가능, 1인 최대 3권, 대여 기간 14일
- **반납**: 본인이 대여한 도서만 반납 가능, 중복 반납 차단
- **내 대여 목록**: 대여 중 · 연체 · 반납 완료 상태를 서버에서 계산해 최신순으로 반환
- **동시성 처리**: 같은 도서를 여러 명이 동시에 대여하거나, 한 사용자가 동시에 여러 권을 대여해 3권 제한을 넘기는 경우를 DB 수준에서 차단
- **도서 연동**: 도서 상세의 대여 가능 여부(`rentable`), 대여 중 도서 삭제 차단
- **초기 프론트엔드**: 도서 상세의 대여 상태·대여하기 버튼, 내 대여 화면(`/rentals`) → 현재는 마이페이지(`/mypage/rentals`)로 통합

## 2. 기술 스택

| 구분 | 기술 |
| ----- | ----- |
| **Backend** | Java 17, Spring Boot, Spring Data JPA, Spring Security, Lombok |
| **Frontend** | React 19, React Router 7, Vite, JavaScript, CSS |
| **Database** | H2(개발 초기) → PostgreSQL · Neon |
| **Build & Test** | Gradle, npm, JUnit 5, Mockito |

## 3. 실행 방법

> **사전 요구 사항**: JDK 17 이상, Node.js 및 npm
>
> Vite 개발 서버가 `/api` 요청을 Spring Boot(`8080`)로 프록시하므로 **백엔드를 먼저 실행**해야 합니다.

### 1) 백엔드 실행 (`library-backend`)

DB 접속 정보는 환경변수로 설정합니다. 저장소에는 포함하지 않습니다.

| 환경변수 | 설명 |
| ----- | ----- |
| `DB_URL` | PostgreSQL JDBC 연결 주소 (미설정 시 H2 메모리 DB) |
| `DB_USERNAME` | DB 사용자 이름 |
| `DB_PASSWORD` | DB 비밀번호 |

```powershell
cd library-backend
.\gradlew.bat bootRun
```

### 2) 프론트엔드 실행 (`library-manager`)

```bash
cd library-manager
npm install
npm run dev
```

- 접속 주소: `http://localhost:5173`
- `USER` 계정으로 로그인 → 도서 상세에서 **대여하기** → 헤더의 **마이페이지 > 내 대여**에서 확인·반납

## 4. API 명세

- **Base URL**: `http://localhost:8080` (프론트엔드에서는 `/api` 접두사로 호출)
- **인증 방식**: Spring Security 세션 쿠키 (`JSESSIONID`, `credentials: 'include'`)
- 요청에서 사용자 ID를 받지 않고, 로그인 사용자(`@AuthenticationPrincipal LoginUser`) 기준으로 처리

| 기능 | Method | Endpoint | 권한 | 결과 |
| ----- | ----- | ----- | ----- | ----- |
| 내 대여 목록 | `GET` | `/users/me/rentals` | `USER` | `200`, 대여 기록 배열 (최신순) |
| 대여하기 | `POST` | `/books/{id}/rentals` | `USER` | `201`, 생성된 대여 기록 |
| 반납하기 | `PATCH` | `/rentals/{id}/return` | `USER` (본인) | `200`, 반납된 대여 기록 |

**응답 예시** (`POST /books/12/rentals`)

```json
{
  "id": 7,
  "userId": 2,
  "bookId": 12,
  "book": {
    "id": 12,
    "title": "종이비행기의 여행",
    "author": "임하람",
    "coverImageUrl": "..."
  },
  "rentedAt": "2026-12-01T09:00:00Z",
  "dueAt": "2026-12-15T09:00:00Z",
  "returnedAt": null,
  "status": "RENTING"
}
```

- `status`: `RENTING`(대여 중), `OVERDUE`(반납 기한 경과), `RETURNED`(반납 완료) — 조회 시점 기준으로 서버에서 계산

**에러 응답**

| 상황 | 상태 코드 | 에러 코드 |
| ----- | ----- | ----- |
| 비로그인 | `401` | `UNAUTHORIZED` |
| `ADMIN` 계정으로 대여·반납·목록 조회 | `403` | `USER_ROLE_REQUIRED` |
| 다른 사람의 대여 기록 반납 | `403` | `RENTAL_NOT_OWNER` |
| 존재하지 않거나 삭제된 도서 대여 | `404` | `BOOK_NOT_FOUND` |
| 존재하지 않는 대여 기록 반납 | `404` | `RENTAL_NOT_FOUND` |
| 이미 대여 중인 도서 | `409` | `BOOK_ALREADY_RENTED` |
| 3권 초과 대여 | `409` | `RENTAL_LIMIT_EXCEEDED` |
| 이미 반납한 기록 재반납 | `409` | `RENTAL_ALREADY_RETURNED` |

## 5. R&R (담당 범위)

### Backend — 대여

| 파일 | 역할 |
| ----- | ----- |
| `domain/Rental.java` | 대여 엔티티, 반납 기한(14일) 계산, `active_book_id` 유니크 제약, 조회용 인덱스, 반납·연체 판단 메서드 |
| `repository/RentalRepository.java` | 사용자별 대여 기록 조회, 대여 중 여부·대여 권수 확인, 사용자 행 잠금(`lockUser`) |
| `service/RentalService.java` | 대여·반납·목록 조회 로직, `USER` 권한 확인, 3권 제한, 동시 대여 충돌 처리 |
| `controller/RentalController.java` | 대여 API 3개 |
| `dto/rental/RentalResponse.java` | 대여 응답과 상태(`RENTING`/`OVERDUE`/`RETURNED`) 계산 |
| `dto/rental/BookSummary.java` | 대여 목록에 함께 보여줄 도서 요약 |

- **도서 연동** (`BookService`): 도서 상세 응답에 대여 가능 여부(`rentable`) 추가, 대여 중인 도서 삭제 차단

### Frontend — 대여 초기 화면

| 위치 | 역할 |
| ----- | ----- |
| `services/rentalApi.js` | 내 대여 목록 · 대여하기 · 반납하기 API 호출 |
| `pages/BookDetailPage.jsx` | 대여 상태 배지(대여 가능/대여 중), `USER` 전용 대여하기 버튼, 비로그인 시 로그인 안내, 다른 사용자가 먼저 대여한 경우 화면 상태 갱신 |
| `pages/MyRentalsPage.jsx` | 내 대여 화면: 상태별 요약, 반납 버튼, 대여 중·연체를 앞에 두는 정렬, 페이지네이션(10개씩) |
| `css/MyRentalsPage.css`, `css/BookDetailPage.css` | 내 대여 목록과 상세 페이지 대여·후기 영역 스타일 |

- 내 대여 화면은 이후 팀원의 마이페이지 작업으로 `pages/mypage/MyRentalsPage.jsx`(`/mypage/rentals`)로 이동·통합되었고, 기존 `/rentals` 주소는 마이페이지로 연결됩니다.

## 6. 트러블슈팅

### 1) 같은 도서 동시 대여

- **문제**: "대여 중인지 확인 → 저장" 순서로만 처리하면, 두 사용자가 동시에 요청했을 때 둘 다 확인을 통과해 같은 도서가 두 번 대여될 수 있었습니다.
- **해결**: 대여 중일 때만 `book_id`를 담고 반납하면 `null`이 되는 `active_book_id` 컬럼에 유니크 제약을 걸었습니다. 반납된 기록은 `null`이라 여러 개 존재할 수 있고, 대여 중인 기록은 도서당 1개만 허용됩니다. 저장은 `saveAndFlush()`로 즉시 INSERT해 유니크 위반을 서비스 안에서 잡고 `409 BOOK_ALREADY_RENTED`로 응답합니다.

### 2) 한 사용자의 동시 요청으로 3권 제한 초과

- **문제**: 한 사용자가 서로 다른 도서를 동시에 대여하면, 각 요청이 "현재 2권"으로 보고 통과해 4권 이상 대여될 수 있었습니다.
- **해결**: 대여 시작 시 사용자 행을 `PESSIMISTIC_WRITE`(`SELECT ... FOR UPDATE`)로 잠가, 같은 사용자의 대여 요청이 한 건씩 순서대로 처리되도록 했습니다.

### 3) 로그인 도입에 따른 전체 수정

- **문제**: 초기에는 로그인 기능이 없어 임시로 사용자 ID를 직접 받아 처리했는데, Spring Security 세션 로그인이 도입되면서 구조를 바꿔야 했습니다.
- **해결**: 컨트롤러에서 `@AuthenticationPrincipal LoginUser`로 로그인 사용자를 받고, 서비스의 `requireUser()`에서 `USER` 권한만 통과시키도록 정리했습니다. 비로그인은 `SecurityConfig`에서 `401`, `ADMIN`은 `403`으로 처리됩니다.

### 4) 대여 중인 도서 삭제와 삭제된 도서의 대여 기록

- **문제**: 관리자가 대여 중인 도서를 삭제하면 대여 기록이 존재하지 않는 도서를 가리키게 되고, 반납 완료된 기록도 도서 정보가 사라져 목록에 표시할 수 없었습니다.
- **해결**: 반납되지 않은 대여가 있으면 도서 삭제를 `409`로 막았습니다. 삭제된 도서의 기록은 처음에 대여 당시 도서 정보(제목·저자·표지)를 대여 기록에 함께 저장하는 방식으로 해결했습니다.
- **비고**: 이후 팀에서 도서 삭제를 소프트 삭제(`deletedAt`)로 바꾸면서, 대여 기록은 도서의 현재 정보를 조회해 표시하는 방식으로 정리되었습니다.

## 7. 주요 구현 결과

- 로그인 사용자 기준 대여 · 반납 · 내 대여 목록 API 구현
- 1인 3권 제한, 14일 반납 기한, 대여 중 · 연체 · 반납 완료 상태 계산
- 유니크 제약과 행 잠금으로 동시 대여 상황에서도 중복 대여와 권수 초과 차단
- `ADMIN` 계정의 대여 차단, 본인 기록만 반납 가능
- 도서 상세의 대여 가능 여부 표시와 대여 중 도서 삭제 차단
- 도서 상세 대여하기 버튼과 내 대여 화면(요약 · 반납 · 정렬 · 페이지네이션) 초기 구현 → 마이페이지로 통합

### 주요 화면 스크린샷

| 마이페이지 · 내 대여 |
| ----- |
| <img src="../images/MyRentals.png" alt="내 대여 화면" width="600" /> |
