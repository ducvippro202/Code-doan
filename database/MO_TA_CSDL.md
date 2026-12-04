# MÔ TẢ CƠ SỞ DỮ LIỆU — HỆ THỐNG GIMS (`gims_db`)

> Tài liệu mô tả 12 bảng quan hệ chuẩn 3NF dùng cho cài đặt MySQL (`database/schema.sql`) và trình bày trực tiếp vào Chương Phân tích & Thiết kế hệ thống của Báo cáo ĐATN.

---

## Tổng quan quan hệ giữa các bảng

- `users` 1–1 với `students`, `lecturers` và `companies` (tài khoản đăng nhập theo 3 vai trò `SINHVIEN`, `DOANHNGHIEP`, `GIANGVIEN`).
- `majors` 1–N với `students` và `internship_positions`.
- `internship_batches` 1–N với `internship_positions`, `applications`, `tasks`, `evaluations`.
- `companies` 1–N với `internship_positions`, `tasks`, `evaluations`.
- `students` + `internship_positions` liên kết qua `applications` với ràng buộc duy nhất `UNIQUE(student_id, batch_id)` nhằm đảm bảo quy tắc nghiệp vụ: **mỗi sinh viên chỉ được đăng ký tối đa 1 vị trí trong 1 đợt thực tập**.
- `tasks` + `students` liên kết qua `submissions` với ràng buộc `UNIQUE(task_id, student_id)`.
- `evaluations` lưu tách bạch 5 tiêu chí chấm điểm của doanh nghiệp (40%), điểm giảng viên (60%) và điểm tổng kết (`0.4 × Điểm DN + 0.6 × Điểm GV`) với ràng buộc `UNIQUE(student_id, batch_id)`.

---

## Mô tả chi tiết từng bảng

### 1. Bảng `users` (Tài khoản người dùng)
| STT | Thuộc tính | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :-: | :--- | :--- | :--- | :--- |
| 1 | `id` | `BIGINT` | `PK, AUTO_INCREMENT` | Mã định danh tài khoản |
| 2 | `username` | `VARCHAR(64)` | `NOT NULL, UNIQUE` | Tên đăng nhập (MSSV / Mã GV / Mã DN) |
| 3 | `password_hash` | `VARCHAR(255)` | `NOT NULL` | Mật khẩu đã mã hóa BCrypt |
| 4 | `full_name` | `VARCHAR(150)` | `NOT NULL` | Họ tên người dùng hoặc tên đơn vị |
| 5 | `email` | `VARCHAR(150)` | `NULL` | Email liên hệ |
| 6 | `phone` | `VARCHAR(20)` | `NULL` | Số điện thoại liên hệ phục vụ thực tập |
| 7 | `role` | `VARCHAR(20)` | `NOT NULL` | Vai trò: `SINHVIEN`, `DOANHNGHIEP`, `GIANGVIEN` |
| 8 | `active` | `BOOLEAN` | `NOT NULL, DEFAULT TRUE` | Trạng thái hoạt động tài khoản |
| 9 | `created_at` | `TIMESTAMP` | `DEFAULT CURRENT_TIMESTAMP` | Thời điểm tạo tài khoản |

### 2. Bảng `majors` (Chuyên ngành)
| STT | Thuộc tính | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :-: | :--- | :--- | :--- | :--- |
| 1 | `id` | `BIGINT` | `PK, AUTO_INCREMENT` | Mã định danh chuyên ngành |
| 2 | `code` | `VARCHAR(30)` | `NOT NULL, UNIQUE` | Mã viết tắt chuyên ngành |
| 3 | `name` | `VARCHAR(120)` | `NOT NULL, UNIQUE` | Tên chuyên ngành |
| 4 | `description` | `VARCHAR(255)` | `NULL` | Mô tả ngắn chuyên ngành |

