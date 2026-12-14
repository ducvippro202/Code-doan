package vn.edu.tlu.gims;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.tlu.gims.entity.Company;
import vn.edu.tlu.gims.entity.InternshipBatch;
import vn.edu.tlu.gims.entity.InternshipPosition;
import vn.edu.tlu.gims.entity.Major;
import vn.edu.tlu.gims.entity.Submission;
import vn.edu.tlu.gims.entity.Task;
import vn.edu.tlu.gims.entity.enums.BatchStatus;
import vn.edu.tlu.gims.entity.enums.PositionStatus;
import vn.edu.tlu.gims.repository.CompanyRepository;
import vn.edu.tlu.gims.repository.InternshipBatchRepository;
import vn.edu.tlu.gims.repository.InternshipPositionRepository;
import vn.edu.tlu.gims.repository.MajorRepository;
import vn.edu.tlu.gims.repository.SubmissionRepository;
import vn.edu.tlu.gims.repository.TaskRepository;
import vn.edu.tlu.gims.security.LoginRateLimitService;
import vn.edu.tlu.gims.service.BatchSchedulerService;
import vn.edu.tlu.gims.service.DeadlineReminderScheduler;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class GimsPhase1IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InternshipBatchRepository batchRepository;

    @Autowired
    private InternshipPositionRepository positionRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private MajorRepository majorRepository;

    @Autowired
    private BatchSchedulerService batchSchedulerService;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private DeadlineReminderScheduler deadlineReminderScheduler;

    @Autowired
    private SubmissionRepository submissionRepository;

    @Autowired
    private LoginRateLimitService loginRateLimitService;

    @Value("${app.upload-dir:./target/test-uploads}")
    private String uploadDir;

    @BeforeEach
    void resetRateLimitState() {
        loginRateLimitService.clearAll();
    }

    private String loginAndGetToken(String username, String password, String role) throws Exception {
        String body = """
                {"username":"%s","password":"%s","role":"%s"}
                """.formatted(username, password, role);
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.role").value(role))
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("token").asText();
    }

    @Test
    void testAuthAndRoleBasedAccessControl() throws Exception {
        // Health check public không cần JWT -> 200 UP
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("UP"));

        // Sai mật khẩu -> 401
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"nguyenvanan\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());

        // Đúng tài khoản sinh viên nhưng chọn sai vai trò -> 400
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"nguyenvanan\",\"password\":\"sinhvien123\",\"role\":\"GIANGVIEN\"}"))
                .andExpect(status().isBadRequest());

        // Đăng nhập 3 vai trò chuẩn tiếng Việt đồng bộ FE-BE
        String svToken = loginAndGetToken("nguyenvanan", "sinhvien123", "SINHVIEN");
        String dnToken = loginAndGetToken("vienkhthuyloi", "123456", "DOANHNGHIEP");
        String gvToken = loginAndGetToken("GV102", "123456", "GIANGVIEN");

        // GET /api/auth/me
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + svToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("SINHVIEN"))
                .andExpect(jsonPath("$.data.username").value("nguyenvanan"))
                .andExpect(jsonPath("$.data.code").value("2051060123"));

        // Sinh viên không được truy cập danh sách tổng sinh viên của Khoa -> 403
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + svToken))
                .andExpect(status().isForbidden());

        // Chặn IDOR: Sinh viên không được xem vị trí DRAFT (ID=7) -> 403
        mockMvc.perform(get("/api/positions/7").header("Authorization", "Bearer " + svToken))
                .andExpect(status().isForbidden());

        // Doanh nghiệp không được duyệt vị trí thay Khoa -> 403
        mockMvc.perform(put("/api/positions/8/approve").header("Authorization", "Bearer " + dnToken))
                .andExpect(status().isForbidden());

        // Khoa xem được đủ 8 sinh viên mẫu
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(8)));
    }

    @Test
    void testFullRecruitmentAndApplicationWorkflow() throws Exception {
        String svToken = loginAndGetToken("nguyenvanan", "sinhvien123", "SINHVIEN");
        String dnToken = loginAndGetToken("vienkhthuyloi", "123456", "DOANHNGHIEP");
        String gvToken = loginAndGetToken("GV102", "123456", "GIANGVIEN");

        // 1. Doanh nghiệp tạo vị trí mới gửi Khoa duyệt (PENDING)
        String createPosJson = """
                {
                  "title": "Thực tập sinh Thủy lực Đập tràn",
                  "majorId": 1,
                  "fieldName": "Thiết kế thủy lợi",
                  "location": "Hà Nội",
                  "duration": "4 tháng",
                  "mentorName": "ThS. Nguyễn Hoàng Long",
                  "quota": 2,
                  "skills": ["AutoCAD", "HEC-RAS"],
                  "description": "Mô tả thử nghiệm",
                  "responsibilities": ["Vẽ bản vẽ"],
                  "requirements": ["SV năm cuối"],
                  "submitForApproval": true
                }
                """;
        MvcResult createRes = mockMvc.perform(post("/api/positions")
                        .header("Authorization", "Bearer " + dnToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPosJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andReturn();

        Long newPosId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 2. Sinh viên CHƯA thấy vị trí mới khi Khoa chưa duyệt
        mockMvc.perform(get("/api/positions/approved")
                        .header("Authorization", "Bearer " + svToken)
                        .param("keyword", "Thủy lực Đập tràn"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(0)));

        // 3. Khoa duyệt vị trí mới -> APPROVED
        mockMvc.perform(put("/api/positions/" + newPosId + "/approve")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        // 4. Sinh viên đã thấy vị trí mới
        mockMvc.perform(get("/api/positions/approved")
                        .header("Authorization", "Bearer " + svToken)
                        .param("keyword", "Thủy lực Đập tràn"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)));

        // 5. Sinh viên Nguyễn Văn An đang có sẵn 1 đăng ký -> thử đăng ký vị trí thứ 2 bị chặn 400
        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + svToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"positionId\":" + newPosId + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        // 6. Sinh viên hủy đăng ký cũ rồi đăng ký sang vị trí mới -> thành công
        mockMvc.perform(delete("/api/applications/my")
                        .header("Authorization", "Bearer " + svToken))
                .andExpect(status().isOk());

        MvcResult appRes = mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + svToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"positionId\":" + newPosId + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andReturn();

        Long appId = objectMapper.readTree(appRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 7. Khi đợt đang OPEN, Doanh nghiệp chưa được duyệt -> 400
        mockMvc.perform(put("/api/applications/" + appId + "/approve")
                        .header("Authorization", "Bearer " + dnToken))
                .andExpect(status().isBadRequest());

        // 8. Khoa đóng đợt đăng ký (batch ID=1) -> CLOSED
        mockMvc.perform(patch("/api/batches/1/toggle-status")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"));

        // 9. Sau khi Khoa đóng đợt, Doanh nghiệp duyệt hồ sơ -> APPROVED
        mockMvc.perform(put("/api/applications/" + appId + "/approve")
                        .header("Authorization", "Bearer " + dnToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        // 10. Hồ sơ đã duyệt -> SV không thể tự hủy nữa (400)
        mockMvc.perform(delete("/api/applications/my")
                        .header("Authorization", "Bearer " + svToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testTasksSubmissionsAndEvaluationsWorkflow() throws Exception {
        // Trần Thị Hương (studentId=2) đã APPROVED tại Viện KH Thủy lợi VN
        String svToken = loginAndGetToken("tranthihuong", "sinhvien123", "SINHVIEN");
        String dnToken = loginAndGetToken("vienkhthuyloi", "123456", "DOANHNGHIEP");
        String gvToken = loginAndGetToken("GV102", "123456", "GIANGVIEN");

        // 1. Doanh nghiệp tạo nhiệm vụ mới gắn vị trí 1
        String taskBody = """
                {
                  "title": "Báo cáo tuần 3 – Tính toán thủy lực",
                  "positionId": 1,
                  "description": "Chạy mô hình HEC-RAS",
                  "requirements": ["Nộp file PDF", "Đủ biểu đồ mực nước"],
                  "deadline": "%s",
                  "status": "OPEN"
                }
                """.formatted(LocalDate.now().plusDays(10));
        MvcResult taskRes = mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + dnToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(taskBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andExpect(jsonPath("$.data.positionId").value(1))
                .andExpect(jsonPath("$.data.totalAssigned").value(2))
                .andReturn();

        Long taskId = objectMapper.readTree(taskRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 2. Sinh viên đã APPROVED xem danh sách nhiệm vụ và nộp báo cáo multipart
        mockMvc.perform(get("/api/tasks/my").header("Authorization", "Bearer " + svToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()", greaterThanOrEqualTo(6)));

        MockMultipartFile file = new MockMultipartFile(
                "file", "BaoCaoTuan3_TranThiHuong.pdf", "application/pdf",
                "%PDF-1.4\nNoi dung bao cao PDF hop le".getBytes(StandardCharsets.UTF_8)
        );
        MvcResult subRes = mockMvc.perform(multipart("/api/submissions/task/" + taskId)
                        .file(file)
                        .param("studentNote", "Em nộp báo cáo tuần 3 đúng hạn")
                        .header("Authorization", "Bearer " + svToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fileName").value("BaoCaoTuan3_TranThiHuong.pdf"))
                .andReturn();

        Long submissionId = objectMapper.readTree(subRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 3. Doanh nghiệp nhận xét bài nộp -> REVIEWED
        mockMvc.perform(put("/api/submissions/" + submissionId + "/feedback")
                        .header("Authorization", "Bearer " + dnToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feedback\":\"Báo cáo tốt, số liệu đầy đủ\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REVIEWED"));

        // 4. Doanh nghiệp chấm điểm 5 tiêu chí (TB = 8.50) cho Trần Thị Hương (studentId=2)
        String dnEvalBody = """
                {
                  "scoreAttitude": 9.0,
                  "scoreTechnical": 8.0,
                  "scoreCommunication": 8.5,
                  "scoreCreativity": 8.0,
                  "scoreDeadline": 9.0,
                  "companyComment": "Thực tập tốt"
                }
                """;
        mockMvc.perform(put("/api/evaluations/company/2")
                        .header("Authorization", "Bearer " + dnToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dnEvalBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.companyScore").value(8.5));

        // 5. Giảng viên chấm điểm 9.0 + nhận xét -> Tổng kết = 8.80 (Giỏi) và tự chuyển COMPLETED
        mockMvc.perform(put("/api/evaluations/faculty/2")
                        .header("Authorization", "Bearer " + gvToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lecturerScore\":9.0,\"lecturerComment\":\"Báo cáo rõ ràng, bảo vệ tự tin\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.finalScore").value(8.8))
                .andExpect(jsonPath("$.data.rankLabel").value("Giỏi"))
                .andExpect(jsonPath("$.data.lecturerComment").value("Báo cáo rõ ràng, bảo vệ tự tin"));

        // Kiểm chứng trạng thái sinh viên đã tự chuyển sang COMPLETED sau khi đủ điểm tổng kết
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.studentCode=='2051060145')].internStatus", contains("COMPLETED")));

        // 6. Sinh viên xem lại kết quả đánh giá (bao gồm cả nhận xét GV)
        mockMvc.perform(get("/api/evaluations/my").header("Authorization", "Bearer " + svToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.companyScore").value(8.5))
                .andExpect(jsonPath("$.data.lecturerScore").value(9.0))
                .andExpect(jsonPath("$.data.lecturerComment").value("Báo cáo rõ ràng, bảo vệ tự tin"))
                .andExpect(jsonPath("$.data.finalScore").value(8.8))
                .andExpect(jsonPath("$.data.rankLabel").value("Giỏi"));
    }

    @Test
    void testProfileAndChangePasswordForAllRoles() throws Exception {
        String svToken = loginAndGetToken("nguyenvanan", "sinhvien123", "SINHVIEN");
        String dnToken = loginAndGetToken("vienkhthuyloi", "123456", "DOANHNGHIEP");
        String gvToken = loginAndGetToken("GV102", "123456", "GIANGVIEN");

        // 1. Sinh viên xem và cập nhật hồ sơ thực tập (không đổi được fullName)
        mockMvc.perform(get("/api/profile/me").header("Authorization", "Bearer " + svToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.studentCode").value("2051060123"))
                .andExpect(jsonPath("$.data.majorName").value("Công nghệ thông tin"));

        mockMvc.perform(put("/api/profile/me")
                        .header("Authorization", "Bearer " + svToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Ten Gia Mao",
                                  "email": "an.updated@e.tlu.edu.vn",
                                  "phone": "0911222333",
                                  "skillsText": "AutoCAD, HEC-RAS, Python",
                                  "bio": "Thực tập kỹ sư thủy lợi."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Nguyễn Văn An"))
                .andExpect(jsonPath("$.data.email").value("an.updated@e.tlu.edu.vn"))
                .andExpect(jsonPath("$.data.phone").value("0911222333"))
                .andExpect(jsonPath("$.data.skillsText").value("AutoCAD, HEC-RAS, Python"));

        // 2. Doanh nghiệp xem và cập nhật thông tin đơn vị
        mockMvc.perform(put("/api/profile/me")
                        .header("Authorization", "Bearer " + dnToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "companyName": "Viện Khoa học Thủy lợi Việt Nam",
                                  "companyShortName": "Viện KH Thủy lợi VN",
                                  "representative": "TS. Nguyễn Hoàng Long",
                                  "contactEmail": "tuyendung@vawr.org.vn",
                                  "phone": "02438522299",
                                  "address": "171 Tây Sơn, Đống Đa, Hà Nội",
                                  "website": "vawr.org.vn"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.representative").value("TS. Nguyễn Hoàng Long"))
                .andExpect(jsonPath("$.data.website").value("https://vawr.org.vn"))
                .andExpect(jsonPath("$.data.activePositionsCount").value(1))
                .andExpect(jsonPath("$.data.currentInternsCount").value(2));

        // Kiểm chứng Profile liên thông giữa các vai trò:
        // - Doanh nghiệp thấy phone, skills, bio vừa cập nhật của SV trên trang Duyệt ĐK
        mockMvc.perform(get("/api/applications/company").header("Authorization", "Bearer " + dnToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].studentPhone").value("0911222333"))
                .andExpect(jsonPath("$.data[0].studentBio").value("Thực tập kỹ sư thủy lợi."))
                .andExpect(jsonPath("$.data[0].studentSkills", hasItems("AutoCAD", "HEC-RAS", "Python")));

        // - Danh sách SV thực tập tại DN chỉ gồm 2 SV đã APPROVED (Trần Thị Hương, Lê Minh Quân) kèm phone/skills/bio
        mockMvc.perform(get("/api/companies/me/interns").header("Authorization", "Bearer " + dnToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(2)))
                .andExpect(jsonPath("$.data[0].studentCode").value("2051060145"))
                .andExpect(jsonPath("$.data[0].phone").value("0982145145"))
                .andExpect(jsonPath("$.data[0].skills", hasItems("AutoCAD", "HEC-RAS", "Excel")));

        // - Giảng viên thấy phone, skills, bio của SV trong danh sách sinh viên
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].phone").value("0911222333"))
                .andExpect(jsonPath("$.data[0].bio").value("Thực tập kỹ sư thủy lợi."));

        // - Sinh viên thấy website, phone, contactEmail, address, representative của DN trên vị trí tuyển dụng
        mockMvc.perform(get("/api/positions/approved").header("Authorization", "Bearer " + svToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].companyWebsite").value("https://vawr.org.vn"))
                .andExpect(jsonPath("$.data[0].companyPhone").value("02438522299"))
                .andExpect(jsonPath("$.data[0].companyContactEmail").value("tuyendung@vawr.org.vn"))
                .andExpect(jsonPath("$.data[0].companyRepresentative").value("TS. Nguyễn Hoàng Long"));

        // - Doanh nghiệp xóa trắng contactEmail -> đồng bộ null cả contactEmail lẫn users.email
        mockMvc.perform(put("/api/profile/me")
                        .header("Authorization", "Bearer " + dnToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "companyName": "Viện Khoa học Thủy lợi Việt Nam",
                                  "companyShortName": "Viện KH Thủy lợi VN",
                                  "representative": "TS. Nguyễn Hoàng Long",
                                  "contactEmail": "",
                                  "phone": "02438522299",
                                  "address": "171 Tây Sơn, Đống Đa, Hà Nội",
                                  "website": "vawr.org.vn"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.contactEmail").value(nullValue()))
                .andExpect(jsonPath("$.data.email").value(nullValue()));

        // 3. Giảng viên xem và cập nhật thông tin liên hệ
        mockMvc.perform(put("/api/profile/me")
                        .header("Authorization", "Bearer " + gvToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "TS. Trần Thị Bình",
                                  "email": "binh.tt@tlu.edu.vn",
                                  "phone": "0912345999"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.lecturerCode").value("GV102"))
                .andExpect(jsonPath("$.data.phone").value("0912345999"))
                .andExpect(jsonPath("$.data.totalStudentsCount").value(8));

        // 4. Đổi mật khẩu thành công và đăng nhập lại bằng mật khẩu mới
        mockMvc.perform(post("/api/auth/change-password")
                        .header("Authorization", "Bearer " + svToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "currentPassword": "sinhvien123",
                                  "newPassword": "sinhvien456"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        loginAndGetToken("nguyenvanan", "sinhvien456", "SINHVIEN");
    }

    @Test
    void testFacultyAccountManagementWorkflow() throws Exception {
        String svToken = loginAndGetToken("nguyenvanan", "sinhvien123", "SINHVIEN");
        String dnToken = loginAndGetToken("vienkhthuyloi", "123456", "DOANHNGHIEP");
        String gvToken = loginAndGetToken("GV102", "123456", "GIANGVIEN");

        // 1. Sinh viên và Doanh nghiệp không có quyền truy cập /api/accounts -> 403
        mockMvc.perform(get("/api/accounts").header("Authorization", "Bearer " + svToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/accounts").header("Authorization", "Bearer " + dnToken))
                .andExpect(status().isForbidden());

        // 2. Khoa tạo tài khoản Sinh viên mới KHÔNG cần truyền majorId -> tự động gắn Công nghệ thông tin
        String createStudentBody = """
                {
                  "fullName": "Nguyễn Minh Khoa",
                  "username": "nguyenminhkhoa",
                  "password": "",
                  "studentCode": "2051060999",
                  "className": "64CNTT1",
                  "gpa": 3.45,
                  "email": "khoa.nm@e.tlu.edu.vn",
                  "phone": "0919888777"
                }
                """;
        MvcResult newSvRes = mockMvc.perform(post("/api/accounts/students")
                        .header("Authorization", "Bearer " + gvToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createStudentBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("nguyenminhkhoa"))
                .andExpect(jsonPath("$.data.role").value("SINHVIEN"))
                .andExpect(jsonPath("$.data.majorName").value("Công nghệ thông tin"))
                .andExpect(jsonPath("$.data.studentCode").value("2051060999"))
                .andExpect(jsonPath("$.data.active").value(true))
                .andReturn();

        Long newSvUserId = objectMapper.readTree(newSvRes.getResponse().getContentAsString())
                .path("data").path("userId").asLong();

        // 3. Sinh viên mới đăng nhập ngay được bằng mật khẩu mặc định là chính MSSV (2051060999)
        loginAndGetToken("nguyenminhkhoa", "2051060999", "SINHVIEN");

        // 4. Chặn tạo trùng username hoặc trùng MSSV -> 400
        mockMvc.perform(post("/api/accounts/students")
                        .header("Authorization", "Bearer " + gvToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createStudentBody))
                .andExpect(status().isBadRequest());

        // 5. Khoa tạo tài khoản Doanh nghiệp mới
        String createCompanyBody = """
                {
                  "companyName": "Công ty Tư vấn Thủy lực Hà Nội",
                  "companyShortName": "Tư vấn TL Hà Nội",
                  "username": "tuvantlhanoi",
                  "representative": "ThS. Lê Quốc Việt",
                  "contactEmail": "hr@tuvantl.vn",
                  "phone": "02439998888",
                  "address": "Cầu Giấy, Hà Nội",
                  "website": "tuvantl.vn"
                }
                """;
        mockMvc.perform(post("/api/accounts/companies")
                        .header("Authorization", "Bearer " + gvToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createCompanyBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("tuvantlhanoi"))
                .andExpect(jsonPath("$.data.role").value("DOANHNGHIEP"))
                .andExpect(jsonPath("$.data.website").value("https://tuvantl.vn"));

        // Doanh nghiệp mới đăng nhập ngay được bằng mật khẩu mặc định 123456
        loginAndGetToken("tuvantlhanoi", "123456", "DOANHNGHIEP");

        // 6. Khoa khóa tài khoản SV mới -> đăng nhập bị 403 Forbidden
        mockMvc.perform(patch("/api/accounts/" + newSvUserId + "/toggle-active")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"nguyenminhkhoa\",\"password\":\"2051060999\",\"role\":\"SINHVIEN\"}"))
                .andExpect(status().isForbidden());

        // 7. Mở khóa lại và đặt lại mật khẩu về chính MSSV -> đăng nhập lại thành công
        mockMvc.perform(patch("/api/accounts/" + newSvUserId + "/toggle-active")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(true));

        mockMvc.perform(post("/api/accounts/" + newSvUserId + "/reset-password")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.defaultPassword").value("2051060999"));

        loginAndGetToken("nguyenminhkhoa", "2051060999", "SINHVIEN");
    }

    @Test
    void testPendingStudentsBlockedFromTasksSubmissionsAndScoring() throws Exception {
        // Nguyễn Văn An (studentId=1) đang ở trạng thái PENDING
        String svPendingToken = loginAndGetToken("nguyenvanan", "sinhvien123", "SINHVIEN");
        String dnToken = loginAndGetToken("vienkhthuyloi", "123456", "DOANHNGHIEP");
        String gvToken = loginAndGetToken("GV102", "123456", "GIANGVIEN");

        // 1. SV PENDING không nhìn thấy nhiệm vụ thực tập
        mockMvc.perform(get("/api/tasks/my").header("Authorization", "Bearer " + svPendingToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(0)));

        // 2. SV PENDING cố nộp bài trực tiếp -> 403 Forbidden
        MockMultipartFile file = new MockMultipartFile(
                "file", "HackSubmit.pdf", "application/pdf", "noi dung".getBytes()
        );
        mockMvc.perform(multipart("/api/submissions/task/3")
                        .file(file)
                        .header("Authorization", "Bearer " + svPendingToken))
                .andExpect(status().isForbidden());

        // 3. Danh sách SV thực tập và bảng đánh giá DN chỉ chứa 2 SV APPROVED (không có SV PENDING)
        mockMvc.perform(get("/api/companies/me/interns").header("Authorization", "Bearer " + dnToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(2)))
                .andExpect(jsonPath("$.data[*].studentCode", not(hasItem("2051060123"))));

        mockMvc.perform(get("/api/evaluations/company").header("Authorization", "Bearer " + dnToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(2)))
                .andExpect(jsonPath("$.data[*].studentCode", not(hasItem("2051060123"))));

        // 4. DN chấm điểm SV PENDING -> 403; GV chấm điểm SV PENDING -> 400
        String evalJson = """
                {
                  "scoreAttitude": 8.0,
                  "scoreTechnical": 8.0,
                  "scoreCommunication": 8.0,
                  "scoreCreativity": 8.0,
                  "scoreDeadline": 8.0,
                  "companyComment": "Chấm thử SV chưa duyệt"
                }
                """;
        mockMvc.perform(put("/api/evaluations/company/1")
                        .header("Authorization", "Bearer " + dnToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(evalJson))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/evaluations/faculty/1")
                        .header("Authorization", "Bearer " + gvToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lecturerScore\":8.0,\"lecturerComment\":\"Thử chấm\"}"))
                .andExpect(status().isBadRequest());

        // 5. Không gắn cứng totalTasks = 5: SV PENDING có totalTasks=0, submittedTasks=0, progressPercent=0
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.studentCode=='2051060123')].totalTasks", contains(0)))
                .andExpect(jsonPath("$.data[?(@.studentCode=='2051060123')].submittedTasks", contains(0)))
                .andExpect(jsonPath("$.data[?(@.studentCode=='2051060123')].progressPercent", contains(0)));
    }

    @Test
    void testMultiBatchIsolationAndBatchDateConstraints() throws Exception {
        String svToken = loginAndGetToken("nguyenvanan", "sinhvien123", "SINHVIEN");
        String gvToken = loginAndGetToken("GV102", "123456", "GIANGVIEN");

        // 1. Tạo 1 vị trí APPROVED thuộc đợt cũ (batchId=2) -> KHÔNG được rò sang danh sách mặc định đợt hiện hành
        InternshipBatch oldBatch = batchRepository.findById(2L).orElseThrow();
        Company company = companyRepository.findById(1L).orElseThrow();
        Major major = majorRepository.findById(1L).orElseThrow();

        InternshipPosition oldPos = new InternshipPosition();
        oldPos.setCompany(company);
        oldPos.setBatch(oldBatch);
        oldPos.setMajor(major);
        oldPos.setTitle("Vị trí Đợt Cũ Không Được Rò Rỉ");
        oldPos.setFieldName("Thiết kế thủy lợi");
        oldPos.setLocation("Hà Nội");
        oldPos.setDuration("3 tháng");
        oldPos.setPeriodText("20/01/2026 – 20/04/2026");
        oldPos.setQuota(3);
        oldPos.setStatus(PositionStatus.APPROVED);
        oldPos.setSubmittedDate(LocalDate.of(2025, 11, 1));
        positionRepository.save(oldPos);

        // Mặc định (đợt hiện hành batch 1) không thấy vị trí đợt cũ
        mockMvc.perform(get("/api/positions/approved")
                        .header("Authorization", "Bearer " + svToken)
                        .param("keyword", "Không Được Rò Rỉ"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(0)));

        // Truyền tường minh batchId=2 (khi Khoa xem đợt cũ trên DotDangKyPage) -> thấy đúng vị trí đợt 2
        mockMvc.perform(get("/api/positions/approved")
                        .header("Authorization", "Bearer " + gvToken)
                        .param("batchId", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].title").value("Vị trí Đợt Cũ Không Được Rò Rỉ"));

        // 2. Chặn tạo đợt khi internStart < regEnd -> 400
        String badDateBatch = """
                {
                  "name": "Đợt sai mốc ngày",
                  "shortName": "HK Test",
                  "regStart": "2027-01-01",
                  "regEnd": "2027-01-20",
                  "internStart": "2027-01-10",
                  "internEnd": "2027-05-01",
                  "status": "CLOSED"
                }
                """;
        mockMvc.perform(post("/api/batches")
                        .header("Authorization", "Bearer " + gvToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badDateBatch))
                .andExpect(status().isBadRequest());

        // 3. Chặn mở 2 đợt OPEN song song -> 400
        String secondOpenBatch = """
                {
                  "name": "Đợt mở song song",
                  "shortName": "HK Parallel",
                  "regStart": "2027-01-01",
                  "regEnd": "2027-01-20",
                  "internStart": "2027-01-25",
                  "internEnd": "2027-05-25",
                  "status": "OPEN"
                }
                """;
        mockMvc.perform(post("/api/batches")
                        .header("Authorization", "Bearer " + gvToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(secondOpenBatch))
                .andExpect(status().isBadRequest());

        // 4. Tạo đợt mới hợp lệ ở trạng thái CLOSED -> 200 OK
        String validClosedBatch = """
                {
                  "name": "Đợt dự kiến HK II 2026-2027",
                  "shortName": "HK II, 2026–2027",
                  "regStart": "2027-02-01",
                  "regEnd": "2027-02-20",
                  "internStart": "2027-02-25",
                  "internEnd": "2027-06-25",
                  "status": "CLOSED"
                }
                """;
        mockMvc.perform(post("/api/batches")
                        .header("Authorization", "Bearer " + gvToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validClosedBatch))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"));
    }

    @Test
    void testExpiredRegistrationDeadlineAndSchedulerAutoClose() throws Exception {
        String svToken = loginAndGetToken("nguyenvanan", "sinhvien123", "SINHVIEN");
        String gvToken = loginAndGetToken("GV102", "123456", "GIANGVIEN");

        // SV hủy đăng ký cũ trước khi hết hạn để chuẩn bị thử đăng ký lúc quá hạn
        mockMvc.perform(delete("/api/applications/my").header("Authorization", "Bearer " + svToken))
                .andExpect(status().isOk());

        // Đẩy hạn đăng ký của đợt 1 về hôm qua trong khi status vẫn đang OPEN
        InternshipBatch activeBatch = batchRepository.findById(1L).orElseThrow();
        activeBatch.setRegStart(LocalDate.now().minusDays(10));
        activeBatch.setRegEnd(LocalDate.now().minusDays(1));
        batchRepository.saveAndFlush(activeBatch);

        // 1. SV đăng ký khi đã quá regEnd dù batch vẫn OPEN -> 400 Bad Request
        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + svToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"positionId\":1}"))
                .andExpect(status().isBadRequest());

        // 2. Gọi scheduler tự đóng đợt hết hạn -> đóng đúng 1 đợt sang CLOSED
        int closedCount = batchSchedulerService.autoCloseExpiredBatches();
        assertEquals(1, closedCount);
        assertEquals(BatchStatus.CLOSED, batchRepository.findById(1L).orElseThrow().getStatus());

        // 3. Thử mở lại đợt đã quá hạn mà chưa gia hạn regEnd -> 400 Bad Request
        mockMvc.perform(patch("/api/batches/1/toggle-status")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testPositionReApprovalBypassTaskDeleteInternStatusAndLecturerAssignment() throws Exception {
        String svToken = loginAndGetToken("nguyenvanan", "sinhvien123", "SINHVIEN");
        String dnToken = loginAndGetToken("vienkhthuyloi", "123456", "DOANHNGHIEP");
        String gvToken = loginAndGetToken("GV102", "123456", "GIANGVIEN");

        // 1. Chặn lách duyệt lại: DN sửa vị trí APPROVED (id=1) rồi Lưu nháp -> rớt về DRAFT & ẩn khỏi SV
        String editPosDraft = """
                {
                  "title": "Kỹ sư Thiết kế Thủy lợi (Đã sửa)",
                  "majorId": 1,
                  "fieldName": "Thiết kế thủy lợi",
                  "location": "Hà Nội",
                  "duration": "4 tháng",
                  "mentorName": "ThS. Nguyễn Hoàng Long",
                  "quota": 5,
                  "skills": ["AutoCAD"],
                  "description": "Sửa nội dung không xin duyệt lại",
                  "responsibilities": ["Vẽ bản vẽ"],
                  "requirements": ["SV năm cuối"],
                  "submitForApproval": false
                }
                """;
        mockMvc.perform(put("/api/positions/1")
                        .header("Authorization", "Bearer " + dnToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(editPosDraft))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DRAFT"));

        mockMvc.perform(get("/api/positions/approved").header("Authorization", "Bearer " + svToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id", not(hasItem(1))));

        // 2. Xóa nhiệm vụ: xóa nhiệm vụ chưa có bài nộp -> 200; xóa nhiệm vụ id=1 đã có bài nộp -> 400
        String newTaskJson = """
                {
                  "title": "Nhiệm vụ tạm để kiểm thử xóa",
                  "positionId": 1,
                  "deadline": "%s",
                  "status": "OPEN"
                }
                """.formatted(LocalDate.now().plusDays(7));
        MvcResult createdTask = mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + dnToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newTaskJson))
                .andExpect(status().isOk())
                .andReturn();
        Long tempTaskId = objectMapper.readTree(createdTask.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(delete("/api/tasks/" + tempTaskId).header("Authorization", "Bearer " + dnToken))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/tasks/1").header("Authorization", "Bearer " + dnToken))
                .andExpect(status().isBadRequest());

        // 3. Đổi trạng thái NEEDS_ATTENTION cho SV (Khoa & DN đối với SV APPROVED, chặn DN sửa SV PENDING)
        mockMvc.perform(patch("/api/students/2/intern-status")
                        .header("Authorization", "Bearer " + gvToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"internStatus\":\"NEEDS_ATTENTION\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.internStatus").value("NEEDS_ATTENTION"));

        mockMvc.perform(patch("/api/students/2/intern-status")
                        .header("Authorization", "Bearer " + dnToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"internStatus\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.internStatus").value("IN_PROGRESS"));

        mockMvc.perform(patch("/api/students/1/intern-status")
                        .header("Authorization", "Bearer " + dnToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"internStatus\":\"NEEDS_ATTENTION\"}"))
                .andExpect(status().isForbidden());

        // 4. Lấy danh sách giảng viên (GV102, GV105 + 8 GV Khoa CNTT = 10 GV đã duyệt) và phân công lại GVHD cho hồ sơ 2 (Trần Thị Hương)
        mockMvc.perform(get("/api/students/lecturers").header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(10))));

        mockMvc.perform(patch("/api/applications/2/lecturer")
                        .header("Authorization", "Bearer " + gvToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lecturerId\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.lecturerId").value(2))
                .andExpect(jsonPath("$.data.lecturerName").value("ThS. Phạm Văn Cường"));

        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.studentCode=='2051060145')].lecturerName", contains("ThS. Phạm Văn Cường")));
    }

    @Test
    void testNotificationsFeedIdorAndDeadlineReminderScheduler() throws Exception {
        String svHuongToken = loginAndGetToken("tranthihuong", "sinhvien123", "SINHVIEN");
        String svAnToken = loginAndGetToken("nguyenvanan", "sinhvien123", "SINHVIEN");
        String dnToken = loginAndGetToken("vienkhthuyloi", "123456", "DOANHNGHIEP");

        // 1. Lấy danh sách thông báo mẫu của Trần Thị Hương (ít nhất 2 tin chưa đọc)
        MvcResult feedRes = mockMvc.perform(get("/api/notifications/my")
                        .header("Authorization", "Bearer " + svHuongToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount", greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.data.items.length()", greaterThanOrEqualTo(2)))
                .andReturn();

        JsonNode feedData = objectMapper.readTree(feedRes.getResponse().getContentAsString()).path("data");
        long initialUnread = feedData.path("unreadCount").asLong();
        long firstNotifId = feedData.path("items").get(0).path("id").asLong();

        // 2. Chặn IDOR: sinh viên khác không được đánh dấu đã đọc thông báo của Trần Thị Hương -> 403
        mockMvc.perform(patch("/api/notifications/" + firstNotifId + "/read")
                        .header("Authorization", "Bearer " + svAnToken))
                .andExpect(status().isForbidden());

        // 3. Chính chủ đánh dấu đã đọc 1 tin -> unreadCount giảm 1, sau đó read-all -> 0
        mockMvc.perform(patch("/api/notifications/" + firstNotifId + "/read")
                        .header("Authorization", "Bearer " + svHuongToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.read").value(true));

        mockMvc.perform(get("/api/notifications/my").header("Authorization", "Bearer " + svHuongToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(initialUnread - 1));

        mockMvc.perform(patch("/api/notifications/read-all").header("Authorization", "Bearer " + svHuongToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/notifications/my").header("Authorization", "Bearer " + svHuongToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(0));

        // 4. DN tạo nhiệm vụ mới -> tự phát sinh thông báo tới SV APPROVED (Trần Thị Hương)
        String newTaskJson = """
                {
                  "title": "Nhiệm vụ kiểm thử thông báo tự động",
                  "positionId": 1,
                  "deadline": "%s",
                  "status": "OPEN"
                }
                """.formatted(LocalDate.now().plusDays(1));
        mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + dnToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newTaskJson))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/notifications/my").header("Authorization", "Bearer " + svHuongToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(1));

        // 5. Đặt deadline nhiệm vụ 3 về ngày mai -> scheduler gửi thông báo nhắc hạn không trùng lặp
        Task t3 = taskRepository.findById(3L).orElseThrow();
        t3.setDeadline(LocalDate.now().plusDays(1));
        taskRepository.saveAndFlush(t3);

        int sentFirst = deadlineReminderScheduler.sendUpcomingDeadlineReminders();
        assertTrue(sentFirst >= 1);
        int sentSecond = deadlineReminderScheduler.sendUpcomingDeadlineReminders();
        assertEquals(0, sentSecond);
    }

    @Test
    void testBackendExcelAndVietnamesePdfExport() throws Exception {
        String svToken = loginAndGetToken("nguyenvanan", "sinhvien123", "SINHVIEN");
        String gvToken = loginAndGetToken("GV102", "123456", "GIANGVIEN");

        // 1. Sinh viên không được phép xuất báo cáo của Khoa -> 403
        mockMvc.perform(get("/api/reports/grades/excel").header("Authorization", "Bearer " + svToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/reports/summary/pdf").header("Authorization", "Bearer " + svToken))
                .andExpect(status().isForbidden());

        // 2. Khoa xuất Excel (.xlsx) -> đọc ngược bằng Apache POI xác nhận đủ 2 sheet và có dữ liệu SV
        MvcResult excelRes = mockMvc.perform(get("/api/reports/grades/excel")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("BangDiem_ThucTap_GIMS.xlsx")))
                .andReturn();

        byte[] xlsxBytes = excelRes.getResponse().getContentAsByteArray();
        assertTrue(xlsxBytes.length > 1000);
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(xlsxBytes))) {
            assertEquals(2, wb.getNumberOfSheets());
            assertEquals("Bảng điểm thực tập", wb.getSheetName(0));
            assertEquals("Thống kê tổng hợp", wb.getSheetName(1));
            assertTrue(wb.getSheetAt(0).getLastRowNum() >= 11);
        }

        // 3. Khoa xuất PDF tiếng Việt -> kiểm tra magic header %PDF- và kích thước hợp lệ
        MvcResult pdfRes = mockMvc.perform(get("/api/reports/summary/pdf")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", containsString("BaoCao_ThucTap_GIMS.pdf")))
                .andReturn();

        byte[] pdfBytes = pdfRes.getResponse().getContentAsByteArray();
        assertTrue(pdfBytes.length > 1000);
        String pdfHeader = new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII);
        assertEquals("%PDF-", pdfHeader);
    }

    @Test
    void testAccountUpdateLecturerCrudAndCompanyApproval() throws Exception {
        String gvToken = loginAndGetToken("GV102", "123456", "GIANGVIEN");
        String dnToken = loginAndGetToken("vienkhthuyloi", "123456", "DOANHNGHIEP");

        // 1. Lấy userId thực của Nguyễn Văn An từ /api/accounts rồi cập nhật thông tin
        MvcResult svLookup = mockMvc.perform(get("/api/accounts")
                        .param("role", "SINHVIEN")
                        .param("keyword", "nguyenvanan")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andReturn();
        Long svAnUserId = objectMapper.readTree(svLookup.getResponse().getContentAsString())
                .path("data").get(0).path("userId").asLong();

        mockMvc.perform(put("/api/accounts/students/" + svAnUserId)
                        .header("Authorization", "Bearer " + gvToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Nguyễn Văn An",
                                  "studentCode": "2051060123",
                                  "majorId": 1,
                                  "className": "64CTTL9",
                                  "gpa": 3.55,
                                  "email": "an.nv@e.tlu.edu.vn",
                                  "phone": "0981999888"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.className").value("64CTTL9"))
                .andExpect(jsonPath("$.data.gpa").value(3.55));

        // 2. Tạo, đăng nhập, sửa và khóa tài khoản Giảng viên mới (GV109)
        MvcResult lecRes = mockMvc.perform(post("/api/accounts/lecturers")
                        .header("Authorization", "Bearer " + gvToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "TS. Nguyễn Văn Dũng",
                                  "username": "GV109",
                                  "password": "",
                                  "lecturerCode": "GV109",
                                  "degree": "TS.",
                                  "department": "Bộ môn Thủy lực",
                                  "email": "dung.nv@tlu.edu.vn",
                                  "phone": "0912000109"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("GIANGVIEN"))
                .andExpect(jsonPath("$.data.lecturerCode").value("GV109"))
                .andReturn();
        Long newLecUserId = objectMapper.readTree(lecRes.getResponse().getContentAsString())
                .path("data").path("userId").asLong();

        loginAndGetToken("GV109", "123456", "GIANGVIEN");

        mockMvc.perform(put("/api/accounts/lecturers/" + newLecUserId)
                        .header("Authorization", "Bearer " + gvToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "PGS.TS. Nguyễn Văn Dũng",
                                  "lecturerCode": "GV109",
                                  "degree": "PGS.TS.",
                                  "department": "Khoa Công trình",
                                  "email": "dung.nv@tlu.edu.vn",
                                  "phone": "0912000109"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.degree").value("PGS.TS."));

        // Không cho phép tự khóa chính tài khoản đang đăng nhập (GV102 userId = 1) -> 400
        mockMvc.perform(patch("/api/accounts/1/toggle-active")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isBadRequest());

        // 3. Quản trị Doanh nghiệp liên kết: GET đủ 7 DN, thêm DN mới, gắn tài khoản, tạm ngưng hợp tác chặn đăng vị trí
        mockMvc.perform(get("/api/companies").header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(7)));

        MvcResult compRes = mockMvc.perform(post("/api/companies")
                        .header("Authorization", "Bearer " + gvToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Công ty Tư vấn Thủy điện Miền Bắc",
                                  "shortName": "Tư vấn TĐ Miền Bắc",
                                  "representative": "KS. Trần Minh Tâm",
                                  "contactEmail": "hr@tdmb.vn",
                                  "address": "Hà Nội",
                                  "approved": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value(nullValue()))
                .andReturn();
        Long newCompId = objectMapper.readTree(compRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Cập nhật doanh nghiệp mới và cấp kèm tài khoản đăng nhập
        mockMvc.perform(put("/api/companies/" + newCompId)
                        .header("Authorization", "Bearer " + gvToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Công ty Tư vấn Thủy điện Miền Bắc",
                                  "shortName": "Tư vấn TĐ Miền Bắc",
                                  "representative": "ThS. Trần Minh Tâm",
                                  "contactEmail": "hr@tdmb.vn",
                                  "phone": "02431112222",
                                  "address": "Cầu Giấy, Hà Nội",
                                  "website": "tdmb.vn",
                                  "approved": true,
                                  "username": "tuvantdmienbac",
                                  "password": ""
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("tuvantdmienbac"))
                .andExpect(jsonPath("$.data.website").value("https://tdmb.vn"));

        loginAndGetToken("tuvantdmienbac", "123456", "DOANHNGHIEP");

        // Tạm ngưng hợp tác Viện KH Thủy lợi VN (id=1) -> DN không thể đăng vị trí mới (400)
        mockMvc.perform(patch("/api/companies/1/toggle-approved")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approved").value(false));

        mockMvc.perform(post("/api/positions")
                        .header("Authorization", "Bearer " + dnToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Vị trí thử khi bị tạm ngưng",
                                  "majorId": 1,
                                  "quota": 2,
                                  "submitForApproval": true
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testSeededDemoSubmissionsDownloadWithout404() throws Exception {
        String svHuongToken = loginAndGetToken("tranthihuong", "sinhvien123", "SINHVIEN");
        String svAnToken = loginAndGetToken("nguyenvanan", "sinhvien123", "SINHVIEN");
        String dnToken = loginAndGetToken("vienkhthuyloi", "123456", "DOANHNGHIEP");

        // 1. Tải tệp PDF bài nộp mẫu id=1 (BaoCaoTuan1_TranThiHuong.pdf) -> 200 OK và là file PDF thật
        MvcResult pdfSub = mockMvc.perform(get("/api/submissions/1/download")
                        .header("Authorization", "Bearer " + svHuongToken))
                .andExpect(status().isOk())
                .andReturn();
        byte[] subPdfBytes = pdfSub.getResponse().getContentAsByteArray();
        assertTrue(subPdfBytes.length > 500);
        assertEquals("%PDF-", new String(subPdfBytes, 0, 5, StandardCharsets.US_ASCII));

        // 2. Doanh nghiệp tải tệp DWG bài nộp mẫu id=2 -> 200 OK (không còn lỗi 404)
        MvcResult dwgSub = mockMvc.perform(get("/api/submissions/2/download")
                        .header("Authorization", "Bearer " + dnToken))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(dwgSub.getResponse().getContentAsByteArray().length > 20);

        // 3. Chặn IDOR: sinh viên khác tải bài nộp của Trần Thị Hương -> 403
        mockMvc.perform(get("/api/submissions/1/download")
                        .header("Authorization", "Bearer " + svAnToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void testUploadMagicBytesValidationAndOldFileCleanup() throws Exception {
        String svHuongToken = loginAndGetToken("tranthihuong", "sinhvien123", "SINHVIEN");
        Path uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();

        // 1. Giả mạo .exe (header MZ) đổi đuôi sang .pdf -> bị chặn 400
        byte[] fakeExeBytes = new byte[]{0x4D, 0x5A, (byte) 0x90, 0x00, 0x03, 0x00, 0x00, 0x00};
        MockMultipartFile exeAsPdf = new MockMultipartFile(
                "file", "virus_gia_mao.pdf", "application/pdf", fakeExeBytes
        );
        mockMvc.perform(multipart("/api/submissions/task/3")
                        .file(exeAsPdf)
                        .header("Authorization", "Bearer " + svHuongToken))
                .andExpect(status().isBadRequest());

        // 2. Tệp text thuần đổi đuôi sang .pdf (thiếu magic bytes %PDF-) -> bị chặn 400
        MockMultipartFile textAsPdf = new MockMultipartFile(
                "file", "plain_text.pdf", "application/pdf", "Day khong phai file PDF".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/submissions/task/3")
                        .file(textAsPdf)
                        .header("Authorization", "Bearer " + svHuongToken))
                .andExpect(status().isBadRequest());

        // 3. Tệp PDF hợp lệ lần 1 -> 200 OK và tệp tồn tại trên đĩa
        MockMultipartFile pdf1 = new MockMultipartFile(
                "file", "BaoCaoLan1.pdf", "application/pdf",
                "%PDF-1.4\nNoi dung lan 1".getBytes(StandardCharsets.UTF_8)
        );
        MvcResult res1 = mockMvc.perform(multipart("/api/submissions/task/3")
                        .file(pdf1)
                        .param("studentNote", "Nộp lần 1")
                        .header("Authorization", "Bearer " + svHuongToken))
                .andExpect(status().isOk())
                .andReturn();
        Long subId = objectMapper.readTree(res1.getResponse().getContentAsString()).path("data").path("id").asLong();
        Submission subAfter1 = submissionRepository.findById(subId).orElseThrow();
        Path firstPhysicalFile = uploadRoot.resolve(subAfter1.getFilePath().replaceFirst("^uploads[/\\\\]", "")).normalize();
        assertTrue(Files.exists(firstPhysicalFile));

        // 4. Nộp lại tệp PDF hợp lệ lần 2 -> tệp cũ phải bị xóa khỏi đĩa, tệp mới tồn tại
        MockMultipartFile pdf2 = new MockMultipartFile(
                "file", "BaoCaoLan2.pdf", "application/pdf",
                "%PDF-1.4\nNoi dung lan 2".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/submissions/task/3")
                        .file(pdf2)
                        .param("studentNote", "Nộp lại lần 2")
                        .header("Authorization", "Bearer " + svHuongToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fileName").value("BaoCaoLan2.pdf"));

        Submission subAfter2 = submissionRepository.findById(subId).orElseThrow();
        Path secondPhysicalFile = uploadRoot.resolve(subAfter2.getFilePath().replaceFirst("^uploads[/\\\\]", "")).normalize();
        assertFalse(Files.exists(firstPhysicalFile), "Tệp bài nộp cũ phải được xóa khỏi ổ đĩa khi nộp lại");
        assertTrue(Files.exists(secondPhysicalFile), "Tệp bài nộp mới phải tồn tại trên ổ đĩa");
    }

    @Test
    void testJwtRevocationOnLogout() throws Exception {
        String token = loginAndGetToken("tranthihuong", "sinhvien123", "SINHVIEN");

        // Trước khi đăng xuất: token gọi /api/auth/me hợp lệ
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // Gọi đăng xuất thu hồi JWT
        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // Dùng lại chính JWT cũ sau khi logout -> 401 Unauthorized
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());

        // Đăng nhập lại phát hành token mới (jti mới) -> hoạt động bình thường
        String newToken = loginAndGetToken("tranthihuong", "sinhvien123", "SINHVIEN");
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + newToken))
                .andExpect(status().isOk());
    }

    @Test
    void testLoginRateLimitingBlocksBruteForce() throws Exception {
        String wrongBody = "{\"username\":\"tranthihuong\",\"password\":\"saimatkhau\",\"role\":\"SINHVIEN\"}";

        // 5 lần đăng nhập sai liên tiếp -> 401 Unauthorized
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(wrongBody))
                    .andExpect(status().isUnauthorized());
        }

        // Lần thứ 6 (kể cả gửi đúng mật khẩu) -> bị chặn 429 Too Many Requests kèm header Retry-After
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"tranthihuong\",\"password\":\"sinhvien123\",\"role\":\"SINHVIEN\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.success").value(false));

        // Tài khoản khác vẫn đăng nhập bình thường (không bị khóa oan theo tài khoản khác)
        loginAndGetToken("nguyenvanan", "sinhvien123", "SINHVIEN");
    }

    @Test
    void testLecturerSelfRegistrationApprovalRejectAndDepartmentAccounts() throws Exception {
        // 1. 8 tài khoản giảng viên Khoa CNTT khởi tạo sẵn đăng nhập được bằng email @tlu.edu.vn (kể cả không phân biệt hoa thường) và mật khẩu 123456
        String hanhToken = loginAndGetToken("hanh.nguyenvan1959@tlu.edu.vn", "123456", "GIANGVIEN");
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + hanhToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("PGS. TS Nguyễn Văn Hạnh"))
                .andExpect(jsonPath("$.data.username").value("hanh.nguyenvan1959@tlu.edu.vn"));

        String tuanToken = loginAndGetToken("TuanLA@tlu.edu.vn", "123456", "GIANGVIEN");
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tuanToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("TS. Lý Anh Tuấn"));

        // 2. Từ chối tự đăng ký nếu không dùng email trường @tlu.edu.vn
        mockMvc.perform(post("/api/auth/register-lecturer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Người lạ",
                                  "email": "nguoilaa@gmail.com",
                                  "password": "password123"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("@tlu.edu.vn")));

        // 3. Giảng viên mới tự đăng ký bằng email @tlu.edu.vn -> trạng thái PENDING_APPROVAL
        MvcResult regRes = mockMvc.perform(post("/api/auth/register-lecturer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "TS. Hoàng Văn Nam",
                                  "email": "NamHV@tlu.edu.vn",
                                  "password": "matkhauMoi123",
                                  "degree": "TS.",
                                  "phone": "0912999888"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("namhv@tlu.edu.vn"))
                .andExpect(jsonPath("$.data.status").value("PENDING_APPROVAL"))
                .andExpect(jsonPath("$.data.lecturerCode", not(emptyOrNullString())))
                .andReturn();

        String registeredUsername = objectMapper.readTree(regRes.getResponse().getContentAsString())
                .path("data").path("username").asText();

        // 4. Trước khi Khoa duyệt: KHÔNG được đăng nhập (báo rõ đang chờ duyệt)
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"namhv@tlu.edu.vn\",\"password\":\"matkhauMoi123\",\"role\":\"GIANGVIEN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("chờ Khoa xét duyệt")));

        // 5. Khoa tra cứu tài khoản chờ duyệt -> lecturerApproved=false, không xuất hiện trong /api/students/lecturers
        String gvToken = loginAndGetToken("GV102", "123456", "GIANGVIEN");
        MvcResult pendingLookup = mockMvc.perform(get("/api/accounts")
                        .param("role", "GIANGVIEN")
                        .param("keyword", registeredUsername)
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].lecturerApproved").value(false))
                .andExpect(jsonPath("$.data[0].active").value(false))
                .andReturn();

        Long pendingUserId = objectMapper.readTree(pendingLookup.getResponse().getContentAsString())
                .path("data").get(0).path("userId").asLong();
        Long pendingLecturerId = objectMapper.readTree(pendingLookup.getResponse().getContentAsString())
                .path("data").get(0).path("lecturerId").asLong();

        // Không xuất hiện trong danh sách GVHD hoạt động và không cho gán làm GVHD
        mockMvc.perform(get("/api/students/lecturers").header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.id==" + pendingLecturerId + ")]", hasSize(0)));

        mockMvc.perform(patch("/api/applications/2/lecturer")
                        .header("Authorization", "Bearer " + gvToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lecturerId\":" + pendingLecturerId + "}"))
                .andExpect(status().isBadRequest());

        // Không thể bật/tắt khóa khi chưa duyệt
        mockMvc.perform(patch("/api/accounts/" + pendingUserId + "/toggle-active")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isBadRequest());

        // 6. Khoa phê duyệt tài khoản -> đăng nhập thành công & nhận thông báo chào mừng
        mockMvc.perform(post("/api/accounts/lecturers/" + pendingUserId + "/approve")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.lecturerApproved").value(true))
                .andExpect(jsonPath("$.data.active").value(true));

        String namToken = loginAndGetToken("namhv@tlu.edu.vn", "matkhauMoi123", "GIANGVIEN");
        mockMvc.perform(get("/api/notifications/my").header("Authorization", "Bearer " + namToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[?(@.title=='Tài khoản Giảng viên đã được phê duyệt')]", hasSize(1)));

        // Không được từ chối (xóa) tài khoản đã được duyệt
        mockMvc.perform(delete("/api/accounts/lecturers/" + pendingUserId + "/reject")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isBadRequest());

        // 7. Luồng Khoa từ chối yêu cầu đăng ký giả/sai -> xóa sạch & giải phóng email
        mockMvc.perform(post("/api/auth/register-lecturer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Giả mạo test",
                                  "email": "spamtest@tlu.edu.vn",
                                  "password": "password123",
                                  "lecturerCode": "GV998"
                                }
                                """))
                .andExpect(status().isOk());

        MvcResult spamLookup = mockMvc.perform(get("/api/accounts")
                        .param("role", "GIANGVIEN")
                        .param("keyword", "spamtest@tlu.edu.vn")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andReturn();
        Long spamUserId = objectMapper.readTree(spamLookup.getResponse().getContentAsString())
                .path("data").get(0).path("userId").asLong();

        mockMvc.perform(delete("/api/accounts/lecturers/" + spamUserId + "/reject")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk());

        // Sau khi từ chối, email đó được giải phóng và biến mất khỏi danh sách
        mockMvc.perform(get("/api/accounts")
                        .param("role", "GIANGVIEN")
                        .param("keyword", "spamtest@tlu.edu.vn")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(0)));
    }

    @Test
    void testStudentBulkImportTemplatePreviewImportExportAndSecurity() throws Exception {
        String gvToken = loginAndGetToken("GV102", "123456", "GIANGVIEN");
        String svToken = loginAndGetToken("tranthihuong", "sinhvien123", "SINHVIEN");

        // 1. Sinh viên không có quyền tải mẫu hoặc nhập hàng loạt -> 403
        mockMvc.perform(get("/api/accounts/students/import-template")
                        .header("Authorization", "Bearer " + svToken))
                .andExpect(status().isForbidden());

        // 2. Khoa tải tệp Excel mẫu (.xlsx hợp lệ)
        MvcResult tplRes = mockMvc.perform(get("/api/accounts/students/import-template")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andReturn();
        byte[] tplBytes = tplRes.getResponse().getContentAsByteArray();
        assertTrue(tplBytes.length > 500 && tplBytes[0] == 'P' && tplBytes[1] == 'K',
                "Tệp Excel mẫu phải là tệp .xlsx hợp lệ");

        // 3. Chặn tệp .exe đổi đuôi thành .xlsx (Magic Bytes check)
        MockMultipartFile fakeXlsx = new MockMultipartFile(
                "file", "fake.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                new byte[]{0x4D, 0x5A, (byte) 0x90, 0x00, 0x03, 0x00}
        );
        mockMvc.perform(multipart("/api/accounts/students/import/preview")
                        .file(fakeXlsx)
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("không an toàn")));

        // 4. Tạo tệp .xlsx mô phỏng file xuất từ cổng đào tạo TLU (có dòng tiêu đề + tách 2 cột Họ đệm & Tên + MSSV kiểu số)
        byte[] xlsxBytes;
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("DSSV");
            Row titleRow = sheet.createRow(0);
            titleRow.createCell(0).setCellValue("DANH SÁCH SINH VIÊN THỰC TẬP KHOA CNTT");

            Row header = sheet.createRow(1);
            String[] cols = {"STT", "MSSV", "Họ đệm", "Tên", "Lớp", "GPA", "Email", "Số điện thoại"};
            for (int i = 0; i < cols.length; i++) {
                header.createCell(i).setCellValue(cols[i]);
            }

            // Dòng 1 hợp lệ (MSSV lưu dạng số double, Email trống -> tự sinh 2251172379@e.tlu.edu.vn)
            Row r1 = sheet.createRow(2);
            r1.createCell(0).setCellValue(1);
            r1.createCell(1).setCellValue(2251172379L);
            r1.createCell(2).setCellValue("Nguyễn Thị Thanh");
            r1.createCell(3).setCellValue("Huyền");
            r1.createCell(4).setCellValue("64CNTT1");
            r1.createCell(5).setCellValue("3.45");
            r1.createCell(6).setCellValue("");
            r1.createCell(7).setCellValue("0981234567");

            // Dòng 2 hợp lệ (có Email riêng + GPA dấu phẩy)
            Row r2 = sheet.createRow(3);
            r2.createCell(0).setCellValue(2);
            r2.createCell(1).setCellValue("2251172380");
            r2.createCell(2).setCellValue("Trần Minh");
            r2.createCell(3).setCellValue("Đức");
            r2.createCell(4).setCellValue("64CNTT2");
            r2.createCell(5).setCellValue("3,65");
            r2.createCell(6).setCellValue("duc.tm@e.tlu.edu.vn");
            r2.createCell(7).setCellValue("0912345678");

            // Dòng 3 trùng MSSV đã có sẵn trong DB (Nguyễn Văn An: 2051060123)
            Row r3 = sheet.createRow(4);
            r3.createCell(0).setCellValue(3);
            r3.createCell(1).setCellValue("2051060123");
            r3.createCell(2).setCellValue("Nguyễn Văn");
            r3.createCell(3).setCellValue("Trùng DB");
            r3.createCell(4).setCellValue("64CNTT1");

            // Dòng 4 trùng MSSV ngay trong cùng file (2251172379)
            Row r4 = sheet.createRow(5);
            r4.createCell(0).setCellValue(4);
            r4.createCell(1).setCellValue("2251172379");
            r4.createCell(2).setCellValue("Nguyễn Trùng");
            r4.createCell(3).setCellValue("Trong File");

            // Dòng 5 lỗi (thiếu tên + GPA > 4.0)
            Row r5 = sheet.createRow(6);
            r5.createCell(0).setCellValue(5);
            r5.createCell(1).setCellValue("2251172399");
            r5.createCell(2).setCellValue("");
            r5.createCell(3).setCellValue("");
            r5.createCell(5).setCellValue("4.8");

            wb.write(bos);
            xlsxBytes = bos.toByteArray();
        }

        MockMultipartFile validXlsx = new MockMultipartFile(
                "file", "dssv_cntt.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                xlsxBytes
        );

        // 5. Preview (dryRun=true) -> 2 hợp lệ, 2 trùng, 1 lỗi; chưa ghi vào DB
        mockMvc.perform(multipart("/api/accounts/students/import/preview")
                        .file(validXlsx)
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dryRun").value(true))
                .andExpect(jsonPath("$.data.totalRows").value(5))
                .andExpect(jsonPath("$.data.validCount").value(2))
                .andExpect(jsonPath("$.data.createdCount").value(0))
                .andExpect(jsonPath("$.data.duplicateCount").value(2))
                .andExpect(jsonPath("$.data.invalidCount").value(1))
                .andExpect(jsonPath("$.data.rows[0].username").value("2251172379@e.tlu.edu.vn"))
                .andExpect(jsonPath("$.data.rows[0].initialPassword").value("2251172379"))
                .andExpect(jsonPath("$.data.rows[0].fullName").value("Nguyễn Thị Thanh Huyền"));

        // Chưa tạo thật nên chưa đăng nhập được
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"2251172379@e.tlu.edu.vn\",\"password\":\"2251172379\",\"role\":\"SINHVIEN\"}"))
                .andExpect(status().isUnauthorized());

        // 6. Thực thi Import thật -> tạo đúng 2 SV mới, bỏ qua 2 trùng & 1 lỗi
        MvcResult importRes = mockMvc.perform(multipart("/api/accounts/students/import")
                        .file(validXlsx)
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dryRun").value(false))
                .andExpect(jsonPath("$.data.createdCount").value(2))
                .andExpect(jsonPath("$.data.duplicateCount").value(2))
                .andExpect(jsonPath("$.data.invalidCount").value(1))
                .andReturn();

        // 7. Cả 2 SV vừa import đều đăng nhập được ngay bằng Email + mật khẩu MSSV
        String huyenToken = loginAndGetToken("2251172379@e.tlu.edu.vn", "2251172379", "SINHVIEN");
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + huyenToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Nguyễn Thị Thanh Huyền"))
                .andExpect(jsonPath("$.data.code").value("2251172379"));

        String ducToken = loginAndGetToken("duc.tm@e.tlu.edu.vn", "2251172380", "SINHVIEN");
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + ducToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Trần Minh Đức"));

        // 8. Kiểm tra nhập thêm tệp .csv UTF-8 BOM phân tách bằng dấu chấm phẩy ';'
        String csvContent = "\uFEFFMSSV;Họ và tên;Lớp;GPA;Email;SĐT\r\n"
                + "2251172381;Phạm Gia Bảo;64CNTT3;3.10;;0901112233\r\n";
        MockMultipartFile csvFile = new MockMultipartFile(
                "file", "dssv.csv", "text/csv", csvContent.getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/accounts/students/import")
                        .file(csvFile)
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.createdCount").value(1));
        loginAndGetToken("2251172381@e.tlu.edu.vn", "2251172381", "SINHVIEN");

        // 9. Xuất tệp Excel bàn giao từ kết quả import
        JsonNode createdRowsNode = objectMapper.readTree(importRes.getResponse().getContentAsString())
                .path("data").path("rows");
        MvcResult exportRes = mockMvc.perform(post("/api/accounts/students/import/export-result")
                        .header("Authorization", "Bearer " + gvToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createdRowsNode)))
                .andExpect(status().isOk())
                .andReturn();
        byte[] exportBytes = exportRes.getResponse().getContentAsByteArray();
        assertTrue(exportBytes.length > 500 && exportBytes[0] == 'P' && exportBytes[1] == 'K',
                "Tệp Excel bàn giao phải là tệp .xlsx hợp lệ");
    }
}
