# KẾ HOẠCH THỰC HIỆN ĐỒ ÁN TỐT NGHIỆP — HỆ THỐNG GIMS

> **Đề tài:** Hệ thống quản lý bộ môn Thực tập tốt nghiệp **GIMS** (*Graduation Internship Management System*)
> **Sinh viên thực hiện:** Hoàng Minh Đức — Lớp `64KTPM2` — MSV `2251172285`
> **Giảng viên hướng dẫn:** TS. Lê Nguyễn Tuấn Thành — Khoa CNTT, Trường Đại học Thủy lợi
> **Ngày lập kế hoạch:** `23/11/2026`
> **Hạn hoàn thành thực hiện (Công văn 1012/KH-ĐHTL):** `03/01/2027` *(còn **41 ngày / ~6 tuần**)*
> **Lịch chấm & bảo vệ dự kiến:** `04/01/2027 – 17/01/2027`

---

## 1. Quy ước làm việc với AI (Prompt → Checkpoint)

File này là **bảng điều khiển tiến độ trung tâm** của toàn bộ đồ án. Cách sử dụng:

1. **Làm tuần tự từng bước (`CP-01` → `CP-15`):** Ở mỗi lượt, chỉ cần gõ lệnh ngắn gọn (ví dụ: *"Thực hiện CP-01"* hoặc copy phần **Prompt gợi ý** của bước tương ứng).
2. **Nghiệm thu Checkpoint sau mỗi Prompt:** Kết thúc mỗi bước, AI bắt buộc phải:
   - Chạy kiểm tra thực tế theo mục **Tiêu chí nghiệm thu (Checkpoint)** của bước đó.
   - Đánh dấu `[x]` các đầu việc đã xong ngay trong file này.
   - Cập nhật **Bảng Tiến độ Tổng (Mục 3)** (Trạng thái, Ngày xong, % tích lũy) và ghi tóm tắt kết quả vào dòng **Nhật ký Checkpoint** cuối mỗi bước.
3. **Xem tiến độ nhanh bất cứ lúc nào:** Gõ *"Kiểm tra checkpoint hiện tại trong KE_HOACH_THUC_HIEN_DATN.md"*.

---

## 2. Hiện trạng đầu vào (Baseline ngày 23/11/2026)

### 2.1. Những gì đã có
- **Đề cương chính thức:** `Đề cương/Đề cương DATN của tôi.docx` — đã chốt công nghệ: **ReactJS + Java Spring Boot (REST API, Spring Security + JWT, JPA/Hibernate, Spring Scheduler, xuất Excel/PDF) + MySQL**.
- **Giao diện mẫu (`Code/` & `Code giao diện/`):** Đã xuất **15/16 màn hình** dạng HTML/CSS tĩnh từ Figma:
  - Chung: `index.html` (đăng nhập mock 3 vai trò), `compact.css`, `logout.js`, `logo.png`.
  - Sinh viên (4/4 — đã nối menu & có JS mock): `StudentHome.html`, `StudentProfile.html`, `InternshipProgress.html`, `InternshipResult.html`.
  - Doanh nghiệp (5/5 — tĩnh, chưa nối menu): `BusinessHome.html`, `InternshipApproval.html`, `StudentList.html`, `Task.html`, `StudentEval.html`.
  - Giảng viên / Khoa (5/6 — tĩnh, chưa nối menu): `JobApproval.html`, `StudentList-Teacher.html`, `Theodoitiendo.html`, `StudentRate.html`, `ReportStatistical.html`.
- **Biểu đồ bước đầu (`Bảng biểu/`):** Có 5 file `.drawio` (`Biểu đồ phân rã chức năng`, `Usecase tổng quát`, `Usecase cho tác nhân sinh viên`, và 2 file trống/nháp).
- **Tài liệu mẫu chuẩn (`Đồ án mẫu/`):**
  - `60TH1_1851061354_NguyenThiHuong.pdf`: **Cùng GVHD TS. Lê Nguyễn Tuấn Thành** (chuẩn bố cục 5 chương, Chương 3 PTTKHT chiếm 45%).
  - `64KTPM2_2251172240_TaTuanAnh_DATN.docx`: Mẫu trình bày ĐATN năm 2026 của lớp `64KTPM2` dùng Spring Boot.
- **Công cụ trên máy (kiểm tra sơ bộ):** Đã có sẵn `Java (JDK)`, `Apache Maven 3.9.12`, `Node.js / npm`, `Git`. Chưa thấy `mysql` CLI trong `PATH` (và chưa có `docker`) → sẽ kiểm tra XAMPP / MySQL Server ở bước `CP-01`.

### 2.2. Các thiếu sót & lỗi tồn đọng cần xử lý
- [ ] **0% Backend & CSDL:** Chưa có `schema.sql`, chưa khởi tạo Spring Boot hay API nào.
- [ ] **0% Frontend ReactJS thật:** `Code/` hiện mới là HTML export Figma, chưa kết nối dữ liệu thật.
- [x] **Hoàn thiện màn hình thứ 16 (`Đợt đăng ký`):** Đã bổ sung mẫu `Code/RegistrationBatch.html` và hoàn thiện đầy đủ trang `gims-frontend/src/pages/giangvien/DotDangKyPage.jsx` (thẻ đóng/mở đợt + bảng *Tình hình đăng ký và duyệt theo vị trí* + đồng bộ khóa/mở duyệt phía Doanh nghiệp).
- [ ] **Dư file nháp trong `Code/`:** `test.html` (trùng `InternshipApproval.html`), `test1.html` (trùng form đăng vị trí mới).
- [ ] **Lỗi trong `Bảng biểu/`:** `Usecase tổng quát.drawio` nối nhầm `Phê duyệt vị trí thực tập --> Doanh nghiệp` (đúng là `Văn phòng khoa / Giảng viên`), một số mũi tên ngược chiều, thiếu UC duyệt đăng ký/đợt đăng ký/thống kê; 2 file `.drawio` trống; chưa có Activity, Sequence, Class, ERD.
- [ ] **Lỗi thông tin hành chính trong `Theo dõi/Phieu theo doi HD_HPTN_P3.docx`:** Ghi nhầm tên GVHD (`PGS. TS Lê Nguyễn Tuấn` thiếu chữ `Thành`), ghi `HKII-2026-2027`, năm `2025`, và dùng nhầm mẫu *"Đối với sinh viên không đủ điều kiện đề xuất hội đồng"*.
- [ ] **0% Báo cáo Word & Slide bảo vệ.**

---

## 3. Bảng Tiến độ Tổng (Master Checkpoint Dashboard)

> **Tiến độ hiện tại:** `34% / 100%` *(Hoàn thành 4/16 mốc: `CP-00`, `CP-02`, `CP-04`, `CP-05` — đồng thời đã dựng xong giao diện React 16 trang tại `gims-frontend/` chờ nối API thật)*
> **Bước tiếp theo cần làm:** **Backend Đợt 2 (`CP-06` + `CP-07`)**

