
import { useEffect, useState } from 'react'
import {
  getReviews,
  createReview,
  updateReview,
  deleteReview,
} from '../services/reviewApi'

export default function ReviewSection({ bookId, user }) {
  const [reviews, setReviews] = useState([])
  const [content, setContent] = useState('')
  const [editId, setEditId] = useState(null)
  const [editContent, setEditContent] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [refresh, setRefresh] = useState(0)

  const isAdmin = user?.role === 'ADMIN'
  const isUser = user?.role === 'USER'

  // 도서별 후기 조회
  useEffect(() => {
    let active = true

    async function loadReviews() {
      setLoading(true)
      setError('')
      setReviews([])
      setEditId(null)

      try {
        const data = await getReviews(bookId)

        if (active) {
          setReviews(data)
        }
      } catch (err) {
        if (active) {
          setError('후기를 불러오지 못했습니다.')
        }
      } finally {
        if (active) {
          setLoading(false)
        }
      }
    }

    loadReviews()

    return () => {
      active = false
    }
  }, [bookId, refresh])

  // 후기 목록 새로고침
  function reloadReviews() {
    setRefresh(value => value + 1)
  }

  // 후기 작성
  async function handleCreate(event) {
    event.preventDefault()

    if (!content.trim() || !user?.id || saving) return

    setSaving(true)
    setError('')

    try {
      await createReview(bookId, user.id, content.trim())
      setContent('')
      reloadReviews()
    } catch (err) {
      setError('후기 등록에 실패했습니다.')
    } finally {
      setSaving(false)
    }
  }

  // 후기 수정 시작
  function startEdit(review) {
    setEditId(review.id)
    setEditContent(review.content)
    setError('')
  }

  // 후기 수정 저장
  async function handleUpdate(reviewId) {
    if (!editContent.trim() || !user?.id || saving) return

    setSaving(true)
    setError('')

    try {
      await updateReview(reviewId, user.id, editContent.trim())
      setEditId(null)
      setEditContent('')
      reloadReviews()
    } catch (err) {
      setError('후기 수정에 실패했습니다.')
    } finally {
      setSaving(false)
    }
  }

  // 후기 삭제
  async function handleDelete(reviewId) {
    if (!user?.id || saving) return

    if (!window.confirm('후기를 삭제할까요?')) return

    setSaving(true)
    setError('')

    try {
      await deleteReview(reviewId, user.id)
      reloadReviews()
    } catch (err) {
      setError('후기 삭제에 실패했습니다.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <section
      aria-labelledby="review-title"
      style={{ marginTop: '32px' }}
    >
      <h2 id="review-title">도서 후기</h2>

      {/* USER 후기 작성 */}
      {isUser && (
        <form onSubmit={handleCreate}>
          <textarea
            value={content}
            onChange={event => setContent(event.target.value)}
            placeholder="도서 후기를 작성해주세요."
            maxLength={2000}
            rows={4}
            disabled={saving}
            style={{
              width: '100%',
              padding: '12px',
              boxSizing: 'border-box',
              resize: 'vertical',
            }}
          />

          <button
            type="submit"
            className="bd-button bd-primary"
            disabled={saving || !content.trim()}
            style={{ marginTop: '8px' }}
          >
            {saving ? '등록 중…' : '후기 등록'}
          </button>
        </form>
      )}

      {!user && (
        <p>후기를 작성하려면 로그인해주세요.</p>
      )}

      {error && (
        <p role="alert" style={{ color: 'crimson' }}>
          {error}
        </p>
      )}

      {/* 후기 목록 */}
      {loading ? (
        <p>후기를 불러오는 중입니다.</p>
      ) : reviews.length === 0 ? (
        <p>아직 등록된 후기가 없습니다.</p>
      ) : (
        <div style={{ marginTop: '24px' }}>
          {reviews.map(review => {
            const canEdit =
              isAdmin ||
              (user?.id != null &&
                String(user.id) === String(review.userId))

            return (
              <article
                key={review.id}
                style={{
                  padding: '16px 0',
                  borderBottom: '1px solid #ddd',
                }}
              >
                <div
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    gap: '12px',
                  }}
                >
                  <strong>
                    {review.userName || `사용자 ${review.userId}`}
                  </strong>

                  <small>
                    {review.createdAt
                      ? new Date(review.createdAt).toLocaleString('ko-KR')
                      : ''}
                  </small>
                </div>

                {editId === review.id ? (
                  <div style={{ marginTop: '12px' }}>
                    <textarea
                      value={editContent}
                      onChange={event =>
                        setEditContent(event.target.value)
                      }
                      maxLength={2000}
                      rows={3}
                      disabled={saving}
                      style={{
                        width: '100%',
                        padding: '12px',
                        boxSizing: 'border-box',
                      }}
                    />

                    <div style={{ display: 'flex', gap: '8px' }}>
                      <button
                        type="button"
                        className="bd-button bd-primary"
                        disabled={saving || !editContent.trim()}
                        onClick={() => handleUpdate(review.id)}
                      >
                        저장
                      </button>

                      <button
                        type="button"
                        className="bd-button bd-secondary"
                        disabled={saving}
                        onClick={() => setEditId(null)}
                      >
                        취소
                      </button>
                    </div>
                  </div>
                ) : (
                  <p style={{ whiteSpace: 'pre-wrap' }}>
                    {review.content}
                  </p>
                )}

                {/* 작성자 또는 ADMIN */}
                {canEdit && editId !== review.id && (
                  <div style={{ display: 'flex', gap: '8px' }}>
                    <button
                      type="button"
                      className="bd-button bd-secondary"
                      disabled={saving}
                      onClick={() => startEdit(review)}
                    >
                      수정
                    </button>

                    <button
                      type="button"
                      className="bd-button bd-danger"
                      disabled={saving}
                      onClick={() => handleDelete(review.id)}
                    >
                      삭제
                    </button>
                  </div>
                )}
              </article>
            )
          })}
        </div>
      )}
    </section>
  )
}
