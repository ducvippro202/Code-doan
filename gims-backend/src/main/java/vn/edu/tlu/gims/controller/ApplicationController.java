package vn.edu.tlu.gims.controller;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.edu.tlu.gims.dto.application.ApplicationDto;
import vn.edu.tlu.gims.dto.application.ApplicationRequest;
import vn.edu.tlu.gims.dto.application.AssignLecturerRequest;
import vn.edu.tlu.gims.dto.common.ApiResponse;
import vn.edu.tlu.gims.dto.common.PageResponse;
import vn.edu.tlu.gims.security.GimsUserDetails;
import vn.edu.tlu.gims.service.ApplicationService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('SINHVIEN')")
    public ApiResponse<ApplicationDto> getMyApplication(@AuthenticationPrincipal GimsUserDetails principal) {
        return ApiResponse.ok(applicationService.getMyApplication(principal.getId()));
    }

    @PostMapping
    @PreAuthorize("hasRole('SINHVIEN')")
    public ApiResponse<ApplicationDto> register(
            @AuthenticationPrincipal GimsUserDetails principal,
            @Valid @RequestBody ApplicationRequest request
    ) {
        return ApiResponse.ok("Đăng ký vị trí thực tập thành công",
                applicationService.registerPosition(principal.getId(), request.getPositionId(), request.getNote()));
    }

    @DeleteMapping("/my")
    @PreAuthorize("hasRole('SINHVIEN')")
    public ApiResponse<Void> cancelMyApplication(@AuthenticationPrincipal GimsUserDetails principal) {
        applicationService.cancelMyApplication(principal.getId());
        return ApiResponse.ok("Đã hủy đăng ký vị trí thực tập", null);
    }

    @GetMapping("/company")
    @PreAuthorize("hasRole('DOANHNGHIEP')")
    public ApiResponse<List<ApplicationDto>> getCompanyApplications(
            @AuthenticationPrincipal GimsUserDetails principal,
            @RequestParam(required = false) Long positionId,
            @RequestParam(required = false) String status
    ) {
        return ApiResponse.ok(applicationService.getCompanyApplications(principal.getId(), positionId, status));
    }

    @GetMapping("/company/paged")
    @PreAuthorize("hasRole('DOANHNGHIEP')")
    public ApiResponse<PageResponse<ApplicationDto>> getCompanyApplicationsPaged(
            @AuthenticationPrincipal GimsUserDetails principal,
            @RequestParam(required = false) Long positionId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(applicationService.getCompanyApplicationsPaged(
                principal.getId(), positionId, status, page, size
        ));
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasRole('DOANHNGHIEP')")
    public ApiResponse<ApplicationDto> approve(
            @AuthenticationPrincipal GimsUserDetails principal,
            @PathVariable Long id
    ) {
        return ApiResponse.ok("Đã duyệt hồ sơ đăng ký thực tập",
                applicationService.reviewApplication(principal.getId(), id, true));
    }

    @PutMapping("/{id}/reject")
    @PreAuthorize("hasRole('DOANHNGHIEP')")
    public ApiResponse<ApplicationDto> reject(
            @AuthenticationPrincipal GimsUserDetails principal,
            @PathVariable Long id
    ) {
        return ApiResponse.ok("Đã từ chối hồ sơ đăng ký thực tập",
                applicationService.reviewApplication(principal.getId(), id, false));
    }

    @PostMapping("/company/approve-all-pending")
    @PreAuthorize("hasRole('DOANHNGHIEP')")
    public ApiResponse<Map<String, Integer>> approveAllPending(@AuthenticationPrincipal GimsUserDetails principal) {
        int approvedCount = applicationService.approveAllPendingForCompany(principal.getId());
        return ApiResponse.ok("Đã duyệt " + approvedCount + " hồ sơ theo chỉ tiêu",
                Map.of("approvedCount", approvedCount));
    }

    @PatchMapping("/{id}/lecturer")
    @PreAuthorize("hasRole('GIANGVIEN')")
    public ApiResponse<ApplicationDto> assignLecturer(
            @PathVariable Long id,
            @Valid @RequestBody AssignLecturerRequest request
    ) {
        return ApiResponse.ok("Đã phân công giảng viên hướng dẫn",
                applicationService.assignLecturer(id, request.getLecturerId()));
    }
}
