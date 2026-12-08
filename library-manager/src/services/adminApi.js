async function adminRequest(path, options = {}) {
  let response
  try {
    response = await fetch(`/api${path}`, { ...options, credentials: 'include' })
  } catch {
    throw new Error('서버에 연결할 수 없어요 잠시 후 다시 시도해주세요')
  }

  if (response.status === 401) throw new Error('UNAUTHORIZED')
  if (response.status === 403) throw new Error('관리자 권한이 필요해요')

  if (!response.ok) {
    const errorData = await response.json().catch(() => null)
    if (errorData?.message && response.status < 500) {
      throw new Error(errorData.message)
    }
    throw new Error('요청을 처리하지 못했어요 잠시 후 다시 시도해주세요')
  }

  if (response.status === 204) return null
  return response.json()
}

export function getAdminSummary(signal) {
  return adminRequest('/admin/summary', { signal })
}

export function getAdminRentals(status = 'RENTED', signal) {
  const params = new URLSearchParams({ status })
  return adminRequest(`/admin/rentals?${params}`, { signal })
}

export function forceReturnRental(rentalId) {
  return adminRequest(`/admin/rentals/${rentalId}/return`, { method: 'PATCH' })
}