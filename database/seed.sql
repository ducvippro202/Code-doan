-- ============================================================================
-- DỮ LIỆU MẪU KHỞI TẠO HỆ THỐNG GIMS (đồng bộ 100% Backend Spring Boot & Frontend ReactJS)
-- Tệp: database/seed.sql
-- Tài khoản mặc định:
--   - Giảng viên / Khoa & Doanh nghiệp: mật khẩu "123456"
--   - Sinh viên (username: tên không dấu viết liền): mật khẩu "sinhvien123"
-- ============================================================================

USE gims_db;

-- 1. Chuyên ngành
INSERT INTO majors (id, code, name, description) VALUES
(1, 'CTTL', 'Công trình Thủy lợi', 'Thiết kế, thi công và quản lý công trình thủy lợi'),
(2, 'XDDD', 'Xây dựng DD & CN', 'Xây dựng dân dụng và công nghiệp'),
(3, 'DKT',  'Địa kỹ thuật', 'Khảo sát địa chất công trình và nền móng'),
(4, 'QH',   'Quy hoạch', 'Quy hoạch tài nguyên nước và lưu vực sông'),
(5, 'MT',   'Môi trường', 'Kỹ thuật môi trường nước và quan trắc');

-- 2. Tài khoản người dùng (BCrypt đã xác thực trực tiếp bằng Spring Security BCrypt)
-- "123456"      -> $2a$10$/p7Hh3VD8Ry8Ik2maZFsg.H0cgmw2dkCq/ojm18aB944zNiiBfG.2
-- "sinhvien123" -> $2a$10$hic76NVNabeLuNjGrcXAK.GhKcYATRMEDQt.dHvkwyGokrQPA9ane
INSERT INTO users (id, username, password_hash, full_name, email, phone, role, active) VALUES
(1,  'GV102',          '$2a$10$/p7Hh3VD8Ry8Ik2maZFsg.H0cgmw2dkCq/ojm18aB944zNiiBfG.2', 'TS. Trần Thị Bình', 'binh.tt@tlu.edu.vn', '0912345102', 'GIANGVIEN', TRUE),
(2,  'vienkhthuyloi',  '$2a$10$/p7Hh3VD8Ry8Ik2maZFsg.H0cgmw2dkCq/ojm18aB944zNiiBfG.2', 'Viện Khoa học Thủy lợi Việt Nam', 'tuyendung@vawr.org.vn', '02438522201', 'DOANHNGHIEP', TRUE),
(3,  'evnhanoi',       '$2a$10$/p7Hh3VD8Ry8Ik2maZFsg.H0cgmw2dkCq/ojm18aB944zNiiBfG.2', 'Tập đoàn Điện lực Việt Nam (EVN)', 'hr@evn.com.vn', '02466946789', 'DOANHNGHIEP', TRUE),
(4,  'tongcucthuyloi', '$2a$10$/p7Hh3VD8Ry8Ik2maZFsg.H0cgmw2dkCq/ojm18aB944zNiiBfG.2', 'Tổng cục Thủy lợi', 'contact@tongcucthuyloi.gov.vn', '02437335701', 'DOANHNGHIEP', TRUE),
(5,  'quantracmt',     '$2a$10$/p7Hh3VD8Ry8Ik2maZFsg.H0cgmw2dkCq/ojm18aB944zNiiBfG.2', 'Trung tâm Quan trắc Môi trường', 'info@cem.gov.vn', '02435771816', 'DOANHNGHIEP', TRUE),
(6,  'xdthuyloi4',     '$2a$10$/p7Hh3VD8Ry8Ik2maZFsg.H0cgmw2dkCq/ojm18aB944zNiiBfG.2', 'Công ty CP Xây dựng Thủy lợi 4', 'hr@xdthuyloi4.vn', '02383842104', 'DOANHNGHIEP', TRUE),
(7,  'nguyenvanan',    '$2a$10$hic76NVNabeLuNjGrcXAK.GhKcYATRMEDQt.dHvkwyGokrQPA9ane', 'Nguyễn Văn An', 'an.nv2051060123@e.tlu.edu.vn', '0981123123', 'SINHVIEN', TRUE),
(8,  'tranthihuong',   '$2a$10$hic76NVNabeLuNjGrcXAK.GhKcYATRMEDQt.dHvkwyGokrQPA9ane', 'Trần Thị Hương', 'huong.tt2051060145@e.tlu.edu.vn', '0982145145', 'SINHVIEN', TRUE),
(9,  'leminhquan',     '$2a$10$hic76NVNabeLuNjGrcXAK.GhKcYATRMEDQt.dHvkwyGokrQPA9ane', 'Lê Minh Quân', 'quan.lm2051060167@e.tlu.edu.vn', '0983167167', 'SINHVIEN', TRUE),
(10, 'phamngoclan',    '$2a$10$hic76NVNabeLuNjGrcXAK.GhKcYATRMEDQt.dHvkwyGokrQPA9ane', 'Phạm Ngọc Lan', 'lan.pn2051060189@e.tlu.edu.vn', '0984189189', 'SINHVIEN', TRUE),
(11, 'hoangvanbinh',   '$2a$10$hic76NVNabeLuNjGrcXAK.GhKcYATRMEDQt.dHvkwyGokrQPA9ane', 'Hoàng Văn Bình', 'binh.hv2051060201@e.tlu.edu.vn', '0985201201', 'SINHVIEN', TRUE),
(12, 'vuthicuc',       '$2a$10$hic76NVNabeLuNjGrcXAK.GhKcYATRMEDQt.dHvkwyGokrQPA9ane', 'Vũ Thị Cúc', 'cuc.vt2051060213@e.tlu.edu.vn', '0986213213', 'SINHVIEN', TRUE),
(13, 'dangminhtuan',   '$2a$10$hic76NVNabeLuNjGrcXAK.GhKcYATRMEDQt.dHvkwyGokrQPA9ane', 'Đặng Minh Tuấn', 'tuan.dm2051060225@e.tlu.edu.vn', '0987225225', 'SINHVIEN', TRUE),
(14, 'ngothidieu',     '$2a$10$hic76NVNabeLuNjGrcXAK.GhKcYATRMEDQt.dHvkwyGokrQPA9ane', 'Ngô Thị Diệu', 'dieu.nt2051060237@e.tlu.edu.vn', '0988237237', 'SINHVIEN', TRUE),
(15, 'GV105',          '$2a$10$/p7Hh3VD8Ry8Ik2maZFsg.H0cgmw2dkCq/ojm18aB944zNiiBfG.2', 'ThS. Phạm Văn Cường', 'cuong.pv@tlu.edu.vn', '0912345105', 'GIANGVIEN', TRUE);

