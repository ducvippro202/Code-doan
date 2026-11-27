package vn.edu.tlu.gims;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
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

    private String loginAndGetToken(String username, String password) throws Exception {
        String body = """
                {"username":"%s","password":"%s"}
                """.formatted(username, password);
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("token").asText();
    }

    @Test
    void testAuthAndRoleBasedAccessControl() throws Exception {
        // Sai mật khẩu -> 401
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"2051060123\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());

        // Đăng nhập 3 vai trò
        String svToken = loginAndGetToken("2051060123", "123456");
        String dnToken = loginAndGetToken("vienkhthuyloi", "123456");
        String gvToken = loginAndGetToken("GV102", "123456");

        // GET /api/auth/me
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + svToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("STUDENT"))
                .andExpect(jsonPath("$.data.code").value("2051060123"));

        // Sinh viên không được truy cập danh sách tổng sinh viên của Khoa -> 403
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + svToken))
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
        String svToken = loginAndGetToken("2051060123", "123456");
        String dnToken = loginAndGetToken("vienkhthuyloi", "123456");
        String gvToken = loginAndGetToken("GV102", "123456");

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

        // 7. Doanh nghiệp duyệt hồ sơ -> APPROVED
        mockMvc.perform(put("/api/applications/" + appId + "/approve")
                        .header("Authorization", "Bearer " + dnToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        // 8. Hồ sơ đã duyệt -> SV không thể tự hủy nữa (400)
        mockMvc.perform(delete("/api/applications/my")
                        .header("Authorization", "Bearer " + svToken))
                .andExpect(status().isBadRequest());
    }
}
