package vn.edu.tlu.gims.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.tlu.gims.entity.*;
import vn.edu.tlu.gims.entity.enums.*;
import vn.edu.tlu.gims.repository.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
public class DataInitializer implements CommandLineRunner {

    private final boolean seedEnabled;
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final MajorRepository majorRepository;
    private final CompanyRepository companyRepository;
    private final LecturerRepository lecturerRepository;
    private final StudentRepository studentRepository;
    private final InternshipBatchRepository batchRepository;
    private final InternshipPositionRepository positionRepository;
    private final ApplicationRepository applicationRepository;
    private final TaskRepository taskRepository;
    private final SubmissionRepository submissionRepository;
    private final EvaluationRepository evaluationRepository;

    public DataInitializer(
            @Value("${app.seed-demo-data:true}") boolean seedEnabled,
            PasswordEncoder passwordEncoder,
            UserRepository userRepository,
            MajorRepository majorRepository,
            CompanyRepository companyRepository,
            LecturerRepository lecturerRepository,
            StudentRepository studentRepository,
            InternshipBatchRepository batchRepository,
            InternshipPositionRepository positionRepository,
            ApplicationRepository applicationRepository,
            TaskRepository taskRepository,
            SubmissionRepository submissionRepository,
            EvaluationRepository evaluationRepository
    ) {
        this.seedEnabled = seedEnabled;
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
        this.majorRepository = majorRepository;
        this.companyRepository = companyRepository;
        this.lecturerRepository = lecturerRepository;
        this.studentRepository = studentRepository;
        this.batchRepository = batchRepository;
        this.positionRepository = positionRepository;
        this.applicationRepository = applicationRepository;
        this.taskRepository = taskRepository;
        this.submissionRepository = submissionRepository;
        this.evaluationRepository = evaluationRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedEnabled || userRepository.count() > 0) {
            return;
        }

        String staffHash = passwordEncoder.encode("123456");
        String studentHash = passwordEncoder.encode("sinhvien123");

        // 1. Chuyên ngành
        Major mCttl = majorRepository.save(new Major("CTTL", "Công trình Thủy lợi", "Thiết kế, thi công và quản lý công trình thủy lợi"));
        Major mXddd = majorRepository.save(new Major("XDDD", "Xây dựng DD & CN", "Xây dựng dân dụng và công nghiệp"));
        Major mDkt  = majorRepository.save(new Major("DKT",  "Địa kỹ thuật", "Khảo sát địa chất công trình và nền móng"));
        Major mQh   = majorRepository.save(new Major("QH",   "Quy hoạch", "Quy hoạch tài nguyên nước và lưu vực sông"));
        Major mMt   = majorRepository.save(new Major("MT",   "Môi trường", "Kỹ thuật môi trường nước và quan trắc"));

        // 2. Giảng viên / Khoa (mật khẩu: 123456)
        User uGv = new User("GV102", staffHash, "TS. Trần Thị Bình", "binh.tt@tlu.edu.vn", Role.GIANGVIEN);
        uGv.setPhone("0912345102");
        uGv = userRepository.save(uGv);
        Lecturer gvBinh = new Lecturer();
        gvBinh.setUser(uGv);
        gvBinh.setLecturerCode("GV102");
        gvBinh.setDegree("TS.");
        gvBinh.setDepartment("Khoa Công trình – Trường Đại học Thủy Lợi");
        gvBinh = lecturerRepository.save(gvBinh);