-- 3. Giảng viên / Khoa
INSERT INTO lecturers (id, user_id, lecturer_code, degree, department) VALUES
(1, 1, 'GV102', 'TS.', 'Khoa Công trình – Trường Đại học Thủy Lợi'),
(2, 15, 'GV105', 'ThS.', 'Bộ môn Thủy công – Trường Đại học Thủy Lợi');

-- 4. Doanh nghiệp liên kết
INSERT INTO companies (id, user_id, name, short_name, address, website, contact_email, representative, approved) VALUES
(1, 2, 'Viện Khoa học Thủy lợi Việt Nam', 'Viện KH Thủy lợi VN', '171 Tây Sơn, Đống Đa, Hà Nội', 'https://vawr.org.vn', 'tuyendung@vawr.org.vn', 'ThS. Nguyễn Hoàng Long', TRUE),
(2, 3, 'Tập đoàn Điện lực Việt Nam (EVN)', 'EVN Hà Nội', '11 Cửa Bắc, Ba Đình, Hà Nội', 'https://evn.com.vn', 'hr@evn.com.vn', 'KS. Phạm Quang Minh', TRUE),
(3, NULL, 'Công ty CP Tư vấn Xây dựng Thủy lợi', 'Tư vấn XD Thủy lợi', 'Quận 1, TP. Hồ Chí Minh', 'https://hec2.com.vn', 'hr@hec2.com.vn', 'ThS. Đỗ Văn Hùng', TRUE),
(4, 4, 'Tổng cục Thủy lợi', 'Tổng cục Thủy lợi', '2 Ngọc Hà, Ba Đình, Hà Nội', 'https://tongcucthuyloi.gov.vn', 'contact@tongcucthuyloi.gov.vn', 'TS. Nguyễn Hải Đăng', TRUE),
(5, NULL, 'Ban Quản lý Dự án Đê điều Trung ương', 'BQL Đê điều TW', 'Hà Nội', NULL, 'info@dedieutw.gov.vn', 'KS. Trần Quốc Toản', TRUE),
(6, 5, 'Trung tâm Quan trắc Môi trường', 'TT Quan trắc MT', '556 Nguyễn Văn Cừ, Hà Nội', 'https://cem.gov.vn', 'info@cem.gov.vn', 'ThS. Lê Thị Hồng Nhung', TRUE),
(7, 6, 'Công ty CP Xây dựng Thủy lợi 4', 'CP XD Thủy lợi 4', 'TP. Vinh, Nghệ An', NULL, 'hr@xdthuyloi4.vn', 'KS. Hoàng Đức Thịnh', TRUE);

