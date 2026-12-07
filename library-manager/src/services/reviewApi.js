
const API_BASE = '/api'

// 공통 API 요청
async function request(path, options = {}) {
  const response = await fetch(`${API_BASE}${path}`, {
    credentials: 'include',
    ...options,
  })

  if (!response.ok) {
    const errorData = await response.json().catch(() => null)
    throw new Error(errorData?.message || `요청 실패: ${response.status}`)
  }

  if (response.status === 204) {
    return null
  }

  return response.json()
}

// 도서별 후기 목록 조회
export function getReviews(bookId) {
  return request(`/books/${encodeURIComponent(bookId)}/reviews`)
}

// 후기 등록
export function createReview(bookId, content) {
  return request(`/books/${encodeURIComponent(bookId)}/reviews`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({content}),
  })
}

// 후기 수정
export function updateReview(reviewId, content) {
  return request(`/reviews/${encodeURIComponent(reviewId)}`, {
    method: 'PATCH',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({content}),
  })
}

// 후기 삭제
export function deleteReview(reviewId) {
  return request(
    `/reviews/${encodeURIComponent(reviewId)}`,
    {
      method: 'DELETE',
    }
  )
}
