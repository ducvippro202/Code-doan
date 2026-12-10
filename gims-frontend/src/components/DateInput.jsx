import React, { useEffect, useRef, useState } from 'react';
import { CalendarIcon } from './Icons';
import { isoToVnDate, vnDateToIso } from '../utils/helpers';

/**
 * Ô nhập ngày kết hợp (Hybrid DateInput):
 * - Hiển thị & cho phép gõ tay trực tiếp theo chuẩn Việt Nam dd/MM/yyyy
 * - Kèm nút icon mở bộ lịch chọn ngày native
 * - Nhận/xuất giá trị chuẩn ISO yyyy-MM-dd đồng bộ 100% với Spring Boot LocalDate
 */
export default function DateInput({
  id,
  value,
  onChange,
  placeholder = 'dd/mm/yyyy',
  required = false,
  disabled = false,
  ariaLabel,
  error,
}) {
  const [text, setText] = useState(() => isoToVnDate(value));
  const [localError, setLocalError] = useState('');
  const nativeRef = useRef(null);

  useEffect(() => {
    const formatted = isoToVnDate(value);
    setText(formatted);
    setLocalError('');
  }, [value]);

  const handleTextChange = (event) => {
    const raw = event.target.value;
    setText(raw);

    const trimmed = raw.trim();
    if (!trimmed) {
      setLocalError('');
      onChange('');
      return;
    }

    const iso = vnDateToIso(trimmed);
    if (iso) {
      setLocalError('');
      onChange(iso);
    } else if (trimmed.length >= 10) {
      setLocalError('Ngày không hợp lệ (định dạng dd/mm/yyyy)');
      onChange('');
    }
  };

  const handleBlur = () => {
    const trimmed = text.trim();
    if (!trimmed) {
      setLocalError(required ? 'Vui lòng nhập ngày' : '');
      return;
    }
    const iso = vnDateToIso(trimmed);
    if (iso) {
      setLocalError('');
      setText(isoToVnDate(iso));
      onChange(iso);
    } else {
      setLocalError(`Ngày không hợp lệ (ví dụ: 15/01/${new Date().getFullYear()})`);
      onChange('');
    }
  };

  const handleNativeChange = (event) => {
    const iso = event.target.value;
    if (!iso) return;
    setLocalError('');
    setText(isoToVnDate(iso));
    onChange(iso);
  };

  const openPicker = () => {
    const input = nativeRef.current;
    if (!input || disabled) return;
    if (typeof input.showPicker === 'function') {
      input.showPicker();
    } else {
      input.focus();
      input.click();
    }
  };

  const displayError = error || localError;

  return (
    <div className="date-input-field">
      <div className="date-input-wrap">
        <input
          id={id}
          type="text"
          inputMode="numeric"
          className={`form-input date-input-text ${displayError ? 'is-invalid' : ''}`}
          placeholder={placeholder}
          value={text}
          disabled={disabled}
          required={required}
          aria-label={ariaLabel}
          aria-invalid={Boolean(displayError)}
          onChange={handleTextChange}
          onBlur={handleBlur}
        />
        <input
          ref={nativeRef}
          type="date"
          className="date-input-native"
          tabIndex={-1}
          aria-hidden="true"
          value={value || ''}
          disabled={disabled}
          onChange={handleNativeChange}
        />
        <button
          type="button"
          className="date-input-trigger"
          onClick={openPicker}
          disabled={disabled}
          aria-label="Mở lịch chọn ngày"
          title="Chọn ngày từ lịch"
        >
          <CalendarIcon size={16} />
        </button>
      </div>
      {displayError && (
        <span className="form-error" role="alert">
          {displayError}
        </span>
      )}
    </div>
  );
}
