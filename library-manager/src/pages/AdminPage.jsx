import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { getAdminRentals, getAdminSummary } from '../services/adminApi'
import { isAuthExpired } from '../services/apiClient'
import './mypage/MyPage.css'
import '../css/AdminPage.css'

const STATUS_TABS = [
  { value: 'RENTED', label: '대여 중' },
  { value: 'OVERDUE', label: '연체 중' },
  { value: 'RETURNED', label: '반납 완료' },
  { value: 'ALL', label: '전체 기록' },
]

function formatDate(isoString) {
  if (!isoString) return '-'
  return new Date(isoString).toLocaleDateString('ko-KR', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  })
}

export default function AdminPage({ onAuthExpired }) {
  const [summary, setSummary] = useState(null)
  const [rentals, setRentals] = useState([])
  const [status, setStatus] = useState('RENTED')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  const onAuthExpiredRef = useRef(onAuthExpired)
  useEffect(() => {
    onAuthExpiredRef.current = onAuthExpired
  }, [onAuthExpired])

  useEffect(() => {
    const controller = new AbortController()
    setLoading(true)
    setError('')

    Promise.all([
      getAdminSummary(controller.signal),
      getAdminRentals(status, controller.signal),
    ])
      .then(([summaryData, rentalData]) => {
        if (controller.signal.aborted) return
        setSummary(summaryData)
        setRentals(rentalData)
      })
      .catch((err) => {
        if (controller.signal.aborted) return
        if (isAuthExpired(err)) {
          onAuthExpiredRef.current?.()
        } else {
          setError(err.message)
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })

    return () => controller.abort()
  }, [status, reloadKey])

  return (
    <section className="mypage-shell admin-shell" aria-labelledby="admin-title">
      <header className="mypage-heading">
        <div>
          <h1 id="admin-title">관리자 페이지</h1>
          <p><strong>도서관 대여 현황</strong>과 연체 도서를 확인하세요</p>
        </div>
        <Link className="mypage-browse" to="/">도서 둘러보기 <span aria-hidden="true">↗</span></Link>
      </header>

      {summary && (
        <dl className="mypage-summary admin-summary" aria-label="관리 현황 요약">
          <div>
            <dt>전체 도서 <span>삭제 도서 제외</span></dt>
            <dd>{summary.totalBooks}<small>권</small></dd>
            <p>현재 등록된 도서</p>
          </div>
          <div>
            <dt>현재 대여 중</dt>
            <dd>{summary.activeRentals}<small>권</small></dd>
            <p>연체 도서 포함</p>
          </div>
          <div className={summary.overdueRentals > 0 ? 'has-overdue' : ''}>
            <dt>연체 중</dt>
            <dd>{summary.overdueRentals}<small>권</small></dd>
            <p>반납일이 지난 도서</p>
          </div>
          <div>
            <dt>활성 회원</dt>
            <dd>{summary.activeUsers}<small>명</small></dd>
            <p>탈퇴하지 않은 회원</p>
          </div>
        </dl>
      )}

      <div className="admin-list-head">
        <h2>대여 기록</h2>
        <div className="admin-tabs" role="tablist" aria-label="대여 상태">
          {STATUS_TABS.map((tab) => (
            <button
              key={tab.value}
              type="button"
              role="tab"
              aria-selected={status === tab.value}
              className={`admin-tab ${status === tab.value ? 'is-active' : ''}`}
              onClick={() => setStatus(tab.value)}
            >
              {tab.label}
            </button>
          ))}
        </div>
      </div>

      {loading ? (
        <div className="admin-state" role="status">대여 기록을 불러오는 중입니다…</div>
      ) : error ? (
        <div className="admin-state" role="alert">
          <p>{error}</p>
          <button type="button" className="mypage-submit-btn" onClick={() => setReloadKey((k) => k + 1)}>다시 시도</button>
        </div>
      ) : rentals.length === 0 ? (
        <div className="admin-state">해당 상태의 대여 기록이 없어요.</div>
      ) : (
        <div className="admin-table-wrap">
          <table className="admin-table">
            <thead>
              <tr>
                <th>도서명</th>
                <th>대여자</th>
                <th>대여일</th>
                <th>반납 기한</th>
                <th>반납일</th>
                <th>상태</th>
              </tr>
            </thead>
            <tbody>
              {rentals.map((rental) => (
                <tr key={rental.rentalId} className={!rental.returnedAt && rental.overdue ? 'is-overdue' : ''}>
                  <td>
                    <Link to={`/books/${rental.bookId}`} className="admin-book-link">
                      {rental.bookTitle}
                    </Link>
                    {rental.bookAuthor && <div className="admin-subtext">{rental.bookAuthor}</div>}
                  </td>
                  <td>
                    <div>{rental.userName}</div>
                    <div className="admin-subtext">{rental.userEmail}</div>
                  </td>
                  <td>{formatDate(rental.rentedAt)}</td>
                  <td>{formatDate(rental.dueAt)}</td>
                  <td>{formatDate(rental.returnedAt)}</td>
                  <td>
                    {rental.returnedAt ? (
                      <span className="admin-badge is-returned">반납 완료</span>
                    ) : rental.overdue ? (
                      <span className="admin-badge is-overdue">연체</span>
                    ) : (
                      <span className="admin-badge is-renting">대여 중</span>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}