| Mã CP | Giai đoạn | Nội dung Prompt / Mục tiêu chính | Hạn dự kiến | Trọng số | Trạng thái | Ngày xong |
| :---: | :--- | :--- | :---: | :---: | :---: | :---: |
| **CP-00** | Baseline | Đề cương ĐATN, tài liệu mẫu & 15 UI mockup Figma | 22/11/2026 | 15% | ✅ Hoàn thành | 22/11/2026 |
| **CP-01** | GĐ 1: Thiết kế | Kiểm tra môi trường (MySQL/Git), chốt nghiệp vụ & cấu trúc dự án | 24/11/2026 | 3% | 🔄 Đang làm | — |
| **CP-02** | GĐ 1: Thiết kế | Thiết kế CSDL MySQL (`schema.sql`, `seed.sql` & mô tả bảng) | 26/11/2026 | 6% | ✅ Hoàn thành | 26/11/2026 |
| **CP-03** | GĐ 1: Thiết kế | Sửa & hoàn thiện UML cốt lõi (`Bảng biểu/`: Phân rã, UC, ERD, Class) | 29/11/2026 | 6% | ⬜ Chưa làm | — |
| **CP-04** | GĐ 2: Backend | Khởi tạo Spring Boot 3 + MySQL + JWT Auth + CRUD danh mục & Đợt ĐK | 03/12/2026 | 7% | ✅ Hoàn thành | 26/11/2026 |
| **CP-05** | GĐ 2: Backend | API Tuyển dụng & Đăng ký (Đăng/Duyệt vị trí, Tìm kiếm, Ứng tuyển, Duyệt SV) | 06/12/2026 | 6% | ✅ Hoàn thành | 26/11/2026 |
| **CP-06** | GĐ 2: Backend | API Quá trình thực tập (Giao task, Upload/Tải báo cáo, Nhận xét, Scheduler nhắc hạn) | 10/12/2026 | 6% | ⬜ Chưa làm | — |
| **CP-07** | GĐ 2: Backend | API Đánh giá (DN 40% + GV 60% = Tổng kết), Thống kê & Xuất Excel/PDF | 13/12/2026 | 6% | ⬜ Chưa làm | — |
| **CP-08** | GĐ 3: Frontend | Khởi tạo ReactJS (Vite) + Layout chuẩn TLU + Trang Đăng nhập JWT & Auth Guard | 15/12/2026 | 4% | 🔄 Đã có UI, chờ nối API | — |
| **CP-09** | GĐ 3: Frontend | Frontend 4 màn hình **Sinh viên** kết nối API thật | 17/12/2026 | 5% | 🔄 Đã có UI, chờ nối API | — |
| **CP-10** | GĐ 3: Frontend | Frontend 5 màn hình **Doanh nghiệp** kết nối API thật | 19/12/2026 | 5% | 🔄 Đã có UI, chờ nối API | — |
| **CP-11** | GĐ 3: Frontend | Frontend 6 màn hình **Giảng viên / Khoa** (gồm trang `Đợt đăng ký` mới) | 21/12/2026 | 6% | 🔄 Đã đủ UI 6/6, chờ nối API | — |
| **CP-12** | GĐ 4: Kiểm thử | Kiểm thử tích hợp toàn luồng (E2E), sửa lỗi, chụp ảnh giao diện báo cáo | 24/12/2026 | 5% | ⬜ Chưa làm | — |
| **CP-13** | GĐ 4: UML chi tiết | Hoàn thiện Đặc tả Use Case, Biểu đồ Hoạt động (Activity) & Tuần tự (Sequence) | 27/12/2026 | 5% | ⬜ Chưa làm | — |
| **CP-14** | GĐ 5: Báo cáo | Viết hoàn chỉnh Báo cáo ĐATN (Word, 5 chương chuẩn TS. Thành) + sửa Phiếu TD | 01/01/2027 | 10% | ⬜ Chưa làm | — |
| **CP-15** | GĐ 5: Bảo vệ | Làm Slide thuyết trình + Kịch bản Demo 10 phút + Bộ Q&A phản biện & Đóng gói | 03/01/2027 | 5% | ⬜ Chưa làm | — |

**Ký hiệu trạng thái:** `⬜ Chưa làm` | `🔄 Đang làm` | `✅ Hoàn thành` | `⚠️ Cần sửa`

---

## 4. Cấu trúc thư mục đích của đồ án

