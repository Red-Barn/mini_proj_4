import { readErrorMessage } from "../services/errorMessage.js";
import { useState, useEffect } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import '../css/BookCreatePage.css'

function BookEditPage() {
  const { id } = useParams()
  const navigate = useNavigate()

  const [title, setTitle] = useState('')
  const [author, setAuthor] = useState('')
  const [content, setContent] = useState('')
  const [error, setError] = useState('')
  const [original, setOriginal] = useState({ title: '', author: '', content: '' })

  useEffect(() => {
    async function fetchBook() {
      setError('')

      try {
        const response = await fetch(`/api/books/${id}`)
        if (!response.ok) {
          throw new Error(await readErrorMessage(response, '도서 정보를 불러오지 못했습니다.'))
        }
        const data = await response.json()

        setTitle(data.title ?? '')
        setAuthor(data.author ?? '')
        setContent(data.content ?? '')
        setOriginal({
          title: data.title ?? '',
          author: data.author ?? '',
          content: data.content ?? ''
        })
      } catch (err) {
        setError(err.message)
      }
    }

    fetchBook()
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
      const checkResponse = await fetch(
        `/api/books?title=${encodeURIComponent(title.trim())}&content=${encodeURIComponent(content.trim())}`
      )

      if (!checkResponse.ok) {
        throw new Error(await readErrorMessage(checkResponse, '중복 검사에 실패했습니다.'))
      }

      const sameBooks = await checkResponse.json()
      if (sameBooks.duplicate && (title.trim() !== original.title.trim() || content.trim() !== original.content.trim())) {
        setError('이미 등록된 도서입니다.')
        return
      }

      const response = await fetch(`/api/books/${id}`, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          title: title.trim(),
          author: author.trim(),
          content: content.trim(),
        })
      })
      if (!response.ok) {
        throw new Error(await readErrorMessage(response, '도서를 수정하지 못했습니다.'))
      }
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