# 김연신 작업 정리 (Red-Barn)

- 5차 담당
  - 회원·로그인(Spring Security)
  - 예외 처리 통일
  - 도서 목록 서버 페이지
  - 회원, 도서 소프트 삭제
  - 배포(Neon·Cloud Run·Vercel)

## 목차

1. [기술 스택](#1-기술-스택)
2. [날짜별 작업 내용](#2-날짜별-작업-내용)
3. [작업 내용](#3-작업-내용)
4. [API 명세 (담당 부분)](#4-api-명세)
5. [트러블슈팅](#5-트러블슈팅)

---

## 1. 기술 스택

제가 작업한 부분에서 쓴 기술입니다.

| 구분 | 기술 | 사용한 곳 |
|---|---|---|
| Frontend | React 19, React Router 7, Vite 8 | 도서 목록 화면, 로그인 상태 연동, 공통 API 클라이언트(`apiClient.js`) |
| Mock API (4차) | json-server 0.17 | `_page`·`_limit`·`_sort`·`_like` 쿼리, `X-Total-Count` 헤더 |
| Backend | Java 17, Spring Boot 4.2, Spring Web MVC, Spring Data JPA, Bean Validation, Lombok | 프로젝트 생성, User API, 목록 페이지 쿼리 |
| 보안 | Spring Security (세션 로그인), BCrypt | 로그인·권한 규칙표(`SecurityConfig`) |
| DB | H2(로컬), PostgreSQL — Neon(배포) | H2 → PostgreSQL 전환 |
| 배포 | Docker, Google Cloud Run, Vercel | `Dockerfile`, `vercel.json`, CORS 설정 |
| 기타 | Canvas API | AI 표지 이미지 압축(600px JPEG) |

## 2. 날짜별 작업 내용

### 5차 — Spring Boot 백엔드 + 배포

| 날짜 | 작업 |
|---|---|
| 2026-12-04| **User 기본 골조**: `User`·`Role` 엔티티, 회원가입·내 정보 조회·수정, 이메일 중복 검사, DTO, CORS(`WebConfig`) |
| | **세션 로그인**: `SecurityConfig`, `LoginUser`, BCrypt, 로그인·로그아웃, 관리자 계정 자동 생성 |
| 2026-12-07 | User 최종본: **회원 탈퇴(소프트 삭제)**, `CustomException`·`ErrorResponse`·`GlobalExceptionHandler`로 예외 형식 정리 |
| | **보안 점검**: 요청에서 `userId`를 받던 좋아요·후기 API를 로그인 사용자 기준으로 변경, Security 권한 규칙 재정리, 로그아웃 빈 응답 처리 |
| | **도서 목록을 React slice → Spring `Pageable` 서버 페이지로 변경**|
| | 후기 보안 설정: 수정·삭제는 작성자 + ADMIN, 프론트 `reviewApi`|
| 2026-12-08 | **AI 표지 책 대여 실패 버그 수정**(대여 테이블의 복사 컬럼 제거), **도서 소프트 삭제** 도입, React 오류 메시지 로직 수정 |
| | **에러 응답 통일**: `ErrorCode` enum + `{status, code, message}`, Security 401·403도 같은 형식, 프론트 공통 `apiClient.js`(`err.code`로 분기)로 모든 API 호출 교체 |
| | UI 피드백 반영: 삭제된 도서 상세 보기(`deleted` 필드), 관리자 "전체 도서" 수에서 삭제 도서 제외, **좋아요순 정렬** 메뉴 추가, 후기 버튼 색 |
| | **H2 → PostgreSQL(Neon) 전환**: 환경변수로 DB 선택, `@Lob` → `TEXT`|
| | **AI 표지 이미지 압축**(가로 600px JPEG), `db.json` 압축 |
| | **배포 설정**: Cloud Run용 `Dockerfile`, Vercel `vercel.json` rewrite, 배포 주소 CORS 허용|
| 2026-12-09 | Neon 전송량 초과 후 새 DB 프로젝트로 교체, 배포 주소 반영 |

## 3. 작업 내용

### 3-3. 회원·로그인 (Spring Security 세션)

```
로그인 요청 → BCrypt로 비밀번호 확인 → LoginUser(id, email, role) 인증 객체 생성
→ 세션 ID 교체(세션 고정 공격 방지) → SecurityContext를 세션에 저장 → JSESSIONID 쿠키 발급
```
- 컨트롤러는 `@AuthenticationPrincipal LoginUser`로 사용자를 받습니다.
- 회원가입·수정 DTO에는 `role`이 없어 스스로 ADMIN이 될 수 없고, 응답 DTO에는 비밀번호가 없습니다. 관리자 계정은 앱 시작 때 없을 때만 자동 생성합니다.
- 회원 탈퇴는 **소프트 삭제**입니다. 이메일을 `deleted_{id}@withdrawn.local`, 이름을 "탈퇴한 회원", 비밀번호를 임의 값으로 바꿔 개인정보만 지우고 좋아요·후기는 남깁니다. 
- 책 대여 중이면 탈퇴할 수 없습니다.
- React는 Vite proxy(`/api` → `localhost:8080`)를 써서 브라우저 입장에서 같은 주소가 되게 했습니다.
- 쿠키가 자동으로 실리고 CORS 검사가 없습니다.
- 앱 시작 시 `GET /users/me`로 로그인 상태를 복원합니다.

### 3-4. 권한 규칙표 (`SecurityConfig`)

| 대상 | 규칙 |
|---|---|
| 누구나 | 가입·로그인, `GET /books/**`(목록·상세·후기 목록), `/error` |
| ADMIN | 도서 등록·수정·삭제, `/admin/**` |
| USER | 좋아요, 즐겨찾기, 후기 작성 |
| USER(본인) + ADMIN(전부) | 후기 수정·삭제 — 역할은 `SecurityConfig`, "본인 것인가"는 Service에서 확인 |
| 로그인 | 나머지(내 정보, 탈퇴, 대여 등). 대여는 Service에서 USER만 허용 |

Security 규칙은 **위에서부터 처음 맞는 것 하나만** 적용되므로, 넓은 `permitAll` 규칙을 위에 두지 않도록 순서를 정리했습니다.

### 3-5. 도서 목록 서버 페이지

- 전체 목록을 받아 React에서 `slice`로 자르던 방식은 표지 base64 때문에 응답이 수십 MB였습니다.
- `GET /books?keyword=&sort=&page=&size=`로 바꿔 정렬·검색·페이지 자르기를 서버가 합니다. 응답은 Spring `Page`를 그대로 내보내지 않고 `BookPageResponse { content, page, size, totalElements, totalPages }`로 만들었습니다.
- 좋아요순·즐겨찾기 쿼리는 JOIN·서브쿼리가 있어 자동 COUNT가 틀릴 수 있으므로 `countQuery`를 직접 적었고, **본 쿼리와 WHERE를 항상 같게** 유지합니다.

### 3-6. 도서 소프트 삭제

도서를 실제로 지우면 후기·대여 기록이 없는 책을 가리키게 되어 `deleted_at`만 기록하도록 바꿨습니다.

| 위치 | 삭제된 도서 |
|---|---|
| 목록·검색·좋아요순 | 안 보임 |
| 상세 | 보임 (`deleted: true`, `rentable: false`), "삭제된 도서" 표시 |
| 후기 목록 | 그대로 보임 |
| 대여·좋아요·즐겨찾기·새 후기 | 404 `BOOK_NOT_FOUND` |
| 기존 후기 수정·삭제 | 가능 |
| 관리자 "전체 도서" 수 | 제외 |
| 즐겨찾기 | 삭제 시 함께 지움 |

### 3-7. 에러 응답 통일

- 화면마다 에러 처리가 달랐고, 프론트가 `err.message === '이미 대여 중인 도서입니다'`처럼 **문구로 분기**해서 백엔드 문구를 바꾸면 깨졌습니다.
- 백엔드
  - `ErrorCode` enum 하나에 상태·코드·기본 문구를 모으고 `CustomException(ErrorCode)`만 쓰게 했습니다.
  - `GlobalExceptionHandler`가 검증 실패·깨진 JSON·405·DB 제약 위반·예상 못 한 예외(500, 내부 메시지 숨김)를 모두 같은 형식으로 바꿉니다.
  - Security의 401·403도 같은 JSON으로 보냅니다.
- 프론트
  - `services/apiClient.js`의 `apiRequest()`로만 백엔드를 부르게 바꿨습니다.
  - 실패하면 `ApiError(message, status, code)`를 던지고, 화면은 `message`를 보여 주고 분기는 `code`로 합니다.
- 로그인 실패는 이메일, 비밀번호를  각각 알 수 없게 한 문구로 통일했습니다(`LOGIN_FAILED`).

### 3-8. 배포

```
브라우저 → Vercel(React) → vercel.json rewrite /api/* → Cloud Run(Spring Boot, asia-southeast1) → Neon PostgreSQL(싱가포르)
```

| 항목 | 선택 | 이유 |
|---|---|---|
| DB | Neon PostgreSQL | 무료·기간 제한 없는 호스팅이 많음 |
| 백엔드 | Google Cloud Run | 매우 넉넉한 무료 한도, 빠른 속도|
| 프론트 | Vercel | GitHub `main` push 시 자동 배포. |

- `application.yaml`을 `${DB_URL:jdbc:h2:mem:bookdb}` 형태로 바꿔 환경변수가 있으면 Neon, 없으면 H2를 씁니다. 로컬 개발은 H2, Neon은 배포 전용으로 팀 규칙을 정했습니다.
- `Dockerfile`: JDK 17로 `bootJar` 빌드 → JRE 이미지로 실행(2단계 빌드).
- `vercel.json`: ① `/api/*` → Cloud Run(`/api` 제거) ② 나머지 → `index.html`(새로고침 404 방지).
- 표지 이미지 압축: 원본 한 장 약 3.5MB → 110~150KB, 목록 8권 약 28MB → 약 1.2MB, 시드 `db.json` 약 80MB → 약 3MB.

## 4. API 명세

공통: 로컬 `http://localhost:8080`(프론트에서는 `/api` 접두어), JSON, 인증은 세션 쿠키 `JSESSIONID`.

### 인증·회원

| 기능 | 메서드 | URL | 권한 | 요청 | 성공 |
|---|---|---|---|---|---|
| 회원가입 | POST | `/auth/signup` | 누구나 | `{ email, password(8~20자), name(50자) }` | 201 `UserResponse` |
| 로그인 | POST | `/auth/login` | 누구나 | `{ email, password }` | 200 `UserResponse` + `JSESSIONID` 쿠키 |
| 로그아웃 | POST | `/auth/logout` | 누구나 | - | 204 (세션 삭제) |
| 내 정보 조회 | GET | `/users/me` | 로그인 | - | 200 `UserResponse` |
| 내 정보 수정 | PATCH | `/users/me` | 로그인 | `{ name?, email? }` | 200 `UserResponse` |
| 회원 탈퇴 | DELETE | `/users/me` | 로그인 | - | 204 (소프트 삭제, 세션 삭제) |

```json
// UserResponse
{ "id": 5, "email": "user@example.com", "name": "홍길동", "role": "USER", "createdAt": "2026-12-07T10:00:00" }
```

### 도서 목록 (서버 페이지)

| 기능 | 메서드 | URL | 권한 |
|---|---|---|---|
| 목록·검색·정렬 | GET | `/books?keyword=&sort=latest\|updated\|title\|likes&page=0&size=8` | 누구나 |
| 즐겨찾기한 도서만 | GET | `/books?favoriteOnly=true&page=0&size=8` | USER (비로그인 401) |

- `keyword`: 제목·저자에서 대소문자 구분 없이 검색
- `page`: 0부터(화면 1페이지 = 0), `size`: 1~50
- 삭제된 도서는 제외

```json
{
  "content": [ { "id": 1, "title": "...", "author": "...", "likeCount": 12, "liked": false, "deleted": false } ],
  "page": 0,
  "size": 8,
  "totalElements": 23,
  "totalPages": 3
}
```

### 에러 응답 형식

모든 API가 같은 형식으로 실패합니다. 전체 목록은 `ErrorCode.java`가 기준입니다.

```json
{ "status": 401, "code": "LOGIN_FAILED", "message": "아이디(이메일) 또는 비밀번호가 올바르지 않습니다." }
```

| 상태 | 대표 code |
|---|---|
| 400 | `INVALID_INPUT`, `INVALID_JSON`, `INVALID_PARAMETER`, `INVALID_ID` |
| 401 | `UNAUTHORIZED`, `LOGIN_FAILED` |
| 403 | `FORBIDDEN`, `USER_ROLE_REQUIRED` |
| 404 | `RESOURCE_NOT_FOUND`, `USER_NOT_FOUND`, `BOOK_NOT_FOUND` |
| 405 | `METHOD_NOT_ALLOWED` |
| 409 | `EMAIL_DUPLICATED`, `USER_HAS_ACTIVE_RENTALS`, `DATA_CONFLICT` |
| 500 | `INTERNAL_SERVER_ERROR` |

## 5. 트러블슈팅

### 개발

| 증상 | 원인 | 해결 |
|---|---|---|
| `?userId=1`로 남의 후기 삭제·남의 이름으로 좋아요 가능 | API가 사용자 ID를 요청에서 받음. 또 `permitAll` 규칙이 아래 규칙보다 먼저 맞아 권한 규칙이 무력화 | `@AuthenticationPrincipal LoginUser`로 교체, Security 규칙 순서 정리 |
| 진짜 에러 대신 401만 보임 | Spring이 에러 응답을 만들려고 `/error`로 갈 때 Security가 막음 | `/error`를 permitAll |
| 로그아웃 후 화면이 로그인 상태로 남음 | 로그아웃이 200 + 빈 본문인데 프론트가 `response.json()` 호출 → 파싱 오류 | 백엔드 204 응답, 프론트는 빈 본문이면 null |
| AI 표지가 있는 책만 대여 실패(409 "이미 대여 중") | 대여 테이블에 복사해 두던 표지 컬럼이 VARCHAR(255) → DB 오류를 서비스가 409로 잘못 변환 | 복사 컬럼 제거(도서가 소프트 삭제로 남으니 필요 없음). DB 예외를 한 가지 의미로 단정하지 않기 |
| 백엔드 문구를 바꾸면 프론트 분기가 깨짐 | 프론트가 에러 문구 문자열로 분기 | `ErrorCode` 기반 `code` 분기로 통일 |
| 페이지 로딩 20개 기준 27초 | 표지 20개 로딩 -> 약 70MB 네트워크 통신 -> 27초| 표지 압축으로 약 2.6MB -> 1.2초 |

### 배포

| 증상 | 원인 | 해결 |
|---|---|---|
| PostgreSQL에서 표지·내용 컬럼이 `oid`로 생성 | `@Lob String`을 Large Object로 만듦 | `@Column(columnDefinition = "TEXT")` |
| Vercel에서 로그인 시 403 (목록은 됨) | Vercel이 브라우저 `Origin` 헤더를 그대로 넘겨 CORS가 POST를 거절. GET은 Origin이 없어 통과 | `WebConfig`의 `CORS_ALLOWED_ORIGINS` 환경변수를 `allowedOriginPatterns`로 읽도록 변경 |
| Neon 무료 전송량 5GB를 하루 만에 소진 | 전체 도서 23개 기준 약 80MB × 팀원 여럿이 동시 요청| 표지 압축 -> 3MB, Neon 프로젝트 교체 -> 새로운 5GB 한도|