### 3. Bảng `companies` (Doanh nghiệp liên kết)
| STT | Thuộc tính | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :-: | :--- | :--- | :--- | :--- |
| 1 | `id` | `BIGINT` | `PK, AUTO_INCREMENT` | Mã định danh doanh nghiệp |
| 2 | `user_id` | `BIGINT` | `FK -> users(id), UNIQUE` | Tài khoản đại diện doanh nghiệp |
| 3 | `name` | `VARCHAR(200)` | `NOT NULL` | Tên đầy đủ doanh nghiệp |
| 4 | `short_name` | `VARCHAR(120)` | `NOT NULL` | Tên viết gọn hiển thị trên bảng |
| 5 | `address` | `VARCHAR(255)` | `NULL` | Địa chỉ trụ sở |
| 6 | `website` | `VARCHAR(200)` | `NULL` | Trang web doanh nghiệp |
| 7 | `contact_email` | `VARCHAR(150)` | `NULL` | Email tuyển dụng / liên hệ |
| 8 | `representative` | `VARCHAR(120)` | `NULL` | Người đại diện / hướng dẫn chính |
| 9 | `approved` | `BOOLEAN` | `NOT NULL, DEFAULT TRUE` | Trạng thái đã được Khoa phê duyệt |

### 4. Bảng `lecturers` (Giảng viên / Cán bộ khoa)
| STT | Thuộc tính | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :-: | :--- | :--- | :--- | :--- |
| 1 | `id` | `BIGINT` | `PK, AUTO_INCREMENT` | Mã định danh giảng viên |
| 2 | `user_id` | `BIGINT` | `FK -> users(id), UNIQUE` | Tài khoản đăng nhập |
| 3 | `lecturer_code` | `VARCHAR(30)` | `NOT NULL, UNIQUE` | Mã giảng viên (VD: `GV102`) |
| 4 | `degree` | `VARCHAR(60)` | `NULL` | Học hàm, học vị (`TS.`, `ThS.`) |
| 5 | `department` | `VARCHAR(150)` | `NULL` | Khoa / Bộ môn công tác |

### 5. Bảng `students` (Sinh viên)
| STT | Thuộc tính | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :-: | :--- | :--- | :--- | :--- |
| 1 | `id` | `BIGINT` | `PK, AUTO_INCREMENT` | Mã định danh sinh viên |
| 2 | `user_id` | `BIGINT` | `FK -> users(id), UNIQUE` | Tài khoản đăng nhập |
| 3 | `student_code` | `VARCHAR(30)` | `NOT NULL, UNIQUE` | Mã số sinh viên (VD: `2051060123`) |
| 4 | `major_id` | `BIGINT` | `FK -> majors(id), NOT NULL` | Chuyên ngành đào tạo |
| 5 | `class_name` | `VARCHAR(40)` | `NULL` | Lớp quản lý |
| 6 | `gpa` | `DECIMAL(3,2)` | `NULL` | Điểm trung bình tích lũy thang 4 |
| 7 | `intern_status` | `VARCHAR(30)` | `NOT NULL` | `NOT_STARTED`, `IN_PROGRESS`, `NEEDS_ATTENTION`, `COMPLETED` |
| 8 | `avatar_letter` | `VARCHAR(5)` | `NULL` | Chữ cái đại diện hiển thị avatar |
| 9 | `skills_text` | `VARCHAR(500)` | `NULL` | Kỹ năng chuyên môn phục vụ thực tập |
| 10 | `bio` | `VARCHAR(500)` | `NULL` | Giới thiệu ngắn / định hướng thực tập |

### 6. Bảng `internship_batches` (Đợt đăng ký thực tập)
| STT | Thuộc tính | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :-: | :--- | :--- | :--- | :--- |
| 1 | `id` | `BIGINT` | `PK, AUTO_INCREMENT` | Mã đợt thực tập |
| 2 | `name` | `VARCHAR(200)` | `NOT NULL` | Tên đầy đủ đợt thực tập |
| 3 | `short_name` | `VARCHAR(80)` | `NOT NULL` | Tên học kỳ rút gọn (`HK II, 2025–2026`) |
| 4 | `reg_start` | `DATE` | `NOT NULL` | Ngày mở đăng ký |
| 5 | `reg_end` | `DATE` | `NOT NULL` | Hạn cuối đăng ký |
| 6 | `intern_start` | `DATE` | `NOT NULL` | Ngày bắt đầu thực tập |
| 7 | `intern_end` | `DATE` | `NOT NULL` | Ngày kết thúc thực tập |
| 8 | `status` | `VARCHAR(20)` | `NOT NULL` | `OPEN`, `CLOSED`, `COMPLETED` |
| 9 | `note` | `TEXT` | `NULL` | Thông báo / quy định chung của đợt |

