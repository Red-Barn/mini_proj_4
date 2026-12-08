// 모든 백엔드 요청이 거치는 공통 클라이언트
// 실패 응답 { status, code, message }를 ApiError로 바꿔 던진다.
// 화면에서는 message를 그대로 보여주고, 분기는 문구가 아니라 code로 한다.

const API_BASE = '/api'

// 백엔드 ErrorCode.java와 같은 이름 (프론트에서 분기에 쓰는 것만)
export const ERROR_CODES = Object.freeze({
  NETWORK_ERROR: 'NETWORK_ERROR',           // 프론트 전용: 서버에 연결 자체가 안 됨
  UNKNOWN_ERROR: 'UNKNOWN_ERROR',           // 프론트 전용: 응답에 code가 없음
  INTERNAL_SERVER_ERROR: 'INTERNAL_SERVER_ERROR',
  UNAUTHORIZED: 'UNAUTHORIZED',
  FORBIDDEN: 'FORBIDDEN',
  USER_NOT_FOUND: 'USER_NOT_FOUND',
  BOOK_NOT_FOUND: 'BOOK_NOT_FOUND',
  BOOK_ALREADY_RENTED: 'BOOK_ALREADY_RENTED',
  LIKE_ALREADY_EXISTS: 'LIKE_ALREADY_EXISTS',
  LIKE_NOT_FOUND: 'LIKE_NOT_FOUND',
  FAVORITE_ALREADY_EXISTS: 'FAVORITE_ALREADY_EXISTS',
})

const NETWORK_ERROR_MESSAGE = '서버에 연결할 수 없어요. 잠시 후 다시 시도해 주세요.'
const SERVER_ERROR_MESSAGE = '서버에 문제가 발생했어요. 잠시 후 다시 시도해 주세요.'
const DEFAULT_FALLBACK = '요청을 처리하지 못했어요. 잠시 후 다시 시도해 주세요.'

export class ApiError extends Error {
  constructor(message, { status = 0, code = ERROR_CODES.UNKNOWN_ERROR, cause } = {}) {
    super(message, { cause })
    this.name = 'ApiError'
    this.status = status
    this.code = code
  }
}

// 응답 본문에 code가 없을 때 (프록시 오류 등) 상태 코드로 추정
function codeFromStatus(status) {
  if (status === 401) return ERROR_CODES.UNAUTHORIZED
  if (status === 403) return ERROR_CODES.FORBIDDEN
  if (status >= 500) return ERROR_CODES.INTERNAL_SERVER_ERROR
  return ERROR_CODES.UNKNOWN_ERROR
}

function defaultMessage(status, fallback) {
  if (status === 401) return '로그인이 필요합니다. 다시 로그인해 주세요.'
  if (status === 403) return '이 작업을 할 권한이 없습니다.'
  return fallback
}

async function toApiError(response, fallbackMessage) {
  const { status } = response
  const data = await response.json().catch(() => null)
  const code = data?.code || codeFromStatus(status)

  // 서버 내부 오류는 자세한 내용을 보여주지 않음
  const message = status >= 500
    ? SERVER_ERROR_MESSAGE
    : data?.message || defaultMessage(status, fallbackMessage)

  return new ApiError(message, { status, code })
}

/**
 * @param {string} path  '/books/1' 처럼 /api 뒤의 경로
 * @param {object} options fetch 옵션 + json(본문 객체), fallbackMessage(서버 메시지가 없을 때 문구)
 */
export async function apiRequest(path, { json, fallbackMessage = DEFAULT_FALLBACK, headers, ...options } = {}) {
  const init = { credentials: 'include', ...options, headers: { ...headers } }
  if (json !== undefined) {
    init.headers['Content-Type'] = 'application/json'
    init.body = JSON.stringify(json)
  }

  let response
  try {
    response = await fetch(`${API_BASE}${path}`, init)
  } catch (error) {
    if (error.name === 'AbortError') throw error
    throw new ApiError(NETWORK_ERROR_MESSAGE, { code: ERROR_CODES.NETWORK_ERROR, cause: error })
  }

  if (!response.ok) throw await toApiError(response, fallbackMessage)

  if (response.status === 204) return null
  const text = await response.text()
  return text ? JSON.parse(text) : null
}

// 로그인이 필요하거나 세션이 만료된 경우
export function isAuthExpired(error) {
  return error?.code === ERROR_CODES.UNAUTHORIZED
}

export function isAbortError(error) {
  return error?.name === 'AbortError'
}
