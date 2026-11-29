package vn.edu.tlu.gims.controller;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.edu.tlu.gims.dto.common.ApiResponse;
import vn.edu.tlu.gims.dto.evaluation.CompanyEvaluationRequest;
import vn.edu.tlu.gims.dto.evaluation.EvaluationDto;
import vn.edu.tlu.gims.dto.evaluation.LecturerEvaluationRequest;
import vn.edu.tlu.gims.security.GimsUserDetails;
import vn.edu.tlu.gims.service.EvaluationService;

import java.util.List;

@RestController
@RequestMapping("/api/evaluations")
public class EvaluationController {

    private final EvaluationService evaluationService;

    public EvaluationController(EvaluationService evaluationService) {
        this.evaluationService = evaluationService;
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('SINHVIEN')")
    public ApiResponse<EvaluationDto> getMyEvaluation(@AuthenticationPrincipal GimsUserDetails principal) {
        return ApiResponse.ok(evaluationService.getMyEvaluation(principal.getId()));
    }

    @GetMapping("/company")
    @PreAuthorize("hasRole('DOANHNGHIEP')")
    public ApiResponse<List<EvaluationDto>> getCompanyEvaluations(@AuthenticationPrincipal GimsUserDetails principal) {
        return ApiResponse.ok(evaluationService.getCompanyEvaluations(principal.getId()));
    }

    @PutMapping("/company/{studentId}")
    @PreAuthorize("hasRole('DOANHNGHIEP')")
    public ApiResponse<EvaluationDto> saveCompanyEvaluation(
            @AuthenticationPrincipal GimsUserDetails principal,
            @PathVariable Long studentId,
            @Valid @RequestBody CompanyEvaluationRequest request
    ) {
        return ApiResponse.ok("Đã lưu đánh giá doanh nghiệp",
                evaluationService.saveCompanyEvaluation(principal.getId(), studentId, request));
    }

    @GetMapping("/faculty")
    @PreAuthorize("hasRole('GIANGVIEN')")
    public ApiResponse<List<EvaluationDto>> getFacultyEvaluations() {
        return ApiResponse.ok(evaluationService.getFacultyEvaluations());
    }

    @PutMapping("/faculty/{studentId}")
    @PreAuthorize("hasRole('GIANGVIEN')")
    public ApiResponse<EvaluationDto> saveLecturerEvaluation(
            @AuthenticationPrincipal GimsUserDetails principal,
            @PathVariable Long studentId,
            @Valid @RequestBody LecturerEvaluationRequest request
    ) {
        return ApiResponse.ok("Đã lưu điểm giảng viên",
                evaluationService.saveLecturerEvaluation(principal.getId(), studentId, request));
    }
}
