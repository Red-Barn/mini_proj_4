import { readErrorMessage } from "../services/errorMessage.js";
import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import '../css/BookCreatePage.css'

function BookCreatePage() {
  const navigate = useNavigate()

  const [title, setTitle] = useState('')
  const [author, setAuthor] = useState('')
  const [content, setContent] = useState('')
  const [error, setError] = useState('')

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

    setError('')
    const now = new Date().toISOString()

    try {
      const checkResponse = await fetch(
          `/api/books?title=${encodeURIComponent(title.trim())}&content=${encodeURIComponent(content.trim())}`
      )
      if (!checkResponse.ok) {
        throw new Error(await readErrorMessage(checkResponse, '중복 검사에 실패했습니다.'))
      }

      const sameBooks = await checkResponse.json()
      if (sameBooks.duplicate) {
        setError('이미 등록된 도서입니다.')
        return
      }

      const response = await fetch('/api/books', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          title: title.trim(),
          author: author.trim(),
          content: content.trim(),
        })
      })
      if (!response.ok) {
        throw new Error(await readErrorMessage(response, '도서를 등록하지 못했습니다.'))
      }

      navigate('/')
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <form className="book-create-form" onSubmit={handleSubmit}>
      <h1>새 도서 등록</h1>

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
        <button type="button" onClick={() => navigate('/')}>취소</button>
        <button type="submit">작성</button>
      </div>
    </form>
  )
}

export default BookCreatePage