Giữ nguyên toàn bộ tài liệu gốc và tổ chức thêm các thư mục mới sạch sẽ ngay trong `e:\Đồ án tốt nghiệp\`:

```text
e:\Đồ án tốt nghiệp\
├── KE_HOACH_THUC_HIEN_DATN.md   # File kế hoạch & theo dõi checkpoint này
├── database\                    # Script schema.sql, seed.sql, tài liệu đặc tả CSDL
├── gims-backend\                # Mã nguồn Backend Java Spring Boot 3 (Maven)
├── gims-frontend\               # Mã nguồn Frontend ReactJS (Vite)
├── Bao cao\                     # File Word Báo cáo ĐATN, ảnh chụp màn hình, Slide bảo vệ
├── Bảng biểu\                   # Toàn bộ biểu đồ .drawio & ảnh .png xuất ra để chèn báo cáo
├── Code\                        # Prototype HTML gốc (giữ làm tham chiếu thiết kế UI)
├── Code giao diện\              # Bản export Figma gốc
├── Đề cương\                    # Đề cương đã duyệt
├── Theo dõi\                    # Phiếu theo dõi hướng dẫn (cần cập nhật định kỳ)
├── Công văn\                    # Kế hoạch HPTN 1012/KH-ĐHTL
└── Đồ án mẫu\                   # Tài liệu tham khảo chuẩn form
```

---

## 5. Chi tiết các Prompt & Checkpoint từng giai đoạn

---

### GIAI ĐOẠN 1: CHUẨN HÓA THIẾT KẾ, CSDL & BIỂU ĐỒ UML (23/11 – 29/11/2026)

#### 🔹 CP-01 — Kiểm tra môi trường, chốt đặc tả nghiệp vụ & dọn dẹp workspace *(Hạn: 24/11 | 3%)*
> **Prompt gợi ý:**
> `Thực hiện CP-01 theo KE_HOACH_THUC_HIEN_DATN.md: kiểm tra Java, Maven, Node, MySQL trên máy; chốt bản đặc tả nghiệp vụ & ma trận phân quyền cho GIMS; tạo thư mục chuẩn dự án và cập nhật checkpoint.`

**Công việc:**
- [ ] Kiểm tra phiên bản `java -version`, `mvn -v`, `node -v`, dịch vụ `MySQL` (hoặc XAMPP/Docker) và hướng dẫn cài đặt nếu thiếu MySQL.
- [ ] Chốt mô hình phân quyền thống nhất: 3 vai trò chính (`STUDENT`, `COMPANY`, `FACULTY_LECTURER` — *ghi chú rõ giảng viên kiêm cán bộ phụ trách khoa/bộ môn khớp màn hình đăng nhập*, hoặc tách 4 vai trò nếu người dùng yêu cầu).
- [ ] Chốt danh sách 16 màn hình & quy tắc nghiệp vụ trọng yếu:
  - Doanh nghiệp đăng vị trí → trạng thái `PENDING` → Khoa duyệt (`APPROVED`) mới hiển thị cho SV.
  - Mỗi SV chỉ đăng ký tối đa **1 vị trí** trong 1 đợt khi đợt đang `OPEN` và còn chỉ tiêu.
  - Công thức điểm: `Điểm tổng kết = 0.4 × Điểm DN + 0.6 × Điểm GV` (thang 10).
- [ ] Tạo file đặc tả `Bao cao/SPEC_NGHIEP_VU_GIMS.md` và khởi tạo các thư mục `database/`, `Bao cao/images/`.
- [ ] Ghi chú phương án dọn file nháp (`Code/test.html`, `Code/test1.html`) và các điểm cần sửa trong `Theo dõi/Phieu theo doi HD_HPTN_P3.docx`.

**Checkpoint nghiệm thu CP-01:**
- [ ] Có kết quả kiểm tra rõ ràng toàn bộ toolchain (`JDK`, `Maven`, `Node`, `MySQL`).
- [ ] File `Bao cao/SPEC_NGHIEP_VU_GIMS.md` liệt kê đầy đủ 16 màn hình, quy tắc nghiệp vụ, trạng thái chuyển đổi (state machine) và ma trận phân quyền.
- [ ] Đã cập nhật trạng thái `CP-01` trong bảng Mục 3.

*Nhật ký Checkpoint CP-01:* *(Chưa thực hiện)*

---

#### 🔹 CP-02 — Thiết kế Cơ sở dữ liệu MySQL hoàn chỉnh *(Hạn: 26/11 | 6%)*
> **Prompt gợi ý:**
> `Thực hiện CP-02 theo KE_HOACH_THUC_HIEN_DATN.md: thiết kế hoàn chỉnh CSDL MySQL cho GIMS gồm database/schema.sql, database/seed.sql với dữ liệu mẫu năm học 2026-2027, và file mô tả chi tiết từng bảng phục vụ viết báo cáo.`

**Công việc:**
- [ ] Thiết kế đầy đủ các bảng quan hệ chuẩn 3NF trong `database/schema.sql`:
  1. `users` (tài khoản, mật khẩu mã hóa BCrypt, role, trạng thái)
  2. `majors` (chuyên ngành: Công trình Thủy lợi, Kỹ thuật phần mềm, CNTT, Xây dựng DD&CN, Địa kỹ thuật, Quy hoạch...)
  3. `students` (thông tin SV, MSV, lớp, `major_id`, kỹ năng, GPA, CV)
  4. `companies` (doanh nghiệp liên kết, địa chỉ, website, người đại diện, trạng thái phê duyệt)
  5. `lecturers` (giảng viên / cán bộ khoa, mã GV, học vị, bộ môn)
  6. `internship_batches` (đợt thực tập, học kỳ, ngày mở/đóng đăng ký, ngày bắt đầu/kết thúc thực tập, trạng thái)
  7. `internship_positions` (vị trí tuyển dụng, chuyên ngành, số lượng chỉ tiêu, yêu cầu, mô tả, trạng thái duyệt `PENDING`/`APPROVED`/`REJECTED`/`CLOSED`, lý do từ chối)
  8. `applications` (đăng ký thực tập của SV vào vị trí theo đợt — ràng buộc UNIQUE `(student_id, batch_id)`, trạng thái `PENDING`/`APPROVED`/`REJECTED`/`CANCELLED`, phân công GVHD `lecturer_id`)
  9. `tasks` (nhiệm vụ/bài tập do DN giao, tiêu đề, mô tả, deadline, trạng thái `OPEN`/`CLOSED`)
  10. `submissions` (bài nộp/báo cáo của SV cho từng task, đường dẫn file, thời gian nộp, nộp đúng hạn/trễ hạn, nhận xét của DN)
  11. `evaluations` (đánh giá DN theo từng tiêu chí + điểm TB DN 40%, điểm GV 60%, điểm tổng kết, xếp loại, nhận xét)
  12. `notifications` (thông báo nhắc hạn deadline, kết quả duyệt, nhận xét)
- [ ] Viết `database/seed.sql` tạo sẵn dữ liệu mẫu phong phú (đủ 3 loại tài khoản đăng nhập test, 1 đợt HK1 2026–2027, 4–5 doanh nghiệp, 8–10 vị trí, 10–12 sinh viên, nhiệm vụ, bài nộp, điểm mẫu).
- [ ] Viết `database/MO_TA_CSDL.md` (bảng thuộc tính, kiểu dữ liệu, PK/FK, mô tả — dùng copy thẳng vào Chương 3/4 báo cáo).
- [ ] Chạy thử import `schema.sql` & `seed.sql` vào MySQL thật (nếu MySQL đã chạy trên máy) để kiểm chứng không lỗi cú pháp/khóa ngoại.

**Checkpoint nghiệm thu CP-02:**
- [x] Có đủ 3 file: `database/schema.sql`, `database/seed.sql`, `database/MO_TA_CSDL.md`.
- [x] Ràng buộc khóa chính, khóa ngoại, `UNIQUE`, `ENUM`/trạng thái và kiểu dữ liệu khớp 100% nghiệp vụ GIMS.
- [x] Validate schema & khởi tạo 12 bảng qua Hibernate/H2 MySQL-mode trong `mvn test` sạch lỗi.
- [x] Đã cập nhật trạng thái `CP-02` trong bảng Mục 3.

*Nhật ký Checkpoint CP-02:* `26/11/2026` — Đã tạo đủ `database/schema.sql` (12 bảng chuẩn 3NF), `database/seed.sql` (khớp dữ liệu mẫu gốc 8 SV, 8 vị trí, 5 nhiệm vụ, bảng điểm) và `database/MO_TA_CSDL.md`.

---

#### 🔹 CP-03 — Hoàn thiện bộ biểu đồ UML cốt lõi trong `Bảng biểu/` *(Hạn: 29/11 | 6%)*
> **Prompt gợi ý:**
> `Thực hiện CP-03 theo KE_HOACH_THUC_HIEN_DATN.md: sửa lỗi và hoàn thiện toàn bộ sơ đồ cốt lõi dạng .drawio trong thư mục Bảng biểu (Phân rã chức năng, Use Case tổng quát, Use Case 3 vai trò, ERD và Class Diagram) đồng bộ với CSDL và 16 màn hình.`

**Công việc:**
- [ ] Sửa `Bảng biểu/Biểu đồ phân rã chức năng.drawio`: bổ sung đầy đủ 8–9 nhóm chức năng (gồm Quản lý đợt đăng ký, Duyệt vị trí & Duyệt đăng ký, Thống kê & Báo cáo), sửa các đường nối lỏng.
- [ ] Sửa `Bảng biểu/Usecase tổng quát.drawio`: sửa mũi tên nối sai (`Phê duyệt vị trí thực tập` nối về `Giảng viên / Văn phòng khoa`, không phải `Doanh nghiệp`), chuẩn hóa hướng mũi tên và bổ sung đủ UC còn thiếu.
- [ ] Hoàn thiện `Bảng biểu/Usecase cho tác nhân sinh viên.drawio` (đủ: Tìm kiếm/lọc vị trí, Xem chi tiết, Đăng ký/Hủy đăng ký, Xem hồ sơ, Xem nhiệm vụ & Nộp báo cáo, Xem kết quả đánh giá) và xử lý file nháp trùng `Usecase cho sinh viên.drawio`.
- [ ] Vẽ hoàn chỉnh `Bảng biểu/Usecase cho doanh nghiệp.drawio` (Quản lý vị trí tuyển dụng, Duyệt đăng ký thực tập, Quản lý SV thực tập, Giao nhiệm vụ & Đặt deadline, Xem & nhận xét báo cáo, Đánh giá chấm điểm SV).
- [ ] Tạo mới `Bảng biểu/Usecase cho giang vien va khoa.drawio` (Duyệt vị trí tuyển dụng, Quản lý đợt đăng ký, Quản lý doanh nghiệp & danh sách SV, Theo dõi tiến độ, Chấm điểm GV 60%, Thống kê & xuất báo cáo).
- [ ] Tạo mới `Bảng biểu/ERD_GIMS.drawio` và `Bảng biểu/Class_Diagram_GIMS.drawio` khớp chính xác 12 bảng trong `database/schema.sql`.

**Checkpoint nghiệm thu CP-03:**
- [ ] Toàn bộ 7 file `.drawio` mở tốt trên diagrams.net/draw.io, không còn file trống hay đường nối sai tác nhân.
- [ ] Các Use Case, Entity và Class khớp 100% với `database/schema.sql` và `SPEC_NGHIEP_VU_GIMS.md`.
- [ ] Đã cập nhật trạng thái `CP-03` trong bảng Mục 3.

*Nhật ký Checkpoint CP-03:* *(Chưa thực hiện)*

---

### GIAI ĐOẠN 2: XÂY DỰNG BACKEND JAVA SPRING BOOT (30/11 – 13/12/2026)

#### 🔹 CP-04 — Khởi tạo Backend Spring Boot 3 + JWT Auth + CRUD nền tảng *(Hạn: 03/12 | 7%)*
> **Prompt gợi ý:**
> `Thực hiện CP-04 theo KE_HOACH_THUC_HIEN_DATN.md: khởi tạo project Java Spring Boot 3 (Maven) trong gims-backend/, cấu hình MySQL/JPA, Spring Security + JWT, toàn bộ Entities & Repositories, API đăng nhập/me và CRUD Đợt đăng ký, Chuyên ngành, Doanh nghiệp, Sinh viên.`

**Công việc:**
- [ ] Khởi tạo `gims-backend/` (Maven, Spring Boot 3.x, Spring Web, Spring Data JPA, Spring Security, Validation, MySQL Driver, JJWT, Apache POI, OpenPDF/iText, Lombok).
- [ ] Cấu hình `application.yml`, CORS cho Frontend (`http://localhost:5173`), xử lý lỗi tập trung (`GlobalExceptionHandler`), chuẩn hóa format JSON response (`ApiResponse<T>`).
- [ ] Tạo đủ 12 JPA Entities + Repositories khớp `database/schema.sql`.
- [ ] Cài đặt **JWT Authentication & Role-Based Authorization** (`@PreAuthorize`):
  - `POST /api/auth/login` (trả JWT token + thông tin user + role)
  - `GET /api/auth/me`
  - `POST /api/auth/change-password`
