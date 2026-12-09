package vn.edu.tlu.gims.controller;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.edu.tlu.gims.dto.common.ApiResponse;
import vn.edu.tlu.gims.dto.company.CompanyDto;
import vn.edu.tlu.gims.dto.company.CompanyUpsertRequest;
import vn.edu.tlu.gims.dto.student.StudentSummaryDto;
import vn.edu.tlu.gims.security.GimsUserDetails;
import vn.edu.tlu.gims.service.CompanyManagementService;
import vn.edu.tlu.gims.service.StudentQueryService;

import java.util.List;

@RestController
@RequestMapping("/api/companies")
public class CompanyController {

    private final CompanyManagementService companyManagementService;
    private final StudentQueryService studentQueryService;

    public CompanyController(
            CompanyManagementService companyManagementService,
            StudentQueryService studentQueryService
    ) {
        this.companyManagementService = companyManagementService;
        this.studentQueryService = studentQueryService;
    }

    @GetMapping
    public ApiResponse<List<CompanyDto>> getAllCompanies() {
        return ApiResponse.ok(companyManagementService.getAllCompanies());
    }

    @PostMapping
    @PreAuthorize("hasRole('GIANGVIEN')")
    public ApiResponse<CompanyDto> createCompany(@Valid @RequestBody CompanyUpsertRequest request) {
        return ApiResponse.ok("Đã thêm doanh nghiệp liên kết mới",
                companyManagementService.createCompany(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('GIANGVIEN')")
    public ApiResponse<CompanyDto> updateCompany(
            @PathVariable Long id,
            @Valid @RequestBody CompanyUpsertRequest request
    ) {
        return ApiResponse.ok("Đã cập nhật thông tin doanh nghiệp",
                companyManagementService.updateCompany(id, request));
    }

    @PatchMapping("/{id}/toggle-approved")
    @PreAuthorize("hasRole('GIANGVIEN')")
    public ApiResponse<CompanyDto> toggleApproved(@PathVariable Long id) {
        CompanyDto updated = companyManagementService.toggleApproved(id);
        String msg = updated.isApproved()
                ? "Đã duyệt trạng thái liên kết doanh nghiệp"
                : "Đã tạm ngưng liên kết doanh nghiệp";
        return ApiResponse.ok(msg, updated);
    }

    @GetMapping("/me/interns")
    @PreAuthorize("hasRole('DOANHNGHIEP')")
    public ApiResponse<List<StudentSummaryDto>> getMyInterns(@AuthenticationPrincipal GimsUserDetails principal) {
        return ApiResponse.ok(studentQueryService.getCompanyInterns(principal.getId()));
    }
}
