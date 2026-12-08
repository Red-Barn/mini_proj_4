import { apiRequest } from './apiClient'

const book = id => `/books/${encodeURIComponent(id)}`

// 도서 목록 (URLSearchParams 또는 객체)
export function getBooks(params, signal) {
  return apiRequest(`/books?${new URLSearchParams(params)}`, {
    signal,
    fallbackMessage: '도서를 불러오지 못했어요. 잠시 후 다시 시도해 주세요.',
  })
}

export function getBook(id, signal) {
  return apiRequest(book(id), { signal, fallbackMessage: '도서 정보를 불러오지 못했습니다.' })
}

// 같은 제목·내용의 도서가 있는지 확인 → { duplicate: boolean }
export function checkDuplicate(title, content) {
  return apiRequest(`/books?${new URLSearchParams({ title, content })}`, {
    fallbackMessage: '중복 검사에 실패했습니다.',
  })
}

export function createBook(data) {
  return apiRequest('/books', { method: 'POST', json: data, fallbackMessage: '도서를 등록하지 못했습니다.' })
}

export function updateBook(id, data) {
  return apiRequest(book(id), { method: 'PATCH', json: data, fallbackMessage: '도서를 수정하지 못했습니다.' })
}

export function deleteBook(id, signal) {
  return apiRequest(book(id), { method: 'DELETE', signal, fallbackMessage: '삭제하지 못했습니다. 잠시 후 다시 시도해 주세요.' })
}