- [ ] Xây dựng CRUD APIs nền tảng (Khoa/GV & dữ liệu danh mục):
  - `/api/majors` (danh sách chuyên ngành)
  - `/api/batches` (CRUD Đợt đăng ký, mở/đóng đợt, lấy đợt hiện hành)
  - `/api/companies` (danh sách, thêm/cập nhật, phê duyệt doanh nghiệp)
  - `/api/students` (danh sách tổng quan cho GV/Khoa kèm tìm kiếm theo tên/MSV, lọc chuyên ngành, thống kê KPI)

**Checkpoint nghiệm thu CP-04:**
- [x] `mvn test` thành công (`Tests run: 2, Failures: 0, Errors: 0`, `BUILD SUCCESS` trên JDK 25.0.1 LTS / target Java 21).
- [x] Đủ 12 JPA Entities + 12 Repositories + `DataInitializer` + cấu hình MySQL XAMPP mặc định (`localhost:3306`, `root`, mật khẩu trống).
- [x] Kiểm thử thành công JWT Auth 3 vai trò và phân quyền (`401 Unauthorized` khi sai mật khẩu, `403 Forbidden` khi gọi trái quyền).
- [x] Đã cập nhật trạng thái `CP-04` trong bảng Mục 3.

*Nhật ký Checkpoint CP-04:* `26/11/2026` — Đã khởi tạo `gims-backend/` (Spring Boot 3.4.5, JJWT 0.12.6, Spring Security, JPA, MySQL + H2 test), hoàn tất API `/api/auth/*`, `/api/majors`, `/api/companies`, `/api/batches`, `/api/students`.

---

#### 🔹 CP-05 — Backend Module Tuyển dụng & Đăng ký thực tập *(Hạn: 06/12 | 6%)*
> **Prompt gợi ý:**
> `Thực hiện CP-05 theo KE_HOACH_THUC_HIEN_DATN.md: xây dựng đầy đủ REST API cho luồng Đăng vị trí -> Khoa duyệt -> Sinh viên tìm kiếm & đăng ký (tối đa 1 vị trí/đợt) -> Doanh nghiệp duyệt hồ sơ, kèm unit/integration test.`

**Công việc:**
- [ ] **API Vị trí thực tập (`/api/positions`):**
  - DN: tạo vị trí mới (`PENDING`), sửa vị trí, thu hồi/đóng vị trí, xem danh sách vị trí của DN mình.
  - Khoa/GV: xem danh sách vị trí theo tab (`PENDING`, `APPROVED`, `REJECTED`, `ALL`), duyệt (`PUT /api/positions/{id}/approve`) hoặc từ chối kèm lý do (`PUT /api/positions/{id}/reject`).
  - SV: tìm kiếm & lọc các vị trí đã được duyệt (`APPROVED`) theo từ khóa, chuyên ngành, địa điểm, kỹ năng; xem chi tiết vị trí.
- [ ] **API Đăng ký thực tập (`/api/applications`):**
  - SV: đăng ký vị trí (kiểm tra đợt còn mở, chưa hết hạn, còn chỉ tiêu, SV chưa có đăng ký đang hiệu lực trong đợt), hủy đăng ký (khi chưa bị khóa), xem hồ sơ đăng ký của bản thân (`GET /api/applications/my`).
  - DN: xem danh sách SV đăng ký vào các vị trí của DN, duyệt (`APPROVED`) hoặc từ chối (`REJECTED`) hồ sơ SV, tự động cập nhật số lượng đã nhận và từ chối/chặn vượt quá chỉ tiêu.
  - DN: xem danh sách SV đang thực tập tại doanh nghiệp (`GET /api/companies/me/interns`).

**Checkpoint nghiệm thu CP-05:**
- [x] Chạy test luồng nghiệp vụ đầy đủ (`GimsPhase1IntegrationTest`): DN tạo vị trí → SV chưa thấy → Khoa duyệt → SV thấy → SV thử đăng ký vị trí thứ 2 bị báo lỗi `400` → SV hủy cũ & đăng ký mới → DN duyệt thành công → SV không tự hủy được sau khi đã duyệt (`400`).
- [x] `mvn test` xanh 100%.
- [x] Đã cập nhật trạng thái `CP-05` trong bảng Mục 3.

*Nhật ký Checkpoint CP-05:* `26/11/2026` — Đã hoàn thiện `PositionController`/`PositionService` và `ApplicationController`/`ApplicationService`, vượt qua toàn bộ kiểm thử tích hợp trong `GimsPhase1IntegrationTest`.

---

#### 🔹 CP-06 — Backend Module Quá trình thực tập, Nộp báo cáo & Nhắc hạn *(Hạn: 10/12 | 6%)*
> **Prompt gợi ý:**
> `Thực hiện CP-06 theo KE_HOACH_THUC_HIEN_DATN.md: xây dựng REST API giao nhiệm vụ & deadline, upload/download file báo cáo thực tập, nhận xét của doanh nghiệp, tính % tiến độ và Spring Scheduler tự động tạo thông báo nhắc hạn.`

