import { apiRequest, ERROR_CODES } from './apiClient'

const likes = id => `/books/${encodeURIComponent(id)}/likes`

export async function addLike(bookId) {
  try {
    await apiRequest(likes(bookId), { method: 'POST', fallbackMessage: '좋아요를 등록하지 못했습니다.' })
    return { alreadyLiked: false }
  } catch (error) {
    // 다른 탭 등에서 이미 눌렀다면 성공으로 간주
    if (error.code === ERROR_CODES.LIKE_ALREADY_EXISTS) return { alreadyLiked: true }
    throw error
  }
}

export async function removeLike(bookId) {
  try {
    await apiRequest(likes(bookId), { method: 'DELETE', fallbackMessage: '좋아요를 취소하지 못했습니다.' })
    return { alreadyRemoved: false }
  } catch (error) {
    // 이미 취소된 상태라면 성공으로 간주
    if (error.code === ERROR_CODES.LIKE_NOT_FOUND) return { alreadyRemoved: true }
    throw error
  }
}
