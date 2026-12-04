package vn.edu.tlu.gims;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.*;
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
        String svToken = loginAndGetToken("nguyenvanan", "sinhvien123", "SINHVIEN");
        String dnToken = loginAndGetToken("vienkhthuyloi", "123456", "DOANHNGHIEP");
        String gvToken = loginAndGetToken("GV102", "123456", "GIANGVIEN");

        // 1. Doanh nghiệp tạo nhiệm vụ mới
        String taskBody = """
                {
                  "title": "Báo cáo tuần 3 – Tính toán thủy lực",
                  "description": "Chạy mô hình HEC-RAS",
                  "requirements": ["Nộp file PDF", "Đủ biểu đồ mực nước"],
                  "deadline": "2026-12-30",
                  "status": "OPEN"
                }
                """;
        MvcResult taskRes = mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + dnToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(taskBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andReturn();

        Long taskId = objectMapper.readTree(taskRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 2. Sinh viên xem danh sách nhiệm vụ và nộp báo cáo multipart
        mockMvc.perform(get("/api/tasks/my").header("Authorization", "Bearer " + svToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()", greaterThanOrEqualTo(6)));

        MockMultipartFile file = new MockMultipartFile(
                "file", "BaoCaoTuan3_NguyenVanAn.pdf", "application/pdf", "Noi dung bao cao PDF".getBytes()
        );
        MvcResult subRes = mockMvc.perform(multipart("/api/submissions/task/" + taskId)
                        .file(file)
                        .param("studentNote", "Em nộp báo cáo tuần 3 đúng hạn")
                        .header("Authorization", "Bearer " + svToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fileName").value("BaoCaoTuan3_NguyenVanAn.pdf"))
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

        // 4. Doanh nghiệp chấm điểm 5 tiêu chí (TB = 8.50) cho Nguyễn Văn An (studentId=1)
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
        mockMvc.perform(put("/api/evaluations/company/1")
                        .header("Authorization", "Bearer " + dnToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dnEvalBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.companyScore").value(8.5));

        // 5. Giảng viên chấm điểm 9.0 -> Tổng kết = 0.4 * 8.5 + 0.6 * 9.0 = 8.80 (Giỏi)
        mockMvc.perform(put("/api/evaluations/faculty/1")
                        .header("Authorization", "Bearer " + gvToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lecturerScore\":9.0,\"lecturerComment\":\"Báo cáo tốt\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.finalScore").value(8.8))
                .andExpect(jsonPath("$.data.rankLabel").value("Giỏi"));

        // 6. Sinh viên xem lại kết quả đánh giá của mình
        mockMvc.perform(get("/api/evaluations/my").header("Authorization", "Bearer " + svToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.companyScore").value(8.5))
                .andExpect(jsonPath("$.data.lecturerScore").value(9.0))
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
                .andExpect(jsonPath("$.data.majorName").value("Công trình Thủy lợi"));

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
                .andExpect(jsonPath("$.data.activePositionsCount", greaterThanOrEqualTo(1)));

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
}