-- 5. Sinh viên
INSERT INTO students (id, user_id, student_code, major_id, class_name, gpa, intern_status, avatar_letter, skills_text, bio) VALUES
(1, 7,  '2051060123', 1, '64CTTL1', 3.30, 'NOT_STARTED',     'A', 'AutoCAD, HEC-RAS, GIS', 'Mong muốn thực tập thiết kế công trình thủy lợi và mô phỏng thủy lực thực tế.'),
(2, 8,  '2051060145', 1, '64CTTL1', 3.40, 'IN_PROGRESS',     'H', 'AutoCAD, HEC-RAS, Excel', 'Tập trung nâng cao kỹ năng tính toán thủy lực và đọc bản vẽ kỹ thuật.'),
(3, 9,  '2051060167', 2, '64XDDD1', 3.10, 'IN_PROGRESS',     'Q', 'AutoCAD, Revit, MS Project', 'Hướng tới vị trí kỹ sư thiết kế kết cấu và quản lý hồ sơ thi công.'),
(4, 10, '2051060189', 1, '64CTTL2', 2.90, 'NOT_STARTED',     'L', 'AutoCAD, Word, Excel', 'Rèn luyện kỹ năng lập hồ sơ thiết kế và báo cáo kỹ thuật tại doanh nghiệp.'),
(5, 11, '2051060201', 3, '64DKT1',  3.20, 'COMPLETED',       'B', 'PLAXIS, AutoCAD, GIS', 'Định hướng khảo sát địa chất công trình và xử lý nền móng.'),
(6, 12, '2051060213', 1, '64CTTL2', 3.00, 'COMPLETED',       'C', 'MS Project, Excel, AutoCAD', 'Mong muốn học hỏi quy trình quản lý tiến độ và nghiệm thu dự án.'),
(7, 13, '2051060225', 4, '64QH1',   2.80, 'NEEDS_ATTENTION', 'T', 'ArcGIS, Excel, Phân tích số liệu', 'Tìm kiếm môi trường thực tập về quy hoạch lưu vực và tài nguyên nước.'),
(8, 14, '2051060237', 5, '64MT1',   3.60, 'COMPLETED',       'D', 'MIKE FLOOD, Phân tích mẫu nước, GIS', 'Quan tâm đến quan trắc môi trường nước và mô phỏng chất lượng nước.');

-- 6. Đợt đăng ký
INSERT INTO internship_batches (id, name, short_name, reg_start, reg_end, intern_start, intern_end, status, note) VALUES
(1, 'Đợt thực tập tốt nghiệp Học kỳ I, 2026–2027', 'HK I, 2026–2027', '2026-12-01', '2026-12-31', '2027-01-05', '2027-05-05', 'OPEN',
 'Đăng ký từ 01/12/2026 đến hết 31/12/2026. Mỗi sinh viên chỉ được đăng ký một vị trí. Sau khi hết hạn, hệ thống tự đóng đợt để doanh nghiệp duyệt danh sách.'),
(2, 'Đợt thực tập tốt nghiệp Học kỳ II, 2025–2026', 'HK II, 2025–2026', '2025-12-01', '2026-01-15', '2026-01-20', '2026-05-20', 'COMPLETED',
 'Đợt thực tập học kỳ II năm học 2025–2026 đã hoàn tất tổng kết.');