### 7. Bảng `internship_positions` (Vị trí tuyển dụng thực tập)
| STT | Thuộc tính | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :-: | :--- | :--- | :--- | :--- |
| 1 | `id` | `BIGINT` | `PK, AUTO_INCREMENT` | Mã vị trí tuyển dụng |
| 2 | `company_id` | `BIGINT` | `FK -> companies(id)` | Doanh nghiệp đăng tuyển |
| 3 | `batch_id` | `BIGINT` | `FK -> internship_batches(id)` | Đợt thực tập áp dụng |
| 4 | `major_id` | `BIGINT` | `FK -> majors(id)` | Chuyên ngành phù hợp |
| 5 | `title` | `VARCHAR(200)` | `NOT NULL` | Tên vị trí thực tập |
| 6 | `field_name` | `VARCHAR(120)` | `NOT NULL` | Nhóm lĩnh vực lọc tìm kiếm |
| 7 | `location` | `VARCHAR(120)` | `NOT NULL` | Địa điểm làm việc |
| 8 | `duration` | `VARCHAR(50)` | `NOT NULL` | Thời lượng (`3 tháng`, `4 tháng`) |
| 9 | `mentor_name` | `VARCHAR(120)` | `NULL` | Người hướng dẫn tại doanh nghiệp |
| 10 | `quota` | `INT` | `NOT NULL` | Chỉ tiêu tiếp nhận tối đa |
| 11 | `status` | `VARCHAR(20)` | `NOT NULL` | `DRAFT`, `PENDING`, `APPROVED`, `REJECTED`, `CLOSED` |
| 12 | `rejection_reason` | `VARCHAR(500)` | `NULL` | Lý do Khoa từ chối (nếu có) |
| 13 | `skills_text` | `VARCHAR(500)` | `NULL` | Danh sách kỹ năng yêu cầu |
| 14 | `description` | `TEXT` | `NULL` | Mô tả công việc |
| 15 | `responsibilities_text` | `TEXT` | `NULL` | Danh sách nhiệm vụ chính |
| 16 | `requirements_text` | `TEXT` | `NULL` | Yêu cầu đối với sinh viên |
| 17 | `submitted_date` | `DATE` | `NULL` | Ngày doanh nghiệp gửi duyệt |

### 8. Bảng `applications` (Đăng ký thực tập của sinh viên)
| STT | Thuộc tính | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :-: | :--- | :--- | :--- | :--- |
| 1 | `id` | `BIGINT` | `PK, AUTO_INCREMENT` | Mã hồ sơ đăng ký |
| 2 | `student_id` | `BIGINT` | `FK -> students(id), UNIQUE(student_id, batch_id)` | Sinh viên đăng ký |
| 3 | `position_id` | `BIGINT` | `FK -> internship_positions(id)` | Vị trí được chọn |
| 4 | `batch_id` | `BIGINT` | `FK -> internship_batches(id)` | Đợt thực tập |
| 5 | `lecturer_id` | `BIGINT` | `FK -> lecturers(id)` | Giảng viên hướng dẫn phụ trách |
| 6 | `status` | `VARCHAR(20)` | `NOT NULL` | `PENDING`, `APPROVED`, `REJECTED` |
| 7 | `registered_date` | `DATE` | `NOT NULL` | Ngày sinh viên đăng ký |
| 8 | `reviewed_at` | `TIMESTAMP` | `NULL` | Thời điểm doanh nghiệp duyệt/từ chối |

### 9. Bảng `tasks` (Nhiệm vụ / báo cáo thực tập)
| STT | Thuộc tính | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :-: | :--- | :--- | :--- | :--- |
| 1 | `id` | `BIGINT` | `PK, AUTO_INCREMENT` | Mã nhiệm vụ |
| 2 | `company_id` | `BIGINT` | `FK -> companies(id)` | Doanh nghiệp giao nhiệm vụ |
| 3 | `batch_id` | `BIGINT` | `FK -> internship_batches(id)` | Đợt thực tập |
| 4 | `position_id` | `BIGINT` | `FK -> internship_positions(id), NULL` | Vị trí áp dụng (null = toàn bộ SV tại DN) |
| 5 | `title` | `VARCHAR(255)` | `NOT NULL` | Tiêu đề nhiệm vụ / báo cáo |
| 6 | `description` | `TEXT` | `NULL` | Mô tả ngắn |
| 7 | `requirements_text` | `TEXT` | `NULL` | Yêu cầu chi tiết |
| 8 | `deadline` | `DATE` | `NOT NULL` | Hạn nộp bài |
| 9 | `status` | `VARCHAR(20)` | `NOT NULL` | `UPCOMING`, `OPEN`, `CLOSED` |

