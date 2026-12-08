
import { useEffect, useState } from 'react'
import {
  getReviews,
  createReview,
  updateReview,
  deleteReview,
} from '../services/reviewApi'

import '../css/ReviewSection.css'

export default function ReviewSection({ bookId, user, canWrite = true }) {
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

  // 후기 조회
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
          setError(err.message)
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
      await createReview(bookId, content.trim())
      setContent('')
      reloadReviews()
    } catch (err) {
      setError(err.message)
    } finally {
      setSaving(false)
    }
  }

  // 수정 시작
  function startEdit(review) {
    setEditId(review.id)
    setEditContent(review.content)
    setError('')
  }

  // 수정 저장
  async function handleUpdate(reviewId) {
    if (!editContent.trim() || !user?.id || saving) return

    setSaving(true)
    setError('')

    try {
      await updateReview(reviewId, editContent.trim())
      setEditId(null)
      setEditContent('')
      reloadReviews()
    } catch (err) {
      setError(err.message)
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
      await deleteReview(reviewId)
      reloadReviews()
    } catch (err) {
      setError(err.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <section className="review-section">

      {/* 등록된 후기 목록 */}
      <div className="review-list">
        {loading ? (
          <p>후기를 불러오는 중입니다.</p>
        ) : reviews.length === 0 ? (
          <p className="review-empty">
            아직 등록된 후기가 없습니다.
          </p>
        ) : (
          reviews.map(review => {
            const canEdit =
              isAdmin ||
              (user?.id != null &&
                String(user.id) === String(review.userId))

            return (
              <article
                key={review.id}
                className="review-card"
              >
                <div className="review-card-header">
                  <strong>
                    {review.userName || `사용자 ${review.userId}`}
                  </strong>

                  <small>
                    {review.createdAt
                      ? new Date(review.createdAt)
                          .toLocaleString('ko-KR')
                      : ''}
                  </small>
                </div>

                {editId === review.id ? (
                  <>
                    <textarea
                      className="review-edit-textarea"
                      value={editContent}
                      onChange={event =>
                        setEditContent(event.target.value)
                      }
                      maxLength={2000}
                      rows={3}
                      disabled={saving}
                    />

                    <div className="review-card-actions">
                      <button
                        type="button"
                        className="review-small-button"
                        disabled={saving || !editContent.trim()}
                        onClick={() => handleUpdate(review.id)}
                      >
                        저장
                      </button>

                      <button
                        type="button"
                        className="review-small-button"
                        disabled={saving}
                        onClick={() => setEditId(null)}
                      >
                        취소
                      </button>
                    </div>
                  </>
                ) : (
                  <>
                    <p className="review-content">
                      {review.content}
                    </p>

                    {canEdit && (
                      <div className="review-card-actions">
                        <button
                          type="button"
                          className="review-small-button"
                          disabled={saving}
                          onClick={() => startEdit(review)}
                        >
                          수정
                        </button>

                        <button
                          type="button"
                          className="review-small-button review-delete-button"
                          disabled={saving}
                          onClick={() => handleDelete(review.id)}
                        >
                          삭제
                        </button>
                      </div>
                    )}
                  </>
                )}
              </article>
            )
          })
        )}
      </div>

      {/* 후기 작성 영역 - 목록 아래 배치 */}
      <div className="review-write-section">
        <h2 className="review-title">도서 후기</h2>

        {isUser && canWrite && (
          <form onSubmit={handleCreate}>
            <textarea
              className="review-write-textarea"
              value={content}
              onChange={event =>
                setContent(event.target.value)
              }
              placeholder="도서 후기를 작성해주세요."
              maxLength={2000}
              rows={4}
              disabled={saving}
            />

            <div className="review-submit-actions">
              <button
                type="submit"
                className="review-submit-button"
                disabled={saving || !content.trim()}
              >
                {saving ? '등록 중…' : '후기 등록'}
              </button>
            </div>
          </form>
        )}

        {!canWrite && (
          <p className="review-notice">삭제된 도서에는 새 후기를 작성할 수 없어요.</p>
        )}

        {canWrite && !user && (
          <p>후기를 작성하려면 로그인해주세요.</p>
        )}
      </div>

      {error && (
        <p role="alert" className="review-error">
          {error}
        </p>
      )}
    </section>
  )
}