**Công việc:**
- [ ] **API Nhiệm vụ (`/api/tasks`):**
  - DN: tạo nhiệm vụ mới (tiêu đề, mô tả yêu cầu, deadline, áp dụng cho vị trí hoặc toàn bộ SV của DN trong đợt), chỉnh sửa, đóng/mở nhiệm vụ, xem tỷ lệ SV đã nộp (`3/4 đã nộp`).
  - SV: xem danh sách nhiệm vụ được giao, trạng thái từng nhiệm vụ (`Đã nộp`, `Chờ nộp`, `Quá hạn`, `Chưa mở nộp`) và % tiến độ hoàn thành (`đã nộp / tổng số`).
- [ ] **API Bài nộp & Quản lý file (`/api/submissions`):**
  - Cấu hình lưu file an toàn (`uploads/`), giới hạn dung lượng & kiểm tra đuôi file hợp lệ (`.pdf`, `.docx`, `.zip`, `.pptx`, `.dwg`...).
  - SV: upload file báo cáo + ghi chú nộp bài (hỗ trợ nộp lại trước deadline), tải lại file đã nộp.
  - DN: xem danh sách bài nộp theo từng nhiệm vụ, tải file báo cáo của SV, gửi nhận xét/góp ý (`PUT /api/submissions/{id}/feedback`).
- [ ] **Spring Scheduler & Thông báo (`/api/notifications`):**
  - Scheduled job chạy định kỳ quét các nhiệm vụ sắp đến hạn trong 48 giờ hoặc vừa quá hạn để sinh thông báo nhắc việc cho SV chưa nộp.
  - API lấy danh sách thông báo & đánh dấu đã đọc.

**Checkpoint nghiệm thu CP-06:**
- [ ] Upload và download lại đúng file báo cáo qua API không lỗi encoding tên file tiếng Việt.
- [ ] Tiến độ `%` của SV tự động cập nhật ngay sau khi nộp bài; DN ghi nhận xét thành công.
- [ ] Test chạy được method của `Spring Scheduler` sinh thông báo nhắc hạn trong DB.
- [ ] `mvn test` xanh 100%.
- [ ] Đã cập nhật trạng thái `CP-06` trong bảng Mục 3.

*Nhật ký Checkpoint CP-06:* *(Chưa thực hiện)*

---

#### 🔹 CP-07 — Backend Module Đánh giá, Thống kê & Xuất báo cáo Excel/PDF *(Hạn: 13/12 | 6%)*
> **Prompt gợi ý:**
> `Thực hiện CP-07 theo KE_HOACH_THUC_HIEN_DATN.md: xây dựng API chấm điểm doanh nghiệp (40%) và giảng viên (60%), tự động tính điểm tổng kết & xếp loại, API theo dõi tiến độ toàn khóa, thống kê và xuất file Excel/PDF.`

**Công việc:**
- [ ] **API Đánh giá & Chấm điểm (`/api/evaluations`):**
  - DN: chấm điểm từng SV theo bộ tiêu chí thang 10 (Tinh thần làm việc/kỷ luật, Kỹ năng chuyên môn, Chất lượng báo cáo, Khả năng phối hợp...) + nhận xét → tự tính `companyScore` (40%).
  - GV/Khoa: xem danh sách SV kèm điểm DN, nhập `lecturerScore` (60%) + nhận xét → tự động tính `finalScore = round(0.4 * companyScore + 0.6 * lecturerScore, 2)` và xếp loại (`Xuất sắc`, `Giỏi`, `Khá`, `Trung bình`, `Không đạt`).
  - SV: xem bảng điểm tổng hợp (`GET /api/evaluations/my`) chi tiết từng tiêu chí và công thức tính.
- [ ] **API Theo dõi tiến độ & Thống kê (`/api/reports`):**
  - Theo dõi tiến độ toàn khóa: tiến độ trung bình, danh sách SV kèm DN, tiến độ %, điểm DN, điểm GV, cảnh báo SV cần theo dõi (`tiến độ thấp` hoặc `chưa có nơi thực tập`).
  - Thống kê tổng quan theo chuyên ngành, theo doanh nghiệp, theo phân bố xếp loại điểm.
- [ ] **Xuất báo cáo file:**
  - `GET /api/reports/export/excel`: xuất bảng tổng hợp danh sách SV & kết quả điểm thực tập ra file `.xlsx` (Apache POI, định dạng đẹp có tiêu đề Trường ĐH Thủy lợi).
  - `GET /api/reports/export/pdf`: xuất phiếu/bảng tổng hợp kết quả thực tập ra `.pdf` (hỗ trợ font tiếng Việt Unicode).

**Checkpoint nghiệm thu CP-07:**
- [ ] Kiểm thử công thức tính điểm: nhập DN = `8.5`, GV = `9.0` → Tổng kết trả ra chính xác `8.80` (Giỏi).
- [ ] Tải file `.xlsx` và `.pdf` từ API mở được bình thường, hiển thị đúng tiếng Việt có dấu.
- [ ] Toàn bộ bộ test Backend (`mvn test`) pass 100%.
- [ ] Đã cập nhật trạng thái `CP-07` trong bảng Mục 3.

*Nhật ký Checkpoint CP-07:* *(Chưa thực hiện)*

---

### GIAI ĐOẠN 3: XÂY DỰNG FRONTEND REACTJS KẾT NỐI API THẬT (14/12 – 21/12/2026)

#### 🔹 CP-08 — Khởi tạo Frontend ReactJS (Vite) + Layout chuẩn TLU + Đăng nhập JWT *(Hạn: 15/12 | 4%)*
> **Prompt gợi ý:**
> `Thực hiện CP-08 theo KE_HOACH_THUC_HIEN_DATN.md: khởi tạo ReactJS (Vite) trong gims-frontend/, thiết kế bộ Layout Sidebar/Header chuẩn phong cách ĐH Thủy Lợi từ Code/, cấu hình Axios JWT, AuthContext, ProtectedRoute và trang Đăng nhập.`

**Công việc:**
- [ ] Khởi tạo `gims-frontend/` bằng Vite + React + React Router + Axios (copy `Code/logo.png` vào `public/`).
- [ ] Xây dựng `api/axiosClient.js` tự động đính kèm `Authorization: Bearer <token>`, tự chuyển về `/login` khi gặp `401`.
- [ ] Xây dựng `AuthContext` & `ProtectedRoute` bảo vệ route theo đúng role (`STUDENT`, `COMPANY`, `FACULTY_LECTURER`).
- [ ] Xây dựng `PortalLayout` chuẩn giao diện TLU (sidebar xanh đen `#1f2d3d`, header hiển thị tên user + role + chuông thông báo + nút Đăng xuất), responsive gọn gàng (không dùng `scale(0.8)` cứng của Figma export).
- [ ] Xây dựng trang **Đăng nhập** (chuyển từ `Code/index.html`) gọi `POST /api/auth/login` thật, hiển thị thông báo lỗi rõ ràng, đăng nhập xong tự điều hướng vào trang chủ đúng vai trò.

**Checkpoint nghiệm thu CP-08:**
- [ ] `npm run build` thành công không lỗi.
- [ ] Đăng nhập thật bằng 3 tài khoản mẫu (SV, DN, GV/Khoa) điều hướng đúng dashboard, F5 không mất phiên đăng nhập, đăng xuất xóa token sạch sẽ.
- [ ] Đã cập nhật trạng thái `CP-08` trong bảng Mục 3.

