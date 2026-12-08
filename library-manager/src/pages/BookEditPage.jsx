import { useState, useEffect } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import '../css/BookCreatePage.css'
import { checkDuplicate, getBook, updateBook } from '../services/bookApi'
import { isAbortError } from '../services/apiClient'

function BookEditPage() {
  const { id } = useParams()
  const navigate = useNavigate()

  const [title, setTitle] = useState('')
  const [author, setAuthor] = useState('')
  const [content, setContent] = useState('')
  const [error, setError] = useState('')
  const [original, setOriginal] = useState({ title: '', author: '', content: '' })

  useEffect(() => {
    const controller = new AbortController()

    async function fetchBook() {
      setError('')

      try {
        const data = await getBook(id, controller.signal)

        setTitle(data.title ?? '')
        setAuthor(data.author ?? '')
        setContent(data.content ?? '')
        setOriginal({
          title: data.title ?? '',
          author: data.author ?? '',
          content: data.content ?? ''
        })
      } catch (err) {
        if (!isAbortError(err)) setError(err.message)
      }
    }

    fetchBook()
    return () => controller.abort()
  }, [id])

  async function handleSubmit(e) {
    e.preventDefault()

    if (!title.trim() || !author.trim() || !content.trim()) {
      setError('제목, 저자, 내용을 입력해 주세요.')
      return
    }

    if (title.trim().length > 100 || author.trim().length > 50) {
      setError('제목은 100자, 저자는 50자 이내로 입력해 주세요.')
      return
    }

    if (
      title.trim() === original.title.trim() &&
      author.trim() === original.author.trim() &&
      content.trim() === original.content.trim()
    ) {
      setError('변경된 내용이 없습니다.')
      return
    }

    setError('')

    try {
      const sameBooks = await checkDuplicate(title.trim(), content.trim())
      if (sameBooks.duplicate && (title.trim() !== original.title.trim() || content.trim() !== original.content.trim())) {
        setError('이미 등록된 도서입니다.')
        return
      }

      await updateBook(id, {
        title: title.trim(),
        author: author.trim(),
        content: content.trim(),
      })
      navigate(`/books/${id}`)
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <form className="book-create-form" onSubmit={handleSubmit}>
      <h1>도서 수정</h1>

      <div>
        <label>
          제목
          <input
            required
            maxLength={100}
            value={title}
            onChange={(e) => setTitle(e.target.value)}
          />
        </label>
      </div>

      <div>
        <label>
          저자
          <input
            required
            maxLength={50}
            value={author}
            onChange={(e) => setAuthor(e.target.value)}
          />
        </label>
      </div>

      <div>
        <label>
          내용
          <textarea
            required
            rows={4}
            value={content}
            onChange={(e) => setContent(e.target.value)}
          />
        </label>
      </div>

      {error && <p role="alert">{error}</p>}

      <div>
        <button type="button" onClick={() => navigate(`/books/${id}`)}>취소</button>
        <button type="submit">수정하기</button>
      </div>
    </form>
  )
}

export default BookEditPage