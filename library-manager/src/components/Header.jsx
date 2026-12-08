import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import '../css/Header.css'
import { useState, useRef } from 'react'

export default function Header({ user, authLoading, onLogout }) {
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const [text, setText] = useState(searchParams.get('q') ?? '')
  const inputRef = useRef(null)

  // 검색창에서 엔터를 누르거나 검색 버튼을 눌렀을 때 목록 페이지로 이동
  function handleSearchSubmit(event) {
    event.preventDefault()
    const keyword = text.trim()

    // 빈 검색 -> 전체 목록
    if (keyword.length === 0) {
      navigate('/')
      return
    }

    // 두글자 미만 입력
    if (keyword.length < 2) {
      // 에러 말풍선 띄우기
      inputRef.current.setCustomValidity('검색어는 2글자 이상 입력해주세요.')
      inputRef.current.reportValidity()
      return
    }
    // URL 변경
    navigate(`/?q=${encodeURIComponent(keyword)}`)
  }

  // 홈 버튼 클릭 시 검색어를 초기화하고 목록 페이지로 이동
  function handleHomeClick() {
    setText('')
    inputRef.current.setCustomValidity('')
  }

  return (
    <header className="site-header">
      {/* 1. 홈 버튼 (목록 페이지로 이동) */}
      <Link to="/" className="brand" onClick={handleHomeClick}>
        <span>도서관리 시스템</span>
        <svg
          className="brand-icon"
          width="20"
          height="20"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          strokeWidth="2.2"
          strokeLinecap="round"
          strokeLinejoin="round"
          aria-hidden="true"
        >
          <path d="M2 3h6a4 4 0 0 1 4 4v14a3 3 0 0 0-3-3H2z" />
          <path d="M22 3h-6a4 4 0 0 0-4 4v14a3 3 0 0 1 3-3h7z" />
        </svg>
      </Link>

      {/* 2. 검색창 */}
      <form className="header-search" onSubmit={handleSearchSubmit}>
        <input
          ref={inputRef}
          type="search"
          placeholder="제목, 내용, 저자로 책을 찾아보세요"
          value={text}
          onChange={(event) => {
            setText(event.target.value)
            event.target.setCustomValidity('')
          }}
          aria-label="도서 검색"
        />
        <button type="submit" className="btn btn-secondary">
          검색
        </button>
      </form>

      {/* 3. 사용자 메뉴 및 새 책 등록 버튼 */}
      <div className="header-actions">
        {authLoading ? (
          <span className="header-user" role="status">확인 중…</span>
        ) : user ? (
          <>
            <span className="header-user" title={user.email}>{user.name}님</span>
            {user.role === 'USER' && <Link to="/mypage" className="header-login">마이페이지</Link>}
            {user.role === 'ADMIN' && <Link to="/admin" className="header-login">관리자 페이지</Link>}
            <button className="header-login" onClick={onLogout}>로그아웃</button>
          </>
        ) : (
          <Link to="/login" className="header-login">로그인</Link>
        )}
        {user?.role === 'ADMIN' && (
          <Link to="/books/new" className="btn-create">
            책 등록
          </Link>
        )}
      </div>
    </header>
  )
}