*Nhật ký Checkpoint CP-08:* *(Chưa thực hiện)*

---

#### 🔹 CP-09 — Frontend 4 màn hình Sinh viên kết nối API thật *(Hạn: 17/12 | 5%)*
> **Prompt gợi ý:**
> `Thực hiện CP-09 theo KE_HOACH_THUC_HIEN_DATN.md: xây dựng đầy đủ 4 màn hình Sinh viên trong gims-frontend/ bám sát thiết kế Code/StudentHome, StudentProfile, InternshipProgress, InternshipResult và kết nối 100% API Backend.`

**Công việc:**
- [ ] **Màn hình 1 — Tìm vị trí thực tập** (`/student/positions`): hiển thị danh sách vị trí `APPROVED`, bộ lọc chuyên ngành/từ khóa, modal/view xem chi tiết yêu cầu, nút **Đăng ký** / **Hủy đăng ký** gọi API thật.
- [ ] **Màn hình 2 — Hồ sơ đăng ký** (`/student/profile`): hiển thị trạng thái đăng ký (`Chờ duyệt` / `Đã duyệt` / `Từ chối`), thông tin doanh nghiệp, thời gian đợt, người hướng dẫn, xem chi tiết yêu cầu & hủy đăng ký khi còn hạn.
- [ ] **Màn hình 3 — Quá trình thực tập** (`/student/progress`): thanh tiến độ %, danh sách nhiệm vụ & deadline, xem yêu cầu chi tiết, **upload file báo cáo thật**, tải lại file đã nộp, xem nhận xét từ doanh nghiệp.
- [ ] **Màn hình 4 — Kết quả đánh giá** (`/student/result`): hiển thị Điểm DN (40%), Điểm GV (60%), Điểm tổng kết, xếp loại, bảng điểm chi tiết từng tiêu chí và nhận xét 2 phía.

**Checkpoint nghiệm thu CP-09:**
- [ ] Cả 4 màn hình SV chạy mượt với dữ liệu từ MySQL (không còn hardcode mock data).
- [ ] Upload file báo cáo từ trình duyệt lưu thành công xuống Backend và hiển thị trạng thái `Đã nộp`, % tiến độ tăng tương ứng.
- [ ] `npm run build` pass không lỗi.
- [ ] Đã cập nhật trạng thái `CP-09` trong bảng Mục 3.

*Nhật ký Checkpoint CP-09:* *(Chưa thực hiện)*

---

#### 🔹 CP-10 — Frontend 5 màn hình Doanh nghiệp kết nối API thật *(Hạn: 19/12 | 5%)*
> **Prompt gợi ý:**
> `Thực hiện CP-10 theo KE_HOACH_THUC_HIEN_DATN.md: xây dựng đầy đủ 5 màn hình Doanh nghiệp trong gims-frontend/ bám sát thiết kế Code/BusinessHome, InternshipApproval, StudentList, Task, StudentEval và kết nối 100% API Backend.`

**Công việc:**
- [ ] **Màn hình 1 — Vị trí tuyển dụng** (`/company/positions`): danh sách vị trí của DN kèm badge trạng thái (`Chờ Khoa duyệt`, `Đang tuyển`, `Từ chối`, `Đã đóng`), modal **Đăng vị trí mới** & **Chỉnh sửa**, nút **Thu hồi/Đóng**.
- [ ] **Màn hình 2 — Duyệt đăng ký thực tập** (`/company/approvals`): hiển thị thông tin đợt, danh sách SV ứng tuyển vào từng vị trí, nút **Duyệt** / **Từ chối**, cập nhật chỉ tiêu realtime.
- [ ] **Màn hình 3 — Sinh viên thực tập** (`/company/students`): danh sách SV đã được tiếp nhận tại DN, tiến độ hoàn thành nhiệm vụ, xem chi tiết hồ sơ & liên hệ email.
- [ ] **Màn hình 4 — Giao nhiệm vụ** (`/company/tasks`): danh sách nhiệm vụ, modal **Giao nhiệm vụ mới** (tiêu đề, mô tả, deadline), xem danh sách bài nộp của SV, tải file báo cáo & nhập nhận xét.
- [ ] **Màn hình 5 — Đánh giá sinh viên** (`/company/evaluations`): giao diện chọn điểm `1–10` theo từng tiêu chí (đúng thiết kế `StudentEval.html`), tự tính điểm trung bình, nhập nhận xét & nút **Lưu điểm**.

**Checkpoint nghiệm thu CP-10:**
- [ ] Toàn bộ 5 màn hình DN hoạt động đầy đủ CRUD thật trên MySQL.
- [ ] DN giao task mới → SV đăng nhập thấy ngay; SV nộp file → DN tải xem & nhận xét được; DN chấm điểm → hiển thị sang trang SV và trang GV.
- [ ] `npm run build` pass không lỗi.
- [ ] Đã cập nhật trạng thái `CP-10` trong bảng Mục 3.

*Nhật ký Checkpoint CP-10:* *(Chưa thực hiện)*

---

#### 🔹 CP-11 — Frontend 6 màn hình Giảng viên / Khoa (gồm trang `Đợt đăng ký` mới) *(Hạn: 21/12 | 6%)*
> **Prompt gợi ý:**
> `Thực hiện CP-11 theo KE_HOACH_THUC_HIEN_DATN.md: xây dựng đầy đủ 6 màn hình Giảng viên / Khoa trong gims-frontend/ (gồm cả màn hình Quản lý Đợt đăng ký còn thiếu) kết nối 100% API Backend và nút xuất Excel/PDF.`

**Công việc:**
- [ ] **Màn hình 1 — Duyệt vị trí tuyển dụng** (`/faculty/job-approvals`): các tab `Chờ duyệt`, `Đã duyệt`, `Đã từ chối`, `Tất cả`; nút **Duyệt** / **Từ chối** (có nhập lý do).
- [ ] **Màn hình 2 — Quản lý Đợt đăng ký [MÀN HÌNH MỚI]** (`/faculty/batches`): danh sách các đợt thực tập, tạo/sửa đợt (tên đợt, học kỳ, hạn đăng ký, thời gian thực tập), bật/tắt trạng thái mở đăng ký; quản lý nhanh doanh nghiệp liên kết.
- [ ] **Màn hình 3 — Danh sách sinh viên** (`/faculty/students`): 4 thẻ KPI (Tổng SV, Đang thực tập, Cần theo dõi, Đã chấm điểm), tìm kiếm tên/MSV, lọc chuyên ngành, xem chi tiết SV.
- [ ] **Màn hình 4 — Theo dõi tiến độ** (`/faculty/progress`): tiến độ trung bình toàn khóa, danh sách từng SV với thanh tiến độ %, điểm DN, điểm GV, cảnh báo SV chậm tiến độ.
- [ ] **Màn hình 5 — Chấm điểm** (`/faculty/grading`): bảng danh sách SV hiển thị Điểm DN (40%), ô nhập Điểm GV (60%, thang 0–10), tự tính Tổng kết & nút **Lưu**.
- [ ] **Màn hình 6 — Thống kê & Báo cáo** (`/faculty/reports`): biểu đồ/thanh tiến độ theo chuyên ngành, thống kê theo doanh nghiệp & phân bố xếp loại; nút **Xuất Excel (.xlsx)** và **Xuất PDF (.pdf)** tải file trực tiếp.

