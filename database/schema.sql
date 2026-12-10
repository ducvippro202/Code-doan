-- ============================================================================
-- HỆ THỐNG QUẢN LÝ BỘ MÔN THỰC TẬP TỐT NGHIỆP (GIMS) - ĐẠI HỌC THỦY LỢI
-- Tệp: database/schema.sql
-- Hệ quản trị: MySQL 8.x / MariaDB 10.4+ (tương thích XAMPP mặc định)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS gims_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE gims_db;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS revoked_tokens;
DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS evaluations;
DROP TABLE IF EXISTS submissions;
DROP TABLE IF EXISTS tasks;
DROP TABLE IF EXISTS applications;
DROP TABLE IF EXISTS internship_positions;
DROP TABLE IF EXISTS internship_batches;
DROP TABLE IF EXISTS students;
DROP TABLE IF EXISTS lecturers;
DROP TABLE IF EXISTS companies;
DROP TABLE IF EXISTS majors;
DROP TABLE IF EXISTS users;

SET FOREIGN_KEY_CHECKS = 1;

-- 1. Bảng tài khoản người dùng (xác thực JWT & phân quyền 3 vai trò)
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(150) NULL,
    phone VARCHAR(20) NULL,
    role VARCHAR(20) NOT NULL COMMENT 'SINHVIEN | DOANHNGHIEP | GIANGVIEN',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Bảng chuyên ngành đào tạo
