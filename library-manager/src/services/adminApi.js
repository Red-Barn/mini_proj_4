import { apiRequest } from './apiClient'

export function getAdminSummary(signal) {
  return apiRequest('/admin/summary', { signal })
}

export function getAdminRentals(status = 'RENTED', signal) {
  const params = new URLSearchParams({ status })
  return apiRequest(`/admin/rentals?${params}`, { signal })
}
