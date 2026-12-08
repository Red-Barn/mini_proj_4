import { apiRequest, ERROR_CODES, isAuthExpired } from './apiClient'

// 로그인하지 않았거나(401) 탈퇴 등으로 사용자가 없으면(404) null
export async function getCurrentUser() {
  try {
    return await apiRequest('/users/me')
  } catch (error) {
    if (isAuthExpired(error) || error.code === ERROR_CODES.USER_NOT_FOUND) return null
    throw error
  }
}

export function login(email, password) {
  return apiRequest('/auth/login', { method: 'POST', json: { email, password } })
}

export function logout() {
  return apiRequest('/auth/logout', { method: 'POST', fallbackMessage: '로그아웃하지 못했어요. 다시 시도해 주세요.' })
}

export function signup(name, email, password) {
  return apiRequest('/auth/signup', { method: 'POST', json: { name, email, password } })
}

// 회원 탈퇴
export function withdraw() {
  return apiRequest('/users/me', { method: 'DELETE', fallbackMessage: '탈퇴 요청을 처리하지 못했어요. 잠시 후 다시 시도해 주세요.' })
}

// 비밀번호 변경
export function changePassword(currentPassword, newPassword) {
  return apiRequest('/users/me/password', {
    method: 'PATCH',
    json: { currentPassword, newPassword },
    fallbackMessage: '비밀번호 변경을 처리하지 못했어요. 잠시 후 다시 시도해 주세요.',
  })
}
