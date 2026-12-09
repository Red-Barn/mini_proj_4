# 도서관리 시스템 — Favorites · MyPage 파트

도서관리 시스템(`mini_proj_4`) 중 **즐겨찾기(`favorites`)** 백엔드와 **마이페이지(`mypage`)** 화면 구성 및 기존 기능 연동을 정리한 문서

## 목차

1. [개요](#1-개요)
2. [기술 스택](#2-기술-스택)
3. [실행 방법](#3-실행-방법)
4. [API 명세](#4-api-명세)
5. [R&R — 담당 범위](#5-rr--담당-범위)
6. [트러블슈팅](#6-트러블슈팅)
7. [주요 구현 결과](#7-주요-구현-결과)

## 1. 개요

로그인한 사용자가 관심 있는 책을 즐겨찾기에 저장하고, 마이페이지에서 대여 현황과 반납 기록을 확인할 수 있도록 구성

- **즐겨찾기**: 내 즐겨찾기 목록 조회, 도서 즐겨찾기 추가·삭제, 로그인 사용자 기준 데이터 처리
- **마이페이지**: 기존 내 대여 화면 통합, 대여 중·연체·반납 완료 현황 확인
- **계정 관리**: 기존 회원 탈퇴 기능 연결, 비밀번호 변경 메뉴와 화면 구조 구성
- **접근 권한**: 일반 사용자(`USER`) 전용 마이페이지와 관리자 화면 구분

## 2. 기술 스택

| 구분 | 기술 |
| ----- | ----- |
| Backend | Java 17, Spring Boot, Spring Data JPA, Spring Security |
| Frontend | React, React Router, JavaScript, CSS, Vite |
| Database | PostgreSQL · Neon |
| 개발 도구 | IntelliJ IDEA, Git, GitHub, Gradle, npm |

## 3. 실행 방법

### 1) 백엔드 실행

IntelliJ IDEA의 실행 구성에 DB 연결 환경변수 설정

| 환경변수 | 설명 |
| ----- | ----- |
| `DB_URL` | PostgreSQL JDBC 연결 주소 |
| `DB_USERNAME` | DB 사용자 이름 |
| `DB_PASSWORD` | DB 비밀번호 |

프로젝트 JDK와 Gradle JVM을 JDK 17로 설정한 뒤 애플리케이션 실행
DB 접속 정보는 개인 실행 환경에 설정하고 저장소에는 포함하지 않음

터미널에서 실행하는 경우에도 동일한 환경변수가 필요

```powershell
cd library-backend
.\gradlew.bat bootRun
```

### 2) 프론트엔드 실행

별도 터미널에서 실행

```powershell
cd library-manager
npm.cmd install
npm.cmd run dev
```

- 사이트 접속: `http://localhost:5173`
- 백엔드 API: `http://localhost:8080`
- 프론트엔드의 `/api` 요청은 개발 서버에서 백엔드로 프록시
- 일반 사용자 계정으로 로그인한 뒤 즐겨찾기와 마이페이지 확인

## 4. API 명세

### 1) 즐겨찾기

인증은 Spring Security의 로그인 사용자 정보(`@AuthenticationPrincipal LoginUser`)를 사용
요청에서 임의의 사용자 ID를 받지 않고 로그인한 사용자의 ID를 기준으로 처리

| 기능 | Method | Endpoint | 권한 | 결과 |
| ----- | ----- | ----- | ----- | ----- |
| 내 즐겨찾기 목록 조회 | GET | `/users/me/favorites` | USER | `200`, 즐겨찾기 배열 |
| 즐겨찾기 추가 | POST | `/books/{id}/favorites` | USER | `201`, 추가한 즐겨찾기 |
| 즐겨찾기 삭제 | DELETE | `/books/{id}/favorites` | USER | `204`, 응답 본문 없음 |

- 목록 응답 필드: `id`, `userId`, `bookId`, `createdAt`
- 목록은 추가 시각과 ID 기준 내림차순 정렬
- 즐겨찾기가 없으면 빈 배열 반환
- 사용자·도서 조합의 UNIQUE 제약과 서비스 중복 검사 적용
- 존재하지 않는 도서 추가와 잘못된 ID 요청에 대한 예외 처리
- 삭제는 본인의 즐겨찾기에만 적용하며 이미 삭제된 경우에도 `204` 반환
- 비로그인 요청과 `USER` 이외 권한의 요청 제한

### 2) 마이페이지에서 연동한 기존 API

| 기능 | Method | Endpoint | 담당 범위 |
| ----- | ----- | ----- | ----- |
| 내 대여 목록 조회 | GET | `/users/me/rentals` | 기존 API를 마이페이지에 연동 |
| 도서 반납 | PATCH | `/rentals/{id}/return` | 기존 반납 기능 연결 |
| 회원 탈퇴 | DELETE | `/users/me` | 기존 탈퇴 기능 연결 |

대여·반납·회원 탈퇴의 서버 로직은 팀원이 구현한 기능을 활용
마이페이지 화면 구성과 해당 기능으로 이어지는 사용자 흐름을 담당

## 5. R&R — 담당 범위

**양태호 | PM · 조장**

### Backend — 즐겨찾기

| 파일 | 역할 |
| ----- | ----- |
| `domain/Favorite.java` | 즐겨찾기 ID, 사용자 ID, 도서 ID, 추가 시각과 UNIQUE 제약 정의 |
| `repository/FavoriteRepository.java` | 사용자별 목록 조회, 중복 확인, 삭제, 도서 존재 확인 |
| `service/FavoriteService.java` | 조회·추가·삭제 로직, ID 검증과 트랜잭션 처리 |
| `controller/FavoriteController.java` | 즐겨찾기 API 3개와 로그인·USER 권한 확인 |

### Frontend — 마이페이지

| 위치 | 역할 |
| ----- | ----- |
| `library-manager/src/pages/mypage/MyPageLayout.jsx` | 마이페이지 공통 화면, 계정 관리 메뉴, 접근 권한 구분 |
| `library-manager/src/pages/mypage/MyPage.css` | 마이페이지 레이아웃과 스타일 |
| `library-manager/src/pages/mypage/MyRentalsPage.jsx` | 기존 내 대여 화면을 마이페이지 하위로 이동·연결 |
| `library-manager/src/pages/mypage/AccountWithdrawalPage.jsx` | 탈퇴 안내·동의 확인과 기존 탈퇴 API 연결 |
| `library-manager/src/pages/mypage/password/` | 비밀번호 변경 메뉴에 연결할 폴더와 화면 구조 구성 |

- `/mypage`에서 내 대여 화면으로 이동
- 기존 `/rentals` 주소도 `/mypage/rentals`로 연결
- 대여 현황과 계정 관리 기능을 한 화면 흐름으로 정리
- 일반 사용자에게 마이페이지 메뉴 제공
- 관리자가 마이페이지 주소에 직접 접근하면 도서 목록으로 이동
- 비로그인 상태에서는 로그인 안내 표시
- 알림 닫기 버튼을 X 형태로 개선

### PM · QA

- 팀원별 진행 상황 확인 및 작업 범위 조율
- 담당 기능의 변경 사항 정리 및 공유
- 개발 과정에서 도서 상세 조회·삭제 기능 점검
- 조회 실패 시 재시도와 삭제 실패 안내 보완

## 6. 트러블슈팅

### 1) 즐겨찾기 코드와 팀 공통 구조 통합

- **상황**: 즐겨찾기 기능을 팀의 계층별 패키지 구조와 로그인 방식에 맞춰 연결할 필요가 있었음
- **대응**: `domain`, `repository`, `service`, `controller`로 파일을 나누고 Spring Security 로그인 사용자 정보에서 사용자 ID와 권한을 확인하도록 연결
- **결과**: 별도의 사용자 ID 입력 없이 로그인한 사용자 기준으로 즐겨찾기 처리

### 2) 마이페이지와 관리자 화면의 역할 구분

- **상황**: 내 대여와 계정 관리 기능은 일반 사용자에게 필요한 기능으로 관리자 화면과 구분이 필요했음
- **대응**: 공통 마이페이지 레이아웃에서 `USER` 권한을 확인하고 메뉴 노출과 직접 주소 접근을 함께 제한
- **결과**: 일반 사용자 마이페이지와 관리자 기능의 진입 경로 분리

### 3) 백엔드 루트 주소에서 404 화면 표시

- **상황**: `localhost:8080/` 접속 시 Whitelabel Error Page가 표시됨
- **원인**: 백엔드 루트 경로에 사이트 화면이 매핑돼 있지 않았음
- **대응**: 서버는 실제 API 경로로 응답을 확인하고 사이트 화면은 프론트엔드 주소인 `localhost:5173`에서 확인

### 4) PowerShell npm 실행 및 프로젝트 경로 오류

- **상황**: `npm.ps1` 실행 정책 오류와 `package.json`을 찾지 못하는 오류 발생
- **대응**: `library-manager` 폴더에서 `npm.cmd run dev`로 실행하고 백엔드는 별도 터미널에서 실행

### 5) IntelliJ Gradle JDK 구성 오류

- **상황**: 잘못된 Gradle JDK 구성 안내로 애플리케이션 실행 설정 점검이 필요했음
- **대응**: 프로젝트 JDK와 Gradle JVM을 JDK 17 기준으로 정리하고 DB 연결 환경변수를 실행 구성에 설정

## 7. 주요 구현 결과

- 로그인 사용자별 즐겨찾기 목록 조회·추가·삭제 API 구성
- 사용자·도서 조합의 중복 즐겨찾기 방지
- 즐겨찾기 코드를 팀 공통 계층별 패키지에 배치
- 기존 내 대여 화면을 마이페이지로 통합
- 대여 현황과 반납 기록을 마이페이지에서 확인
- 기존 회원 탈퇴 기능을 안내·동의 화면과 연결
- 일반 사용자 전용 마이페이지 접근 권한 적용
- 마이페이지 스타일과 계정 관리 메뉴 정리

### 관련 코드

- [즐겨찾기 Controller](src/main/java/com/aivle/library_backend/controller/FavoriteController.java)
- [즐겨찾기 Service](src/main/java/com/aivle/library_backend/service/FavoriteService.java)
- [즐겨찾기 Repository](src/main/java/com/aivle/library_backend/repository/FavoriteRepository.java)
- [즐겨찾기 Entity](src/main/java/com/aivle/library_backend/domain/Favorite.java)
- [마이페이지 화면](../library-manager/src/pages/mypage/)
