package vn.edu.tlu.gims;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManagerFactory;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import vn.edu.tlu.gims.security.LoginRateLimitService;

import java.util.Arrays;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PerformanceAndPaginationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private Flyway flyway;

    @Autowired
    private LoginRateLimitService loginRateLimitService;

    @BeforeEach
    void resetRateLimitState() {
        loginRateLimitService.clearAll();
    }

    private Statistics hibernateStats() {
        SessionFactory sf = entityManagerFactory.unwrap(SessionFactory.class);
        Statistics stats = sf.getStatistics();
        stats.setStatisticsEnabled(true);
        return stats;
    }

    private String loginAndGetToken(String username, String password, String role) throws Exception {
        String body = """
                {"username":"%s","password":"%s","role":"%s"}
                """.formatted(username, password, role);
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("token").asText();
    }

    @Test
    void testFlywayMigrationsAndPerformanceIndexesApplied() {
        List<String> versions = Arrays.stream(flyway.info().applied())
                .filter(info -> info.getState().isApplied())
                .map(MigrationInfo::getVersion)
                .filter(v -> v != null)
                .map(Object::toString)
                .toList();
        assertTrue(versions.contains("1"), "Flyway V1__init_schema.sql phải được thực thi thành công");
        assertTrue(versions.contains("2"), "Flyway V2__add_performance_indexes.sql phải được thực thi thành công");

        Integer idxCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(DISTINCT INDEX_NAME) FROM INFORMATION_SCHEMA.INDEXES
                WHERE UPPER(INDEX_NAME) IN (
                    'IDX_USERS_ROLE_ACTIVE',
                    'IDX_STUDENTS_MAJOR_STATUS',
                    'IDX_BATCHES_STATUS_REG_END',
                    'IDX_POSITIONS_BATCH_STATUS',
                    'IDX_POSITIONS_COMPANY_BATCH',
                    'IDX_POSITIONS_MAJOR_STATUS',
                    'IDX_APPLICATIONS_BATCH_STATUS',
                    'IDX_APPLICATIONS_POSITION_STATUS',
                    'IDX_TASKS_COMPANY_BATCH_DEADLINE',
                    'IDX_TASKS_STATUS_DEADLINE',
                    'IDX_SUBMISSIONS_STUDENT_TASK',
                    'IDX_EVALUATIONS_BATCH_STUDENT',
                    'IDX_NOTIFICATIONS_USER_READ_CREATED',
                    'IDX_REVOKED_TOKENS_EXPIRES'
                )
                """,
                Integer.class
        );
        System.out.println("[GIMS-PERF] Flyway versions applied: " + versions + ", performance indexes found: " + idxCount);
        assertEquals(14, idxCount, "Cả 14 index hiệu năng trong V2 phải tồn tại trong schema");
    }

    @Test
    void testNoNPlusOneQueriesAcrossAllCoreServices() throws Exception {
        String gvToken = loginAndGetToken("GV102", "123456", "GIANGVIEN");
        String dnToken = loginAndGetToken("vienkhthuyloi", "123456", "DOANHNGHIEP");
        String svToken = loginAndGetToken("nguyenvanan", "sinhvien123", "SINHVIEN");

        Statistics stats = hibernateStats();

        // 1. GET /api/students (StudentQueryService)
        stats.clear();
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(8))));
        long studentsSql = stats.getPrepareStatementCount();

        // 2. GET /api/positions/approved (PositionService)
        stats.clear();
        mockMvc.perform(get("/api/positions/approved").header("Authorization", "Bearer " + svToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(6))));
        long positionsSql = stats.getPrepareStatementCount();

        // 3. GET /api/evaluations/faculty (EvaluationService)
        stats.clear();
        mockMvc.perform(get("/api/evaluations/faculty").header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(8))));
        long evaluationsSql = stats.getPrepareStatementCount();

        // 4. GET /api/tasks/company (TaskSubmissionService)
        stats.clear();
        mockMvc.perform(get("/api/tasks/company").header("Authorization", "Bearer " + dnToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))));
        long tasksSql = stats.getPrepareStatementCount();

        // 5. GET /api/profile/me (ProfileService - DOANHNGHIEP dùng SQL COUNT)
        stats.clear();
        mockMvc.perform(get("/api/profile/me").header("Authorization", "Bearer " + dnToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("DOANHNGHIEP"));
        long profileSql = stats.getPrepareStatementCount();

        // 6. GET /api/accounts (AccountManagementService - batch IN thay vì 3x findAll)
        stats.clear();
        mockMvc.perform(get("/api/accounts").header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(10))));
        long accountsSql = stats.getPrepareStatementCount();

        System.out.printf(
                "[GIMS-PERF] SQL statement counts (including 2 JWT auth queries) -> "
                        + "students=%d, positions=%d, evaluations=%d, companyTasks=%d, companyProfile=%d, accounts=%d%n",
                studentsSql, positionsSql, evaluationsSql, tasksSql, profileSql, accountsSql
        );

        assertTrue(studentsSql <= 10, "GET /api/students phải <= 10 câu SQL (thực tế: " + studentsSql + ")");
        assertTrue(positionsSql <= 7, "GET /api/positions/approved phải <= 7 câu SQL (thực tế: " + positionsSql + ")");
        assertTrue(evaluationsSql <= 8, "GET /api/evaluations/faculty phải <= 8 câu SQL (thực tế: " + evaluationsSql + ")");
        assertTrue(tasksSql <= 9, "GET /api/tasks/company phải <= 9 câu SQL (thực tế: " + tasksSql + ")");
        assertTrue(profileSql <= 8, "GET /api/profile/me phải <= 8 câu SQL (thực tế: " + profileSql + ")");
        assertTrue(accountsSql <= 8, "GET /api/accounts phải <= 8 câu SQL (thực tế: " + accountsSql + ")");
    }

    @Test
    void testServerSidePaginationAndSqlFiltering() throws Exception {
        String gvToken = loginAndGetToken("GV102", "123456", "GIANGVIEN");
        String dnToken = loginAndGetToken("vienkhthuyloi", "123456", "DOANHNGHIEP");
        String svToken = loginAndGetToken("nguyenvanan", "sinhvien123", "SINHVIEN");

        // 1. GET /api/students/paged (page 0 & page 1 + SQL keyword)
        MvcResult svPage0Res = mockMvc.perform(get("/api/students/paged")
                        .param("page", "0")
                        .param("size", "3")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(3))
                .andExpect(jsonPath("$.data.first").value(true))
                .andExpect(jsonPath("$.data.last").value(false))
                .andExpect(jsonPath("$.data.content", hasSize(3)))
                .andExpect(jsonPath("$.data.totalElements", greaterThanOrEqualTo(8)))
                .andReturn();
        long firstIdPage0 = objectMapper.readTree(svPage0Res.getResponse().getContentAsString())
                .path("data").path("content").get(0).path("id").asLong();

        MvcResult svPage1Res = mockMvc.perform(get("/api/students/paged")
                        .param("page", "1")
                        .param("size", "3")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.first").value(false))
                .andExpect(jsonPath("$.data.content", hasSize(3)))
                .andReturn();
        long firstIdPage1 = objectMapper.readTree(svPage1Res.getResponse().getContentAsString())
                .path("data").path("content").get(0).path("id").asLong();
        assertNotEquals(firstIdPage0, firstIdPage1, "Trang 0 và trang 1 phải trả về bản ghi khác nhau");

        // SQL keyword filter theo MSSV
        mockMvc.perform(get("/api/students/paged")
                        .param("keyword", "2051060123")
                        .param("page", "0")
                        .param("size", "10")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].studentCode").value("2051060123"));

        // 2. GET /api/positions/approved/paged
        mockMvc.perform(get("/api/positions/approved/paged")
                        .param("page", "0")
                        .param("size", "2")
                        .header("Authorization", "Bearer " + svToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(2)))
                .andExpect(jsonPath("$.data.totalElements", greaterThanOrEqualTo(6)))
                .andExpect(jsonPath("$.data.totalPages", greaterThanOrEqualTo(3)));

        mockMvc.perform(get("/api/positions/approved/paged")
                        .param("keyword", "AutoCAD")
                        .param("page", "0")
                        .param("size", "6")
                        .header("Authorization", "Bearer " + svToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", greaterThanOrEqualTo(1)));

        // 3. GET /api/positions/faculty/paged
        mockMvc.perform(get("/api/positions/faculty/paged")
                        .param("status", "APPROVED")
                        .param("page", "0")
                        .param("size", "3")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(3)))
                .andExpect(jsonPath("$.data.content[*].status", everyItem(equalTo("APPROVED"))));

        // 4. GET /api/applications/company/paged
        mockMvc.perform(get("/api/applications/company/paged")
                        .param("page", "0")
                        .param("size", "2")
                        .header("Authorization", "Bearer " + dnToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.size").value(2))
                .andExpect(jsonPath("$.data.totalElements", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.content", hasSize(greaterThanOrEqualTo(1))));

        // 5. GET /api/accounts/paged (lọc SQL EXISTS theo studentCode + phân trang)
        mockMvc.perform(get("/api/accounts/paged")
                        .param("role", "SINHVIEN")
                        .param("page", "0")
                        .param("size", "3")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(3)))
                .andExpect(jsonPath("$.data.content[*].role", everyItem(equalTo("SINHVIEN"))))
                .andExpect(jsonPath("$.data.totalElements", greaterThanOrEqualTo(8)));

        mockMvc.perform(get("/api/accounts/paged")
                        .param("role", "SINHVIEN")
                        .param("keyword", "2051060123")
                        .param("page", "0")
                        .param("size", "10")
                        .header("Authorization", "Bearer " + gvToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].username").value("nguyenvanan"));
    }
}