        // 3. Doanh nghiệp (mật khẩu: 123456)
        Company cVawr = createCompany("vienkhthuyloi", staffHash, "Viện Khoa học Thủy lợi Việt Nam", "Viện KH Thủy lợi VN",
                "171 Tây Sơn, Đống Đa, Hà Nội", "tuyendung@vawr.org.vn", "ThS. Nguyễn Hoàng Long", "02438522201", "https://vawr.org.vn");
        Company cEvn = createCompany("evnhanoi", staffHash, "Tập đoàn Điện lực Việt Nam (EVN)", "EVN Hà Nội",
                "11 Cửa Bắc, Ba Đình, Hà Nội", "hr@evn.com.vn", "KS. Phạm Quang Minh", "02466946789", "https://evn.com.vn");
        Company cHec2 = createCompany(null, staffHash, "Công ty CP Tư vấn Xây dựng Thủy lợi", "Tư vấn XD Thủy lợi",
                "Quận 1, TP. Hồ Chí Minh", "hr@hec2.com.vn", "ThS. Đỗ Văn Hùng", null, "https://hec2.com.vn");
        Company cTctl = createCompany("tongcucthuyloi", staffHash, "Tổng cục Thủy lợi", "Tổng cục Thủy lợi",
                "2 Ngọc Hà, Ba Đình, Hà Nội", "contact@tongcucthuyloi.gov.vn", "TS. Nguyễn Hải Đăng", "02437335701", "https://tongcucthuyloi.gov.vn");
        Company cBql = createCompany(null, staffHash, "Ban Quản lý Dự án Đê điều Trung ương", "BQL Đê điều TW",
                "Hà Nội", "info@dedieutw.gov.vn", "KS. Trần Quốc Toản", null, null);
        Company cCem = createCompany("quantracmt", staffHash, "Trung tâm Quan trắc Môi trường", "TT Quan trắc MT",
                "556 Nguyễn Văn Cừ, Hà Nội", "info@cem.gov.vn", "ThS. Lê Thị Hồng Nhung", "02435771816", "https://cem.gov.vn");
        Company cXd4 = createCompany("xdthuyloi4", staffHash, "Công ty CP Xây dựng Thủy lợi 4", "CP XD Thủy lợi 4",
                "TP. Vinh, Nghệ An", "hr@xdthuyloi4.vn", "KS. Hoàng Đức Thịnh", "02383842104", null);

        // 4. Sinh viên (username: tên không dấu viết liền, mật khẩu: sinhvien123)
        Student svAn    = createStudent("nguyenvanan", "2051060123", studentHash, "Nguyễn Văn An", "an.nv2051060123@e.tlu.edu.vn", "0981123123", mCttl, "64CTTL1", "3.30", InternStatus.IN_PROGRESS, "A", "AutoCAD, HEC-RAS, GIS", "Mong muốn thực tập thiết kế công trình thủy lợi và mô phỏng thủy lực thực tế.");
        Student svHuong = createStudent("tranthihuong", "2051060145", studentHash, "Trần Thị Hương", "huong.tt2051060145@e.tlu.edu.vn", "0982145145", mCttl, "64CTTL1", "3.40", InternStatus.IN_PROGRESS, "H", "AutoCAD, HEC-RAS, Excel", "Tập trung nâng cao kỹ năng tính toán thủy lực và đọc bản vẽ kỹ thuật.");
        Student svQuan  = createStudent("leminhquan", "2051060167", studentHash, "Lê Minh Quân", "quan.lm2051060167@e.tlu.edu.vn", "0983167167", mXddd, "64XDDD1", "3.10", InternStatus.IN_PROGRESS, "Q", "AutoCAD, Revit, MS Project", "Hướng tới vị trí kỹ sư thiết kế kết cấu và quản lý hồ sơ thi công.");
        Student svLan   = createStudent("phamngoclan", "2051060189", studentHash, "Phạm Ngọc Lan", "lan.pn2051060189@e.tlu.edu.vn", "0984189189", mCttl, "64CTTL2", "2.90", InternStatus.NEEDS_ATTENTION, "L", "AutoCAD, Word, Excel", "Rèn luyện kỹ năng lập hồ sơ thiết kế và báo cáo kỹ thuật tại doanh nghiệp.");
        Student svBinh  = createStudent("hoangvanbinh", "2051060201", studentHash, "Hoàng Văn Bình", "binh.hv2051060201@e.tlu.edu.vn", "0985201201", mDkt, "64DKT1", "3.20", InternStatus.IN_PROGRESS, "B", "PLAXIS, AutoCAD, GIS", "Định hướng khảo sát địa chất công trình và xử lý nền móng.");
        Student svCuc   = createStudent("vuthicuc", "2051060213", studentHash, "Vũ Thị Cúc", "cuc.vt2051060213@e.tlu.edu.vn", "0986213213", mCttl, "64CTTL2", "3.00", InternStatus.IN_PROGRESS, "C", "MS Project, Excel, AutoCAD", "Mong muốn học hỏi quy trình quản lý tiến độ và nghiệm thu dự án.");
        Student svTuan  = createStudent("dangminhtuan", "2051060225", studentHash, "Đặng Minh Tuấn", "tuan.dm2051060225@e.tlu.edu.vn", "0987225225", mQh, "64QH1", "2.80", InternStatus.NOT_STARTED, "T", "ArcGIS, Excel, Phân tích số liệu", "Tìm kiếm môi trường thực tập về quy hoạch lưu vực và tài nguyên nước.");
        Student svDieu  = createStudent("ngothidieu", "2051060237", studentHash, "Ngô Thị Diệu", "dieu.nt2051060237@e.tlu.edu.vn", "0988237237", mMt, "64MT1", "3.60", InternStatus.IN_PROGRESS, "D", "MIKE FLOOD, Phân tích mẫu nước, GIS", "Quan tâm đến quan trắc môi trường nước và mô phỏng chất lượng nước.");

