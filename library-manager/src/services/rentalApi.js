const API_BASE = '/api'

// 공통 요청 (실패 시 서버가 보낸 메시지 사용)
async function request(path, options = {}) {
  let response
  try {
    response = await fetch(`${API_BASE}${path}`, { ...options, credentials: 'include' })
  } catch (error) {
    if (error.name === 'AbortError') throw error
    throw new Error('서버에 연결할 수 없어요 잠시 후 다시 시도해주세요', { cause: error })
  }

  if (response.status === 401) throw new Error('UNAUTHORIZED')

  if (!response.ok) {
    const errorData = await response.json().catch(() => null)
    if (errorData?.message && response.status < 500) throw new Error(errorData.message)
    throw new Error('요청을 처리하지 못했어요 잠시 후 다시 시도해주세요')
  }

  if (response.status === 204) return null
  return response.json()
}

// 내 대여 목록 (최신순)
export function getMyRentals(signal) {
  return request('/users/me/rentals', { signal })
}

// 대여하기
export function rentBook(bookId) {
  return request(`/books/${encodeURIComponent(bookId)}/rentals`, { method: 'POST' })
}

// 반납하기
export function returnRental(rentalId) {
  return request(`/rentals/${encodeURIComponent(rentalId)}/return`, { method: 'PATCH' })
}
