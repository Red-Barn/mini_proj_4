# FAVORITES 즐겨찾기

즐겨찾기 기능별 패키지 favorites 안에 4개 파일로 구성

| 위치 | 역할 |
|---|---|
| favorites/Favorite.java | favorites 테이블, ID·사용자 ID·도서 ID·추가 시각 |
| favorites/FavoriteRepository.java | 사용자별 조회·중복 확인·삭제·도서 존재 확인 |
| favorites/FavoriteService.java | 즐겨찾기 로직과 트랜잭션 |
| favorites/FavoriteController.java | API 3개와 로그인·USER 권한 확인 |

## API

| 메서드 | 경로 | 결과 |
|---|---|---|
| GET | /users/me/favorites | 200 배열, 없으면 [] |
| POST | /books/{id}/favorites | 201 추가한 즐겨찾기 |
| DELETE | /books/{id}/favorites | 204, 이미 없을 때도 동일 |

응답 필드: id, userId, bookId, createdAt
도서 제목·표지까지 포함하는 목록 응답은 Book 담당 코드 완성 후 확장
중복 추가 409, 없는 도서 추가 404, 잘못된 ID 400
사용자·도서 조합 UNIQUE로 동시 중복 저장 방지
별도 인터페이스·DTO·프로필 없이 기본 Spring 설정으로 등록

## 아직 팀 코드와 맞춰야 하는 부분

- User·Book 관계 연결 전 단계로 Long ID만 참조
- FK와 삭제 CASCADE는 User·Book Entity 완성 후 연결 필요
- 도서 존재 확인은 ERD의 books 테이블에 COUNT 쿼리 사용
- books 테이블 생성 전 로그인 후 추가 요청은 정상 처리할 수 없음
- 인증 구현이 없어 세션의 userId(Long), role(USER)을 연결 계약으로 가정
- 세션에 값이 없으면 401, USER가 아니면 403으로 차단
- 인증 담당의 실제 키·객체가 정해지면 Controller의 getLoginUserId만 변경
- 임의 사용자 ID를 요청 파라미터나 헤더로 받아 인증을 대신하지 않음
- 도서 상세의 favorited와 프론트 localStorage 교체는 통합 시 연결

User·Book·인증·프론트·설정 파일은 이번 변경에서 수정하지 않음
인증 통합과 FK/CASCADE는 아직 완료로 표시하지 않음
