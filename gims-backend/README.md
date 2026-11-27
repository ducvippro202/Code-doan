# GIMS Backend — Java Spring Boot 3 REST API

Hệ thống Quản lý bộ môn Thực tập tốt nghiệp (**GIMS**) — Trường Đại học Thủy Lợi.

## Công nghệ sử dụng
- **Java 21 target** (chạy tốt trên JDK 21 / JDK 25 LTS)
- **Spring Boot 3.4.5** (Spring Web, Spring Data JPA, Spring Security, Validation)
- **JWT (JJWT 0.12.6)** xác thực & phân quyền 3 vai trò (`STUDENT`, `COMPANY`, `FACULTY`)
- **MySQL 8 / MariaDB (XAMPP)** + **H2** phục vụ chạy test tự động (`mvn test`)

## Tài khoản demo mặc định (Mật khẩu: `123456`)
| Vai trò | Tên đăng nhập | Họ tên / Đơn vị |
| :--- | :--- | :--- |
| Sinh viên (`STUDENT`) | `2051060123` | Nguyễn Văn An |
| Doanh nghiệp (`COMPANY`) | `vienkhthuyloi` | Viện Khoa học Thủy lợi Việt Nam |
| Giảng viên / Khoa (`FACULTY`) | `GV102` | TS. Trần Thị Bình |

*(Backend tự động nạp đủ dữ liệu mẫu 8 sinh viên, 8 vị trí, 5 nhiệm vụ, bảng điểm mẫu vào CSDL trống thông qua `DataInitializer`, hoặc bạn có thể import thủ công `database/schema.sql` và `database/seed.sql` qua phpMyAdmin).*

## Hướng dẫn chạy trên máy (XAMPP mặc định)
1. Mở **XAMPP Control Panel** → nhấn **Start** dịch vụ **MySQL** (mặc định `localhost:3306`, user `root`, mật khẩu trống).
2. Chạy Backend từ thư mục gốc `e:\Đồ án tốt nghiệp`:
   ```powershell
   mvn -f gims-backend/pom.xml spring-boot:run
   ```
3. Kiểm tra nhanh: truy cập `http://localhost:8080/api/health`.

## Chạy kiểm thử tự động (không cần bật MySQL)
```powershell
mvn -f gims-backend/pom.xml test
```

## Các nhóm REST API đã hoàn thành (Đợt 1)
- **Xác thực:** `POST /api/auth/login`, `GET /api/auth/me`, `POST /api/auth/change-password`
- **Danh mục & Đợt đăng ký:** `GET /api/majors`, `GET /api/companies`, `GET/POST/PUT /api/batches`, `PATCH /api/batches/{id}/toggle-status`
- **Vị trí tuyển dụng:**
  - SV/Chung: `GET /api/positions/approved`, `GET /api/positions/{id}`
  - Doanh nghiệp: `GET /api/positions/company/my`, `POST /api/positions`, `PUT /api/positions/{id}`, `PATCH /api/positions/{id}/submit`, `PATCH /api/positions/{id}/recall`
  - Khoa/GV: `GET /api/positions/faculty`, `PUT /api/positions/{id}/approve`, `PUT /api/positions/{id}/reject`
- **Đăng ký thực tập & Sinh viên:**
  - Sinh viên: `GET /api/applications/my`, `POST /api/applications`, `DELETE /api/applications/my`
  - Doanh nghiệp: `GET /api/applications/company`, `PUT /api/applications/{id}/approve`, `PUT /api/applications/{id}/reject`, `POST /api/applications/company/approve-all-pending`, `GET /api/companies/me/interns`
  - Khoa/GV: `GET /api/students`
