# 마이페이지

- MyPageLayout.jsx: 마이페이지 공통 제목과 내 대여 메뉴
- MyRentalsPage.jsx: 기존 내 대여 화면을 이동한 파일
- MyPage.css: 마이페이지 공통 스타일

/mypage 진입 시 /mypage/rentals로 이동
기존 /rentals 주소도 /mypage/rentals로 이동

기존 대여·반납 동작은 유지하며 비밀번호 변경은 구현하지 않음

- AccountWithdrawalPage.jsx: 기존 DELETE /users/me API에 연결한 탈퇴 화면
- /mypage/withdrawal: 탈퇴 안내와 동의 확인 후 기존 서버 API 호출
- 탈퇴의 서버 로직은 변경하지 않음 (대여 중 탈퇴 제한, 회원정보 익명화, 즐겨찾기 정리)

- password/PasswordChangePage.jsx: 비밀번호 변경 준비 화면과 비활성 버튼만 구성
- /mypage/password: 계정 관리의 비밀번호 변경 버튼으로 진입
- 비밀번호 입력 폼, API 요청, 저장 처리는 없음

## 접근 권한

- USER: 마이페이지와 내 대여·탈퇴·비밀번호 변경 준비 화면 접근 가능
- ADMIN: 상단 마이페이지 메뉴를 숨기고 직접 주소 접근 시 목록으로 이동
- 비로그인: 로그인 안내 표시
- 하위 화면은 공통 레이아웃의 Outlet에서 함께 제한
