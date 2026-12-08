import { useEffect, useRef, useState } from 'react'
import { addLike, removeLike } from '../services/likeApi'
import { isAuthExpired } from '../services/apiClient'
import '../css/LikeButton.css'

export default function LikeButton({
  bookId,
  initialLiked = false,
  initialLikeCount = 0,
  user,
  onNotice,
  onAuthExpired,
  onChange,
  readOnly = false, // 삭제된 도서: 좋아요 수만 보여주고 누를 수 없음
}) {
  const [liked, setLiked] = useState(Boolean(initialLiked))
  const [likeCount, setLikeCount] = useState(initialLikeCount ?? 0)
  const [pending, setPending] = useState(false)
  const lockRef = useRef(false)

  useEffect(() => {
    setLiked(Boolean(initialLiked))
    setLikeCount(initialLikeCount ?? 0)
  }, [bookId, initialLiked, initialLikeCount])

  async function handleClick(event) {
    event.preventDefault()
    event.stopPropagation()

    if (!user) {
      onNotice?.('로그인 후 좋아요를 이용할 수 있습니다.')
      return
    }
    if (lockRef.current) return

    lockRef.current = true
    setPending(true)

    try {
      if (liked) {
        const result = await removeLike(bookId)
        const nextCount = result.alreadyRemoved ? likeCount : Math.max(0, likeCount - 1)
        setLiked(false)
        setLikeCount(nextCount)
        onChange?.(bookId, false, nextCount)
      } else {
        const result = await addLike(bookId)
        const nextCount = result.alreadyLiked ? likeCount : likeCount + 1
        setLiked(true)
        setLikeCount(nextCount)
        onChange?.(bookId, true, nextCount)
      }
    } catch (err) {
      if (isAuthExpired(err)) {
        onAuthExpired?.()
      } else {
        onNotice?.(err.message)
      }
    } finally {
      lockRef.current = false
      setPending(false)
    }
  }

  return (
    <button
      type="button"
      className={`like-button ${liked ? 'is-liked' : ''}`}
      onClick={handleClick}
      disabled={pending || readOnly}
      aria-pressed={liked}
      aria-label={readOnly ? `좋아요 ${likeCount}개` : liked ? '좋아요 취소' : '좋아요'}
      title={readOnly ? '삭제된 도서에는 좋아요를 누를 수 없어요' : undefined}
    >
      <svg
        className="like-icon"
        viewBox="0 0 24 24"
        width="20"
        height="20"
        aria-hidden="true"
      >
        <path d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z" />
      </svg>
      <span className="like-count">{likeCount}</span>
    </button>
  )
}