        // 5. Đợt thực tập
        InternshipBatch bHk2 = new InternshipBatch();
        bHk2.setName("Đợt thực tập tốt nghiệp Học kỳ II, 2025–2026");
        bHk2.setShortName("HK II, 2025–2026");
        bHk2.setRegStart(LocalDate.of(2025, 12, 1));
        bHk2.setRegEnd(LocalDate.of(2026, 1, 15));
        bHk2.setInternStart(LocalDate.of(2026, 1, 20));
        bHk2.setInternEnd(LocalDate.of(2026, 5, 20));
        bHk2.setStatus(BatchStatus.OPEN);
        bHk2.setNote("Đăng ký từ 01/12/2025 đến hết 15/01/2026. Mỗi sinh viên chỉ được đăng ký một vị trí. Doanh nghiệp không phỏng vấn; sau khi hết hạn, Khoa và Doanh nghiệp duyệt danh sách.");
        bHk2 = batchRepository.save(bHk2);

        InternshipBatch bHk1 = new InternshipBatch();
        bHk1.setName("Đợt thực tập tốt nghiệp Học kỳ I, 2025–2026");
        bHk1.setShortName("HK I, 2025–2026");
        bHk1.setRegStart(LocalDate.of(2025, 8, 1));
        bHk1.setRegEnd(LocalDate.of(2025, 8, 31));
        bHk1.setInternStart(LocalDate.of(2025, 9, 8));
        bHk1.setInternEnd(LocalDate.of(2026, 1, 5));
        bHk1.setStatus(BatchStatus.COMPLETED);
        bHk1.setNote("Đợt thực tập học kỳ I năm học 2025–2026 đã hoàn tất tổng kết.");
        batchRepository.save(bHk1);

        // 6. Vị trí tuyển dụng (8 vị trí)
        InternshipPosition p1 = createPosition(cVawr, bHk2, mCttl, "Kỹ sư Thiết kế Thủy lợi", "Thiết kế thủy lợi", "Hà Nội",
                "4 tháng", "20/01/2026 – 20/05/2026", "ThS. Nguyễn Hoàng Long", 5, PositionStatus.APPROVED,
                "AutoCAD,HEC-RAS,GIS",
                "Sinh viên tham gia nhóm thiết kế công trình thủy lợi, hỗ trợ lập bản vẽ và tính toán thủy lực dưới sự hướng dẫn của kỹ sư phụ trách.",
                "Hỗ trợ lập và rà soát bản vẽ thiết kế trên AutoCAD\nTính toán thủy lực cơ bản bằng HEC-RAS theo hướng dẫn\nTổng hợp số liệu khảo sát, thực đo phục vụ thiết kế\nViết báo cáo tuần và báo cáo tổng kết thực tập",
                "Sinh viên năm cuối ngành Công trình Thủy lợi hoặc ngành gần\nĐã hoàn thành học phần Thủy lực, Thủy văn công trình\nSử dụng được AutoCAD ở mức cơ bản\nBiết hoặc sẵn sàng tự học HEC-RAS trong 2 tuần đầu\nCó thể làm việc toàn thời gian tại Hà Nội, thứ Hai đến thứ Sáu",
                LocalDate.of(2025, 11, 25));

