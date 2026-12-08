import { apiRequest } from './apiClient'

// 내 대여 목록 (최신순)
export function getMyRentals(signal) {
  return apiRequest('/users/me/rentals', { signal, fallbackMessage: '대여 목록을 불러오지 못했어요.' })
}

// 대여하기
export function rentBook(bookId) {
  return apiRequest(`/books/${encodeURIComponent(bookId)}/rentals`, { method: 'POST', fallbackMessage: '대여하지 못했어요.' })
}

// 반납하기
export function returnRental(rentalId) {
  return apiRequest(`/rentals/${encodeURIComponent(rentalId)}/return`, { method: 'PATCH', fallbackMessage: '반납하지 못했어요.' })
}
