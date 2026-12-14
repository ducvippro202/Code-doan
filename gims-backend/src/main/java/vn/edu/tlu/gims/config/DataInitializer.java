package vn.edu.tlu.gims.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.tlu.gims.entity.*;
import vn.edu.tlu.gims.entity.enums.*;
import vn.edu.tlu.gims.repository.*;
import vn.edu.tlu.gims.service.ReportExportService;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final DateTimeFormatter VN_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final boolean seedEnabled;
    private final Path uploadRoot;
    private final String initAdminUsername;
    private final String initAdminPassword;
    private final String initAdminFullName;
    private final String initAdminEmail;
    private final String initAdminPhone;
    private final String initAdminDepartment;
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
    private final NotificationRepository notificationRepository;
    private final ReportExportService reportExportService;

    public DataInitializer(
            @Value("${app.seed-demo-data:false}") boolean seedEnabled,
            @Value("${app.upload-dir:./uploads}") String uploadDir,
            @Value("${app.init-admin.username:GV102}") String initAdminUsername,
            @Value("${app.init-admin.password:123456}") String initAdminPassword,
            @Value("${app.init-admin.full-name:TS. Trần Thị Bình}") String initAdminFullName,
            @Value("${app.init-admin.email:binh.tt@tlu.edu.vn}") String initAdminEmail,
            @Value("${app.init-admin.phone:0912345102}") String initAdminPhone,
            @Value("${app.init-admin.department:Khoa Công nghệ thông tin – Trường Đại học Thủy Lợi}") String initAdminDepartment,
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
            EvaluationRepository evaluationRepository,
            NotificationRepository notificationRepository,
            ReportExportService reportExportService
    ) {
        this.seedEnabled = seedEnabled;
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.initAdminUsername = initAdminUsername;
        this.initAdminPassword = initAdminPassword;
        this.initAdminFullName = initAdminFullName;
        this.initAdminEmail = initAdminEmail;
        this.initAdminPhone = initAdminPhone;
        this.initAdminDepartment = initAdminDepartment;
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
        this.notificationRepository = notificationRepository;
        this.reportExportService = reportExportService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        // 1. Khởi tạo tối thiểu bắt buộc (luôn chạy kể cả khi tắt dữ liệu mẫu):
        //    - Duy nhất ngành Công nghệ thông tin (CNTT)
        //    - Tài khoản Khoa ban đầu (mặc định GV102) + 8 tài khoản giảng viên Khoa CNTT (email @tlu.edu.vn)
        Major mCntt = ensureDefaultMajor();
        Lecturer gvBinh = ensureInitialFacultyAccount();

        if (!seedEnabled) {
            ensureDepartmentLecturers();
            log.info("GIMS chạy ở chế độ sạch (SEED_DEMO_DATA=false): đã sẵn sàng ngành '{}', tài khoản Khoa '{}' và danh sách giảng viên Khoa CNTT.",
                    mCntt.getName(), initAdminUsername);
            return;
        }
        if (studentRepository.count() > 0) {
            ensureDepartmentLecturers();
            ensureDemoSubmissionFiles();
            return;
        }

        User uGv = gvBinh.getUser();
        String staffHash = passwordEncoder.encode("123456");
        String studentHash = passwordEncoder.encode("sinhvien123");

        Major mCttl = mCntt;
        Major mXddd = mCntt;
        Major mDkt  = mCntt;
        Major mQh   = mCntt;
        Major mMt   = mCntt;

        User uGv2 = new User("GV105", staffHash, "ThS. Phạm Văn Cường", "cuong.pv@tlu.edu.vn", Role.GIANGVIEN);
        uGv2.setPhone("0912345105");
        uGv2 = userRepository.save(uGv2);
        Lecturer gvCuong = new Lecturer();
        gvCuong.setUser(uGv2);
        gvCuong.setLecturerCode("GV105");
        gvCuong.setDegree("ThS.");
        gvCuong.setDepartment("Khoa Công nghệ thông tin – Trường Đại học Thủy Lợi");
        gvCuong.setApproved(true);
        gvCuong = lecturerRepository.save(gvCuong);

        // Khởi tạo thêm 8 tài khoản giảng viên Khoa CNTT (email @tlu.edu.vn, mật khẩu mặc định 123456)
        ensureDepartmentLecturers();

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
        Student svAn    = createStudent("nguyenvanan", "2051060123", studentHash, "Nguyễn Văn An", "an.nv2051060123@e.tlu.edu.vn", "0981123123", mCttl, "64CTTL1", "3.30", InternStatus.NOT_STARTED, "A", "AutoCAD, HEC-RAS, GIS", "Mong muốn thực tập thiết kế công trình thủy lợi và mô phỏng thủy lực thực tế.");
        Student svHuong = createStudent("tranthihuong", "2051060145", studentHash, "Trần Thị Hương", "huong.tt2051060145@e.tlu.edu.vn", "0982145145", mCttl, "64CTTL1", "3.40", InternStatus.IN_PROGRESS, "H", "AutoCAD, HEC-RAS, Excel", "Tập trung nâng cao kỹ năng tính toán thủy lực và đọc bản vẽ kỹ thuật.");
        Student svQuan  = createStudent("leminhquan", "2051060167", studentHash, "Lê Minh Quân", "quan.lm2051060167@e.tlu.edu.vn", "0983167167", mXddd, "64XDDD1", "3.10", InternStatus.IN_PROGRESS, "Q", "AutoCAD, Revit, MS Project", "Hướng tới vị trí kỹ sư thiết kế kết cấu và quản lý hồ sơ thi công.");
        Student svLan   = createStudent("phamngoclan", "2051060189", studentHash, "Phạm Ngọc Lan", "lan.pn2051060189@e.tlu.edu.vn", "0984189189", mCttl, "64CTTL2", "2.90", InternStatus.NOT_STARTED, "L", "AutoCAD, Word, Excel", "Rèn luyện kỹ năng lập hồ sơ thiết kế và báo cáo kỹ thuật tại doanh nghiệp.");
        Student svBinh  = createStudent("hoangvanbinh", "2051060201", studentHash, "Hoàng Văn Bình", "binh.hv2051060201@e.tlu.edu.vn", "0985201201", mDkt, "64DKT1", "3.20", InternStatus.COMPLETED, "B", "PLAXIS, AutoCAD, GIS", "Định hướng khảo sát địa chất công trình và xử lý nền móng.");
        Student svCuc   = createStudent("vuthicuc", "2051060213", studentHash, "Vũ Thị Cúc", "cuc.vt2051060213@e.tlu.edu.vn", "0986213213", mCttl, "64CTTL2", "3.00", InternStatus.COMPLETED, "C", "MS Project, Excel, AutoCAD", "Mong muốn học hỏi quy trình quản lý tiến độ và nghiệm thu dự án.");
        Student svTuan  = createStudent("dangminhtuan", "2051060225", studentHash, "Đặng Minh Tuấn", "tuan.dm2051060225@e.tlu.edu.vn", "0987225225", mQh, "64QH1", "2.80", InternStatus.NEEDS_ATTENTION, "T", "ArcGIS, Excel, Phân tích số liệu", "Tìm kiếm môi trường thực tập về quy hoạch lưu vực và tài nguyên nước.");
        Student svDieu  = createStudent("ngothidieu", "2051060237", studentHash, "Ngô Thị Diệu", "dieu.nt2051060237@e.tlu.edu.vn", "0988237237", mMt, "64MT1", "3.60", InternStatus.COMPLETED, "D", "MIKE FLOOD, Phân tích mẫu nước, GIS", "Quan tâm đến quan trắc môi trường nước và mô phỏng chất lượng nước.");

        // 5. Đợt thực tập (tính ngày động theo ngày hiện hành để đợt mở luôn hợp lệ)
        LocalDate today = LocalDate.now();
        LocalDate regStart = today.minusDays(7);
        LocalDate regEnd = today.plusDays(14);
        LocalDate internStart = regEnd.plusDays(5);
        LocalDate internEnd = internStart.plusMonths(4);
        String period4m = internStart.format(VN_DATE) + " – " + internEnd.format(VN_DATE);
        String period3m = internStart.format(VN_DATE) + " – " + internStart.plusMonths(3).format(VN_DATE);

        InternshipBatch bHk2 = new InternshipBatch();
        bHk2.setName("Đợt thực tập tốt nghiệp Học kỳ I, 2026–2027");
        bHk2.setShortName("HK I, 2026–2027");
        bHk2.setRegStart(regStart);
        bHk2.setRegEnd(regEnd);
        bHk2.setInternStart(internStart);
        bHk2.setInternEnd(internEnd);
        bHk2.setStatus(BatchStatus.OPEN);
        bHk2.setNote("Đăng ký từ " + regStart.format(VN_DATE) + " đến hết " + regEnd.format(VN_DATE)
                + ". Mỗi sinh viên chỉ được đăng ký một vị trí. Sau khi hết hạn, hệ thống tự đóng đợt để doanh nghiệp duyệt danh sách.");
        bHk2 = batchRepository.save(bHk2);

        InternshipBatch bHk1 = new InternshipBatch();
        bHk1.setName("Đợt thực tập tốt nghiệp Học kỳ II, 2025–2026");
        bHk1.setShortName("HK II, 2025–2026");
        bHk1.setRegStart(LocalDate.of(2025, 12, 1));
        bHk1.setRegEnd(LocalDate.of(2026, 1, 15));
        bHk1.setInternStart(LocalDate.of(2026, 1, 20));
        bHk1.setInternEnd(LocalDate.of(2026, 5, 20));
        bHk1.setStatus(BatchStatus.COMPLETED);
        bHk1.setNote("Đợt thực tập học kỳ II năm học 2025–2026 đã hoàn tất tổng kết.");
        batchRepository.save(bHk1);

        // 6. Vị trí tuyển dụng (8 vị trí thuộc đợt hiện hành)
        InternshipPosition p1 = createPosition(cVawr, bHk2, mCttl, "Kỹ sư Thiết kế Thủy lợi", "Thiết kế thủy lợi", "Hà Nội",
                "4 tháng", period4m, "ThS. Nguyễn Hoàng Long", 5, PositionStatus.APPROVED,
                "AutoCAD,HEC-RAS,GIS",
                "Sinh viên tham gia nhóm thiết kế công trình thủy lợi, hỗ trợ lập bản vẽ và tính toán thủy lực dưới sự hướng dẫn của kỹ sư phụ trách.",
                "Hỗ trợ lập và rà soát bản vẽ thiết kế trên AutoCAD\nTính toán thủy lực cơ bản bằng HEC-RAS theo hướng dẫn\nTổng hợp số liệu khảo sát, thực đo phục vụ thiết kế\nViết báo cáo tuần và báo cáo tổng kết thực tập",
                "Sinh viên năm cuối ngành Công trình Thủy lợi hoặc ngành gần\nĐã hoàn thành học phần Thủy lực, Thủy văn công trình\nSử dụng được AutoCAD ở mức cơ bản\nBiết hoặc sẵn sàng tự học HEC-RAS trong 2 tuần đầu\nCó thể làm việc toàn thời gian tại Hà Nội, thứ Hai đến thứ Sáu",
                today.minusDays(12));

        InternshipPosition p2 = createPosition(cEvn, bHk2, mCttl, "Thực tập sinh Quản lý Dự án", "Quản lý dự án", "Hà Nội",
                "3 tháng", period3m, "KS. Phạm Quang Minh", 8, PositionStatus.APPROVED,
                "MS Project,AutoCAD,Tiếng Anh",
                "Hỗ trợ ban quản lý dự án theo dõi tiến độ thi công, lập kế hoạch nguồn lực và tổng hợp hồ sơ nghiệm thu.",
                "Cập nhật tiến độ hạng mục công trình trên MS Project\nTổng hợp biên bản họp giao ban và báo cáo tuần\nHỗ trợ kiểm tra hồ sơ bản vẽ hoàn công",
                "Sinh viên năm cuối ngành Công trình Thủy lợi hoặc Quản lý xây dựng\nSử dụng thành thạo Excel, Word và cơ bản MS Project\nĐọc hiểu tài liệu kỹ thuật tiếng Anh ở mức khá",
                today.minusDays(11));

        createPosition(cHec2, bHk2, mDkt, "Kỹ sư Khảo sát Địa chất", "Khảo sát địa chất", "TP. Hồ Chí Minh",
                "4 tháng", period4m, "ThS. Đỗ Văn Hùng", 3, PositionStatus.APPROVED,
                "GIS,AutoCAD,PLAXIS",
                "Tham gia xử lý số liệu khảo sát địa chất công trình, lập mặt cắt địa tầng và tính toán ổn định nền móng.",
                "Xử lý số liệu khoan khảo sát địa chất\nVẽ trụ địa chất và mặt cắt địa tầng trên AutoCAD\nHỗ trợ mô phỏng ổn định mái dốc bằng PLAXIS",
                "Sinh viên năm cuối chuyên ngành Địa kỹ thuật hoặc Công trình\nĐã học Cơ học đất và Nền móng\nBiết sử dụng cơ bản AutoCAD, ưu tiên biết PLAXIS hoặc GIS",
                today.minusDays(10));

        InternshipPosition p4 = createPosition(cTctl, bHk2, mQh, "Thực tập sinh Quy hoạch Thủy lợi", "Quy hoạch thủy lợi", "Hà Nội",
                "3 tháng", period3m, "TS. Nguyễn Hải Đăng", 6, PositionStatus.APPROVED,
                "ArcGIS,Excel,Phân tích số liệu",
                "Hỗ trợ thu thập, chuẩn hóa dữ liệu lưu vực sông và xây dựng bản đồ chuyên đề quy hoạch.",
                "Biên tập bản đồ chuyên đề lưu vực bằng ArcGIS\nThống kê và chuẩn hóa chuỗi số liệu khí tượng thủy văn\nTham gia viết báo cáo chuyên đề quy hoạch vùng",
                "Sinh viên năm cuối ngành Quy hoạch, Địa kỹ thuật hoặc Tài nguyên nước\nThành thạo Excel và sử dụng được ArcGIS cơ bản\nCẩn thận, có tư duy phân tích số liệu tốt",
                today.minusDays(9));

        createPosition(cBql, bHk2, mCttl, "Kỹ sư Thi công Đê điều", "Thi công đê điều", "Hà Nội",
                "4 tháng", period4m, "KS. Trần Quốc Toản", 4, PositionStatus.APPROVED,
                "AutoCAD,Đọc bản vẽ thi công",
                "Tham gia theo dõi thi công tu bổ đê điều, kiểm tra khối lượng vật tư và hỗ trợ giám sát hiện trường.",
                "Đọc hiểu bản vẽ thiết kế thi công đê kè\nHỗ trợ ghi nhật ký công trường và bóc tách khối lượng\nPhối hợp lập báo cáo tiến độ tuần",
                "Sinh viên năm cuối ngành Công trình Thủy lợi hoặc Xây dựng\nĐọc tốt bản vẽ AutoCAD và bản vẽ thi công\nSức khỏe tốt, sẵn sàng đi thực địa theo kế hoạch dự án",
                today.minusDays(9));

        InternshipPosition p6 = createPosition(cCem, bHk2, mMt, "Thực tập sinh Môi trường Nước", "Môi trường nước", "Hà Nội",
                "3 tháng", period3m, "ThS. Lê Thị Hồng Nhung", 3, PositionStatus.APPROVED,
                "MIKE FLOOD,Phân tích mẫu nước",
                "Hỗ trợ lấy mẫu, phân tích các chỉ tiêu chất lượng nước mặt và chạy mô hình lan truyền chất lượng nước.",
                "Hỗ trợ phân tích chỉ tiêu chất lượng nước trong phòng thí nghiệm\nTổng hợp số liệu quan trắc theo trạm và thời gian\nLàm quen mô hình thủy lực – môi trường MIKE FLOOD",
                "Sinh viên năm cuối ngành Kỹ thuật Môi trường hoặc Tài nguyên nước\nNắm vững kiến thức cơ bản về phân tích chất lượng nước\nChăm chỉ, tuân thủ nghiêm quy trình an toàn phòng thí nghiệm",
                today.minusDays(8));

        createPosition(cVawr, bHk2, mCttl, "Thực tập sinh Mô hình hóa Thủy văn", "Thiết kế thủy lợi", "Hà Nội",
                "3 tháng", period3m, "TS. Bùi Thế Anh", 2, PositionStatus.DRAFT,
                "HEC-HMS,Python,GIS",
                "Xây dựng và hiệu chỉnh mô hình mưa – dòng chảy bằng HEC-HMS kết hợp xử lý dữ liệu bằng Python.",
                "Thu thập và làm sạch dữ liệu mưa – lưu lượng\nThiết lập mô hình HEC-HMS cho lưu vực nghiên cứu\nViết script Python hỗ trợ trực quan hóa kết quả",
                "Sinh viên năm cuối ngành Kỹ thuật tài nguyên nước hoặc Công trình Thủy lợi\nĐã học Thủy văn công trình\nBiết lập trình cơ bản bằng Python hoặc sẵn sàng học",
                today.minusDays(3));

        createPosition(cXd4, bHk2, mCttl, "Thực tập sinh Giám sát Thi công Kênh mương", "Thi công đê điều", "Nghệ An",
                "4 tháng", period4m, "KS. Hoàng Đức Thịnh", 4, PositionStatus.PENDING,
                "AutoCAD,Giám sát thi công,Nghiệm thu khối lượng",
                "Sinh viên theo dõi thi công hệ thống kênh mương, ghi nhật ký công trường và hỗ trợ nghiệm thu khối lượng.",
                "Ghi nhật ký thi công và chụp ảnh hiện trường\nĐối chiếu khối lượng thực tế với bản vẽ\nHỗ trợ lập biên bản nghiệm thu",
                "Sinh viên năm cuối ngành Công trình Thủy lợi hoặc Xây dựng\nĐồng ý làm việc tại công trường ở Nghệ An trong suốt đợt thực tập\nĐọc được bản vẽ thi công",
                today.minusDays(2));

        // 7. Hồ sơ đăng ký (8 SV): 2 SV PENDING (chưa có bài nộp/điểm), 6 SV APPROVED nhất quán
        createApplication(svAn, p1, bHk2, gvBinh, ApplicationStatus.PENDING, today.minusDays(5));
        createApplication(svHuong, p1, bHk2, gvBinh, ApplicationStatus.APPROVED, today.minusDays(6));
        createApplication(svQuan, p1, bHk2, gvCuong, ApplicationStatus.APPROVED, today.minusDays(6));
        createApplication(svLan, p1, bHk2, gvCuong, ApplicationStatus.PENDING, today.minusDays(2));
        createApplication(svBinh, p4, bHk2, gvBinh, ApplicationStatus.APPROVED, today.minusDays(6));
        createApplication(svCuc, p2, bHk2, gvBinh, ApplicationStatus.APPROVED, today.minusDays(5));
        createApplication(svTuan, p4, bHk2, gvCuong, ApplicationStatus.APPROVED, today.minusDays(4));
        createApplication(svDieu, p6, bHk2, gvBinh, ApplicationStatus.APPROVED, today.minusDays(6));

        // 8. Nhiệm vụ thực tập tại Viện KH Thủy lợi VN
        Task t1 = createTask(cVawr, bHk2, p1, "Báo cáo tuần 1 – Tìm hiểu tổng quan công trình",
                "Làm quen với công trình, quy trình làm việc của đơn vị và các hạng mục sinh viên sẽ tham gia.",
                "Giới thiệu tổng quan về Viện KH Thủy lợi VN\nMô tả thông số chính của công trình tham gia\nTrình bày kế hoạch thực tập theo tuần",
                today.minusDays(10), TaskStatus.CLOSED);
        Task t2 = createTask(cVawr, bHk2, p1, "Bài tập thiết kế đập tràn – AutoCAD",
                "Vẽ mặt cắt và mặt bằng đập tràn theo số liệu thiết kế do doanh nghiệp cung cấp.",
                "Thể hiện đầy đủ mặt cắt ngang và mặt bằng đập tràn trên AutoCAD\nGhi chú kích thước và cao trình mực nước\nXuất file DWG kèm PDF",
                today.minusDays(3), TaskStatus.CLOSED);
        Task t3 = createTask(cVawr, bHk2, p1, "Báo cáo tuần 2 – Quy trình kiểm tra chất lượng",
                "Tìm hiểu và trình bày quy trình kiểm tra chất lượng sản phẩm thiết kế tại đơn vị.",
                "Liệt kê các bước rà soát bản vẽ và thuyết minh\nPhân tích 2–3 lỗi kỹ thuật thường gặp\nĐề xuất checklist kiểm tra",
                today.plusDays(7), TaskStatus.OPEN);
        createTask(cVawr, bHk2, p1, "Bài thuyết trình – Đề xuất cải tiến quy trình",
                "Trình bày đề xuất cải tiến dựa trên quan sát trong hai tuần đầu thực tập.",
                "Chuẩn bị slide thuyết trình 8–10 trang\nNêu rõ vấn đề và giải pháp khả thi",
                today.plusDays(14), TaskStatus.UPCOMING);
        createTask(cVawr, bHk2, p1, "Báo cáo tổng kết thực tập (bản nháp)",
                "Bản nháp báo cáo tổng kết để giảng viên hướng dẫn góp ý trước khi hoàn thiện.",
                "Tổng hợp toàn bộ sản phẩm và kinh nghiệm thực tập\nTrình bày theo mẫu ĐH Thủy Lợi",
                today.plusDays(28), TaskStatus.UPCOMING);

        // 9. Bài nộp mẫu (chỉ thuộc các SV đã APPROVED tại Viện KH Thủy lợi VN)
        createSubmission(t1, svHuong, "BaoCaoTuan1_TranThiHuong.pdf", "uploads/BaoCaoTuan1_TranThiHuong.pdf",
                "Em đã hoàn thành báo cáo tìm hiểu tổng quan công trình theo đúng đề cương.",
                "Báo cáo rõ ràng, nắm tốt cấu trúc đơn vị và hạng mục được phân công.",
                SubmissionStatus.REVIEWED, LocalDateTime.now().minusDays(11));
        createSubmission(t2, svHuong, "ThietKeDapTran_TranThiHuong.dwg", "uploads/ThietKeDapTran_TranThiHuong.dwg",
                "Em gửi kèm bản vẽ mặt cắt đập tràn AutoCAD.",
                "Bản vẽ đúng tỷ lệ, cần bổ sung thêm ghi chú lớp bảo vệ mái hạ lưu.",
                SubmissionStatus.REVIEWED, LocalDateTime.now().minusDays(4));
        createSubmission(t1, svQuan, "BaoCaoTuan1_LeMinhQuan.pdf", "uploads/BaoCaoTuan1_LeMinhQuan.pdf",
                "Nộp báo cáo tuần 1.", null, SubmissionStatus.SUBMITTED, LocalDateTime.now().minusDays(11));
        createSubmission(t2, svQuan, "DapTran_LeMinhQuan.dwg", "uploads/DapTran_LeMinhQuan.dwg",
                "Nộp bài AutoCAD.", null, SubmissionStatus.SUBMITTED, LocalDateTime.now().minusDays(4));
        createSubmission(t3, svQuan, "BaoCaoTuan2_LeMinhQuan.pdf", "uploads/BaoCaoTuan2_LeMinhQuan.pdf",
                "Nộp báo cáo tuần 2.", null, SubmissionStatus.SUBMITTED, LocalDateTime.now().minusDays(1));

        // 10. Đánh giá & Điểm mẫu (chỉ thuộc các SV đã APPROVED)
        createEvaluation(svHuong, bHk2, cVawr, gvBinh, "8.0", "8.0", "8.0", "7.0", "8.0", "7.80",
                "Nắm bắt công việc nhanh, tích cực trao đổi cùng nhóm kỹ sư.", null, null, null, null);
        createEvaluation(svQuan, bHk2, cVawr, gvCuong, "9.0", "9.0", "9.0", "9.0", "9.0", "9.00",
                "Kỹ năng AutoCAD tốt, chủ động đề xuất giải pháp thiết kế hợp lý.", null, null, null, null);
        createEvaluation(svBinh, bHk2, cTctl, gvBinh, null, null, null, null, null, "8.20",
                "Chịu khó tìm tòi, hoàn thành tốt các hạng mục quy hoạch.", "8.50",
                "Báo cáo tổng kết trình bày khoa học, bảo vệ rõ ràng trước hội đồng.", "8.38", "Giỏi");
        createEvaluation(svCuc, bHk2, cEvn, gvBinh, null, null, null, null, null, "7.50",
                "Cẩn thận trong lập hồ sơ dự án, cần chủ động hơn khi họp nhóm.", "8.00",
                "Hoàn thành đầy đủ tiến độ và minh chứng hồ sơ thực tập.", "7.80", "Khá");
        createEvaluation(svDieu, bHk2, cCem, gvBinh, null, null, null, null, null, "9.20",
                "Xuất sắc cả về chuyên môn lẫn tác phong làm việc.", "9.00",
                "Phân tích số liệu quan trắc tốt, đề xuất giải pháp có tính ứng dụng cao.", "9.08", "Xuất sắc");

        // 11. Thông báo mẫu để kiểm tra chuông thông báo ngay khi đăng nhập
        createNotification(svHuong.getUser(), "Doanh nghiệp đã duyệt hồ sơ thực tập",
                "Viện Khoa học Thủy lợi Việt Nam đã tiếp nhận bạn vào vị trí Kỹ sư Thiết kế Thủy lợi.",
                NotificationType.APPROVAL, false);
        createNotification(svHuong.getUser(), "Doanh nghiệp đã cập nhật điểm đánh giá",
                "Viện KH Thủy lợi VN đã chấm điểm quá trình thực tập của bạn: 7.80/10.",
                NotificationType.EVALUATION, false);
        createNotification(svAn.getUser(), "Hồ sơ đăng ký đang chờ duyệt",
                "Hồ sơ đăng ký vị trí Kỹ sư Thiết kế Thủy lợi của bạn đang chờ duyệt sau khi đóng đợt.",
                NotificationType.SYSTEM, false);
        createNotification(cVawr.getUser(), "Có 2 hồ sơ đăng ký đang chờ duyệt",
                "Nguyễn Văn An và Phạm Ngọc Lan đã đăng ký vị trí Kỹ sư Thiết kế Thủy lợi.",
                NotificationType.APPROVAL, false);
        createNotification(uGv, "Có vị trí tuyển dụng mới chờ Khoa duyệt",
                "Công ty CP Xây dựng Thủy lợi 4 vừa gửi duyệt vị trí Thực tập sinh Giám sát Thi công Kênh mương.",
                NotificationType.APPROVAL, false);

        // 12. Sinh tệp vật lý mẫu trong ./uploads cho toàn bộ bài nộp seed (tránh lỗi 404 khi bấm Tải tệp)
        ensureDemoSubmissionFiles();
    }

    private Major ensureDefaultMajor() {
        return majorRepository.findByCode("CNTT")
                .orElseGet(() -> majorRepository.findAll().stream()
                        .findFirst()
                        .orElseGet(() -> majorRepository.save(new Major(
                                "CNTT",
                                "Công nghệ thông tin",
                                "Đào tạo kỹ sư Công nghệ thông tin — Khoa Công nghệ thông tin, Đại học Thủy Lợi"
                        ))));
    }

    private Lecturer ensureInitialFacultyAccount() {
        return lecturerRepository.findByLecturerCode(initAdminUsername)
                .orElseGet(() -> {
                    if (userRepository.count() > 0) {
                        return lecturerRepository.findAll().stream().findFirst().orElse(null);
                    }
                    User adminUser = new User(
                            initAdminUsername,
                            passwordEncoder.encode(initAdminPassword),
                            initAdminFullName,
                            initAdminEmail,
                            Role.GIANGVIEN
                    );
                    adminUser.setPhone(initAdminPhone);
                    adminUser = userRepository.save(adminUser);

                    Lecturer lecturer = new Lecturer();
                    lecturer.setUser(adminUser);
                    lecturer.setLecturerCode(initAdminUsername);
                    lecturer.setDegree("TS.");
                    lecturer.setDepartment(initAdminDepartment);
                    lecturer.setApproved(true);
                    return lecturerRepository.save(lecturer);
                });
    }

    private void ensureDepartmentLecturers() {
        String defaultPassHash = passwordEncoder.encode("123456");
        String cnttDept = "Khoa Công nghệ thông tin – Trường Đại học Thủy Lợi";

        String[][] facultyList = new String[][]{
                {"GV201", "PGS.TS.", "PGS. TS Nguyễn Văn Hạnh", "hanh.nguyenvan1959@tlu.edu.vn"},
                {"GV202", "TS.", "TS. Lý Anh Tuấn", "tuanla@tlu.edu.vn"},
                {"GV203", "TS.", "TS. Nguyễn Thị Phương Dung", "dungntp@tlu.edu.vn"},
                {"GV204", "TS.", "TS. Chu Thị Minh Huệ", "huectm@tlu.edu.vn"},
                {"GV205", "ThS.", "ThS. Nguyễn Thị Thu Hương", "huongnt@tlu.edu.vn"},
                {"GV206", "TS.", "TS. Lê Nguyễn Tuấn Thành", "thanhlnt@tlu.edu.vn"},
                {"GV207", "TS.", "TS. Cù Việt Dũng", "dungcv@tlu.edu.vn"},
                {"GV208", "TS.", "TS. Nguyễn Thọ Thông", "thongnt89@tlu.edu.vn"}
        };

        for (String[] item : facultyList) {
            String code = item[0];
            String degree = item[1];
            String fullName = item[2];
            String email = item[3].toLowerCase(Locale.ROOT);

            if (userRepository.existsByUsernameIgnoreCase(email) || lecturerRepository.existsByLecturerCode(code)) {
                continue;
            }
            User user = new User(email, defaultPassHash, fullName, email, Role.GIANGVIEN);
            user.setActive(true);
            user = userRepository.save(user);

            Lecturer lecturer = new Lecturer();
            lecturer.setUser(user);
            lecturer.setLecturerCode(code);
            lecturer.setDegree(degree);
            lecturer.setDepartment(cnttDept);
            lecturer.setApproved(true);
            lecturerRepository.save(lecturer);
        }
    }

    private void ensureDemoSubmissionFiles() {
        try {
            Files.createDirectories(uploadRoot);
            for (Submission sub : submissionRepository.findAll()) {
                if (sub.getFilePath() == null || sub.getFilePath().isBlank()) continue;
                String rel = sub.getFilePath().replaceFirst("^uploads[/\\\\]", "");
                Path target = uploadRoot.resolve(rel).normalize();
                if (!target.startsWith(uploadRoot) || Files.exists(target)) continue;

                String lower = sub.getFileName() != null ? sub.getFileName().toLowerCase(Locale.ROOT) : "";
                if (lower.endsWith(".pdf")) {
                    byte[] pdfBytes = reportExportService.generateDemoSubmissionPdf(
                            sub.getTask() != null ? sub.getTask().getTitle() : "Báo cáo thực tập",
                            sub.getStudent() != null && sub.getStudent().getUser() != null
                                    ? sub.getStudent().getUser().getFullName() : "Sinh viên",
                            sub.getStudent() != null ? sub.getStudent().getStudentCode() : "",
                            sub.getStudentNote()
                    );
                    Files.write(target, pdfBytes);
                } else {
                    String prefix = lower.endsWith(".dwg") ? "AC1032\n" : "";
                    String content = prefix + "GIMS DEMO FILE PLACEHOLDER\n"
                            + "File: " + sub.getFileName() + "\n"
                            + "Task: " + (sub.getTask() != null ? sub.getTask().getTitle() : "") + "\n"
                            + "Student: " + (sub.getStudent() != null ? sub.getStudent().getStudentCode() : "") + "\n"
                            + "Note: " + (sub.getStudentNote() != null ? sub.getStudentNote() : "") + "\n";
                    Files.writeString(target, content, StandardCharsets.UTF_8);
                }
            }
        } catch (IOException ex) {
            log.warn("Could not initialize demo submission files in {}: {}", uploadRoot, ex.getMessage());
        }
    }

    private void createNotification(User user, String title, String message, NotificationType type, boolean read) {
        if (user == null) return;
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message);
        n.setType(type);
        n.setRead(read);
        notificationRepository.save(n);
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
                                  String companyComment, String lecturerScore, String lecturerComment,
                                  String finalScore, String rankLabel) {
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
        e.setLecturerComment(lecturerComment);
        if (finalScore != null) e.setFinalScore(new BigDecimal(finalScore));
        e.setRankLabel(rankLabel);
        evaluationRepository.save(e);
    }
}
