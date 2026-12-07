async function authRequest(path, options = {}) {
  let response
  try {
    response = await fetch(`/api${path}`, { ...options, credentials: 'include' })
  } catch {
    throw new Error('서버에 연결할 수 없어요 잠시 후 다시 시도해주세요')
  }
  if (response.status === 401 && path === '/users/me') return null
  
  if (!response.ok) {
    const errorData = await response.json().catch(() => null)
    const serverMessage = errorData?.message || errorData?.error

    if (serverMessage && typeof serverMessage === 'string' && response.status < 500) {
      throw new Error(serverMessage)
    }

    if (path === '/auth/login') {
      if (response.status === 400 || response.status === 401 || response.status === 404) {
        throw new Error('아이디(이메일) 또는 비밀번호가 올바르지 않습니다.')
      }
    }

    if (path === '/auth/signup') {
      if (response.status === 409) {
        throw new Error('이미 가입된 이메일입니다.')
      }
      if (response.status === 400) {
        throw new Error('입력한 회원가입 정보를 다시 확인해주세요. (비밀번호 8자 이상 등)')
      }
    }

    if (response.status >= 500) {
      throw new Error('백엔드 서버 응답 오류가 발생했어요. 서버 실행 상태를 확인해주세요.')
    }

    throw new Error('요청을 처리하지 못했어요 잠시 후 다시 시도해주세요')
  }

  if(response.status === 204) return null
  const text = await response.text()
  return text ? JSON.parse(text) : null
}

export function getCurrentUser() {
  return authRequest('/users/me')
}

export function login(email, password) {
  return authRequest('/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password }),
  })
}

export function logout() { return authRequest('/auth/logout', { method: 'POST' }) }

export function signup(name, email, password) {
  return authRequest('/auth/signup', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ name, email, password }) })
}
