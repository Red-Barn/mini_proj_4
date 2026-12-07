import { useState } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { login, signup, getCurrentUser } from '../services/authService'
import '../css/LoginPage.css'

export default function LoginPage({ user, authLoading, onLogin }) {
  const navigate = useNavigate()
  const [registering, setRegistering] = useState(false)
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault()
    if (submitting) return
    setError('')

    if (registering && !name.trim()) {
      setError('이름을 입력해주세요.')
      return
    }
    if (!email.trim() || !email.includes('@')) {
      setError('올바른 이메일 형식을 입력해주세요.')
      return
    }
    if (registering && (password.length < 8 || password.length > 20)) {
      setError('비밀번호는 8자리 이상 20자리 이하로 입력해주세요.')
      return
    }
    if (!registering && !password) {
      setError('비밀번호를 입력해주세요.')
      return
    }

    setSubmitting(true)
    try {
      if (registering) await signup(name.trim(), email.trim(), password)
      await login(email.trim(), password)
      const currentUser = await getCurrentUser()
      if (!currentUser) throw new Error('로그인 상태를 확인하지 못했어요 다시 로그인해주세요')
      onLogin(currentUser)
      setPassword('')
      navigate('/', { replace: true })
    } catch (err) {
      setError(err.message)
    } finally {
      setSubmitting(false)
    }
  }

  if (authLoading) return <p className="login-loading" role="status">로그인 상태 확인 중…</p>
  if (user) return <Navigate to="/" replace />

  return (
    <section className="login-page" aria-labelledby="login-title">
      <div className="login-card">
        <span className="login-eyebrow">나만의 서재</span>
        <h1 id="login-title">{registering ? '나만의 서재 시작하기' : '다시 만나 반가워요'}</h1>
        <p className="login-description">로그인하고 도서관리 서비스를 이용해보세요</p>
        <form onSubmit={handleSubmit} noValidate aria-busy={submitting}>
          {registering && <><label htmlFor="signup-name">이름</label><input id="signup-name" required maxLength={50} autoComplete="name" value={name} onChange={event => setName(event.target.value)} disabled={submitting} /></>}
          <label htmlFor="login-email">이메일</label>
          <input id="login-email" type="email" autoComplete="username" required
            placeholder="이메일을 입력해주세요" value={email}
            onChange={event => setEmail(event.target.value)} disabled={submitting} />
          <label htmlFor="login-password">비밀번호</label>
          <div style={{ position: 'relative' }}> 
          <input id="login-password" type={showPassword ? 'text' : 'password'} autoComplete={registering ? "new-password" : "current-password"} minLength={registering ? 8 : undefined} maxLength={registering ? 20 : undefined} required
            placeholder="비밀번호를 입력해주세요" value={password}
            onChange={event => setPassword(event.target.value)} disabled={submitting}
            style={{ width: '100%', paddingRight: '3.5rem', boxSizing: 'border-box' }} />
            <button
              type="button"
              onClick={() => setShowPassword(prev => !prev)}
              disabled={submitting}
              style={{
                position: 'absolute',
                right: '12px',
                top: '50%',
                transform: 'translateY(-50%)',
                background: 'none',
                border: 'none',
                cursor: 'pointer',
                color: '#666',
                fontSize: '0.85rem',
                padding: 0,
              }}
            >
              {showPassword ? '숨기기' : '보기'}
            </button>
          </div>
          {error && <p className="login-error" role="alert">{error}</p>}
          <button className="login-submit" disabled={submitting}>
            {submitting ? '처리 중…' : registering ? '회원가입 후 로그인' : '로그인'}
          </button>
        </form>
        <button type="button" className="login-back" disabled={submitting} onClick={() => { setRegistering(value => !value); setError(''); setPassword('');setShowPassword(false) }}>{registering ? '기존 계정으로 로그인' : '계정이 없나요? 회원가입'}</button>
        <Link className="login-back" to="/">도서 목록으로 돌아가기</Link>
      </div>
    </section>
  )
}