        InternshipPosition p2 = createPosition(cEvn, bHk2, mCttl, "Thực tập sinh Quản lý Dự án", "Quản lý dự án", "Hà Nội",
                "3 tháng", "20/01/2026 – 20/04/2026", "KS. Phạm Quang Minh", 8, PositionStatus.APPROVED,
                "MS Project,AutoCAD,Tiếng Anh",
                "Hỗ trợ ban quản lý dự án theo dõi tiến độ thi công, lập kế hoạch nguồn lực và tổng hợp hồ sơ nghiệm thu.",
                "Cập nhật tiến độ hạng mục công trình trên MS Project\nTổng hợp biên bản họp giao ban và báo cáo tuần\nHỗ trợ kiểm tra hồ sơ bản vẽ hoàn công",
                "Sinh viên năm cuối ngành Công trình Thủy lợi hoặc Quản lý xây dựng\nSử dụng thành thạo Excel, Word và cơ bản MS Project\nĐọc hiểu tài liệu kỹ thuật tiếng Anh ở mức khá",
                LocalDate.of(2025, 11, 26));

        createPosition(cHec2, bHk2, mDkt, "Kỹ sư Khảo sát Địa chất", "Khảo sát địa chất", "TP. Hồ Chí Minh",
                "4 tháng", "20/01/2026 – 20/05/2026", "ThS. Đỗ Văn Hùng", 3, PositionStatus.APPROVED,
                "GIS,AutoCAD,PLAXIS",
                "Tham gia xử lý số liệu khảo sát địa chất công trình, lập mặt cắt địa tầng và tính toán ổn định nền móng.",
                "Xử lý số liệu khoan khảo sát địa chất\nVẽ trụ địa chất và mặt cắt địa tầng trên AutoCAD\nHỗ trợ mô phỏng ổn định mái dốc bằng PLAXIS",
                "Sinh viên năm cuối chuyên ngành Địa kỹ thuật hoặc Công trình\nĐã học Cơ học đất và Nền móng\nBiết sử dụng cơ bản AutoCAD, ưu tiên biết PLAXIS hoặc GIS",
                LocalDate.of(2025, 11, 27));

        InternshipPosition p4 = createPosition(cTctl, bHk2, mQh, "Thực tập sinh Quy hoạch Thủy lợi", "Quy hoạch thủy lợi", "Hà Nội",
                "3 tháng", "20/01/2026 – 20/04/2026", "TS. Nguyễn Hải Đăng", 6, PositionStatus.APPROVED,
                "ArcGIS,Excel,Phân tích số liệu",
                "Hỗ trợ thu thập, chuẩn hóa dữ liệu lưu vực sông và xây dựng bản đồ chuyên đề quy hoạch.",
                "Biên tập bản đồ chuyên đề lưu vực bằng ArcGIS\nThống kê và chuẩn hóa chuỗi số liệu khí tượng thủy văn\nTham gia viết báo cáo chuyên đề quy hoạch vùng",
                "Sinh viên năm cuối ngành Quy hoạch, Địa kỹ thuật hoặc Tài nguyên nước\nThành thạo Excel và sử dụng được ArcGIS cơ bản\nCẩn thận, có tư duy phân tích số liệu tốt",
                LocalDate.of(2025, 11, 28));

        createPosition(cBql, bHk2, mCttl, "Kỹ sư Thi công Đê điều", "Thi công đê điều", "Hà Nội",
                "4 tháng", "20/01/2026 – 20/05/2026", "KS. Trần Quốc Toản", 4, PositionStatus.APPROVED,
                "AutoCAD,Đọc bản vẽ thi công",
                "Tham gia theo dõi thi công tu bổ đê điều, kiểm tra khối lượng vật tư và hỗ trợ giám sát hiện trường.",
                "Đọc hiểu bản vẽ thiết kế thi công đê kè\nHỗ trợ ghi nhật ký công trường và bóc tách khối lượng\nPhối hợp lập báo cáo tiến độ tuần",
                "Sinh viên năm cuối ngành Công trình Thủy lợi hoặc Xây dựng\nĐọc tốt bản vẽ AutoCAD và bản vẽ thi công\nSức khỏe tốt, sẵn sàng đi thực địa theo kế hoạch dự án",
                LocalDate.of(2025, 11, 28));

