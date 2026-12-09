import React, { useCallback, useEffect, useRef, useState } from 'react';
import { useLocation } from 'react-router-dom';
import { notificationApi } from '../api/gimsApi';
import { formatDateTimeVN } from '../utils/helpers';
import { BellIcon } from './Icons';

const TYPE_META = {
  DEADLINE: { label: 'Hạn nộp', tone: 'warning' },
  APPROVAL: { label: 'Phê duyệt', tone: 'info' },
  EVALUATION: { label: 'Đánh giá', tone: 'success' },
  SYSTEM: { label: 'Hệ thống', tone: 'neutral' },
};

export default function NotificationBell() {
  const location = useLocation();
  const containerRef = useRef(null);

  const [open, setOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(false);

  const loadNotifications = useCallback(async () => {
    try {
      const feed = await notificationApi.getMy();
      if (feed) {
        setUnreadCount(Number(feed.unreadCount || 0));
        setItems(Array.isArray(feed.items) ? feed.items : []);
      }
    } catch {
      // Bỏ qua lỗi nền để không làm gián đoạn trang chính
    }
  }, []);

  useEffect(() => {
    loadNotifications();
    const timer = window.setInterval(loadNotifications, 60000);
    const onRefresh = () => loadNotifications();
    window.addEventListener('gims:refresh-badges', onRefresh);
    return () => {
      window.clearInterval(timer);
      window.removeEventListener('gims:refresh-badges', onRefresh);
    };
  }, [loadNotifications, location.pathname]);

  useEffect(() => {
    if (!open) return undefined;
    const handleClickOutside = (event) => {
      if (containerRef.current && !containerRef.current.contains(event.target)) {
        setOpen(false);
      }
    };
    const handleEscape = (event) => {
      if (event.key === 'Escape') setOpen(false);
    };
    document.addEventListener('mousedown', handleClickOutside);
    document.addEventListener('keydown', handleEscape);
    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
      document.removeEventListener('keydown', handleEscape);
    };
  }, [open]);

  const handleToggle = async () => {
    const nextOpen = !open;
    setOpen(nextOpen);
    if (nextOpen) {
      setLoading(true);
      await loadNotifications();
      setLoading(false);
    }
  };

  const handleMarkRead = async (item) => {
    if (item.read) return;
    try {
      await notificationApi.markRead(item.id);
      setItems((prev) => prev.map((n) => (n.id === item.id ? { ...n, read: true } : n)));
      setUnreadCount((prev) => Math.max(0, prev - 1));
    } catch {
      // Giữ nguyên trạng thái nếu gọi API lỗi
    }
  };

  const handleMarkAllRead = async () => {
    if (unreadCount === 0) return;
    try {
      await notificationApi.markAllRead();
      setItems((prev) => prev.map((n) => ({ ...n, read: true })));
      setUnreadCount(0);
    } catch {
      // Giữ nguyên trạng thái nếu lỗi
    }
  };

  return (
    <div className="notif-bell-wrap" ref={containerRef}>
      <button
        type="button"
        className={`notif-bell-btn ${open ? 'is-open' : ''}`}
        onClick={handleToggle}
        aria-label={
          unreadCount > 0 ? `Thông báo (${unreadCount} chưa đọc)` : 'Thông báo hệ thống'
        }
        aria-expanded={open}
        aria-haspopup="dialog"
        title="Thông báo"
      >
        <BellIcon size={18} />
        {unreadCount > 0 && (
          <span className="notif-bell-badge" aria-hidden="true">
            {unreadCount > 99 ? '99+' : unreadCount}
          </span>
        )}
      </button>

      {open && (
        <div
          className="notif-popover"
          role="dialog"
          aria-label="Danh sách thông báo"
        >
          <div className="notif-popover-header">
            <div>
              <span className="notif-popover-title">Thông báo</span>
              {unreadCount > 0 && (
                <span className="notif-popover-sub"> ({unreadCount} chưa đọc)</span>
              )}
            </div>
            {unreadCount > 0 && (
              <button
                type="button"
                className="notif-mark-all-btn"
                onClick={handleMarkAllRead}
              >
                Đánh dấu tất cả đã đọc
              </button>
            )}
          </div>

          <div className="notif-list">
            {loading ? (
              <div className="notif-empty" role="status">
                Đang tải thông báo...
              </div>
            ) : items.length === 0 ? (
              <div className="notif-empty">Chưa có thông báo nào.</div>
            ) : (
              items.map((item) => {
                const meta = TYPE_META[item.type] || TYPE_META.SYSTEM;
                return (
                  <button
                    key={item.id}
                    type="button"
                    className={`notif-item ${!item.read ? 'is-unread' : ''}`}
                    onClick={() => handleMarkRead(item)}
                  >
                    <div className="notif-item-top">
                      <span className={`badge badge-${meta.tone}`}>{meta.label}</span>
                      <span className="notif-item-time">
                        {formatDateTimeVN(item.createdAt)}
                      </span>
                    </div>
                    <div className="notif-item-title-row">
                      {!item.read && <span className="notif-dot" aria-hidden="true" />}
                      <span className="notif-item-title">{item.title}</span>
                    </div>
                    <p className="notif-item-msg">{item.message}</p>
                  </button>
                );
              })
            )}
          </div>
        </div>
      )}
    </div>
  );
}
