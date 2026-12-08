import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import Pagination from '../../components/Pagination'
import { getMyRentals, returnRental } from '../../services/rentalApi'
import { isAbortError, isAuthExpired } from '../../services/apiClient'
import '../../css/MyRentalsPage.css'

const MAX_ACTIVE_RENTALS = 3
const ITEMS_PER_PAGE = 10

const STATUS_LABEL = { RENTING: '대여 중', OVERDUE: '연체', RETURNED: '반납 완료' }

function formatDate(value) {
  if (!value) return '-'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? '-' : date.toLocaleDateString('ko-KR')
}

export default function MyRentalsPage({ user, authLoading, setNotice, onAuthExpired }) {
  const [resource, setResource] = useState({ status: 'loading', rentals: [], message: '' })
  const [retry, setRetry] = useState(0)
  const [returningId, setReturningId] = useState(null)
  const [currentPage, setCurrentPage] = useState(1)
  const returnLock = useRef(false)
  // 로그인 만료 콜백은 렌더링마다 새로 만들어지므로 ref로 보관 (목록 재요청 방지)
  const authExpiredRef = useRef(onAuthExpired)
  useEffect(() => { authExpiredRef.current = onAuthExpired })

  useEffect(() => {
    if (user?.role !== 'USER') return
    const controller = new AbortController()

    async function loadRentals() {
      setResource({ status: 'loading', rentals: [], message: '' })
      try {
        const rentals = await getMyRentals(controller.signal)
        setResource({ status: 'success', rentals, message: '' })
      } catch (error) {
        if (controller.signal.aborted || isAbortError(error)) return
        if (isAuthExpired(error)) { authExpiredRef.current?.(); return }
        setResource({ status: 'error', rentals: [], message: error.message })
      }
    }

    loadRentals()
    return () => controller.abort()
  }, [user?.id, user?.role, retry])

  // 반납하기
  async function handleReturn(rental) {
    if (returnLock.current) return
    returnLock.current = true
    setReturningId(rental.id)
    try {
      const returned = await returnRental(rental.id)
      setResource(current => ({
        ...current,
        rentals: current.rentals.map(item => item.id === returned.id ? returned : item)
      }))
      setNotice?.(`『${rental.book?.title ?? '도서'}』을(를) 반납했어요.`)
    } catch (error) {
      if (isAuthExpired(error)) onAuthExpired?.()
      else setNotice?.(error.message)
    } finally {
      returnLock.current = false
      setReturningId(null)
    }
  }

  if (authLoading) {
    return <section className="rental-page"><div className="rental-state" role="status">로그인 정보를 확인하는 중입니다…</div></section>
  }

  if (!user) {
    return (
      <section className="rental-page">
        <div className="rental-state">
          <h1>로그인이 필요해요</h1>
          <p>로그인하면 대여한 도서를 확인하고 반납할 수 있어요.</p>
          <Link className="rental-button rental-primary" to="/login">로그인하러 가기</Link>
        </div>
      </section>
    )
  }

  if (user.role !== 'USER') {
    return (
      <section className="rental-page">
        <div className="rental-state">
          <h1>대여 기능은 일반 사용자만 사용할 수 있어요</h1>
          <Link className="rental-button rental-secondary" to="/">도서 목록으로</Link>
        </div>
      </section>
    )
  }

  const { status, rentals, message } = resource
  const activeCount = rentals.filter(rental => rental.status !== 'RETURNED').length

  // 대여 중·연체를 항상 앞에, 그 안에서는 서버 순서(최신순) 유지
  const sortedRentals = [
    ...rentals.filter(rental => rental.status !== 'RETURNED'),
    ...rentals.filter(rental => rental.status === 'RETURNED'),
  ]
  const totalPages = Math.max(1, Math.ceil(sortedRentals.length / ITEMS_PER_PAGE))
  const page = Math.min(currentPage, totalPages) // 반납 등으로 페이지 수가 줄어도 범위 유지
  const pageRentals = sortedRentals.slice((page - 1) * ITEMS_PER_PAGE, page * ITEMS_PER_PAGE)

  function handlePageChange(nextPage) {
    setCurrentPage(nextPage)
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  return (
    <section className="rental-page" aria-labelledby="rental-title">
      {status === 'success' && <dl className="mypage-summary" aria-label="대여 현황 요약">
        <div><dt>대여 중 <span>최대 {MAX_ACTIVE_RENTALS}권</span></dt><dd>{activeCount}<small>권</small></dd><p>연체 도서 포함</p></div>
        <div className={rentals.some(rental => rental.status === 'OVERDUE') ? 'has-overdue' : ''}><dt>연체</dt><dd>{rentals.filter(rental => rental.status === 'OVERDUE').length}<small>권</small></dd><p>반납일이 지난 도서</p></div>
        <div><dt>반납 완료</dt><dd>{rentals.filter(rental => rental.status === 'RETURNED').length}<small>권</small></dd><p>지금까지 반납한 도서</p></div>
      </dl>}
      <div className="rental-head">
        <h2 id="rental-title">내 대여</h2>
        {status === 'success' && (
          <p className="rental-count">대여 기간 14일 · 반납할 도서가 먼저 표시돼요</p>
        )}
      </div>

      {status === 'loading' && <div className="rental-state" role="status">대여 목록을 불러오는 중입니다…</div>}

      {status === 'error' && (
        <div className="rental-state" role="alert">
          <p>{message}</p>
          <button type="button" className="rental-button rental-primary" onClick={() => setRetry(value => value + 1)}>다시 시도</button>
        </div>
      )}

      {status === 'success' && rentals.length === 0 && (
        <div className="rental-state">
          <p>아직 대여한 도서가 없어요.</p>
          <Link className="rental-button rental-primary" to="/">도서 둘러보기</Link>
        </div>
      )}

      {status === 'success' && rentals.length > 0 && (
        <ul className="rental-list">
          {pageRentals.map(rental => (
            <li key={rental.id} className={`rental-item is-${rental.status.toLowerCase()}`}>
              <div className="rental-cover" aria-hidden="true">
                {rental.book?.coverImageUrl
                  ? <img src={rental.book.coverImageUrl} alt="" onError={event => { event.currentTarget.hidden = true }} />
                  : <span>{rental.book?.title?.slice(0, 2) ?? '책'}</span>}
              </div>

              <div className="rental-info">
                <span className={`rental-badge is-${rental.status.toLowerCase()}`}>{STATUS_LABEL[rental.status] ?? rental.status}</span>
                <Link className="rental-title" to={`/books/${encodeURIComponent(rental.bookId)}`}>
                  {rental.book?.title ?? '삭제된 도서'}
                </Link>
                <p className="rental-author">{rental.book?.author ?? ''}</p>
                <dl className="rental-dates">
                  <div><dt>대여일</dt><dd>{formatDate(rental.rentedAt)}</dd></div>
                  <div><dt>반납 예정일</dt><dd>{formatDate(rental.dueAt)}</dd></div>
                  {rental.returnedAt && <div><dt>반납일</dt><dd>{formatDate(rental.returnedAt)}</dd></div>}
                </dl>
              </div>

              {/* 버튼 칸은 항상 같은 너비로 유지 (반납 완료면 비워 둠) */}
              <div className="rental-action">
                {rental.status !== 'RETURNED' && (
                  <button
                    type="button"
                    className="rental-button rental-primary"
                    disabled={returningId !== null}
                    onClick={() => handleReturn(rental)}
                  >
                    {returningId === rental.id ? '반납 중…' : '반납하기'}
                  </button>
                )}
              </div>
            </li>
          ))}
        </ul>
      )}

      {status === 'success' && (
        <Pagination
          currentPage={page}
          total={sortedRentals.length}
          itemsPerPage={ITEMS_PER_PAGE}
          onPageChange={handlePageChange}
        />
      )}
    </section>
  )
}
