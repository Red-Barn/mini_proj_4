export async function searchBooks(keyword, signal) {
  const params = new URLSearchParams({ keyword })
  const response = await fetch('/api/books?' + params, { signal, credentials: 'include' })
  if (!response.ok) throw new Error('검색 요청 실패')
  return response.json()
}
