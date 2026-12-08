export default function FavoriteButton({ isFavorite, onToggle, disabled, size = 20, variant = 'plain' }) {
  const handleClick = (e) => {
    e.preventDefault();
    e.stopPropagation(); 
    onToggle();
  };

  // 숫자나 '32px' 문자열 모두 숫자로 변환
  const numericSize = typeof size === 'string' ? parseInt(size, 10) || 20 : size;
  const isCircle = variant === 'circle';

  return (
    <button
      type="button"
      disabled={disabled}
      aria-busy={disabled}
      aria-pressed={isFavorite}
      onClick={handleClick}
      aria-label={isFavorite ? "즐겨찾기 해제" : "즐겨찾기 추가"}
      style={{
        background: isCircle ? (isFavorite ? '#fefce8' : '#ffffff') : 'none',
        border: isCircle ? `1px solid ${isFavorite ? '#facc15' : '#d1d5db'}` : 'none',
        borderRadius: isCircle ? '999px' : '0',
        cursor: disabled ? 'not-allowed' : 'pointer',
        padding: isCircle ? '0' : '4px',
        display: 'inline-flex',
        alignItems: 'center',
        justifyContent: 'center',
        width: isCircle ? '44px' : 'auto',
        height: isCircle ? '44px' : 'auto',
        minWidth: 'unset',
        minHeight: 'unset',
        flexShrink: 0,
        transition: 'background-color 0.15s ease, border-color 0.15s ease, transform 0.15s ease',
      }}
      onMouseEnter={(e) => {
        if (!disabled) {
          if (isCircle) e.currentTarget.style.backgroundColor = isFavorite ? '#fef9c3' : '#f9fafb';
          else e.currentTarget.style.transform = 'scale(1.15)';
        }
      }}
      onMouseLeave={(e) => {
        if (isCircle) e.currentTarget.style.backgroundColor = isFavorite ? '#fefce8' : '#ffffff';
        else e.currentTarget.style.transform = 'scale(1)';
      }}
    >
      <svg
        width={numericSize}
        height={numericSize}
        viewBox="0 0 24 24"
        fill={isFavorite ? '#FACC15' : 'none'}
        stroke={isFavorite ? '#FACC15' : '#9CA3AF'}
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
        style={{
          display: 'block',
          width: `${numericSize}px`,
          height: `${numericSize}px`,
          minWidth: `${numericSize}px`,
          minHeight: `${numericSize}px`,
          maxWidth: `${numericSize}px`,
          maxHeight: `${numericSize}px`,
        }}
      >
        <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2" />
      </svg>
    </button>
  );
}