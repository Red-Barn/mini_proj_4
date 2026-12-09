
# 도서관리 시스템 — Reviews 파트

도서관리 시스템(`mini_proj_4`) 중 **도서 후기(`reviews`)** 기능의 백엔드 API 및 프론트엔드 연동을 정리한 문서입니다.

## 목차

1. [개요](#1-개요)
2. [기술 스택](#2-기술-스택)
3. [실행 방법](#3-실행-방법)
4. [API 명세](#4-api-명세)
5. [R&R (담당 범위)](#5-rr-담당-범위)
6. [트러블슈팅](#6-트러블슈팅)
7. [주요 구현 결과](#7-주요-구현-결과)

## 1. 개요

도서관리 시스템에 Spring Boot + JPA 기반의 후기 CRUD 기능을 구현하고, React 도서 상세 페이지와 연동하여 회원별 후기 작성·수정·삭제 기능을 제공했습니다.

- **후기 (`reviews`)**: 도서별 후기 조회, 일반 회원(`USER`) 전용 후기 등록, 작성자 또는 관리자(`ADMIN`)의 후기 수정·삭제 기능
- **인증 및 권한 (`security`)**: Spring Security의 `@AuthenticationPrincipal`을 이용한 로그인 사용자 식별 및 사용자 역할에 따른 접근 권한 검증
- **프론트엔드 (`ReviewSection`)**: 도서 상세 페이지 내 후기 목록 및 작성 UI, 수정·삭제 버튼, 후기 등록·변경 후 목록 갱신 기능

## 2. 기술 스택

| 구분 | 기술 |
| ----- | ----- |
| **Backend** | Java 17, Spring Boot 4.2.0, Spring Data JPA, Spring Security |
| **Frontend** | React 19, React Router 7, Vite 8, JavaScript (ES Modules), CSS |
| **Database** | PostgreSQL, Hibernate ORM |
| **Build & Test** | Gradle, npm, Postman |

## 3. 실행 방법

> **사전 요구 사항**: JDK 17 이상, Node.js 및 npm
>
> Vite 개발 서버가 `/api` 요청을 Spring Boot(`8080`)로 프록시하므로 **백엔드를 먼저 실행**해야 합니다.
>
> 공용 PostgreSQL DB 연결 시 프로젝트에 설정된 DB 환경 변수가 필요합니다.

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

Windows PowerShell에서 npm 스크립트 실행 제한 오류가 발생할 경우:

```powershell
npm.cmd install
npm.cmd run dev
```

- 접속 주소: `http://localhost:5173`

### 3) 테스트 계정

| 권한 | 이메일 | 비밀번호 | 용도 |
| ----- | ----- | ----- | ----- |
| `ADMIN` | `admin@example.com` | `1234` | 전체 후기 수정·삭제 권한 확인 |
| `USER` | `red_barn@naver.com` | `1234` | 후기 등록, 본인 후기 수정·삭제 |

※ 팀에서 공유한 개발용 테스트 계정이며, 실제 DB에 존재하는 계정으로 테스트해야 합니다.

## 4. API 명세

- **Base URL**: `http://localhost:8080` (프론트엔드에서는 `/api` 접두사로 호출)
- **인증 방식**: Spring Security 세션 쿠키 (`JSESSIONID`, `credentials: 'include'`)
- **권한 검증**: `@AuthenticationPrincipal LoginUser`를 이용해 로그인한 사용자 ID 조회
- **오류 처리**: 잘못된 입력은 `400`, 권한이 없는 요청은 `403`, 존재하지 않는 후기는 `404` 반환

### 1) 후기 (`reviews`)

| 기능 | Method | Endpoint | 권한 | 설명 |
| ----- | ----- | ----- | ----- | ----- |
| 도서별 후기 조회 | `GET` | `/books/{id}/reviews` | 전체 | 도서 ID로 후기 목록 조회, 최신 작성순 정렬 |
| 후기 등록 | `POST` | `/books/{id}/reviews` | `USER` | 로그인 사용자 ID를 사용하여 후기 생성 |
| 후기 수정 | `PATCH` | `/reviews/{id}` | 작성자 또는 `ADMIN` | 후기 내용 변경 및 수정 권한 검증 |
| 후기 삭제 | `DELETE` | `/reviews/{id}` | 작성자 또는 `ADMIN` | 후기 삭제 후 `204 No Content` 반환 |

- 후기 내용은 공백만 입력할 수 없으며 최대 2,000자로 제한합니다.
- 후기 작성 시 사용자 ID는 요청 Body가 아닌 로그인 인증 정보에서 가져옵니다.
- 후기 수정·삭제는 본인 또는 관리자 계정만 가능합니다.
- 후기 목록은 작성일 기준 내림차순으로 반환합니다.

**`POST /books/{id}/reviews` 요청 예시**

```json
{
  "content": "정말 재미있게 읽었습니다."
}
```

**`POST /books/{id}/reviews` 응답 예시**

```json
{
  "id": 1,
  "bookId": 1,
  "userId": 3,
  "userName": "감자",
  "content": "정말 재미있게 읽었습니다.",
  "createdAt": "2026-12-08T10:00:00",
  "updatedAt": "2026-12-08T10:00:00"
}
```

### 2) 사용자 인증 및 권한 처리

| 기능 | 적용 기술 | 설명 |
| ----- | ----- | ----- |
| 로그인 사용자 식별 | `@AuthenticationPrincipal` | Spring Security 인증 주체 조회 |
| 사용자 ID 추출 | `LoginUser.id()` | 로그인한 사용자 ID를 서비스에 전달 |
| 후기 등록 권한 | `Role.USER` | 일반 회원만 후기 작성 가능 |
| 후기 수정 권한 | 작성자 ID 또는 `Role.ADMIN` | 작성자 또는 관리자인 경우 수정 허용 |
| 후기 삭제 권한 | 작성자 ID 또는 `Role.ADMIN` | 작성자 또는 관리자인 경우 삭제 허용 |

- 기존에는 클라이언트가 JSON Body에 `userId`를 직접 포함했습니다.
- 변경 후에는 서버가 인증 정보를 통해 사용자를 식별합니다.
- 후기 내용(`content`)만 요청 Body로 전달하도록 변경했습니다.

### 3) 프론트엔드 API 연동

| 기능 | API 함수 | 설명 |
| ----- | ----- | ----- |
| 후기 조회 | `getReviews(bookId)` | 도서별 후기 목록 요청 |
| 후기 등록 | `createReview(bookId, content)` | 후기 내용 전달 및 등록 |
| 후기 수정 | `updateReview(reviewId, content)` | 선택한 후기 내용 수정 |
| 후기 삭제 | `deleteReview(reviewId)` | 선택한 후기 삭제 |

- API 요청은 `reviewApi.js`에서 공통 `request()` 함수로 처리합니다.
- `credentials: 'include'`로 인증 쿠키를 포함합니다.
- HTTP 응답 상태를 확인하고 오류가 발생하면 사용자에게 안내합니다.
- 등록·수정·삭제 완료 후 후기 목록을 다시 조회합니다.

## 5. R&R (담당 범위)

### Backend

- **후기 (`reviews`)**: `Review` 엔티티, `ReviewRepository`, `ReviewService`, `ReviewController` 구현 및 도서별 후기 CRUD API 개발
- **권한 검증**: `USER`·`ADMIN` 역할 구분, 작성자 ID 비교를 통한 후기 등록·수정·삭제 권한 처리
- **인증 연동**: `@AuthenticationPrincipal LoginUser` 적용을 통한 로그인 사용자 ID 자동 추출
- **데이터 검증**: 후기 내용 공백 및 최대 길이 검사, 존재하지 않는 후기와 권한 없는 요청에 대한 예외 처리
- **작성자 표시**: `UserRepository`를 이용한 작성자 이름 조회 및 후기 응답 데이터 연동

### Frontend

- **후기 컴포넌트 (`ReviewSection.jsx`)**: 도서 상세 페이지 내 후기 조회·작성·수정·삭제 UI 구현
- **API 연동 (`reviewApi.js`)**: Fetch API 기반 후기 CRUD 요청 및 공통 오류 처리
- **후기 UI (`ReviewSection.css`)**: 후기 목록과 작성 영역 배치, 수정·삭제 버튼 및 등록 버튼 스타일 구현
- **상태 관리**: React `useState`, `useEffect`를 통한 후기 목록·입력값·수정 상태 관리 및 변경 후 목록 갱신
- **접근 제어**: 로그인 여부, `USER`·`ADMIN` 역할 및 작성자 일치 여부에 따른 작성·수정·삭제 버튼 표시

## 6. 트러블슈팅

### 1) Spring Security 인증 설정으로 인한 후기 등록·관리자 조회 오류

- **문제**: 초기 후기 API 테스트에서 `GET` 요청은 정상 처리되었으나, `POST /books/{id}/reviews` 요청은 `401 Unauthorized`가 발생했습니다. 관리자 조회 API에서도 `403 Forbidden`이 발생했습니다.
- **원인**: `SecurityConfig`의 기존 URL별 접근 정책과 신규 후기 API 경로의 권한 설정이 일치하지 않았습니다.
- **해결**:
    1. 후기 API 경로에 대한 Spring Security 요청 매처를 검토했습니다.
    2. 기존 도서 API의 권한 정책은 유지하면서 후기 관련 경로의 접근 설정을 조정했습니다.
    3. `ReviewService`에서 사용자 역할과 작성자 ID를 비교하여 기능별 권한을 검증하도록 구성했습니다.

### 2) 후기 API의 사용자 ID 전달 방식 개선

- **문제**: 초기 후기 등록·수정 API는 JSON Body에 `userId`를 포함하도록 구현되어 있어, 클라이언트가 전달한 사용자 ID를 사용하는 구조였습니다.
- **해결**:
    1. `ReviewController`에 `@AuthenticationPrincipal LoginUser`를 적용했습니다.
    2. `loginUser.id()`로 로그인 사용자 ID를 가져오도록 변경했습니다.
    3. 기존 `getUserId()` 메서드의 필요성이 없어져 제거했습니다.
    4. `reviewApi.js`에서 `userId` 전달을 제거하고 후기 내용만 요청하도록 변경했습니다.
- **결과**: 후기 작성·수정·삭제 시 클라이언트에서 사용자 ID를 별도로 전달하지 않는 구조로 개선했습니다.

### 3) 후기 작성자 표시 및 UI 개선

- **문제**: 초기 후기 화면에서는 작성자 이름 대신 `사용자 3`과 같이 사용자 ID가 표시되었으며, 후기 입력 영역과 수정·삭제 버튼의 배치 개선이 필요했습니다.
- **해결**:
    1. `Review` 응답에 DB 저장 대상이 아닌 `userName` 필드를 추가했습니다.
    2. `UserRepository`를 통해 작성자의 회원가입 이름을 조회했습니다.
    3. `ReviewSection.jsx`에서 작성자 ID 대신 이름을 표시하도록 변경했습니다.
    4. 등록된 후기 목록과 후기 작성 영역의 배치를 분리하고 버튼 크기 및 정렬을 조정했습니다.
- **결과**: 작성자 식별 정보를 개선하고 후기 목록과 입력 기능을 구분하는 UI를 구성했습니다.

## 7. 주요 구현 결과

- **후기 관리 (`reviews`)**: 도서별 후기 조회·등록·수정·삭제 API 구현 및 작성일 기준 최신순 목록 제공
- **인증 및 권한 처리**: 로그인 사용자 정보를 이용한 후기 등록·수정·삭제 권한 검증, 일반 회원과 관리자 역할 구분
- **작성자 정보 연동**: 회원가입 시 입력한 작성자 이름을 후기 목록에 표시
- **프론트엔드 연동 (`ReviewSection`)**: 도서 상세 페이지에 후기 UI 통합, 작성·수정·삭제 후 목록 자동 갱신
- **후기 UI 개선**: 후기 목록 및 입력 영역 분리, 등록·수정·삭제 버튼 배치와 크기 조정

### 주요 화면 스크린샷

| 도서 상세 후기 목록 | 후기 작성 및 수정 |
| ----- | ----- |
| <img src="../images/reviewList.png" alt="후기 목록" width="400" /> | <img src="../images/reviewForm.png" alt="후기 작성 및 수정" width="400" /> |
