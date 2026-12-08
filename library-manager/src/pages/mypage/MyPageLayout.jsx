import { Link, Navigate, Outlet, useLocation } from 'react-router-dom'
import './MyPage.css'

export default function MyPageLayout({ user, authLoading }) {
  const { pathname } = useLocation()
  const isAccountPage = pathname.endsWith('/withdrawal') || pathname.endsWith('/password')
  if (authLoading) return <p className="mypage-state" role="status">로그인 정보를 확인하고 있어요</p>
  if (!user) return <section className="mypage-state"><h1>마이페이지</h1><p>로그인 후 이용해주세요</p><Link to="/login">로그인하기</Link></section>

  if (user.role !== 'USER') return <Navigate to="/" replace />

  return <section className="mypage-shell" aria-labelledby="mypage-title">
    <header className="mypage-heading">
      <div><h1 id="mypage-title">마이페이지</h1><p><strong>{user.name}님</strong>의 대여 현황을 확인하세요</p></div>
      <Link className="mypage-browse" to="/">도서 둘러보기 <span aria-hidden="true">↗</span></Link>
    </header>
    {isAccountPage && <Link className="mypage-back" to="/mypage/rentals">← 내 대여로 돌아가기</Link>}
    <div className="mypage-content"><Outlet /></div>
    {!isAccountPage && <footer className="mypage-account" aria-label="계정 관리">
      <span>계정 관리</span><div className="mypage-account-links"><Link to="/mypage/password">비밀번호 변경</Link><Link to="/mypage/withdrawal">회원 탈퇴</Link></div>
    </footer>}
  </section>
}
