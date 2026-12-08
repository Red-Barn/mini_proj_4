import { apiRequest } from './apiClient'

const favorites = id => `/books/${encodeURIComponent(id)}/favorites`

export function getMyFavorites(signal) {
  return apiRequest('/users/me/favorites', { signal, fallbackMessage: '즐겨찾기를 불러오지 못했어요.' })
}

export function addFavorite(bookId) {
  return apiRequest(favorites(bookId), { method: 'POST', fallbackMessage: '즐겨찾기를 변경하지 못했어요. 다시 시도해 주세요.' })
}

export function removeFavorite(bookId) {
  return apiRequest(favorites(bookId), { method: 'DELETE', fallbackMessage: '즐겨찾기를 변경하지 못했어요. 다시 시도해 주세요.' })
}
