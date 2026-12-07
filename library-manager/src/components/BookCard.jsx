import { Link } from 'react-router-dom';
import BookCover from './BookCover';
import FavoriteButton from './FavoriteButton';
import LikeButton from './LikeButton';
import { useFavorites } from '../services/useFavorites';

// 도서 카드 1개: 표지 + 제목 + 저자. 클릭하면 상세 페이지로 이동
function BookCard({ book, onLikeChange, onNotice, onAuthExpired }) {
  const { user, isFavorite, toggleFavorite, isPending } = useFavorites();

  return (
    <Link to={`/books/${book.id}`} className="book-card">
      <BookCover src={book.coverImageUrl} alt={`${book.title} 표지`} />

      <div
        style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          gap: '8px',
        }}
      >
        <h3 className="book-card-title" style={{ margin: 0 }}>{book.title}</h3>
        <div style={{ display: 'flex', alignItems: 'center', gap: '4px', flexShrink: 0 }}>
          <LikeButton
            bookId={book.id}
            initialLiked={book.liked}
            initialLikeCount={book.likeCount}
            user={user}
            onNotice={onNotice}
            onAuthExpired={onAuthExpired}
            onChange={onLikeChange}
          />
          <FavoriteButton
            isFavorite={isFavorite(book.id)}
            disabled={isPending(book.id)}
            onToggle={() => toggleFavorite(book.id)}
          />
        </div>
      </div>
      <p className="book-card-author">{book.author}</p>
    </Link>
  );
}
export default BookCard;