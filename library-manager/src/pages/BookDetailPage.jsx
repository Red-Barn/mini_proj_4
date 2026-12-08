import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import FavoriteButton from '../components/FavoriteButton'
import LikeButton from '../components/LikeButton'
import { useFavorites } from '../services/useFavorites'
import '../css/BookDetailPage.css'
import ReviewSection from '../components/ReviewSection'
import { rentBook } from '../services/rentalApi'
import { deleteBook as deleteBookApi, getBook } from '../services/bookApi'
import { ERROR_CODES, isAbortError, isAuthExpired } from '../services/apiClient'

function formatDate(value) {
  if (!value) return '정보 없음'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? '정보 없음' : date.toLocaleString('ko-KR')
}

export default function BookDetailPage({ setNotice }) {
  const { id } = useParams()
  const navigate = useNavigate()
  const { user, isFavorite, toggleFavorite, isPending } = useFavorites()
  const [resource, setResource] = useState({ status: 'loading', book: null, message: '' })
  const [retry, setRetry] = useState(0)
  const [deleting, setDeleting] = useState(false)
  const [deleteError, setDeleteError] = useState('')
  const deleteLock = useRef(false)
  const deleteController = useRef(null)
  const deleteDialog = useRef(null)
  const deleteButton = useRef(null)
  const [renting, setRenting] = useState(false)
  const rentLock = useRef(false)

  useEffect(() => {
    const controller = new AbortController()

    async function loadBook() {
      setResource({ status: 'loading', book: null, message: '' })
      setDeleteError('')

      try {
        const book = await getBook(id, controller.signal)

        if (!book || typeof book !== 'object' || Array.isArray(book) || book.id == null) {
          throw new Error('도서 정보를 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.')
        }

        if (!controller.signal.aborted) {
          setResource({ status: 'success', book, message: '' })
        }
      } catch (error) {
        if (controller.signal.aborted || isAbortError(error)) return

        // 없는 도서와 그 밖의 오류(400·500·네트워크)를 code로 구분
        setResource({
          status: error.code === ERROR_CODES.BOOK_NOT_FOUND ? 'not-found' : 'error',
          book: null,
          message: error.message,
        })
      }
    }

    loadBook()
    return () => controller.abort()
  }, [id, retry, user?.id])

  useEffect(() => () => deleteController.current?.abort(), [])

  async function deleteBook() {
    if (deleteLock.current) return

    deleteLock.current = true
    setDeleting(true)
    setDeleteError('')

    const controller = new AbortController()
    deleteController.current = controller

    try {
      let alreadyDeleted = false
      try {
        await deleteBookApi(id, controller.signal)
      } catch (error) {
        if (error.code !== ERROR_CODES.BOOK_NOT_FOUND) throw error
        alreadyDeleted = true
      }
      deleteDialog.current?.close()
      setNotice?.(alreadyDeleted ? '이미 삭제된 도서입니다.' : '도서가 삭제되었습니다.')
      navigate('/', { replace: true })
    } catch (error) {
      if (!isAbortError(error)) {
        setDeleteError(error.message)
      }
    } finally {
      deleteLock.current = false
      if (!controller.signal.aborted) setDeleting(false)
    }
  }

  // 대여하기 (USER만)
  async function handleRent() {
    if (rentLock.current) return
    rentLock.current = true
    setRenting(true)
    try {
      const rental = await rentBook(id)
      setResource(current => ({ ...current, book: { ...current.book, rentable: false } }))
      setNotice?.(`대여했어요. 반납 예정일은 ${formatDate(rental.dueAt)}입니다.`)
    } catch (error) {
      if (isAuthExpired(error)) setNotice?.('로그인이 만료됐어요. 다시 로그인해주세요.')
      else setNotice?.(error.message)
      // 다른 사용자가 먼저 대여한 경우 화면도 대여 중으로 변경 (문구가 아닌 code로 판단)
      if (error.code === ERROR_CODES.BOOK_ALREADY_RENTED) {
        setResource(current => ({ ...current, book: { ...current.book, rentable: false } }))
      }
    } finally {
      rentLock.current = false
      setRenting(false)
    }
  }

  function handleGoToCoverPage(book) {
    navigate('/books/cover', {
      state: {
        bookId: book.id,
        returnTo: `/books/${encodeURIComponent(id)}`,
        formData: {
          title: book.title || '',
          author: book.author || '',
          content: book.content || '',
          coverImageUrl: book.coverImageUrl || ''
        }
      }
    })
  }

  const { status, book, message } = resource

  return (
    <section className="book-detail-page" aria-labelledby="detail-title">
      <Link className="bd-back" to="/">← 도서 목록으로</Link>

      {status === 'loading' && (
        <div className="bd-state" role="status">
          <span className="bd-spinner" aria-hidden="true" />
          <h1 id="detail-title">도서 정보를 불러오는 중입니다</h1>
          <p>잠시만 기다려 주세요.</p>
        </div>
      )}

      {(status === 'error' || status === 'not-found') && (
        <div className="bd-state" role={status === 'error' ? 'alert' : 'status'}>
          <h1 id="detail-title">
            {status === 'not-found' ? '도서를 찾을 수 없어요' : '도서를 불러오지 못했어요'}
          </h1>
          <p>{message}</p>

          <div className="bd-actions">
            {status === 'error' && (
              <button
                className="bd-button bd-primary"
                onClick={() => setRetry(value => value + 1)}
              >
                다시 시도
              </button>
            )}

            <Link className="bd-button bd-secondary" to="/">
              목록으로 이동
            </Link>
          </div>
        </div>
      )}

      {status === 'success' && book && (
        <div className="bd-layout">
          <aside className="bd-cover-column" aria-label="도서 표지">
            <div className="bd-cover">
              <div className="bd-placeholder">
                <span>나의 서가</span>
                <strong>{book.title || '제목 없음'}</strong>
                <span>아직 등록된 표지가 없습니다</span>
              </div>

              {book.coverImageUrl && (
                <img
                  key={book.coverImageUrl}
                  src={book.coverImageUrl}
                  alt={`${book.title || '도서'} 표지`}
                  onError={event => {
                    event.currentTarget.hidden = true
                  }}
                />
              )}
            </div>

            {user?.role === 'ADMIN' && !book.deleted && <button
              type="button"
              className="bd-button bd-primary bd-cover-action"
              onClick={() => handleGoToCoverPage(book)}
            >
              AI 표지 생성
            </button>}
          </aside>

          <div className="bd-information" style={{ position: 'relative' }}>
            {/* 우측 상단 좋아요 및 즐겨찾기 버튼 */}
            <div style={{ position: 'absolute', top: 0, right: '24px', zIndex: 10, display: 'flex', alignItems: 'center', gap: '8px' }}>
              <LikeButton
                bookId={book.id}
                initialLiked={book.liked}
                initialLikeCount={book.likeCount}
                user={user}
                onNotice={setNotice}
                onAuthExpired={() => setNotice?.('로그인이 만료됐어요. 다시 로그인해주세요.')}
                readOnly={book.deleted}
              />
              {!book.deleted && <FavoriteButton
                isFavorite={isFavorite(book.id)}
                disabled={isPending(book.id)}
                onToggle={() => toggleFavorite(book.id)}
                size={20}
                variant="circle"
              />}
            </div>

            <p className="bd-eyebrow">{book.deleted ? '삭제된 도서' : '도서 상세'}</p>
            <h1 id="detail-title">{book.title || '제목 없음'}</h1>
            <p className="bd-author">{book.author || '저자 정보 없음'}</p>

            {/* 등록일·수정일 (왼쪽) + 대여 상태·대여하기 버튼 (오른쪽 끝) */}
            <div className="bd-meta">
            <dl className="bd-dates">
              <div>
                <dt>등록일</dt>
                <dd>{formatDate(book.createdAt)}</dd>
              </div>

              <div>
                <dt>수정일</dt>
                <dd>{formatDate(book.updatedAt)}</dd>
              </div>
            </dl>

            {/* 대여 상태 및 대여하기 버튼 (대여는 USER만 가능) */}
            {book.deleted && (
              <div className="bd-rental">
                <span className="bd-rental-status is-deleted">삭제된 도서</span>
              </div>
            )}
            {!book.deleted && book.rentable != null && (
              <div className="bd-rental">
                <span className={`bd-rental-status ${book.rentable ? 'is-available' : 'is-rented'}`}>
                  {book.rentable ? '대여 가능' : '대여 중'}
                </span>
                {user?.role === 'USER' && (
                  <button
                    type="button"
                    className="bd-button bd-primary"
                    disabled={!book.rentable || renting}
                    onClick={handleRent}
                  >
                    {renting ? '대여 중…' : book.rentable ? '대여하기' : '대여 불가'}
                  </button>
                )}
                {!user && <Link className="bd-rental-login" to="/login">로그인 후 대여할 수 있어요</Link>}
              </div>
            )}
            </div>

            {book.deleted && (
              <p className="bd-deleted-notice" role="status">
                관리자가 삭제한 도서예요. 대여할 수 없지만 대여 기록과 좋아요·후기는 그대로 볼 수 있어요.
              </p>
            )}

            <section className="bd-story" aria-labelledby="story-title">
              <h2 id="story-title">책 소개</h2>
              <p>{book.content || '등록된 내용이 없습니다.'}</p>
            </section>

            {user?.role === 'ADMIN' && !book.deleted && <div className="bd-actions">
              <Link
                className="bd-button bd-primary"
                to={`/books/${encodeURIComponent(id)}/edit`}
              >
                도서 수정
              </Link>

              <button
                ref={deleteButton}
                type="button"
                className="bd-button bd-danger"
                onClick={() => {
                  setDeleteError('')
                  deleteDialog.current.showModal()
                }}
              >
                도서 삭제
              </button>
            </div>}
          </div>
        </div>
      )}

      {status === 'success' && book && (
        <ReviewSection bookId={book.id} user={user} canWrite={!book.deleted} />
      )}

      <dialog
        ref={deleteDialog}
        className="bd-dialog"
        aria-labelledby="delete-title"
        aria-describedby="delete-description"
        onCancel={event => {
          if (deleteLock.current) event.preventDefault()
        }}
        onClose={() => deleteButton.current?.focus()}
      >
        <h2 id="delete-title">도서를 삭제할까요?</h2>
        <p id="delete-description">삭제한 도서는 복구할 수 없습니다.</p>

        {deleteError && (
          <p className="bd-error" role="alert">
            {deleteError}
          </p>
        )}

        <div className="bd-actions">
          <button
            autoFocus
            type="button"
            className="bd-button bd-secondary"
            disabled={deleting}
            onClick={() => deleteDialog.current.close()}
          >
            취소
          </button>

          <button
            type="button"
            className="bd-button bd-danger"
            disabled={deleting}
            onClick={deleteBook}
          >
            {deleting ? '삭제 중…' : '삭제'}
          </button>
        </div>
      </dialog>
    </section>
  )
}