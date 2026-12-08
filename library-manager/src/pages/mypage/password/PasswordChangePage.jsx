import { useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'

export default function PasswordChangePage({ onChanged }) {
  const navigate = useNavigate()
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)
  const locked = useRef(false)

  async function handleSubmit(event) {
    event.preventDefault()
    if (locked.current) return
    setError('')

    if (!currentPassword || !newPassword || !confirmPassword) {
      setError('모든 비밀번호 항목을 입력해주세요')
      return
    }
    if (newPassword.length < 8) {
      setError('새 비밀번호는 8자 이상 입력해주세요')
      return
    }
    if (newPassword !== confirmPassword) {
      setError('새 비밀번호와 비밀번호 확인이 일치하지 않아요')
      return
    }
    if (currentPassword === newPassword) {
      setError('새 비밀번호는 현재 비밀번호와 다르게 입력해주세요')
      return
    }

    locked.current = true
    setPending(true)
    try {
      const response = await fetch('/api/users/me/password', {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json' },
        credentials: 'include',
        body: JSON.stringify({ currentPassword, newPassword }),
      })

      if (!response.ok) {
        const data = await response.json().catch(() => null)
        throw new Error(
          response.status === 401
            ? '로그인이 만료됐어요 다시 로그인해주세요'
            : response.status < 500 && data?.message
              ? data.message
              : '비밀번호 변경을 처리하지 못했어요 잠시 후 다시 시도해주세요'
        )
      }

      onChanged?.()
      navigate('/mypage', { replace: true })
    } catch (err) {
      setError(err.message)
    } finally {
      locked.current = false
      setPending(false)
    }
  }

  return (
    <section className="mypage-placeholder" aria-labelledby="password-title">
      <h2 id="password-title">비밀번호 변경</h2>
      <p>안전한 계정 관리를 위해 현재 비밀번호를 확인한 뒤 새 비밀번호로 변경해주세요</p>

      <form className="mypage-password-form" onSubmit={handleSubmit} aria-busy={pending} noValidate>
        <div className="mypage-field">
          <label htmlFor="current-password">현재 비밀번호</label>
          <input
            id="current-password"
            type="password"
            autoComplete="current-password"
            value={currentPassword}
            onChange={(e) => setCurrentPassword(e.target.value)}
            disabled={pending}
            placeholder="현재 사용 중인 비밀번호"
          />
        </div>

        <div className="mypage-field">
          <label htmlFor="new-password">새 비밀번호</label>
          <input
            id="new-password"
            type="password"
            autoComplete="new-password"
            value={newPassword}
            onChange={(e) => setNewPassword(e.target.value)}
            disabled={pending}
            placeholder="새 비밀번호 입력 (8자 이상)"
          />
        </div>

        <div className="mypage-field">
          <label htmlFor="confirm-password">새 비밀번호 확인</label>
          <input
            id="confirm-password"
            type="password"
            autoComplete="new-password"
            value={confirmPassword}
            onChange={(e) => setConfirmPassword(e.target.value)}
            disabled={pending}
            placeholder="새 비밀번호 다시 입력"
          />
        </div>

        {error && (
          <p className="mypage-form-error" role="alert">
            {error}
          </p>
        )}

        <div className="mypage-form-actions">
          <button type="submit" className="mypage-submit-btn" disabled={pending}>
            {pending ? '변경 중…' : '비밀번호 변경'}
          </button>
          <button
            type="button"
            className="mypage-browse"
            onClick={() => navigate('/mypage')}
            disabled={pending}
          >
            취소
          </button>
        </div>
      </form>
    </section>
  )
}