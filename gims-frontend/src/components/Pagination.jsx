import React from 'react';

function buildPageList(currentPage, totalPages) {
  if (totalPages <= 7) {
    return Array.from({ length: totalPages }, (_, i) => i);
  }
  const pages = new Set([0, totalPages - 1, currentPage]);
  if (currentPage - 1 > 0) pages.add(currentPage - 1);
  if (currentPage + 1 < totalPages - 1) pages.add(currentPage + 1);

  const sorted = Array.from(pages).sort((a, b) => a - b);
  const result = [];
  for (let i = 0; i < sorted.length; i += 1) {
    if (i > 0 && sorted[i] - sorted[i - 1] > 1) {
      result.push('ellipsis-' + sorted[i]);
    }
    result.push(sorted[i]);
  }
  return result;
}

export default function Pagination({
  page = 0,
  size = 10,
  totalElements = 0,
  totalPages = 0,
  onPageChange,
  itemLabel = 'bản ghi',
  loading = false,
}) {
  if (!totalElements || totalElements <= 0) {
    return null;
  }

  const start = page * size + 1;
  const end = Math.min((page + 1) * size, totalElements);
  const pages = totalPages > 1 ? buildPageList(page, totalPages) : [];

  return (
    <nav className="pagination-bar" aria-label="Phân trang">
      <div className="pagination-info">
        Hiển thị <strong>{start}–{end}</strong> / <strong>{totalElements}</strong> {itemLabel}
        {totalPages > 1 ? ` (Trang ${page + 1}/${totalPages})` : ''}
      </div>

      {totalPages > 1 && (
        <div className="pagination-controls">
          <button
            type="button"
            className="pagination-btn"
            disabled={loading || page <= 0}
            onClick={() => onPageChange(page - 1)}
            aria-label="Trang trước"
          >
            ‹ Trước
          </button>

          {pages.map((item) =>
            typeof item === 'string' ? (
              <span key={item} className="pagination-ellipsis" aria-hidden="true">
                …
              </span>
            ) : (
              <button
                key={item}
                type="button"
                className={`pagination-btn ${item === page ? 'is-active' : ''}`}
                aria-current={item === page ? 'page' : undefined}
                disabled={loading}
                onClick={() => onPageChange(item)}
              >
                {item + 1}
              </button>
            )
          )}

          <button
            type="button"
            className="pagination-btn"
            disabled={loading || page >= totalPages - 1}
            onClick={() => onPageChange(page + 1)}
            aria-label="Trang sau"
          >
            Sau ›
          </button>
        </div>
      )}
    </nav>
  );
}
