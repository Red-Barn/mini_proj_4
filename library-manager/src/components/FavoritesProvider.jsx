import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { FavoritesContext } from '../services/useFavorites'

export default function FavoritesProvider({ user, children, onAuthExpired }) {
  const allowed = user?.role === 'USER'
  const [favorites, setFavorites] = useState([])
  const [loading, setLoading] = useState(allowed)
  const [pending, setPending] = useState([])
  const [error, setError] = useState('')
  const [revision, setRevision] = useState(0)
  const locks = useRef(new Set())
  const alive = useRef(true)

  useEffect(() => {
    alive.current = true
    const controller = new AbortController()
    if (allowed) {
      fetch('/api/users/me/favorites', { signal: controller.signal, credentials: 'include' })
        .then(async response => {
          if (response.status === 401) onAuthExpired()
          if (!response.ok) throw new Error(response.status === 401 ? '로그인이 만료됐어요 다시 로그인해주세요' : '즐겨찾기를 불러오지 못했어요')
          return response.json()
        })
        .then(data => { if (!controller.signal.aborted) setFavorites(data.map(item => String(item.bookId))) })
        .catch(err => { if (!controller.signal.aborted) setError(err.message) })
        .finally(() => { if (!controller.signal.aborted) setLoading(false) })
    }
    return () => { alive.current = false; controller.abort() }
  // 계정 변경 시 App의 key로 Provider가 새로 생성됨
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [allowed, revision])

  async function toggleFavorite(bookId) {
    if (!user) { setError('로그인 후 즐겨찾기를 이용해주세요'); return }
    if (!allowed) { setError('즐겨찾기는 일반 사용자 계정으로 이용할 수 있어요'); return }
    const id = String(bookId)
    if (loading || error || locks.current.has(id)) return
    locks.current.add(id)
    setPending([...locks.current])
    const exists = favorites.includes(id)
    try {
      const response = await fetch('/api/books/' + encodeURIComponent(id) + '/favorites', {
        method: exists ? 'DELETE' : 'POST', credentials: 'include',
      })
      if (response.status === 401) onAuthExpired()
      if (!response.ok && !(response.status === 409 && !exists)) {
        throw new Error(response.status === 401 ? '로그인이 만료됐어요 다시 로그인해주세요'
          : response.status === 403 ? '사용자 권한을 확인해주세요'
          : response.status === 404 ? '삭제되었거나 존재하지 않는 도서예요'
          : '즐겨찾기를 변경하지 못했어요 다시 시도해주세요')
      }
      if (alive.current) setFavorites(current => exists ? current.filter(item => item !== id) : [...new Set([...current, id])])
    } catch (err) { if (alive.current) setError(err.message) }
    finally {
      locks.current.delete(id)
      if (alive.current) setPending([...locks.current])
    }
  }

  return <FavoritesContext.Provider value={{ user, favorites, isFavorite: id => favorites.includes(String(id)),
    toggleFavorite, isPending: id => loading || pending.includes(String(id)), loading, error }}>
    {error && <div className="bd-notice" role="alert">
      <span>{error}</span>
      {user && allowed ? <button onClick={() => { setError(''); setLoading(true); setRevision(value => value + 1) }}>다시 시도</button>
        : !user && <Link to="/login">로그인하기</Link>}
      <button type="button" title="알림 닫기" aria-label="즐겨찾기 알림 닫기" onClick={() => { setError(''); if (allowed) { setLoading(true); setRevision(value => value + 1) } }}>×</button>
    </div>}
    {children}
  </FavoritesContext.Provider>
}