-- 7. Vị trí tuyển dụng (6 đã duyệt + 1 bản nháp DN + 1 chờ Khoa duyệt)
INSERT INTO internship_positions
(id, company_id, batch_id, major_id, title, field_name, location, duration, period_text, mentor_name, quota, status, skills_text, description, responsibilities_text, requirements_text, submitted_date) VALUES
(1, 1, 1, 1, 'Kỹ sư Thiết kế Thủy lợi', 'Thiết kế thủy lợi', 'Hà Nội', '4 tháng', '20/01/2026 – 20/05/2026', 'ThS. Nguyễn Hoàng Long', 5, 'APPROVED',
 'AutoCAD,HEC-RAS,GIS',
 'Sinh viên tham gia nhóm thiết kế công trình thủy lợi, hỗ trợ lập bản vẽ và tính toán thủy lực dưới sự hướng dẫn của kỹ sư phụ trách.',
 'Hỗ trợ lập và rà soát bản vẽ thiết kế trên AutoCAD\nTính toán thủy lực cơ bản bằng HEC-RAS theo hướng dẫn\nTổng hợp số liệu khảo sát, thực đo phục vụ thiết kế\nViết báo cáo tuần và báo cáo tổng kết thực tập',
 'Sinh viên năm cuối ngành Công trình Thủy lợi hoặc ngành gần\nĐã hoàn thành học phần Thủy lực, Thủy văn công trình\nSử dụng được AutoCAD ở mức cơ bản\nBiết hoặc sẵn sàng tự học HEC-RAS trong 2 tuần đầu\nCó thể làm việc toàn thời gian tại Hà Nội, thứ Hai đến thứ Sáu',
 '2025-11-25'),

(2, 2, 1, 1, 'Thực tập sinh Quản lý Dự án', 'Quản lý dự án', 'Hà Nội', '3 tháng', '20/01/2026 – 20/04/2026', 'KS. Phạm Quang Minh', 8, 'APPROVED',
 'MS Project,AutoCAD,Tiếng Anh',
 'Hỗ trợ ban quản lý dự án theo dõi tiến độ thi công, lập kế hoạch nguồn lực và tổng hợp hồ sơ nghiệm thu.',
 'Cập nhật tiến độ hạng mục công trình trên MS Project\nTổng hợp biên bản họp giao ban và báo cáo tuần\nHỗ trợ kiểm tra hồ sơ bản vẽ hoàn công',
 'Sinh viên năm cuối ngành Công trình Thủy lợi hoặc Quản lý xây dựng\nSử dụng thành thạo Excel, Word và cơ bản MS Project\nĐọc hiểu tài liệu kỹ thuật tiếng Anh ở mức khá',
 '2025-11-26'),

(3, 3, 1, 3, 'Kỹ sư Khảo sát Địa chất', 'Khảo sát địa chất', 'TP. Hồ Chí Minh', '4 tháng', '20/01/2026 – 20/05/2026', 'ThS. Đỗ Văn Hùng', 3, 'APPROVED',
 'GIS,AutoCAD,PLAXIS',
 'Tham gia xử lý số liệu khảo sát địa chất công trình, lập mặt cắt địa tầng và tính toán ổn định nền móng.',
 'Xử lý số liệu khoan khảo sát địa chất\nVẽ trụ địa chất và mặt cắt địa tầng trên AutoCAD\nHỗ trợ mô phỏng ổn định mái dốc bằng PLAXIS',
 'Sinh viên năm cuối chuyên ngành Địa kỹ thuật hoặc Công trình\nĐã học Cơ học đất và Nền móng\nBiết sử dụng cơ bản AutoCAD, ưu tiên biết PLAXIS hoặc GIS',
 '2025-11-27'),

(4, 4, 1, 4, 'Thực tập sinh Quy hoạch Thủy lợi', 'Quy hoạch thủy lợi', 'Hà Nội', '3 tháng', '20/01/2026 – 20/04/2026', 'TS. Nguyễn Hải Đăng', 6, 'APPROVED',
 'ArcGIS,Excel,Phân tích số liệu',
 'Hỗ trợ thu thập, chuẩn hóa dữ liệu lưu vực sông và xây dựng bản đồ chuyên đề quy hoạch.',
 'Biên tập bản đồ chuyên đề lưu vực bằng ArcGIS\nThống kê và chuẩn hóa chuỗi số liệu khí tượng thủy văn\nTham gia viết báo cáo chuyên đề quy hoạch vùng',
 'Sinh viên năm cuối ngành Quy hoạch, Địa kỹ thuật hoặc Tài nguyên nước\nThành thạo Excel và sử dụng được ArcGIS cơ bản\nCẩn thận, có tư duy phân tích số liệu tốt',
 '2025-11-28'),

