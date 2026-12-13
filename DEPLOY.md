# Hướng Dẫn Deploy Miễn Phí 100% — GIMS (Aiven MySQL + Render + Vercel)

Kiến trúc triển khai online miễn phí (không cần thẻ tín dụng, tự động cập nhật mỗi khi push code lên GitHub):

- **Database (MySQL 8)**: [Aiven Console](https://console.aiven.io/) — Gói Free 1GB, MySQL 8 chuẩn, chạy 24/7 không ngủ.
- **Backend (Java 21 + Spring Boot 3.4.5 Docker)**: [Render](https://dashboard.render.com/) — Gói Free Web Service (512MB RAM).
- **Frontend (ReactJS + Vite)**: [Vercel](https://vercel.com/) — Gói Hobby miễn phí vĩnh viễn, HTTPS tự động.

> **Mẹo nhanh**: Đăng nhập cả 3 trang trên bằng nút **Continue with GitHub** (dùng chính tài khoản GitHub chứa repo `Code-doan`).

---

## Bước 1 — Tạo Cơ sở dữ liệu MySQL 8 miễn phí trên Aiven

1. Truy cập `https://console.aiven.io/` và đăng nhập bằng GitHub.
2. Bấm **Create service** -> chọn **MySQL**.
3. Chọn khu vực gần Việt Nam nhất (ví dụ **Singapore** trên Google Cloud / AWS / DigitalOcean) -> chọn gói **Free** (`Free plan`) -> đặt tên service (vd `gims-mysql`) -> bấm **Create free service**.
4. Chờ 1–2 phút đến khi trạng thái chuyển sang **Running**.
5. Trong mục **Connection information** của service vừa tạo, ghi lại 5 thông số:
   - `Host` (ví dụ: `gims-mysql-xxxx.aivencloud.com`)
   - `Port` (ví dụ: `12345`)
   - `Database Name` (mặc định là `defaultdb`)
   - `User` (mặc định là `avnadmin`)
   - `Password` (bấm nút copy)
6. Ghép thành chuỗi `DB_URL` chuẩn JDBC để dán vào Render ở Bước 2 (thay `<HOST>`, `<PORT>`, `<DB_NAME>` bằng thông số của bạn):
   ```text
   jdbc:mysql://<HOST>:<PORT>/<DB_NAME>?sslMode=REQUIRED&useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Ho_Chi_Minh
   ```

---

## Bước 2 — Deploy Backend (Spring Boot Docker) lên Render

1. Truy cập `https://dashboard.render.com/` -> đăng nhập bằng GitHub.
2. Bấm **+ New** -> chọn **Web Service** -> chọn repo **`Code-doan`**.
3. Điền các thông số cấu hình cơ bản:
   - **Name**: `gims-backend` (hoặc tên bạn thích)
   - **Region**: **Singapore** (gần Việt Nam và cùng vùng với Aiven)
   - **Branch**: `main`
   - **Root Directory**: `gims-backend` *(bắt buộc điền đúng)*
   - **Language / Runtime**: **Docker** *(Render tự đọc `gims-backend/Dockerfile`)*
   - **Instance Type**: **Free**
4. Kéo xuống mục **Environment Variables**, bấm **Add Environment Variable** và thêm đầy đủ bảng sau:

| Key | Value (ví dụ / hướng dẫn) |
| :--- | :--- |
| `DB_URL` | Chuỗi JDBC đã ghép ở Bước 1 (`jdbc:mysql://...sslMode=REQUIRED&...`) |
| `DB_USERNAME` | `avnadmin` (User của Aiven) |
| `DB_PASSWORD` | Mật khẩu MySQL của Aiven |
| `DB_POOL_MAX_SIZE` | `5` |
| `GIMS_JWT_SECRET` | Chuỗi bí mật ngẫu nhiên dài **ít nhất 32–64 ký tự** (vd tự tạo bằng chữ + số ngẫu nhiên) |
| `SEED_DEMO_DATA` | `false` |
| `INIT_ADMIN_USERNAME` | `GV102` |
| `INIT_ADMIN_PASSWORD` | Mật khẩu mạnh cho tài khoản Khoa (vd `TluCntt@2026!`) |
| `CORS_ALLOWED_ORIGINS` | Tạm điền `http://localhost:5173` (sẽ cập nhật lại thành link Vercel ở Bước 4) |

5. Trong mục **Advanced** -> **Health Check Path**: điền `/api/health`.
6. Bấm **Deploy Web Service** và đợi khoảng 3–6 phút cho lần build Docker đầu tiên.
7. Khi log hiện:
   - `Successfully applied 2 migrations to schema "defaultdb", now at version v2`
   - `GIMS chạy ở chế độ sạch (SEED_DEMO_DATA=false): chỉ khởi tạo ngành 'Công nghệ thông tin' và tài khoản Khoa 'GV102'.`
   - `Started GimsApplication`
8. Thử mở đường link `https://<ten-service-cua-ban>.onrender.com/api/health` trên trình duyệt -> thấy JSON `"status": "UP"` là Backend đã sống!

---

## Bước 3 — Deploy Frontend (ReactJS + Vite) lên Vercel

1. Truy cập `https://vercel.com/` -> đăng nhập bằng GitHub.
2. Bấm **Add New...** -> **Project** -> chọn repo **`Code-doan`** -> bấm **Import**.
3. Điền cấu hình:
   - **Framework Preset**: `Vite` (Vercel tự nhận)
   - **Root Directory**: bấm **Edit** -> chọn **`gims-frontend`** *(bắt buộc)*
4. Mở mục **Environment Variables** -> thêm **1 biến duy nhất**:
   - **Name**: `VITE_API_BASE_URL`
   - **Value**: `https://<ten-service-cua-ban>.onrender.com/api` *(nhớ có đuôi `/api`, không có dấu `/` cuối)*
5. Bấm **Deploy** -> đợi ~30 giây sẽ nhận được link web thật, ví dụ: `https://gims-tlu.vercel.app`.

---

## Bước 4 — Nối CORS giữa Vercel và Render (Bước cuối!)

1. Copy chính xác link Vercel vừa tạo (ví dụ `https://gims-tlu.vercel.app`, **không** có dấu `/` ở cuối).
2. Quay lại **Render Dashboard** -> vào service `gims-backend` -> mục **Environment**.
3. Sửa biến `CORS_ALLOWED_ORIGINS` thành:
   ```text
   https://gims-tlu.vercel.app,http://localhost:5173
   ```
4. Bấm **Save, rebuild, and deploy** (chờ ~1 phút để Backend khởi động lại với cấu hình CORS mới).

---

## Bước 5 — Kiểm tra sau khi Deploy & Lưu ý gói Miễn phí

1. Mở link Vercel (`https://gims-tlu.vercel.app`) -> đăng nhập vai trò **Giảng viên / Khoa** bằng `GV102` + mật khẩu `INIT_ADMIN_PASSWORD` bạn đã đặt trên Render.
2. Tạo 1 **Đợt đăng ký**, tạo 1 **Doanh nghiệp**, tạo 1 **Sinh viên** rồi thử luồng đăng ký + xuất PDF tiếng Việt (font `DejaVu Sans` đã được cài sẵn trong `Dockerfile`).
3. **2 lưu ý trung thực của gói Render Free**:
   - **Chế độ ngủ (Cold Start)**: Nếu 15 phút không có ai truy cập, Render Free sẽ tạm ngủ; lần mở web kế tiếp sẽ mất **30–50 giây** để thức dậy (Frontend đã đặt `timeout: 60s`). Trước khi trình bày trước hội đồng, bạn chỉ cần mở sẵn link `/api/health` hoặc đăng nhập trước **1 phút** là web chạy mượt tức thì.
   - **Tệp upload (`./uploads`)**: Ổ đĩa của Render Free là ổ đĩa tạm, nên mỗi lần Render ngủ dậy hoặc redeploy, các tệp báo cáo đã upload trước đó sẽ bị xóa khỏi ổ đĩa (toàn bộ dữ liệu bảng điểm, tài khoản, đợt thực tập trong MySQL Aiven vẫn được lưu vĩnh viễn 100%).
