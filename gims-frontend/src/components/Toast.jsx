import React from 'react';
import { useAppState } from '../context/AppStateContext';
import { CloseIcon } from './Icons';

export default function ToastContainer() {
  const { toasts, dismissToast } = useAppState();

  if (toasts.length === 0) return null;

  return (
    <div className="toast-container" role="status" aria-live="polite">
      {toasts.map((toast) => (
        <div key={toast.id} className={`toast toast-${toast.type || 'info'}`}>
          <span>{toast.message}</span>
          <button
            type="button"
            className="modal-close-btn"
            onClick={() => dismissToast(toast.id)}
            aria-label="Đóng thông báo"
          >
            <CloseIcon size={14} />
          </button>
        </div>
      ))}
    </div>
  );
}
