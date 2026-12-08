import { useRef, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { withdraw } from '../../services/authService'
import { isAuthExpired } from '../../services/apiClient'

export default function AccountWithdrawalPage({ onWithdrawn }) {
  const navigate = useNavigate()
  const [confirmed, setConfirmed] = useState(false)
  const [pending, setPending] = useState(false)
  const [error, setError] = useState('')
  const locked = useRef(false)

  async function handleWithdraw(event) {
    event.preventDefault()
    if (!confirmed || locked.current) return
    locked.current = true
    setPending(true)
    setError('')
    try {
      await withdraw()
      onWithdrawn()
      navigate('/', { replace: true })
    } catch (err) {
      setError(isAuthExpired(err) ? '로그인이 만료됐어요. 다시 로그인해 주세요.' : err.message)
    }
    finally { locked.current = false; setPending(false) }
  }

  return <section className="mypage-placeholder" aria-labelledby="withdrawal-title">
    <h2 id="withdrawal-title">탈퇴</h2>
    <p>탈퇴하면 이 계정으로 더 이상 로그인할 수 없어요</p>
    <p>등록한 회원정보는 익명 처리되며 즐겨찾기는 삭제돼요</p>
    <p>대여 중인 도서가 있다면 먼저 반납해주세요</p>
    <Link to="/mypage/rentals">내 대여 확인하기</Link>
    <form className="mypage-withdrawal" onSubmit={handleWithdraw} aria-busy={pending}>
      <label><input type="checkbox" checked={confirmed} onChange={event => setConfirmed(event.target.checked)} disabled={pending} /> 안내 내용을 확인했으며 탈퇴에 동의해요</label>
      {error && <p role="alert">{error}</p>}
      <button type="submit" disabled={!confirmed || pending}>{pending ? '처리 중…' : '회원 탈퇴'}</button>
    </form>
  </section>
}