(5, 5, 1, 1, 'Kỹ sư Thi công Đê điều', 'Thi công đê điều', 'Hà Nội', '4 tháng', '20/01/2026 – 20/05/2026', 'KS. Trần Quốc Toản', 4, 'APPROVED',
 'AutoCAD,Đọc bản vẽ thi công',
 'Tham gia theo dõi thi công tu bổ đê điều, kiểm tra khối lượng vật tư và hỗ trợ giám sát hiện trường.',
 'Đọc hiểu bản vẽ thiết kế thi công đê kè\nHỗ trợ ghi nhật ký công trường và bóc tách khối lượng\nPhối hợp lập báo cáo tiến độ tuần',
 'Sinh viên năm cuối ngành Công trình Thủy lợi hoặc Xây dựng\nĐọc tốt bản vẽ AutoCAD và bản vẽ thi công\nSức khỏe tốt, sẵn sàng đi thực địa theo kế hoạch dự án',
 '2025-11-28'),

(6, 6, 1, 5, 'Thực tập sinh Môi trường Nước', 'Môi trường nước', 'Hà Nội', '3 tháng', '20/01/2026 – 20/04/2026', 'ThS. Lê Thị Hồng Nhung', 3, 'APPROVED',
 'MIKE FLOOD,Phân tích mẫu nước',
 'Hỗ trợ lấy mẫu, phân tích các chỉ tiêu chất lượng nước mặt và chạy mô hình lan truyền chất lượng nước.',
 'Hỗ trợ phân tích chỉ tiêu chất lượng nước trong phòng thí nghiệm\nTổng hợp số liệu quan trắc theo trạm và thời gian\nLàm quen mô hình thủy lực – môi trường MIKE FLOOD',
 'Sinh viên năm cuối ngành Kỹ thuật Môi trường hoặc Tài nguyên nước\nNắm vững kiến thức cơ bản về phân tích chất lượng nước\nChăm chỉ, tuân thủ nghiêm quy trình an toàn phòng thí nghiệm',
 '2025-11-29'),

(7, 1, 1, 1, 'Thực tập sinh Mô hình hóa Thủy văn', 'Thiết kế thủy lợi', 'Hà Nội', '3 tháng', '20/01/2026 – 20/04/2026', 'TS. Bùi Thế Anh', 2, 'DRAFT',
 'HEC-HMS,Python,GIS',
 'Xây dựng và hiệu chỉnh mô hình mưa – dòng chảy bằng HEC-HMS kết hợp xử lý dữ liệu bằng Python.',
 'Thu thập và làm sạch dữ liệu mưa – lưu lượng\nThiết lập mô hình HEC-HMS cho lưu vực nghiên cứu\nViết script Python hỗ trợ trực quan hóa kết quả',
 'Sinh viên năm cuối ngành Kỹ thuật tài nguyên nước hoặc Công trình Thủy lợi\nĐã học Thủy văn công trình\nBiết lập trình cơ bản bằng Python hoặc sẵn sàng học',
 '2025-12-08'),

(8, 7, 1, 1, 'Thực tập sinh Giám sát Thi công Kênh mương', 'Thi công đê điều', 'Nghệ An', '4 tháng', '20/01/2026 – 20/05/2026', 'KS. Hoàng Đức Thịnh', 4, 'PENDING',
 'AutoCAD,Giám sát thi công,Nghiệm thu khối lượng',
 'Sinh viên theo dõi thi công hệ thống kênh mương, ghi nhật ký công trường và hỗ trợ nghiệm thu khối lượng.',
 'Ghi nhật ký thi công và chụp ảnh hiện trường\nĐối chiếu khối lượng thực tế với bản vẽ\nHỗ trợ lập biên bản nghiệm thu',
 'Sinh viên năm cuối ngành Công trình Thủy lợi hoặc Xây dựng\nĐồng ý làm việc tại công trường ở Nghệ An trong suốt đợt thực tập\nĐọc được bản vẽ thi công',
 '2025-12-10');

