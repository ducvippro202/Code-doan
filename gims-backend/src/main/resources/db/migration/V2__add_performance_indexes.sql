-- ============================================================================
-- V2: Bổ sung các chỉ mục (Index) tối ưu hiệu năng truy vấn lọc & tổng hợp
-- ============================================================================

CREATE INDEX idx_users_role_active ON users(role, active);
CREATE INDEX idx_students_major_status ON students(major_id, intern_status);
CREATE INDEX idx_batches_status_reg_end ON internship_batches(status, reg_end);

CREATE INDEX idx_positions_batch_status ON internship_positions(batch_id, status);
CREATE INDEX idx_positions_company_batch ON internship_positions(company_id, batch_id);
CREATE INDEX idx_positions_major_status ON internship_positions(major_id, status);

CREATE INDEX idx_applications_batch_status ON applications(batch_id, status);
CREATE INDEX idx_applications_position_status ON applications(position_id, status);

CREATE INDEX idx_tasks_company_batch_deadline ON tasks(company_id, batch_id, deadline);
CREATE INDEX idx_tasks_status_deadline ON tasks(status, deadline);

CREATE INDEX idx_submissions_student_task ON submissions(student_id, task_id);
CREATE INDEX idx_evaluations_batch_student ON evaluations(batch_id, student_id);
CREATE INDEX idx_notifications_user_read_created ON notifications(user_id, is_read, created_at);
CREATE INDEX idx_revoked_tokens_expires ON revoked_tokens(expires_at);
