import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { getAdminRentals, getAdminSummary } from '../services/adminApi'
import { isAuthExpired } from '../services/apiClient'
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
    <section className="admin-page">
      <div className="admin-header">
        <div>
          <h1>관리자 페이지</h1>
          <p className="admin-subtitle">대여 현황과 연체 도서를 확인할 수 있습니다.</p>
        </div>
      </div>

      {summary && (
        <div className="admin-summary-grid">
          <div className="admin-stat-card">
            <span className="stat-label">전체 도서</span>
            <strong className="stat-value">{summary.totalBooks}권</strong>
          </div>
          <div className="admin-stat-card">
            <span className="stat-label">현재 대여 중</span>
            <strong className="stat-value">{summary.activeRentals}권</strong>
          </div>
          <div className="admin-stat-card is-danger">
            <span className="stat-label">연체 중</span>
            <strong className="stat-value">{summary.overdueRentals}권</strong>
          </div>
          <div className="admin-stat-card">
            <span className="stat-label">활성 회원</span>
            <strong className="stat-value">{summary.activeUsers}명</strong>
          </div>
        </div>
      )}

      <div className="admin-tabs" role="tablist">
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

      {loading ? (
        <p className="admin-empty">불러오는 중...</p>
      ) : error ? (
        <div className="admin-error" role="alert">
          <p>{error}</p>
          <button type="button" onClick={() => setReloadKey((k) => k + 1)}>다시 시도</button>
        </div>
      ) : rentals.length === 0 ? (
        <p className="admin-empty">해당 상태의 대여 기록이 없어요.</p>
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
                <tr key={rental.rentalId}>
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
                      <span className="status-badge is-returned">반납 완료</span>
                    ) : rental.overdue ? (
                      <span className="status-badge is-overdue">연체</span>
                    ) : (
                      <span className="status-badge is-rented">대여 중</span>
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