-- 8. Hồ sơ đăng ký thực tập
INSERT INTO applications (id, student_id, position_id, batch_id, lecturer_id, status, registered_date) VALUES
(1, 1, 1, 1, 1, 'PENDING',  '2026-12-02'),
(2, 2, 1, 1, 1, 'APPROVED', '2026-12-02'),
(3, 3, 1, 1, 2, 'APPROVED', '2026-12-03'),
(4, 4, 1, 1, 2, 'PENDING',  '2026-12-06'),
(5, 5, 4, 1, 1, 'APPROVED', '2026-12-02'),
(6, 6, 2, 1, 1, 'APPROVED', '2026-12-03'),
(7, 7, 4, 1, 2, 'APPROVED', '2026-12-04'),
(8, 8, 6, 1, 1, 'APPROVED', '2026-12-01');

-- 9. Nhiệm vụ thực tập tại Viện KH Thủy lợi VN
INSERT INTO tasks (id, company_id, batch_id, position_id, title, description, requirements_text, deadline, status) VALUES
(1, 1, 1, 1, 'Báo cáo tuần 1 – Tìm hiểu tổng quan công trình',
 'Làm quen với công trình, quy trình làm việc của đơn vị và các hạng mục sinh viên sẽ tham gia.',
 'Giới thiệu tổng quan về Viện KH Thủy lợi VN\nMô tả thông số chính của công trình tham gia\nTrình bày kế hoạch thực tập theo tuần',
 '2026-12-05', 'CLOSED'),
(2, 1, 1, 1, 'Bài tập thiết kế đập tràn – AutoCAD',
 'Vẽ mặt cắt và mặt bằng đập tràn theo số liệu thiết kế do doanh nghiệp cung cấp.',
 'Thể hiện đầy đủ mặt cắt ngang và mặt bằng đập tràn trên AutoCAD\nGhi chú kích thước và cao trình mực nước\nXuất file DWG kèm PDF',
 '2026-12-08', 'CLOSED'),
(3, 1, 1, 1, 'Báo cáo tuần 2 – Quy trình kiểm tra chất lượng',
 'Tìm hiểu và trình bày quy trình kiểm tra chất lượng sản phẩm thiết kế tại đơn vị.',
 'Liệt kê các bước rà soát bản vẽ và thuyết minh\nPhân tích 2–3 lỗi kỹ thuật thường gặp\nĐề xuất checklist kiểm tra',
 '2026-12-20', 'OPEN'),
(4, 1, 1, 1, 'Bài thuyết trình – Đề xuất cải tiến quy trình',
 'Trình bày đề xuất cải tiến dựa trên quan sát trong hai tuần đầu thực tập.',
 'Chuẩn bị slide thuyết trình 8–10 trang\nNêu rõ vấn đề và giải pháp khả thi',
 '2026-12-27', 'UPCOMING'),
(5, 1, 1, 1, 'Báo cáo tổng kết thực tập (bản nháp)',
 'Bản nháp báo cáo tổng kết để giảng viên hướng dẫn góp ý trước khi hoàn thiện.',
 'Tổng hợp toàn bộ sản phẩm và kinh nghiệm thực tập\nTrình bày theo mẫu ĐH Thủy Lợi',
 '2027-01-10', 'UPCOMING');

-- 10. Bài nộp mẫu của sinh viên (chỉ thuộc SV đã APPROVED)
INSERT INTO submissions (id, task_id, student_id, file_name, file_path, student_note, company_feedback, status, submitted_at) VALUES
(1, 1, 2, 'BaoCaoTuan1_TranThiHuong.pdf', 'uploads/BaoCaoTuan1_TranThiHuong.pdf',
 'Em đã hoàn thành báo cáo tìm hiểu tổng quan công trình theo đúng đề cương.',
 'Báo cáo rõ ràng, nắm tốt cấu trúc đơn vị và hạng mục được phân công.', 'REVIEWED', '2026-12-04 14:30:00'),
(2, 2, 2, 'ThietKeDapTran_TranThiHuong.dwg', 'uploads/ThietKeDapTran_TranThiHuong.dwg',
 'Em gửi kèm bản vẽ mặt cắt đập tràn AutoCAD.',
 'Bản vẽ đúng tỷ lệ, cần bổ sung thêm ghi chú lớp bảo vệ mái hạ lưu.', 'REVIEWED', '2026-12-07 16:15:00'),