        InternshipPosition p6 = createPosition(cCem, bHk2, mMt, "Thực tập sinh Môi trường Nước", "Môi trường nước", "Hà Nội",
                "3 tháng", "20/01/2026 – 20/04/2026", "ThS. Lê Thị Hồng Nhung", 3, PositionStatus.APPROVED,
                "MIKE FLOOD,Phân tích mẫu nước",
                "Hỗ trợ lấy mẫu, phân tích các chỉ tiêu chất lượng nước mặt và chạy mô hình lan truyền chất lượng nước.",
                "Hỗ trợ phân tích chỉ tiêu chất lượng nước trong phòng thí nghiệm\nTổng hợp số liệu quan trắc theo trạm và thời gian\nLàm quen mô hình thủy lực – môi trường MIKE FLOOD",
                "Sinh viên năm cuối ngành Kỹ thuật Môi trường hoặc Tài nguyên nước\nNắm vững kiến thức cơ bản về phân tích chất lượng nước\nChăm chỉ, tuân thủ nghiêm quy trình an toàn phòng thí nghiệm",
                LocalDate.of(2025, 11, 29));

        createPosition(cVawr, bHk2, mCttl, "Thực tập sinh Mô hình hóa Thủy văn", "Thiết kế thủy lợi", "Hà Nội",
                "3 tháng", "20/01/2026 – 20/04/2026", "TS. Bùi Thế Anh", 2, PositionStatus.DRAFT,
                "HEC-HMS,Python,GIS",
                "Xây dựng và hiệu chỉnh mô hình mưa – dòng chảy bằng HEC-HMS kết hợp xử lý dữ liệu bằng Python.",
                "Thu thập và làm sạch dữ liệu mưa – lưu lượng\nThiết lập mô hình HEC-HMS cho lưu vực nghiên cứu\nViết script Python hỗ trợ trực quan hóa kết quả",
                "Sinh viên năm cuối ngành Kỹ thuật tài nguyên nước hoặc Công trình Thủy lợi\nĐã học Thủy văn công trình\nBiết lập trình cơ bản bằng Python hoặc sẵn sàng học",
                LocalDate.of(2025, 12, 8));

        createPosition(cXd4, bHk2, mCttl, "Thực tập sinh Giám sát Thi công Kênh mương", "Thi công đê điều", "Nghệ An",
                "4 tháng", "20/01/2026 – 20/05/2026", "KS. Hoàng Đức Thịnh", 4, PositionStatus.PENDING,
                "AutoCAD,Giám sát thi công,Nghiệm thu khối lượng",
                "Sinh viên theo dõi thi công hệ thống kênh mương, ghi nhật ký công trường và hỗ trợ nghiệm thu khối lượng.",
                "Ghi nhật ký thi công và chụp ảnh hiện trường\nĐối chiếu khối lượng thực tế với bản vẽ\nHỗ trợ lập biên bản nghiệm thu",
                "Sinh viên năm cuối ngành Công trình Thủy lợi hoặc Xây dựng\nĐồng ý làm việc tại công trường ở Nghệ An trong suốt đợt thực tập\nĐọc được bản vẽ thi công",
                LocalDate.of(2025, 12, 10));