CREATE TABLE majors (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL UNIQUE,
    description VARCHAR(255) NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Bảng doanh nghiệp liên kết
CREATE TABLE companies (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    short_name VARCHAR(120) NOT NULL,
    address VARCHAR(255) NULL,
    website VARCHAR(200) NULL,
    contact_email VARCHAR(150) NULL,
    representative VARCHAR(120) NULL,
    approved BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_companies_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Bảng giảng viên / cán bộ phụ trách khoa
CREATE TABLE lecturers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    lecturer_code VARCHAR(30) NOT NULL UNIQUE,
    degree VARCHAR(60) NULL,
    department VARCHAR(150) NULL,
    CONSTRAINT fk_lecturers_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Bảng sinh viên
CREATE TABLE students (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    student_code VARCHAR(30) NOT NULL UNIQUE,
    major_id BIGINT NOT NULL,
    class_name VARCHAR(40) NULL,
    gpa DECIMAL(3,2) NULL,
    intern_status VARCHAR(30) NOT NULL DEFAULT 'NOT_STARTED'
        COMMENT 'NOT_STARTED | IN_PROGRESS | NEEDS_ATTENTION | COMPLETED',
    avatar_letter VARCHAR(5) NULL,
    skills_text VARCHAR(500) NULL COMMENT 'Kỹ năng chuyên môn phục vụ thực tập',
    bio VARCHAR(500) NULL COMMENT 'Định hướng thực tập ngắn',
    CONSTRAINT fk_students_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_students_major FOREIGN KEY (major_id) REFERENCES majors(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Bảng đợt đăng ký thực tập tốt nghiệp
CREATE TABLE internship_batches (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    short_name VARCHAR(80) NOT NULL,
    reg_start DATE NOT NULL,
    reg_end DATE NOT NULL,
    intern_start DATE NOT NULL,
    intern_end DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN | CLOSED | COMPLETED',
    note TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Bảng vị trí tuyển dụng thực tập
CREATE TABLE internship_positions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    company_id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    major_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    field_name VARCHAR(120) NOT NULL,
    location VARCHAR(120) NOT NULL,
    duration VARCHAR(50) NOT NULL,
    period_text VARCHAR(80) NULL,
    mentor_name VARCHAR(120) NULL,
    quota INT NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
        COMMENT 'DRAFT | PENDING | APPROVED | REJECTED | CLOSED',
    rejection_reason VARCHAR(500) NULL,
    skills_text VARCHAR(500) NULL COMMENT 'Phân cách bởi dấu phẩy',
    description TEXT NULL,
    responsibilities_text TEXT NULL COMMENT 'Mỗi dòng 1 nhiệm vụ',
    requirements_text TEXT NULL COMMENT 'Mỗi dòng 1 yêu cầu',
    submitted_date DATE NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_positions_company FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE CASCADE,
    CONSTRAINT fk_positions_batch FOREIGN KEY (batch_id) REFERENCES internship_batches(id) ON DELETE CASCADE,
    CONSTRAINT fk_positions_major FOREIGN KEY (major_id) REFERENCES majors(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Bảng đăng ký thực tập (ràng buộc UNIQUE đảm bảo mỗi SV tối đa 1 vị trí/đợt)
CREATE TABLE applications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    position_id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    lecturer_id BIGINT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        COMMENT 'PENDING | APPROVED | REJECTED',
    registered_date DATE NOT NULL,
    reviewed_at TIMESTAMP NULL,
    note VARCHAR(500) NULL,
    CONSTRAINT uk_application_student_batch UNIQUE (student_id, batch_id),
    CONSTRAINT fk_applications_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    CONSTRAINT fk_applications_position FOREIGN KEY (position_id) REFERENCES internship_positions(id) ON DELETE CASCADE,
    CONSTRAINT fk_applications_batch FOREIGN KEY (batch_id) REFERENCES internship_batches(id) ON DELETE CASCADE,
    CONSTRAINT fk_applications_lecturer FOREIGN KEY (lecturer_id) REFERENCES lecturers(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. Bảng nhiệm vụ / bài tập thực tập do doanh nghiệp giao
CREATE TABLE tasks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    company_id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    position_id BIGINT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT NULL,
    requirements_text TEXT NULL,
    deadline DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' COMMENT 'UPCOMING | OPEN | CLOSED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_tasks_company FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE CASCADE,
    CONSTRAINT fk_tasks_batch FOREIGN KEY (batch_id) REFERENCES internship_batches(id) ON DELETE CASCADE,
    CONSTRAINT fk_tasks_position FOREIGN KEY (position_id) REFERENCES internship_positions(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. Bảng bài nộp báo cáo thực tập của sinh viên
CREATE TABLE submissions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    task_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    student_note TEXT NULL,
    company_feedback TEXT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SUBMITTED' COMMENT 'SUBMITTED | LATE | REVIEWED',
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_submission_task_student UNIQUE (task_id, student_id),
    CONSTRAINT fk_submissions_task FOREIGN KEY (task_id) REFERENCES tasks(id) ON DELETE CASCADE,
    CONSTRAINT fk_submissions_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. Bảng đánh giá và tổng hợp điểm (0.4 * DN + 0.6 * GV)
CREATE TABLE evaluations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    company_id BIGINT NULL,
    lecturer_id BIGINT NULL,
    score_attitude DECIMAL(4,2) NULL,
    score_technical DECIMAL(4,2) NULL,
    score_communication DECIMAL(4,2) NULL,
    score_creativity DECIMAL(4,2) NULL,
    score_deadline DECIMAL(4,2) NULL,
    company_score DECIMAL(4,2) NULL,
    company_comment TEXT NULL,
    lecturer_score DECIMAL(4,2) NULL,
    lecturer_comment TEXT NULL,
    final_score DECIMAL(4,2) NULL,
    rank_label VARCHAR(40) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_evaluation_student_batch UNIQUE (student_id, batch_id),
    CONSTRAINT fk_evaluations_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    CONSTRAINT fk_evaluations_batch FOREIGN KEY (batch_id) REFERENCES internship_batches(id) ON DELETE CASCADE,
    CONSTRAINT fk_evaluations_company FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE SET NULL,
    CONSTRAINT fk_evaluations_lecturer FOREIGN KEY (lecturer_id) REFERENCES lecturers(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 12. Bảng thông báo hệ thống & nhắc hạn deadline tự động
CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    type VARCHAR(30) NOT NULL DEFAULT 'SYSTEM' COMMENT 'DEADLINE | APPROVAL | EVALUATION | SYSTEM',
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 13. Bảng danh sách JWT đã thu hồi (Blacklist khi đăng xuất)
CREATE TABLE revoked_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    token_id VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 14. Bộ chỉ mục (Index) đồng bộ với Flyway V2__add_performance_indexes.sql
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