(3, 1, 3, 'BaoCaoTuan1_LeMinhQuan.pdf', 'uploads/BaoCaoTuan1_LeMinhQuan.pdf', 'Nộp báo cáo tuần 1.', NULL, 'SUBMITTED', '2026-12-04 11:00:00'),
(4, 2, 3, 'DapTran_LeMinhQuan.dwg', 'uploads/DapTran_LeMinhQuan.dwg', 'Nộp bài AutoCAD.', NULL, 'SUBMITTED', '2026-12-07 09:30:00'),
(5, 3, 3, 'BaoCaoTuan2_LeMinhQuan.pdf', 'uploads/BaoCaoTuan2_LeMinhQuan.pdf', 'Nộp báo cáo tuần 2.', NULL, 'SUBMITTED', '2026-12-08 15:00:00');

-- 11. Đánh giá & điểm số mẫu (chỉ thuộc SV đã APPROVED)
INSERT INTO evaluations
(id, student_id, batch_id, company_id, lecturer_id, score_attitude, score_technical, score_communication, score_creativity, score_deadline, company_score, company_comment, lecturer_score, lecturer_comment, final_score, rank_label) VALUES
(1, 2, 1, 1, 1, 8.0, 8.0, 8.0, 7.0, 8.0, 7.80,
 'Nắm bắt công việc nhanh, tích cực trao đổi cùng nhóm kỹ sư.', NULL, NULL, NULL, NULL),
(2, 3, 1, 1, 2, 9.0, 9.0, 9.0, 9.0, 9.0, 9.00,
 'Kỹ năng AutoCAD tốt, chủ động đề xuất giải pháp thiết kế hợp lý.', NULL, NULL, NULL, NULL),
(3, 5, 1, 4, 1, NULL, NULL, NULL, NULL, NULL, 8.20,
 'Chịu khó tìm tòi, hoàn thành tốt các hạng mục quy hoạch.', 8.50,
 'Báo cáo tổng kết trình bày khoa học, bảo vệ rõ ràng trước hội đồng.', 8.38, 'Giỏi'),
(4, 6, 1, 2, 1, NULL, NULL, NULL, NULL, NULL, 7.50,
 'Cẩn thận trong lập hồ sơ dự án, cần chủ động hơn khi họp nhóm.', 8.00,
 'Hoàn thành đầy đủ tiến độ và minh chứng hồ sơ thực tập.', 7.80, 'Khá'),
(5, 8, 1, 6, 1, NULL, NULL, NULL, NULL, NULL, 9.20,
 'Xuất sắc cả về chuyên môn lẫn tác phong làm việc.', 9.00,
 'Phân tích số liệu quan trắc tốt, đề xuất giải pháp có tính ứng dụng cao.', 9.08, 'Xuất sắc');

-- 12. Thông báo mẫu
INSERT INTO notifications (id, user_id, title, message, type, is_read) VALUES
(1, 8, 'Doanh nghiệp đã duyệt hồ sơ thực tập',
 'Viện Khoa học Thủy lợi Việt Nam đã tiếp nhận bạn vào vị trí Kỹ sư Thiết kế Thủy lợi.', 'APPROVAL', FALSE),
(2, 8, 'Doanh nghiệp đã cập nhật điểm đánh giá',
 'Viện KH Thủy lợi VN đã chấm điểm quá trình thực tập của bạn: 7.80/10.', 'EVALUATION', FALSE),
(3, 7, 'Hồ sơ đăng ký đang chờ duyệt',
 'Hồ sơ đăng ký vị trí Kỹ sư Thiết kế Thủy lợi của bạn đang chờ duyệt sau khi đóng đợt.', 'SYSTEM', FALSE),
(4, 2, 'Có 2 hồ sơ đăng ký đang chờ duyệt',
 'Nguyễn Văn An và Phạm Ngọc Lan đã đăng ký vị trí Kỹ sư Thiết kế Thủy lợi.', 'APPROVAL', FALSE),
(5, 1, 'Có vị trí tuyển dụng mới chờ Khoa duyệt',
 'Công ty CP Xây dựng Thủy lợi 4 vừa gửi duyệt vị trí Thực tập sinh Giám sát Thi công Kênh mương.', 'APPROVAL', FALSE);