        // 7. Hồ sơ đăng ký (8 SV)
        createApplication(svAn, p1, bHk2, gvBinh, ApplicationStatus.PENDING, LocalDate.of(2025, 12, 2));
        createApplication(svHuong, p1, bHk2, gvBinh, ApplicationStatus.PENDING, LocalDate.of(2025, 12, 3));
        createApplication(svQuan, p1, bHk2, gvBinh, ApplicationStatus.PENDING, LocalDate.of(2025, 12, 4));
        createApplication(svLan, p1, bHk2, gvBinh, ApplicationStatus.PENDING, LocalDate.of(2025, 12, 6));
        createApplication(svBinh, p4, bHk2, gvBinh, ApplicationStatus.APPROVED, LocalDate.of(2025, 12, 2));
        createApplication(svCuc, p2, bHk2, gvBinh, ApplicationStatus.APPROVED, LocalDate.of(2025, 12, 5));
        createApplication(svTuan, p4, bHk2, gvBinh, ApplicationStatus.APPROVED, LocalDate.of(2025, 12, 7));
        createApplication(svDieu, p6, bHk2, gvBinh, ApplicationStatus.APPROVED, LocalDate.of(2025, 12, 1));

        // 8. Nhiệm vụ thực tập tại Viện KH Thủy lợi VN
        Task t1 = createTask(cVawr, bHk2, p1, "Báo cáo tuần 1 – Tìm hiểu tổng quan công trình",
                "Làm quen với công trình, quy trình làm việc của đơn vị và các hạng mục sinh viên sẽ tham gia.",
                "Giới thiệu tổng quan về Viện KH Thủy lợi VN\nMô tả thông số chính của công trình tham gia\nTrình bày kế hoạch thực tập theo tuần",
                LocalDate.of(2026, 1, 22), TaskStatus.CLOSED);
        Task t2 = createTask(cVawr, bHk2, p1, "Bài tập thiết kế đập tràn – AutoCAD",
                "Vẽ mặt cắt và mặt bằng đập tràn theo số liệu thiết kế do doanh nghiệp cung cấp.",
                "Thể hiện đầy đủ mặt cắt ngang và mặt bằng đập tràn trên AutoCAD\nGhi chú kích thước và cao trình mực nước\nXuất file DWG kèm PDF",
                LocalDate.of(2026, 1, 29), TaskStatus.CLOSED);
        Task t3 = createTask(cVawr, bHk2, p1, "Báo cáo tuần 2 – Quy trình kiểm tra chất lượng",
                "Tìm hiểu và trình bày quy trình kiểm tra chất lượng sản phẩm thiết kế tại đơn vị.",
                "Liệt kê các bước rà soát bản vẽ và thuyết minh\nPhân tích 2–3 lỗi kỹ thuật thường gặp\nĐề xuất checklist kiểm tra",
                LocalDate.of(2026, 2, 5), TaskStatus.OPEN);
        createTask(cVawr, bHk2, p1, "Bài thuyết trình – Đề xuất cải tiến quy trình",
                "Trình bày đề xuất cải tiến dựa trên quan sát trong hai tuần đầu thực tập.",
                "Chuẩn bị slide thuyết trình 8–10 trang\nNêu rõ vấn đề và giải pháp khả thi",
                LocalDate.of(2026, 2, 12), TaskStatus.UPCOMING);
        createTask(cVawr, bHk2, p1, "Báo cáo tổng kết thực tập (bản nháp)",
                "Bản nháp báo cáo tổng kết để giảng viên hướng dẫn góp ý trước khi hoàn thiện.",
                "Tổng hợp toàn bộ sản phẩm và kinh nghiệm thực tập\nTrình bày theo mẫu ĐH Thủy Lợi",
                LocalDate.of(2026, 2, 28), TaskStatus.UPCOMING);

