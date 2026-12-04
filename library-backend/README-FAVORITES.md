# 즐겨찾기 사전 구현

양태호 담당 FAVORITES API 3개를 준비한 코드
로그인·User·Book·프론트 연결은 이번 작업 범위에서 제외

## 준비된 API

| 기능 | 메서드 | URL | 정상 응답 |
|---|---|---|---|
| 내 즐겨찾기 목록 | GET | /users/me/favorites | 200 배열, 없으면 빈 배열 |
| 즐겨찾기 추가 | POST | /books/{id}/favorites | 201 즐겨찾기 정보 |
| 즐겨찾기 삭제 | DELETE | /books/{id}/favorites | 204 본문 없음 |

추가 응답은 id, bookId, createdAt을 포함하며 book은 null
목록 응답에는 book 요약(id, title, author, coverImageUrl) 포함
목록은 즐겨찾기에 추가한 시각 내림차순
중복 추가는 409, 없는 도서 추가는 404, 0 이하 ID는 400
등록하지 않은 즐겨찾기 삭제도 204로 처리

## 파일 역할

- Favorite: user_id, book_id, created_at 저장, 사용자·도서 조합 유니크 제약
- FavoriteRepository: 사용자별 조회, 중복 확인, 사용자·도서 조합 삭제
- FavoriteService: 추가·조회·삭제, 읽기 전용/쓰기 트랜잭션 분리
- FavoriteController: 요청 매핑과 응답 상태
- FavoriteResponse: Entity 직접 노출을 피하는 응답 DTO
- FavoriteCurrentUser: 인증 담당 코드와 연결할 인터페이스
- FavoriteBookLookup: 도서 담당 코드와 연결할 인터페이스

## 나중에 팀 코드와 연결할 부분

1. FavoriteCurrentUser 구현체를 Spring Bean으로 등록
   - 세션/JWT 인증 결과에서 사용자 ID 추출
   - 미로그인은 401, USER 권한이 아니면 403
   - 클라이언트가 보낸 userId를 사용자 신원으로 사용하지 않음
2. FavoriteBookLookup 구현체를 Spring Bean으로 등록
   - exists는 실제 BookRepository의 도서 존재 확인에 연결
   - findAllByIds는 findAllById 등으로 한 번에 조회 후 요약 DTO로 변환
3. User·Book의 ID 자료형 확인
   - 현재 Long으로 준비했으므로 팀 Entity의 ID가 다르면 함께 조정
4. 실제 users/books 테이블에 외래키와 ON DELETE CASCADE 적용
   - 현재는 팀 Entity 없이 컴파일할 수 있도록 ID 값으로만 참조
   - 도서 삭제 트랜잭션에서 즐겨찾기도 지우거나 DB CASCADE를 적용해야 함
   - 삭제 도서의 잔여 즐겨찾기는 목록 응답에서 제외하되 자동 정리 기능은 아님
5. Spring Security의 인증·권한·CSRF 정책을 팀 인증 방식에 맞게 연결
6. 연동 준비가 끝나면 favorites 프로필 활성화
   - 실행 VM 옵션: -Dspring.profiles.active=favorites
   - 기존 활성 프로필이 있으면 함께 지정
7. 프론트 localStorage 방식과 도서 상세의 favorited 값은 통합 단계에서 변경

favorites 프로필이 꺼진 기본 상태에서는 Controller와 Service가 등록되지 않아 기존 서버 실행에 영향 없음
Entity와 Repository는 스캔되므로 즐겨찾기 테이블은 JPA 설정에 따라 생성될 수 있음
인증·권한 보장은 인터페이스 구현을 완료한 뒤 통합 테스트로 검증해야 함

## 테스트

FavoriteServiceTest: 없는 도서, 중복 추가, 정상 추가, 사용자별 목록·일괄 조회, 사용자 범위 삭제
동시 요청 유니크 제약과 실제 HTTP 인증 처리는 통합 후 별도 검증
