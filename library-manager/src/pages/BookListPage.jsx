import { useState, useEffect } from 'react'

import BookListHeader from '../components/BookListHeader'
import BookGrid from '../components/BookGrid'
import BookList from '../components/BookList'
import Pagination from '../components/Pagination'
import '../css/BookListPage.css'
import { useSearchParams } from 'react-router-dom'
import { SORT_OPTIONS } from '../components/SortSelect'
import { PAGE_SIZE_OPTIONS } from '../components/PageSizeSelect'
import { useFavorites } from '../services/useFavorites'

const BASE_URL = '/api/books'
const VIEW_MODE_KEY = 'viewMode'
const SORT_MODE_KEY = 'sortMode'
const ITEM_MODE_KEY = 'itemMode'

function loadViewMode() {
  try {
    const saved = localStorage.getItem(VIEW_MODE_KEY)
    return saved === 'list' ? 'list' : 'grid'
  } catch {
    return 'grid'
  }
}

function loadSortKey() {
  try {
    const saved = localStorage.getItem(SORT_MODE_KEY)
    return SORT_OPTIONS.some((option) => option.value === saved) ? saved : 'title'
  } catch {
    return 'title'
  }
}

function loadItemsPerPage() {
  try {
    const saved = Number(localStorage.getItem(ITEM_MODE_KEY))
    return PAGE_SIZE_OPTIONS.some((option) => option.value === saved) ? saved : 8
  } catch {
    return 8
  }
}

function BookListPage({ onNotice, onAuthExpired }) {
  const [books, setBooks] = useState([])
  const [totalElements, setTotalElements] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [retry, setRetry] = useState(0)
  const [currentPage, setCurrentPage] = useState(1)
  const [itemsPerPage, setItemsPerPage] = useState(loadItemsPerPage)
  const [sortKey, setSortKey] = useState(loadSortKey)
  const [viewMode, setViewMode] = useState(loadViewMode)
  const { user, favorites } = useFavorites()
  const [searchParams] = useSearchParams()
  const keyword = (searchParams.get('q') ?? '').trim()

  const favoriteMode = sortKey === 'favorite'

  const [prevKeyword, setPrevKeyword] = useState(keyword)
  if(keyword !== prevKeyword){
    setPrevKeyword(keyword)
    setCurrentPage(1)
  }

  // 즐겨찾기 보기에서 별을 해제하면 목록을 다시 불러오기 위한 값
  const favoriteKey = favoriteMode ? favorites.join(',') : ''
  const needLogin = favoriteMode && !user

  useEffect(() => {
    // 비로그인 상태의 즐겨찾기 보기는 요청하지 않음 (서버가 401을 주므로)
    if (needLogin) return

    const controller = new AbortController()
    const params = new URLSearchParams({
      page: currentPage - 1,          // 화면 1페이지 = 서버 0페이지
      size: itemsPerPage,
    })
    if (favoriteMode) params.set('favoriteOnly', 'true')
    else params.set('sort', sortKey)
    if (keyword) params.set('keyword', keyword)

    // eslint-disable-next-line react-hooks/set-state-in-effect
    setLoading(true)
    setError('')
    fetch(BASE_URL + '?' + params, { signal: controller.signal, credentials: 'include' })
        .then(response => {
          if (response.status === 401) { onAuthExpired?.(); throw new Error('로그인이 만료됐어요 다시 로그인해주세요') }
          if (!response.ok) throw new Error('도서를 불러오지 못했어요 서버 연결을 확인해주세요')
          return response.json()
        })
        .then(data => {
          if (controller.signal.aborted) return
          // 마지막 페이지의 책이 지워져서 빈 페이지가 되면 마지막 페이지로 이동
          if (data.content.length === 0 && data.totalPages > 0 && currentPage > data.totalPages) {
            setCurrentPage(data.totalPages)
            return
          }
          setBooks(data.content)
          setTotalElements(data.totalElements)
        })
        .catch(err => { if (!controller.signal.aborted) setError(err.message) })
        .finally(() => { if (!controller.signal.aborted) setLoading(false) })
    return () => controller.abort()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [keyword, sortKey, currentPage, itemsPerPage, retry, user, favoriteKey])

  const displayBooks = needLogin ? [] : books
  const displayTotal = needLogin ? 0 : totalElements

  const handleLikeChange = (bookId, liked, likeCount) => {
    setBooks(prev =>
      prev.map(book =>
        book.id === bookId ? { ...book, liked, likeCount } : book
      )
    )
  }

  const handlePageChange = (page) => {
    setCurrentPage(page)
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  const handleItemsPerPageChange = (size) => {
    setItemsPerPage(size)
    setCurrentPage(1)
    try {
      localStorage.setItem(ITEM_MODE_KEY, size)
    } catch { /* 화면 설정 저장 실패는 무시 */ }
  }

  const handleSortChange = (key) => {
    setSortKey(key)
    setCurrentPage(1)
    try {
      localStorage.setItem(SORT_MODE_KEY, key)
    } catch { /* 화면 설정 저장 실패는 무시 */ }
  }

  const handleViewModeChange = (mode) => {
    setViewMode(mode)
    try {
      localStorage.setItem(VIEW_MODE_KEY, mode)
    } catch { /* 화면 설정 저장 실패는 무시 */ }
  }

  if (loading && !needLogin) return <p>불러오는 중...</p>
  if (error) return <div role="alert"><p>{error}</p><button onClick={() => setRetry(value => value + 1)}>다시 시도</button></div>

  return (
    <section className="book-list-page">
      <BookListHeader
        total={displayTotal}
        itemsPerPage={itemsPerPage}
        onItemsPerPageChange={handleItemsPerPageChange}
        sortKey={sortKey}
        onSortChange={handleSortChange}
        viewMode={viewMode}
        onViewModeChange={handleViewModeChange}
      />

      {displayTotal === 0 ? (
        <p>{favoriteMode ? '등록한 즐겨찾기가 없어요 로그인 후 별 버튼을 눌러보세요' : '조회된 도서가 없어요'}</p>
      ) : (
        <>
          {viewMode === 'grid' ? (
            <BookGrid
              books={displayBooks}
              onLikeChange={handleLikeChange}
              onNotice={onNotice}
              onAuthExpired={onAuthExpired}
            />
          ) : (
            <BookList
              books={displayBooks}
              onLikeChange={handleLikeChange}
              onNotice={onNotice}
              onAuthExpired={onAuthExpired}
            />
          )}

          <Pagination
            currentPage={currentPage}
            total={displayTotal}
            itemsPerPage={itemsPerPage}
            onPageChange={handlePageChange}
          />
        </>
      )}
    </section>
  )
}

export default BookListPage