import { useEffect, useState } from 'react'
import { BrowserRouter, Routes, Route, Navigate, useSearchParams } from 'react-router-dom'
import Header from './components/Header'
import Footer from './components/Footer'
import BookListPage from './pages/BookListPage'
import BookDetailPage from './pages/BookDetailPage'
import BookCreatePage from './pages/BookCreatePage'
import BookEditPage from './pages/BookEditPage'
import CoverGeneratePage from './pages/CoverGeneratePage'
import LoginPage from './pages/LoginPage'
import MyRentalsPage from './pages/MyRentalsPage'
import FavoritesProvider from './components/FavoritesProvider'
import { logout } from './services/authService'
import { getCurrentUser } from './services/authService'
import './css/LoginPage.css'
import './App.css'

// URL 변경시 재 랜더링 -> key 변경 -> BookListPage 초기화 -> currentPage: 1
function BookListRoute({ onNotice, onAuthExpired }) {
  const [sp] = useSearchParams()
  return (
    <BookListPage
      key={sp.get('q') ?? ''}
      onNotice={onNotice}
      onAuthExpired={onAuthExpired}
    />
  )
}

export default function App() {
  const [notice, setNotice] = useState('')
  const [user, setUser] = useState(null)
  const [authLoading, setAuthLoading] = useState(true)

  useEffect(() => {
    let active = true
    getCurrentUser()
      .then(currentUser => { if (active) setUser(currentUser) })
      .catch(() => { if (active) setNotice('로그인 서버에 연결하지 못했어요 로그인 화면에서 다시 시도해주세요') })
      .finally(() => { if (active) setAuthLoading(false) })
    return () => { active = false }
  }, [])

  async function handleLogout() {
    try { await logout(); setUser(null); setNotice('로그아웃했어요') }
    catch (err) { setNotice(err.message) }
  }

  function handleAuthExpired() {
    setUser(null)
    setNotice('로그인이 만료됐어요 다시 로그인해주세요')
  }

  return (
    <BrowserRouter>
      <div className="library-app">
        <Header user={user} authLoading={authLoading} onLogout={handleLogout} />

        <main className="main-shell">
          {notice && (
            <div className="bd-notice" role="status">
              <span>{notice}</span>
              <button type="button" aria-label="알림 닫기" onClick={() => setNotice('')}>×</button>
            </div>
          )}
          <FavoritesProvider key={user?.id ?? 'guest'} user={user} onAuthExpired={handleAuthExpired}>
            <Routes>
              <Route path="/login" element={<LoginPage user={user} authLoading={authLoading} onLogin={currentUser => { setUser(currentUser); setNotice('로그인했어요') }} />} />
              <Route
                path="/"
                element={<BookListRoute onNotice={setNotice} onAuthExpired={handleAuthExpired} />}
              />
              <Route
                path="/books/new"
                element={<BookCreatePage />}
              />
              <Route
                path="/books/:id"
                element={<BookDetailPage setNotice={setNotice} />}
              />
              <Route
                path="/books/:id/edit"
                element={<BookEditPage />}
              />
              <Route path="/books/cover" element={<CoverGeneratePage />} />
              <Route
                path="/rentals"
                element={<MyRentalsPage user={user} authLoading={authLoading} setNotice={setNotice} onAuthExpired={handleAuthExpired} />}
              />
              <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
          </FavoritesProvider>
        </main>

        <Footer />
      </div>
    </BrowserRouter>
  )
}