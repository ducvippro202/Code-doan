-- ============================================================================
-- V3: Bổ sung cột phê duyệt tài khoản Giảng viên tự đăng ký (tương tự companies.approved)
-- ============================================================================

ALTER TABLE lecturers
    ADD COLUMN approved BOOLEAN NOT NULL DEFAULT TRUE;
