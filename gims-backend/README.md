# GIMS Backend — Java Spring Boot 3 REST API

Hệ thống Quản lý bộ môn Thực tập tốt nghiệp (**GIMS**) — Trường Đại học Thủy Lợi.

## Công nghệ sử dụng
- **Java 21 target** (chạy tốt trên JDK 21 / JDK 25 LTS)
- **Spring Boot 3.4.5** (Spring Web, Spring Data JPA, Spring Security, Validation)
- **JWT (JJWT 0.12.6)** xác thực & phân quyền 3 vai trò đồng bộ FE–BE (`SINHVIEN`, `DOANHNGHIEP`, `GIANGVIEN`)
- **MySQL 8 / MariaDB (XAMPP)** + **H2** phục vụ chạy test tự động (`mvn test`)

## Tài khoản đăng nhập từ CSDL
| Vai trò | Tên đăng nhập | Mật khẩu | Họ tên / Đơn vị |
| :--- | :--- | :--- | :--- |
| Sinh viên (`SINHVIEN`) | `nguyenvanan`, `tranthihuong`, `leminhquan`, `phamngoclan`, `hoangvanbinh`, `vuthicuc`, `dangminhtuan`, `ngothidieu` | `sinhvien123` | 8 sinh viên mẫu (tên không dấu viết liền) |
| Doanh nghiệp (`DOANHNGHIEP`) | `vienkhthuyloi`, `evnhanoi`, `tongcucthuyloi`, `quantracmt`, `xdthuyloi4` | `123456` | Các doanh nghiệp liên kết |
| Giảng viên / Khoa (`GIANGVIEN`) | `GV102` | `123456` | TS. Trần Thị Bình |

*(Backend tự động nạp dữ liệu khởi tạo vào CSDL trống thông qua `DataInitializer`, hoặc bạn có thể import thủ công `database/schema.sql` và `database/seed.sql` qua phpMyAdmin).*

## Hướng dẫn cấu hình biến môi trường & chạy trên máy
1. Sao chép tệp mẫu `.env.example` ở thư mục gốc thành `.env` và điền thông tin cục bộ (tệp `.env` đã nằm trong `.gitignore`, không commit lên Git):
   ```properties
   DB_USERNAME=root
   DB_PASSWORD=123456
   GIMS_JWT_SECRET=<chuỗi bí mật ngẫu nhiên tối thiểu 32 ký tự>
   ```
2. Đảm bảo dịch vụ **MySQL** (`localhost:3306`) đang chạy.
3. Chạy Backend từ thư mục `gims-backend` (khuyến nghị đóng gói JAR nếu đường dẫn có dấu tiếng Việt trên Windows):
   ```powershell
   mvn package -DskipTests
   java -jar target\gims-backend-1.0.0.jar
   ```
4. Chạy Frontend ReactJS:
   ```powershell
   npm --prefix gims-frontend run dev
   ```
5. Truy cập `http://localhost:5173` (Vite tự proxy `/api` sang `http://localhost:8080`).

## Chạy kiểm thử tự động (không cần bật MySQL)
```powershell
mvn -f gims-backend/pom.xml test
```

## Các nhóm REST API đã hoàn thành (Full-Stack 16/16 màn hình)
- **Xác thực & Hồ sơ tài khoản:** `POST /api/auth/login`, `GET /api/auth/me`, `POST /api/auth/change-password`, `GET /api/profile/me`, `PUT /api/profile/me`, `GET /api/health`
- **Quản lý tài khoản (Khoa/GV):** `GET /api/accounts`, `POST /api/accounts/students`, `POST /api/accounts/companies`, `PATCH /api/accounts/{userId}/toggle-active`, `POST /api/accounts/{userId}/reset-password`
- **Danh mục & Đợt đăng ký:** `GET /api/majors`, `GET /api/companies`, `GET/POST/PUT /api/batches`, `GET /api/batches/active`, `PATCH /api/batches/{id}/toggle-status`
- **Vị trí tuyển dụng:**
  - SV/Chung: `GET /api/positions/approved`, `GET /api/positions/{id}`
  - Doanh nghiệp: `GET /api/positions/company/my`, `POST /api/positions`, `PUT /api/positions/{id}`, `PATCH /api/positions/{id}/submit`, `PATCH /api/positions/{id}/recall`
  - Khoa/GV: `GET /api/positions/faculty`, `PUT /api/positions/{id}/approve`, `PUT /api/positions/{id}/reject`
- **Đăng ký thực tập & Sinh viên:**
  - Sinh viên: `GET /api/applications/my`, `POST /api/applications`, `DELETE /api/applications/my`
  - Doanh nghiệp: `GET /api/applications/company`, `PUT /api/applications/{id}/approve`, `PUT /api/applications/{id}/reject`, `POST /api/applications/company/approve-all-pending`, `GET /api/companies/me/interns`
  - Khoa/GV: `GET /api/students`
- **Nhiệm vụ & Bài nộp báo cáo:**
  - Sinh viên: `GET /api/tasks/my`, `POST /api/submissions/task/{taskId}` (multipart upload)
  - Doanh nghiệp: `GET /api/tasks/company`, `POST /api/tasks`, `PUT /api/tasks/{id}`, `PUT /api/submissions/{id}/feedback`
  - Chung (theo quyền): `GET /api/submissions/{id}/download`
- **Đánh giá & Chấm điểm (40% DN + 60% GV):**
  - Sinh viên: `GET /api/evaluations/my`
  - Doanh nghiệp: `GET /api/evaluations/company`, `PUT /api/evaluations/company/{studentId}`
  - Khoa/GV: `GET /api/evaluations/faculty`, `PUT /api/evaluations/faculty/{studentId}`