        // 9. Bài nộp mẫu
        createSubmission(t1, svAn, "BaoCaoTuan1_NguyenVanAn.pdf", "uploads/BaoCaoTuan1_NguyenVanAn.pdf",
                "Em đã hoàn thành báo cáo tìm hiểu tổng quan công trình theo đúng đề cương.",
                "Báo cáo rõ ràng, nắm tốt cấu trúc đơn vị và hạng mục được phân công.",
                SubmissionStatus.REVIEWED, LocalDateTime.of(2026, 1, 20, 14, 30));
        createSubmission(t2, svAn, "ThietKeDapTran_AutoCAD_2051060123.dwg", "uploads/ThietKeDapTran_AutoCAD_2051060123.dwg",
                "Em gửi kèm file DWG và kiểm tra lại cao trình theo số liệu hướng dẫn.",
                "Bản vẽ đúng tỷ lệ, cần bổ sung thêm ghi chú lớp bảo vệ mái hạ lưu.",
                SubmissionStatus.REVIEWED, LocalDateTime.of(2026, 1, 28, 16, 15));
        createSubmission(t1, svHuong, "BaoCaoTuan1_TranThiHuong.pdf", "uploads/BaoCaoTuan1_TranThiHuong.pdf",
                "Nộp báo cáo tuần 1.", null, SubmissionStatus.SUBMITTED, LocalDateTime.of(2026, 1, 21, 10, 0));
        createSubmission(t1, svQuan, "BaoCaoTuan1_LeMinhQuan.pdf", "uploads/BaoCaoTuan1_LeMinhQuan.pdf",
                "Nộp báo cáo tuần 1.", null, SubmissionStatus.SUBMITTED, LocalDateTime.of(2026, 1, 21, 11, 0));
        createSubmission(t2, svQuan, "DapTran_LeMinhQuan.dwg", "uploads/DapTran_LeMinhQuan.dwg",
                "Nộp bài AutoCAD.", null, SubmissionStatus.SUBMITTED, LocalDateTime.of(2026, 1, 28, 9, 30));
        createSubmission(t3, svQuan, "BaoCaoTuan2_LeMinhQuan.pdf", "uploads/BaoCaoTuan2_LeMinhQuan.pdf",
                "Nộp báo cáo tuần 2.", null, SubmissionStatus.SUBMITTED, LocalDateTime.of(2026, 2, 3, 15, 0));