**Checkpoint nghiệm thu CP-11:**
- [ ] Hoàn thành đủ **16/16 màn hình** của toàn hệ thống trên ReactJS.
- [ ] Nút xuất Excel và PDF tải được file thật từ trình duyệt.
- [ ] `npm run build` sạch cảnh báo/lỗi nghiêm trọng.
- [ ] Đã cập nhật trạng thái `CP-11` trong bảng Mục 3.

*Nhật ký Checkpoint CP-11:* *(Chưa thực hiện)*

---

### GIAI ĐOẠN 4: KIỂM THỬ TOÀN LUỒNG & HOÀN THIỆN BỘ SƠ ĐỒ CHI TIẾT (22/12 – 27/12/2026)

#### 🔹 CP-12 — Kiểm thử tích hợp End-to-End (E2E), tối ưu & chụp ảnh giao diện *(Hạn: 24/12 | 5%)*
> **Prompt gợi ý:**
> `Thực hiện CP-12 theo KE_HOACH_THUC_HIEN_DATN.md: kiểm thử toàn bộ luồng nghiệp vụ E2E trên hệ thống thật, lập bảng test case & kết quả kiểm thử, sửa các lỗi phát sinh và chuẩn bị bộ ảnh chụp màn hình sạch vào Bao cao/images/.`

**Công việc:**
- [ ] Chạy kịch bản kiểm thử toàn luồng xuyên suốt 3 vai trò:
  1. Khoa tạo/mở Đợt thực tập HK1 2026–2027.
  2. DN đăng vị trí mới → Khoa phê duyệt.
  3. SV đăng nhập, lọc tìm vị trí, đăng ký → kiểm tra chặn đăng ký vị trí thứ 2.
  4. DN duyệt đăng ký → SV xuất hiện trong danh sách SV thực tập của DN.
  5. DN giao nhiệm vụ & deadline → SV nộp file báo cáo → DN tải file & nhận xét.
  6. Kiểm tra thông báo nhắc hạn deadline.
  7. DN chấm điểm (40%) → GV chấm điểm (60%) → kiểm tra công thức tổng kết ở trang SV.
  8. Khoa xem Thống kê & xuất báo cáo Excel/PDF.
- [ ] Viết bảng Test Case & Kết quả kiểm thử (`Bao cao/TEST_CASES_GIMS.md`) cho Chương 4/5 báo cáo.
- [ ] Sửa toàn bộ bug giao diện/logic còn sót; viết `README.md` hướng dẫn cài đặt & chạy hệ thống (Backend + Frontend + MySQL) trong 3 phút.
- [ ] Chụp bộ ảnh giao diện độ phân giải cao (15–18 ảnh) lưu vào `Bao cao/images/` với tên rõ ràng (`fig_01_login.png`, `fig_02_sv_tim_vi_tri.png`...).

**Checkpoint nghiệm thu CP-12:**
- [ ] Toàn bộ 8 bước kịch bản E2E chạy thông suốt không lỗi console hay HTTP 500.
- [ ] Có file `README.md`, `Bao cao/TEST_CASES_GIMS.md` và đủ ảnh màn hình trong `Bao cao/images/`.
- [ ] Đã cập nhật trạng thái `CP-12` trong bảng Mục 3.

*Nhật ký Checkpoint CP-12:* *(Chưa thực hiện)*

---

#### 🔹 CP-13 — Hoàn thiện Đặc tả Use Case, Biểu đồ Hoạt động & Biểu đồ Tuần tự *(Hạn: 27/12 | 5%)*
> **Prompt gợi ý:**
> `Thực hiện CP-13 theo KE_HOACH_THUC_HIEN_DATN.md: viết đầy đủ bảng Đặc tả Use Case và vẽ bộ Biểu đồ Hoạt động (Activity) + Biểu đồ Tuần tự (Sequence) theo chuẩn báo cáo của TS. Lê Nguyễn Tuấn Thành vào Bảng biểu/ và Bao cao/.`

**Công việc:**
- [ ] Viết đầy đủ **Bảng Đặc tả Use Case** (`Bao cao/DAC_TA_USE_CASE.md`) theo đúng format mẫu của TS. Lê Nguyễn Tuấn Thành (`Mô tả`, `Tác nhân`, `Tiền điều kiện`, `Hậu điều kiện`, `Luồng sự kiện chính`, `Luồng sự kiện phụ/Ngoại lệ`) cho 12–15 UC chính:
  - Đăng nhập / Đăng xuất
  - Quản lý đợt đăng ký thực tập
  - Đăng & Cập nhật vị trí tuyển dụng
  - Duyệt vị trí tuyển dụng
  - Tìm kiếm, lọc & Đăng ký / Hủy đăng ký vị trí thực tập
  - Duyệt đăng ký thực tập
  - Giao nhiệm vụ & Đặt deadline
  - Nộp báo cáo thực tập trực tuyến & Nhận xét báo cáo
  - Đánh giá chấm điểm từ Doanh nghiệp (40%)
  - Chấm điểm Giảng viên (60%) & Xem kết quả tổng hợp
  - Theo dõi tiến độ, Thống kê & Xuất báo cáo
- [ ] Vẽ bộ **Biểu đồ Hoạt động (Activity Diagram)** (`.drawio` trong `Bảng biểu/Activity/`) cho tối thiểu 8–10 chức năng cốt lõi.
- [ ] Vẽ bộ **Biểu đồ Tuần tự (Sequence Diagram)** (`.drawio` trong `Bảng biểu/Sequence/`) theo đúng cấu trúc `Actor → Form/UI → Controller/API → Service/Entity` (tham khảo Hình 3.34–3.56 của mẫu Nguyễn Thị Hường) cho tối thiểu 8–10 chức năng cốt lõi.
- [ ] Vẽ **Sơ đồ Kiến trúc hệ thống Client–Server (ReactJS ↔ Spring Boot JWT ↔ MySQL)**.

**Checkpoint nghiệm thu CP-13:**
- [ ] Đủ bảng đặc tả UC + bộ Activity + bộ Sequence + Sơ đồ kiến trúc khớp đúng thực tế code đã làm.
- [ ] Sẵn sàng xuất ảnh PNG sắc nét để nhúng vào Báo cáo Word.
- [ ] Đã cập nhật trạng thái `CP-13` trong bảng Mục 3.

*Nhật ký Checkpoint CP-13:* *(Chưa thực hiện)*

---

### GIAI ĐOẠN 5: VIẾT BÁO CÁO ĐATN & CHUẨN BỊ BẢO VỆ (28/12/2026 – 03/01/2027)

#### 🔹 CP-14 — Soạn hoàn chỉnh Báo cáo ĐATN (Word) & Chuẩn hóa Phiếu theo dõi *(Hạn: 01/01/2027 | 10%)*
> **Prompt gợi ý:**
> `Thực hiện CP-14 theo KE_HOACH_THUC_HIEN_DATN.md: soạn nội dung đầy đủ Báo cáo Đồ án Tốt nghiệp GIMS theo chuẩn mẫu Trường ĐH Thủy lợi & TS. Lê Nguyễn Tuấn Thành, tạo file .docx hoàn chỉnh trong Bao cao/ và rà soát Phiếu theo dõi hướng dẫn.`

