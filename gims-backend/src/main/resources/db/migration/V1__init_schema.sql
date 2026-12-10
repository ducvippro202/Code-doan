-- ============================================================================
-- V1: Khởi tạo lược đồ CSDL chuẩn GIMS (tương thích MySQL 8 & H2 MODE=MySQL)
-- ============================================================================

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(64) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(150) NULL,
    phone VARCHAR(20) NULL,
    role VARCHAR(20) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_username UNIQUE (username)
);

CREATE TABLE IF NOT EXISTS majors (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(30) NOT NULL,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(255) NULL,
    CONSTRAINT uk_majors_code UNIQUE (code),
    CONSTRAINT uk_majors_name UNIQUE (name)
);

CREATE TABLE IF NOT EXISTS companies (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL,
    name VARCHAR(200) NOT NULL,
    short_name VARCHAR(120) NOT NULL,
    address VARCHAR(255) NULL,
    website VARCHAR(200) NULL,
    contact_email VARCHAR(150) NULL,
    representative VARCHAR(120) NULL,
    approved BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_companies_user_id UNIQUE (user_id),
    CONSTRAINT fk_companies_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS lecturers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    lecturer_code VARCHAR(30) NOT NULL,
    degree VARCHAR(60) NULL,
    department VARCHAR(150) NULL,
    CONSTRAINT uk_lecturers_user_id UNIQUE (user_id),
    CONSTRAINT uk_lecturers_code UNIQUE (lecturer_code),
    CONSTRAINT fk_lecturers_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS students (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    student_code VARCHAR(30) NOT NULL,
    major_id BIGINT NOT NULL,
    class_name VARCHAR(40) NULL,
    gpa DECIMAL(3,2) NULL,
    intern_status VARCHAR(30) NOT NULL DEFAULT 'NOT_STARTED',
    avatar_letter VARCHAR(5) NULL,
    skills_text VARCHAR(500) NULL,
    bio VARCHAR(500) NULL,
    CONSTRAINT uk_students_user_id UNIQUE (user_id),
    CONSTRAINT uk_students_code UNIQUE (student_code),
    CONSTRAINT fk_students_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_students_major FOREIGN KEY (major_id) REFERENCES majors(id)
);

CREATE TABLE IF NOT EXISTS internship_batches (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    short_name VARCHAR(80) NOT NULL,
    reg_start DATE NOT NULL,
    reg_end DATE NOT NULL,
    intern_start DATE NOT NULL,
    intern_end DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    note TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS internship_positions (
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
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    rejection_reason VARCHAR(500) NULL,
    skills_text VARCHAR(500) NULL,
    description TEXT NULL,
    responsibilities_text TEXT NULL,
    requirements_text TEXT NULL,
    submitted_date DATE NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_positions_company FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE CASCADE,
    CONSTRAINT fk_positions_batch FOREIGN KEY (batch_id) REFERENCES internship_batches(id) ON DELETE CASCADE,
    CONSTRAINT fk_positions_major FOREIGN KEY (major_id) REFERENCES majors(id)
);

CREATE TABLE IF NOT EXISTS applications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    position_id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    lecturer_id BIGINT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    registered_date DATE NOT NULL,
    reviewed_at TIMESTAMP NULL,
    note VARCHAR(500) NULL,
    CONSTRAINT uk_application_student_batch UNIQUE (student_id, batch_id),
    CONSTRAINT fk_applications_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    CONSTRAINT fk_applications_position FOREIGN KEY (position_id) REFERENCES internship_positions(id) ON DELETE CASCADE,
    CONSTRAINT fk_applications_batch FOREIGN KEY (batch_id) REFERENCES internship_batches(id) ON DELETE CASCADE,
    CONSTRAINT fk_applications_lecturer FOREIGN KEY (lecturer_id) REFERENCES lecturers(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS tasks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    company_id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    position_id BIGINT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT NULL,
    requirements_text TEXT NULL,
    deadline DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_tasks_company FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE CASCADE,
    CONSTRAINT fk_tasks_batch FOREIGN KEY (batch_id) REFERENCES internship_batches(id) ON DELETE CASCADE,
    CONSTRAINT fk_tasks_position FOREIGN KEY (position_id) REFERENCES internship_positions(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS submissions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    task_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    student_note TEXT NULL,
    company_feedback TEXT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SUBMITTED',
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_submission_task_student UNIQUE (task_id, student_id),
    CONSTRAINT fk_submissions_task FOREIGN KEY (task_id) REFERENCES tasks(id) ON DELETE CASCADE,
    CONSTRAINT fk_submissions_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS evaluations (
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
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_evaluation_student_batch UNIQUE (student_id, batch_id),
    CONSTRAINT fk_evaluations_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    CONSTRAINT fk_evaluations_batch FOREIGN KEY (batch_id) REFERENCES internship_batches(id) ON DELETE CASCADE,
    CONSTRAINT fk_evaluations_company FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE SET NULL,
    CONSTRAINT fk_evaluations_lecturer FOREIGN KEY (lecturer_id) REFERENCES lecturers(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    type VARCHAR(30) NOT NULL DEFAULT 'SYSTEM',
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS revoked_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    token_id VARCHAR(64) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_revoked_tokens_token_id UNIQUE (token_id)
);
