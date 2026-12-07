export async function addLike(bookId) {
  const response = await fetch(`/api/books/${encodeURIComponent(bookId)}/likes`, {
    method: 'POST',
    credentials: 'include',
  })

  if (response.status === 401) throw new Error('UNAUTHORIZED')
  if (response.status === 409) return { alreadyLiked: true }
  if (response.status === 404) throw new Error('삭제되었거나 존재하지 않는 도서입니다.')
  if (!response.ok) throw new Error('좋아요를 등록하지 못했습니다.')

  return { alreadyLiked: false }
}

export async function removeLike(bookId) {
  const response = await fetch(`/api/books/${encodeURIComponent(bookId)}/likes`, {
    method: 'DELETE',
    credentials: 'include',
  })

  if (response.status === 401) throw new Error('UNAUTHORIZED')
  if (response.status === 404) return { alreadyRemoved: true }
  if (!response.ok) throw new Error('좋아요를 취소하지 못했습니다.')

  return { alreadyRemoved: false }
}