**Cấu trúc Báo cáo chuẩn (kết hợp mẫu `NguyenThiHuong` của TS. Thành & form 2026 `TaTuanAnh`):**
- Phần mở đầu: Trang bìa, Gáy bìa, Nhiệm vụ ĐATN, Tóm tắt đề cương, Lời cam đoan, Lời cảm ơn, Mục lục, Danh mục hình ảnh, Danh mục bảng biểu, Danh mục từ viết tắt.
- **Chương 1: Giới thiệu tổng quan bài toán** (Lý do chọn đề tài, Hiện trạng quản lý môn Thực tập tốt nghiệp tại ĐH Thủy lợi, Mục tiêu & phạm vi nghiên cứu, Đề xuất giải pháp & Yêu cầu chức năng/phi chức năng).
- **Chương 2: Cơ sở lý thuyết và Công nghệ sử dụng** (Kiến trúc Client–Server & RESTful API, Java Spring Boot & Spring Security/JWT, JPA/Hibernate & MySQL, ReactJS, Spring Scheduler, Thư viện xuất Excel/PDF).
- **Chương 3: Phân tích và Thiết kế hệ thống** *(trọng tâm 40–45% báo cáo)*:
  - Xác định tác nhân & Biểu đồ phân rã chức năng.
  - Biểu đồ Use Case tổng quát & Use Case chi tiết theo tác nhân.
  - Đặc tả Use Case (bảng chi tiết).
  - Biểu đồ Hoạt động (Activity) & Biểu đồ Tuần tự (Sequence).
  - Biểu đồ Lớp (Class Diagram), Biểu đồ ERD & Thiết kế chi tiết 12 bảng CSDL.
- **Chương 4: Xây dựng, Cài đặt và Kiểm thử hệ thống** (Kiến trúc tổng thể & phân lớp mã nguồn, Cài đặt các module tiêu biểu, Kết quả giao diện 3 vai trò, Kết quả kiểm thử E2E).
- **Chương 5 (hoặc mục cuối): Kết luận và Hướng phát triển** (Kết quả đạt được, Hạn chế, Hướng mở rộng tích hợp hệ thống đào tạo ĐH Thủy lợi).
- **Tài liệu tham khảo** (chuẩn IEEE như đề cương) & **Phụ lục**.

**Công việc:**
- [ ] Soạn toàn văn 5 chương báo cáo (nội dung chuẩn học thuật, không lỗi chính tả, số liệu & hình ảnh khớp hệ thống thật).
- [ ] Tạo/định dạng file Word hoàn chỉnh `Bao cao/64KTPM2_2251172285_HoangMinhDuc_DATN.docx` (font Times New Roman 13pt, giãn dòng 1.3–1.5, đánh số hình/bảng/mục lục tự động) và xuất bản PDF kiểm tra bố cục.
- [ ] Rà soát & sửa lại `Theo dõi/Phieu theo doi HD_HPTN_P3.docx` (hoặc xin đúng mẫu phiếu dành cho SV đủ điều kiện ra hội đồng, sửa tên thầy `TS. Lê Nguyễn Tuấn Thành`, đợt `HKI-2026-2027`, điền lịch sử các buổi báo cáo tiến độ).

**Checkpoint nghiệm thu CP-14:**
- [ ] File `Bao cao/64KTPM2_2251172285_HoangMinhDuc_DATN.docx` đủ tất cả các phần quy định (ước tính 65–85 trang), không còn placeholder `[...]`, hình bảng có chú thích đầy đủ.
- [ ] Đã rà soát xong `Phiếu theo dõi hướng dẫn` để trình thầy ký.
- [ ] Đã cập nhật trạng thái `CP-14` trong bảng Mục 3.

*Nhật ký Checkpoint CP-14:* *(Chưa thực hiện)*

---

#### 🔹 CP-15 — Slide bảo vệ, Kịch bản Demo 10 phút, Bộ Q&A & Đóng gói nộp Hội đồng *(Hạn: 03/01/2027 | 5%)*
> **Prompt gợi ý:**
> `Thực hiện CP-15 theo KE_HOACH_THUC_HIEN_DATN.md: soạn nội dung Slide bảo vệ (15-18 slide), kịch bản demo trực tiếp 10 phút, bộ 20 câu hỏi phản biện thường gặp của hội đồng kèm đáp án, và kiểm tra đóng gói trọn bộ hồ sơ nộp.`

**Công việc:**
- [ ] Soạn dàn ý & nội dung chi tiết Slide bảo vệ (`Bao cao/SLIDE_BAO_VE_GIMS.md` và/hoặc file `.pptx`, 15–18 slide súc tích, nhiều sơ đồ & ảnh thật).
- [ ] Viết kịch bản **Demo trực tiếp 7–10 phút** (chuẩn bị sẵn 3 tài khoản test + file báo cáo mẫu + dữ liệu sạch để không vấp khi chiếu trước hội đồng).
- [ ] Chuẩn bị **20 câu hỏi phản biện thường gặp** (về bảo mật JWT, phân quyền, ràng buộc 1 SV/1 vị trí, xử lý upload file, công thức tính điểm, mở rộng quy mô, khác biệt với hệ thống sẵn có) kèm gợi ý trả lời ngắn gọn, sắc bén.
- [ ] Kiểm tra trọn bộ gói nộp cuối kỳ (Source code Backend + Frontend + SQL + README + Báo cáo `.docx`/`.pdf` + Slide).

**Checkpoint nghiệm thu CP-15:**
- [ ] Chạy thử kịch bản demo từ đầu đến cuối mượt mà trong ≤ 10 phút.
- [ ] Có đủ Slide, Kịch bản Demo, Bộ Q&A phản biện và bộ nộp sạch sẽ sẵn sàng trước ngày **03/01/2027**.
- [ ] Đạt **100%** trên Bảng Tiến độ Tổng (Mục 3).

*Nhật ký Checkpoint CP-15:* *(Chưa thực hiện)*

---

## 6. Quản lý rủi ro & Phương án dự phòng (Plan B)

| Rủi ro có thể gặp | Mức độ | Phương án xử lý |
| :--- | :---: | :--- |
| Chậm tiến độ ở Tuần 3–4 (code quá nhiều tính năng phụ) | Cao | **Ưu tiên luồng lõi (Must-have):** Auth JWT → Đợt ĐK → Đăng/Duyệt vị trí → SV tìm & ĐK → DN duyệt → Giao task & Nộp file → Chấm điểm 40/60 → Thống kê & Xuất Excel. Các phần **Nice-to-have** (WebSocket realtime, xuất PDF phức tạp, đổi mật khẩu qua email) làm sau cùng nếu còn thời gian. |
| Máy chưa cài hoặc lỗi MySQL Service | Trung bình | Cài nhanh XAMPP/MySQL Community 8.x; trong giai đoạn viết test có thể dùng H2 in-memory để không tắc tiến độ, sau đó nối MySQL thật trước CP-08. |
| Thầy yêu cầu chỉnh sửa nghiệp vụ khi báo cáo tiến độ | Trung bình | Gửi thầy duyệt sớm **CP-02 (CSDL)** và **CP-03 (Use Case)** ngay cuối Tuần 1 (29/11) trước khi code sâu. |
| Nước rút viết báo cáo không kịp vẽ hình | Cao | Vẽ biểu đồ UML song song ở **CP-03** và **CP-13**, xuất sẵn ảnh chất lượng cao vào `Bao cao/images/` để CP-14 chỉ tập trung viết và ráp báo cáo. |
