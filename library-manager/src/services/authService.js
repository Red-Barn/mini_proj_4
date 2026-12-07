async function authRequest(path, options = {}) {
  let response
  try {
    response = await fetch(`/api${path}`, { ...options, credentials: 'include' })
  } catch {
    throw new Error('서버에 연결할 수 없어요 잠시 후 다시 시도해주세요')
  }
  if (response.status === 401 && path === '/users/me') return null
  if (!response.ok) {
    throw new Error(path === '/auth/login' && response.status < 500
      ? '이메일과 비밀번호를 확인해주세요'
      : '요청을 처리하지 못했어요 잠시 후 다시 시도해주세요')
  }
  return response.status === 204 ? null : response.json()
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
