# 도서관리 시스템 — Books · Likes · Admin 파트

도서관리 시스템(`mini_proj_4`) 중 **도서 관리(`books`)**, **좋아요(`likes`)**, **관리자 대시보드(`admin`)** 기능의 백엔드 API 및 프론트엔드 연동을 정리한 문서입니다.

## 목차

1. [개요](#1-개요)
2. [기술 스택](#2-기술-스택)
3. [실행 방법](#3-실행-방법)
4. [API 명세](#4-api-명세)
5. [R&R (담당 범위)](#5-rr-담당-범위)
6. [트러블슈팅](#6-트러블슈팅)
7. [주요 구현 결과](#7-주요-구현-결과)

## 1. 개요

기존 `json-server` 기반의 도서 관리 화면을 Spring Boot + JPA 백엔드로 전환하고, 도서 좋아요 기능과 관리자 전용 대시보드를 구현했습니다.

- **도서 (`books`)**: 도서 목록·검색·정렬·상세 조회, 관리자 전용 도서 등록·수정·소프트 삭제, `db.json` 기반 초기 도서 데이터 자동 적재
- **좋아요 (`likes`)**: 일반 회원(`USER`) 전용 좋아요 등록·취소, DB 유니크 제약 기반 중복 방지, 도서 목록/상세 응답 내 좋아요 수 및 사용자 좋아요 여부 실시간 집계
- **관리자 (`admin`)**: `ADMIN` 권한 전용 요약 통계(전체 도서·대여 중·연체 중·활성 회원) 및 상태별 전체 대여 현황 조회 대시보드

## 2. 기술 스택

| 구분 | 기술 |
| ----- | ----- |
| **Backend** | Java 17, Spring Boot 4.2.0, Spring Data JPA, Spring Security, Jackson 3 (`tools.jackson.databind`), Lombok |
| **Frontend** | React 19, React Router 7, Vite 8, JavaScript (ES Modules), CSS |
| **Build & Test** | Gradle, npm, JUnit 5 |

## 3. 실행 방법

> **사전 요구 사항**: JDK 17 이상, Node.js 및 npm
>
> Vite 개발 서버가 `/api` 요청을 Spring Boot(`8080`)로 프록시하므로 **백엔드를 먼저 실행**해야 합니다.

### 1) 백엔드 실행 (`library-backend`)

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

### 2) 프론트엔드 실행 (`library-manager`)

```bash
cd library-manager
npm install
npm run dev
```

- 접속 주소: `http://localhost:5173`

### 3) 테스트 계정

| 권한 | 이메일 | 비밀번호 | 용도 |
| ----- | ----- | ----- | ----- |
| `ADMIN` | `admin@example.com` | `1234` | 도서 등록·수정·삭제, 관리자 페이지(`/admin`) |
| `USER` | `red_barn@naver.com` | `1234` | 도서 조회, 좋아요 등록·취소 |

## 4. API 명세

- **Base URL**: `http://localhost:8080` (프론트엔드에서는 `/api` 접두사로 호출)
- **인증 방식**: Spring Security 세션 쿠키 (`JSESSIONID`, `credentials: 'include'`)
- **공통 에러 형식**: `{ "status": 403, "code": "FORBIDDEN", "message": "권한이 없습니다." }`

### 1) 도서 (`books`)

| 기능 | Method | Endpoint | 권한 | 설명 |
| ----- | ----- | ----- | ----- | ----- |
| 목록·검색·정렬 | `GET` | `/books` | 전체 | `page`, `size`(최대 50), `sort`(`latest`, `updated`, `title`, `likes`), `keyword`, `favoriteOnly` 지원 |
| 중복 검사 | `GET` | `/books?title={t}&content={c}` | 전체 | 제목·내용 동일 도서 존재 여부 확인 |
| 상세 조회 | `GET` | `/books/{id}` | 전체 | 도서 정보, 좋아요 수/여부, 대여 가능 여부 반환 |
| 도서 등록 | `POST` | `/books` | `ADMIN` | 제목(100자), 저자(50자), 내용 공백/중복 검증 후 등록 |
| 도서 수정·표지 저장 | `PATCH` | `/books/{id}` | `ADMIN` | 전달된 필드만 부분 수정 (`coverImageUrl` 포함) |
| 도서 삭제 | `DELETE` | `/books/{id}` | `ADMIN` | `deletedAt` 기록(소프트 삭제), 대여 중 도서는 `409 Conflict` |

### 2) 좋아요 (`likes`)

| 기능 | Method | Endpoint | 권한 | 설명 |
| ----- | ----- | ----- | ----- | ----- |
| 좋아요 등록 | `POST` | `/books/{bookId}/likes` | `USER` | `(user_id, book_id)` 중복 시 `409 Conflict` |
| 좋아요 취소 | `DELETE` | `/books/{bookId}/likes` | `USER` | 본인 좋아요 기록 삭제 (`204 No Content`) |

- 좋아요 수는 `likes` 테이블 집계로 계산되어 도서 목록·상세 응답에 함께 내려줍니다.
- `ADMIN` 계정은 좋아요 API 호출 시 `403 Forbidden`으로 제한됩니다.

### 3) 관리자 (`admin`)

| 기능 | Method | Endpoint | 권한 | 설명 |
| ----- | ----- | ----- | ----- | ----- |
| 요약 통계 | `GET` | `/admin/summary` | `ADMIN` | 전체 도서, 현재 대여 중, 연체 중, 활성 회원 수 반환 |
| 전체 대여 현황 | `GET` | `/admin/rentals?status={status}` | `ADMIN` | `status`: `RENTED`(기본), `OVERDUE`, `RETURNED`, `ALL` |

**`GET /admin/summary` 응답 예시**

```json
{
  "totalBooks": 23,
  "activeRentals": 2,
  "overdueRentals": 1,
  "activeUsers": 3
}
```

**`GET /admin/rentals?status=RENTED` 응답 예시**

```json
[
  {
    "rentalId": 1,
    "bookId": 12,
    "bookTitle": "종이비행기의 여행",
    "bookAuthor": "임하람",
    "userId": 2,
    "userName": "김병헌",
    "userEmail": "behoney1111@gmail.com",
    "userDeleted": false,
    "rentedAt": "2026-12-01T09:00:00Z",
    "dueAt": "2026-12-15T09:00:00Z",
    "returnedAt": null,
    "overdue": false
  }
]
```

## 5. R&R (담당 범위)

### Backend

- **도서 (`books`)**: `Book` 엔티티(`@Lob` 표지 컬럼, 소프트 삭제), 도서 CRUD 및 정렬/검색 API, `LibraryBackendApplication`의 `db.json` 초기 도서 적재(`CommandLineRunner`)
- **좋아요 (`likes`)**: `Like` 엔티티 및 `(user_id, book_id)` 유니크 제약 설계, 좋아요 등록·취소 API, 도서 조회 시 좋아요 수 및 사용자별 좋아요 여부 집계 연동
- **관리자 (`admin`)**: `AdminController`, `AdminService`, `AdminSummaryResponse`, `AdminRentalResponse` 구현, `ADMIN` 권한 전용 라우트 보호

### Frontend

- **관리자 페이지 (`/admin`)**: `AdminPage.jsx`, `AdminPage.css`, `adminApi.js`, `AdminRoute` 접근 가드 구현 및 마이페이지와 통일된 카드형 대시보드 UI 적용
- **라우팅·헤더 병합**: `App.jsx`, `Header.jsx`에서 관리자 메뉴(`관리자 페이지`, `책 등록`)와 일반 회원 메뉴(`마이페이지`) 권한별 분기 처리

## 6. 트러블슈팅

### 1) `Rental` 엔티티 정규화에 따른 N+1 쿼리 및 삭제 도서 대응

- **문제**: `Rental` 엔티티에서 `bookTitle`, `bookAuthor` 필드가 제거되고 `bookId`만 남게 되면서 `AdminRentalResponse` 생성 시 컴파일 에러가 발생했고, 대여 건마다 `bookRepository.findById()`를 호출하면 N+1 쿼리가 발생하는 문제가 있었습니다.
- **해결**: `AdminService.getRentals()`에서 대여 목록의 `userId`와 `bookId`를 각각 `Set`으로 수집한 뒤 `findAllById()`로 한 번에 조회해 `Map`으로 매핑했습니다. 또한 도서가 삭제되어 `Book`이 `null`인 경우 `"삭제된 도서"`로 안전하게 표시하도록 처리했습니다.

### 2) 초기 개발 단계에서의 `db.json` 적재 오류 및 대용량 표지 이미지 저장 처리

- **문제**: 초기 개발 단계에서 `db.json`을 읽어 시드 도서 데이터를 적재하는 과정에서 ① `FileNotFoundException: class path resource [db.json]` 오류, ② Base64 표지 이미지 문자열 길이 초과 위험이 발생했습니다.
- **해결**:
  1. `db.json`을 `library-backend/src/main/resources/` 경로에 배치해 클래스패스 리소스 로딩 오류를 해결했습니다.
  2. `Book.coverImageUrl`에 `@Lob`을 적용해 대용량 Base64 이미지도 DB에 정상 저장되도록 처리했습니다.
- **비고**: 이후 서버 환경이 변경됨에 따라 `db.json` 초기 적재 로직은 최종 코드에서 제거되었습니다.

## 7. 주요 구현 결과

- **도서 관리 (`books`)**: 초기 시드 데이터(`db.json`) 자동 적재, 소프트 삭제 및 대여 중 도서 삭제 차단, 목록/검색/상세 API 안정화
- **좋아요 (`likes`)**: 중복 없는 좋아요 등록·취소, 도서 목록(좋아요순 정렬 포함) 및 상세 화면과의 실시간 집계 연동
- **관리자 대시보드 (`/admin`)**: 전체 도서·대여 중·연체 중·활성 회원 4개 지표 요약 카드와 상태별(`대여 중`, `연체 중`, `반납 완료`, `전체 기록`) 대여 현황 테이블 구현

### 주요 화면 스크린샷

| 도서 목록 (카드형) | 관리자 페이지 (`/admin`) |
| ----- | ----- |
| <img src="../images/BookCard.png" alt="목록 페이지" width="400" /> | <img src="../images/adminPage.png" alt="관리자 페이지" width="400" /> |