package vn.edu.tlu.gims.controller;

import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.tlu.gims.dto.account.*;
import vn.edu.tlu.gims.dto.common.ApiResponse;
import vn.edu.tlu.gims.dto.common.PageResponse;
import vn.edu.tlu.gims.security.GimsUserDetails;
import vn.edu.tlu.gims.service.AccountManagementService;
import vn.edu.tlu.gims.service.StudentBulkImportService;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/accounts")
@PreAuthorize("hasRole('GIANGVIEN')")
public class AccountManagementController {

    private static final MediaType XLSX_MEDIA_TYPE = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    );

    private final AccountManagementService accountService;
    private final StudentBulkImportService studentBulkImportService;

    public AccountManagementController(
            AccountManagementService accountService,
            StudentBulkImportService studentBulkImportService
    ) {
        this.accountService = accountService;
        this.studentBulkImportService = studentBulkImportService;
    }

    @GetMapping
    public ApiResponse<List<AccountDto>> getAccounts(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String keyword
    ) {
        return ApiResponse.ok(accountService.getManagedAccounts(role, keyword));
    }

    @GetMapping("/paged")
    public ApiResponse<PageResponse<AccountDto>> getAccountsPaged(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(accountService.getManagedAccountsPaged(role, keyword, page, size));
    }

    @PostMapping("/students")
    public ApiResponse<AccountDto> createStudent(@Valid @RequestBody CreateStudentAccountRequest request) {
        return ApiResponse.ok("Đã tạo tài khoản sinh viên thành công",
                accountService.createStudentAccount(request));
    }

    @PutMapping("/students/{userId}")
    public ApiResponse<AccountDto> updateStudent(
            @PathVariable Long userId,
            @Valid @RequestBody UpdateStudentAccountRequest request
    ) {
        return ApiResponse.ok("Đã cập nhật thông tin tài khoản sinh viên",
                accountService.updateStudentAccount(userId, request));
    }

    @GetMapping("/students/import-template")
    public ResponseEntity<byte[]> downloadStudentImportTemplate() {
        byte[] bytes = studentBulkImportService.generateTemplateExcel();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(XLSX_MEDIA_TYPE);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("Mau_Nhap_SinhVien_GIMS.xlsx", StandardCharsets.UTF_8)
                .build());
        return ResponseEntity.ok().headers(headers).body(bytes);
    }

    @PostMapping(value = "/students/import/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<StudentImportResultDto> previewStudentImport(
            @RequestPart("file") MultipartFile file
    ) {
        return ApiResponse.ok(studentBulkImportService.previewImport(file));
    }

    @PostMapping(value = "/students/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<StudentImportResultDto> importStudents(
            @RequestPart("file") MultipartFile file
    ) {
        StudentImportResultDto result = studentBulkImportService.importStudents(file);
        String msg = "Đã tạo thành công " + result.getCreatedCount() + "/" + result.getTotalRows() + " tài khoản sinh viên";
        return ApiResponse.ok(msg, result);
    }

    @PostMapping("/students/import/export-result")
    public ResponseEntity<byte[]> exportStudentImportResult(
            @RequestBody List<StudentImportRowDto> createdRows
    ) {
        byte[] bytes = studentBulkImportService.generateResultExcel(createdRows);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(XLSX_MEDIA_TYPE);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("DanhSach_TaiKhoan_SinhVien_GIMS.xlsx", StandardCharsets.UTF_8)
                .build());
        return ResponseEntity.ok().headers(headers).body(bytes);
    }

    @PostMapping("/companies")
    public ApiResponse<AccountDto> createCompany(@Valid @RequestBody CreateCompanyAccountRequest request) {
        return ApiResponse.ok("Đã tạo tài khoản doanh nghiệp thành công",
                accountService.createCompanyAccount(request));
    }

    @PutMapping("/companies/{userId}")
    public ApiResponse<AccountDto> updateCompany(
            @PathVariable Long userId,
            @Valid @RequestBody UpdateCompanyAccountRequest request
    ) {
        return ApiResponse.ok("Đã cập nhật thông tin tài khoản doanh nghiệp",
                accountService.updateCompanyAccount(userId, request));
    }

    @PostMapping("/lecturers")
    public ApiResponse<AccountDto> createLecturer(@Valid @RequestBody CreateLecturerAccountRequest request) {
        return ApiResponse.ok("Đã tạo tài khoản giảng viên thành công",
                accountService.createLecturerAccount(request));
    }

    @PutMapping("/lecturers/{userId}")
    public ApiResponse<AccountDto> updateLecturer(
            @PathVariable Long userId,
            @Valid @RequestBody UpdateLecturerAccountRequest request
    ) {
        return ApiResponse.ok("Đã cập nhật thông tin giảng viên",
                accountService.updateLecturerAccount(userId, request));
    }

    @PostMapping("/lecturers/{userId}/approve")
    public ApiResponse<AccountDto> approveLecturer(@PathVariable Long userId) {
        return ApiResponse.ok("Đã phê duyệt tài khoản giảng viên",
                accountService.approveLecturerAccount(userId));
    }

    @DeleteMapping("/lecturers/{userId}/reject")
    public ApiResponse<Void> rejectLecturer(@PathVariable Long userId) {
        accountService.rejectLecturerAccount(userId);
        return ApiResponse.ok("Đã từ chối và xóa yêu cầu đăng ký giảng viên", null);
    }

    @PatchMapping("/{userId}/toggle-active")
    public ApiResponse<AccountDto> toggleActive(
            @PathVariable Long userId,
            @AuthenticationPrincipal GimsUserDetails principal
    ) {
        AccountDto updated = accountService.toggleAccountActive(userId, principal.getId());
        String msg = updated.isActive() ? "Đã mở khóa tài khoản" : "Đã khóa tài khoản";
        return ApiResponse.ok(msg, updated);
    }

    @PostMapping("/{userId}/reset-password")
    public ApiResponse<Map<String, String>> resetPassword(@PathVariable Long userId) {
        String defaultPassword = accountService.resetDefaultPassword(userId);
        return ApiResponse.ok(
                "Đã đặt lại mật khẩu về mặc định",
                Map.of("defaultPassword", defaultPassword)
        );
    }
}