        // 10. Đánh giá & Điểm mẫu
        createEvaluation(svAn, bHk2, cVawr, gvBinh, "9.0", "8.0", "8.5", "8.0", "9.0", "8.50",
                "Sinh viên có thái độ học tập tốt, chịu khó học hỏi và hoàn thành công việc được giao đúng hạn. Cần cải thiện thêm về kỹ năng làm việc nhóm và khả năng trình bày kết quả.",
                null, null, null);
        createEvaluation(svHuong, bHk2, cVawr, gvBinh, "8.0", "8.0", "8.0", "7.0", "8.0", "7.80",
                "Nắm bắt công việc nhanh, tích cực trao đổi cùng nhóm kỹ sư.", null, null, null);
        createEvaluation(svQuan, bHk2, cVawr, gvBinh, "9.0", "9.0", "9.0", "9.0", "9.0", "9.00",
                "Kỹ năng AutoCAD tốt, chủ động đề xuất giải pháp thiết kế hợp lý.", null, null, null);
        createEvaluation(svBinh, bHk2, cTctl, gvBinh, null, null, null, null, null, "8.20",
                "Chịu khó tìm tòi, hoàn thành tốt các hạng mục quy hoạch.", "8.50", "8.38", "Giỏi");
        createEvaluation(svCuc, bHk2, cEvn, gvBinh, null, null, null, null, null, "7.50",
                "Cẩn thận trong lập hồ sơ dự án, cần chủ động hơn khi họp nhóm.", "8.00", "7.80", "Khá");
        createEvaluation(svDieu, bHk2, cCem, gvBinh, null, null, null, null, null, "9.20",
                "Xuất sắc cả về chuyên môn lẫn tác phong làm việc.", "9.00", "9.08", "Xuất sắc");
    }

    private Company createCompany(String username, String hash, String name, String shortName,
                                  String address, String email, String rep, String phone, String website) {
        User u = null;
        if (username != null) {
            User newUser = new User(username, hash, name, email, Role.DOANHNGHIEP);
            newUser.setPhone(phone);
            u = userRepository.save(newUser);
        }
        Company c = new Company();
        c.setUser(u);
        c.setName(name);
        c.setShortName(shortName);
        c.setAddress(address);
        c.setWebsite(website);
        c.setContactEmail(email);
        c.setRepresentative(rep);
        c.setApproved(true);
        return companyRepository.save(c);
    }

    private Student createStudent(String username, String studentCode, String hash, String fullName,
                                  String email, String phone, Major major, String className, String gpa,
                                  InternStatus status, String avatar, String skillsText, String bio) {
        User newUser = new User(username, hash, fullName, email, Role.SINHVIEN);
        newUser.setPhone(phone);
        User u = userRepository.save(newUser);
        Student s = new Student();
        s.setUser(u);
        s.setStudentCode(studentCode);
        s.setMajor(major);
        s.setClassName(className);
        s.setGpa(new BigDecimal(gpa));
        s.setInternStatus(status);
        s.setAvatarLetter(avatar);
        s.setSkillsText(skillsText);
        s.setBio(bio);
        return studentRepository.save(s);
    }

    private InternshipPosition createPosition(Company company, InternshipBatch batch, Major major,
                                              String title, String field, String location, String duration,
                                              String period, String mentor, int quota, PositionStatus status,
                                              String skills, String desc, String resp, String req, LocalDate submittedDate) {
        InternshipPosition p = new InternshipPosition();
        p.setCompany(company);
        p.setBatch(batch);
        p.setMajor(major);
        p.setTitle(title);
        p.setFieldName(field);
        p.setLocation(location);
        p.setDuration(duration);
        p.setPeriodText(period);
        p.setMentorName(mentor);
        p.setQuota(quota);
        p.setStatus(status);
        p.setSkillsText(skills);
        p.setDescription(desc);
        p.setResponsibilitiesText(resp);
        p.setRequirementsText(req);
        p.setSubmittedDate(submittedDate);
        return positionRepository.save(p);
    }

    private void createApplication(Student student, InternshipPosition pos, InternshipBatch batch,
                                   Lecturer lecturer, ApplicationStatus status, LocalDate regDate) {
        Application app = new Application();
        app.setStudent(student);
        app.setPosition(pos);
        app.setBatch(batch);
        app.setLecturer(lecturer);
        app.setStatus(status);
        app.setRegisteredDate(regDate);
        applicationRepository.save(app);
    }

    private Task createTask(Company company, InternshipBatch batch, InternshipPosition pos,
                            String title, String desc, String req, LocalDate deadline, TaskStatus status) {
        Task t = new Task();
        t.setCompany(company);
        t.setBatch(batch);
        t.setPosition(pos);
        t.setTitle(title);
        t.setDescription(desc);
        t.setRequirementsText(req);
        t.setDeadline(deadline);
        t.setStatus(status);
        return taskRepository.save(t);
    }

    private void createSubmission(Task task, Student student, String fileName, String filePath,
                                  String note, String feedback, SubmissionStatus status, LocalDateTime at) {
        Submission sub = new Submission();
        sub.setTask(task);
        sub.setStudent(student);
        sub.setFileName(fileName);
        sub.setFilePath(filePath);
        sub.setStudentNote(note);
        sub.setCompanyFeedback(feedback);
        sub.setStatus(status);
        sub.setSubmittedAt(at);
        submissionRepository.save(sub);
    }

    private void createEvaluation(Student student, InternshipBatch batch, Company company, Lecturer lecturer,
                                  String s1, String s2, String s3, String s4, String s5, String companyScore,
                                  String companyComment, String lecturerScore, String finalScore, String rankLabel) {
        Evaluation e = new Evaluation();
        e.setStudent(student);
        e.setBatch(batch);
        e.setCompany(company);
        e.setLecturer(lecturer);
        if (s1 != null) e.setScoreAttitude(new BigDecimal(s1));
        if (s2 != null) e.setScoreTechnical(new BigDecimal(s2));
        if (s3 != null) e.setScoreCommunication(new BigDecimal(s3));
        if (s4 != null) e.setScoreCreativity(new BigDecimal(s4));
        if (s5 != null) e.setScoreDeadline(new BigDecimal(s5));
        if (companyScore != null) e.setCompanyScore(new BigDecimal(companyScore));
        e.setCompanyComment(companyComment);
        if (lecturerScore != null) e.setLecturerScore(new BigDecimal(lecturerScore));
        if (finalScore != null) e.setFinalScore(new BigDecimal(finalScore));
        e.setRankLabel(rankLabel);
        evaluationRepository.save(e);
    }
}
