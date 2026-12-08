import { apiRequest } from './apiClient'

// 도서별 후기 목록 조회
export function getReviews(bookId, signal) {
  return apiRequest(`/books/${encodeURIComponent(bookId)}/reviews`, { signal, fallbackMessage: '후기를 불러오지 못했습니다.' })
}

// 후기 등록
export function createReview(bookId, content) {
  return apiRequest(`/books/${encodeURIComponent(bookId)}/reviews`, {
    method: 'POST', json: { content }, fallbackMessage: '후기 등록에 실패했습니다.',
  })
}

// 후기 수정
export function updateReview(reviewId, content) {
  return apiRequest(`/reviews/${encodeURIComponent(reviewId)}`, {
    method: 'PATCH', json: { content }, fallbackMessage: '후기 수정에 실패했습니다.',
  })
}

// 후기 삭제
export function deleteReview(reviewId) {
  return apiRequest(`/reviews/${encodeURIComponent(reviewId)}`, {
    method: 'DELETE', fallbackMessage: '후기 삭제에 실패했습니다.',
  })
}
