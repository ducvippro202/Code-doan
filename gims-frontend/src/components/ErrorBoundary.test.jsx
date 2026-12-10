import React from 'react';
import { render, screen } from '@testing-library/react';
import ErrorBoundary from './ErrorBoundary';

function BrokenComponent() {
  throw new Error('Lỗi test giả lập');
}

describe('ErrorBoundary', () => {
  it('catches runtime render crashes and shows Vietnamese fallback UI instead of white screen', () => {
    const consoleSpy = vi.spyOn(console, 'error').mockImplementation(() => {});
    try {
      render(
        <ErrorBoundary>
          <BrokenComponent />
        </ErrorBoundary>
      );

      expect(screen.getByRole('alert')).toBeInTheDocument();
      expect(screen.getByText(/Đã xảy ra lỗi ngoài ý muốn/i)).toBeInTheDocument();
      expect(screen.getByText(/Lỗi test giả lập/i)).toBeInTheDocument();
      expect(screen.getByRole('button', { name: /Tải lại trang/i })).toBeInTheDocument();
      expect(screen.getByRole('button', { name: /Quay về trang chủ/i })).toBeInTheDocument();
    } finally {
      consoleSpy.mockRestore();
    }
  });
});