### 10. Bảng `submissions` (Bài nộp báo cáo của sinh viên)
| STT | Thuộc tính | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :-: | :--- | :--- | :--- | :--- |
| 1 | `id` | `BIGINT` | `PK, AUTO_INCREMENT` | Mã bài nộp |
| 2 | `task_id` | `BIGINT` | `FK -> tasks(id), UNIQUE(task_id, student_id)` | Nhiệm vụ tương ứng |
| 3 | `student_id` | `BIGINT` | `FK -> students(id)` | Sinh viên nộp bài |
| 4 | `file_name` | `VARCHAR(255)` | `NOT NULL` | Tên tệp báo cáo gốc |
| 5 | `file_path` | `VARCHAR(500)` | `NOT NULL` | Đường dẫn lưu trữ tệp trên server |
| 6 | `student_note` | `TEXT` | `NULL` | Ghi chú của sinh viên khi nộp |
| 7 | `company_feedback` | `TEXT` | `NULL` | Nhận xét góp ý của doanh nghiệp |
| 8 | `status` | `VARCHAR(20)` | `NOT NULL` | `SUBMITTED`, `LATE`, `REVIEWED` |
| 9 | `submitted_at` | `TIMESTAMP` | `DEFAULT CURRENT_TIMESTAMP` | Thời điểm nộp bài |

### 11. Bảng `evaluations` (Đánh giá & tổng hợp điểm)
| STT | Thuộc tính | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :-: | :--- | :--- | :--- | :--- |
| 1 | `id` | `BIGINT` | `PK, AUTO_INCREMENT` | Mã bản ghi đánh giá |
| 2 | `student_id` | `BIGINT` | `FK -> students(id), UNIQUE(student_id, batch_id)` | Sinh viên được chấm |
| 3 | `batch_id` | `BIGINT` | `FK -> internship_batches(id)` | Đợt thực tập |
| 4 | `company_id` | `BIGINT` | `FK -> companies(id)` | Doanh nghiệp đánh giá |
| 5 | `lecturer_id` | `BIGINT` | `FK -> lecturers(id)` | Giảng viên chấm điểm |
| 6 | `score_attitude`..`score_deadline` | `DECIMAL(4,2)` | `NULL` | 5 tiêu chí đánh giá của DN (thang 10) |
| 7 | `company_score` | `DECIMAL(4,2)` | `NULL` | Điểm trung bình DN (trọng số 40%) |
| 8 | `company_comment` | `TEXT` | `NULL` | Nhận xét tổng quát của doanh nghiệp |
| 9 | `lecturer_score` | `DECIMAL(4,2)` | `NULL` | Điểm giảng viên hướng dẫn (trọng số 60%) |
| 10 | `final_score` | `DECIMAL(4,2)` | `NULL` | Điểm tổng kết `0.4*DN + 0.6*GV` |
| 11 | `rank_label` | `VARCHAR(40)` | `NULL` | Xếp loại (`Xuất sắc`, `Giỏi`, `Khá`, `Trung bình`, `Không đạt`) |

### 12. Bảng `notifications` (Thông báo & nhắc hạn)
| STT | Thuộc tính | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :-: | :--- | :--- | :--- | :--- |
| 1 | `id` | `BIGINT` | `PK, AUTO_INCREMENT` | Mã thông báo |
| 2 | `user_id` | `BIGINT` | `FK -> users(id)` | Người nhận thông báo |
| 3 | `title` | `VARCHAR(200)` | `NOT NULL` | Tiêu đề thông báo |
| 4 | `message` | `TEXT` | `NOT NULL` | Nội dung chi tiết |
| 5 | `type` | `VARCHAR(30)` | `NOT NULL` | `DEADLINE`, `APPROVAL`, `EVALUATION`, `SYSTEM` |
| 6 | `is_read` | `BOOLEAN` | `DEFAULT FALSE` | Trạng thái đã đọc |
| 7 | `created_at` | `TIMESTAMP` | `DEFAULT CURRENT_TIMESTAMP` | Thời điểm tạo thông báo |
