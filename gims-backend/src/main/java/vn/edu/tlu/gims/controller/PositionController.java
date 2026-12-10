package vn.edu.tlu.gims.controller;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.edu.tlu.gims.dto.common.ApiResponse;
import vn.edu.tlu.gims.dto.common.PageResponse;
import vn.edu.tlu.gims.dto.position.PositionDto;
import vn.edu.tlu.gims.dto.position.PositionRequest;
import vn.edu.tlu.gims.dto.position.RejectRequest;
import vn.edu.tlu.gims.security.GimsUserDetails;
import vn.edu.tlu.gims.service.PositionService;

import java.util.List;

@RestController
@RequestMapping("/api/positions")
public class PositionController {

    private final PositionService positionService;

    public PositionController(PositionService positionService) {
        this.positionService = positionService;
    }

    @GetMapping("/approved")
    public ApiResponse<List<PositionDto>> getApproved(
            @RequestParam(required = false) String field,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long majorId,
            @RequestParam(required = false) Long batchId
    ) {
        return ApiResponse.ok(positionService.getApprovedPositions(field, keyword, majorId, batchId));
    }

    @GetMapping("/approved/paged")
    public ApiResponse<PageResponse<PositionDto>> getApprovedPaged(
            @RequestParam(required = false) String field,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long majorId,
            @RequestParam(required = false) Long batchId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "6") int size
    ) {
        return ApiResponse.ok(positionService.getApprovedPositionsPaged(field, keyword, majorId, batchId, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<PositionDto> getDetail(
            @PathVariable Long id,
            @AuthenticationPrincipal GimsUserDetails principal
    ) {
        return ApiResponse.ok(positionService.getById(id, principal));
    }

    @GetMapping("/company/my")
    @PreAuthorize("hasRole('DOANHNGHIEP')")
    public ApiResponse<List<PositionDto>> getMyCompanyPositions(
            @AuthenticationPrincipal GimsUserDetails principal,
            @RequestParam(required = false) Long batchId
    ) {
        return ApiResponse.ok(positionService.getMyCompanyPositions(principal.getId(), batchId));
    }

    @PostMapping
    @PreAuthorize("hasRole('DOANHNGHIEP')")
    public ApiResponse<PositionDto> create(
            @AuthenticationPrincipal GimsUserDetails principal,
            @Valid @RequestBody PositionRequest request
    ) {
        return ApiResponse.ok("Đã lưu vị trí tuyển dụng", positionService.createPosition(principal.getId(), request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('DOANHNGHIEP')")
    public ApiResponse<PositionDto> update(
            @AuthenticationPrincipal GimsUserDetails principal,
            @PathVariable Long id,
            @Valid @RequestBody PositionRequest request
    ) {
        return ApiResponse.ok("Đã cập nhật vị trí tuyển dụng", positionService.updatePosition(principal.getId(), id, request));
    }

    @PatchMapping("/{id}/submit")
    @PreAuthorize("hasRole('DOANHNGHIEP')")
    public ApiResponse<PositionDto> submitForApproval(
            @AuthenticationPrincipal GimsUserDetails principal,
            @PathVariable Long id
    ) {
        return ApiResponse.ok("Đã gửi vị trí cho Khoa phê duyệt", positionService.submitForApproval(principal.getId(), id));
    }

    @PatchMapping("/{id}/recall")
    @PreAuthorize("hasRole('DOANHNGHIEP')")
    public ApiResponse<PositionDto> recall(
            @AuthenticationPrincipal GimsUserDetails principal,
            @PathVariable Long id
    ) {
        return ApiResponse.ok("Đã thu hồi vị trí tuyển dụng", positionService.recallPosition(principal.getId(), id));
    }

    @GetMapping("/faculty")
    @PreAuthorize("hasRole('GIANGVIEN')")
    public ApiResponse<List<PositionDto>> getForFaculty(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long batchId
    ) {
        return ApiResponse.ok(positionService.getPositionsForFaculty(status, batchId));
    }

    @GetMapping("/faculty/paged")
    @PreAuthorize("hasRole('GIANGVIEN')")
    public ApiResponse<PageResponse<PositionDto>> getForFacultyPaged(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long batchId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(positionService.getPositionsForFacultyPaged(status, batchId, page, size));
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasRole('GIANGVIEN')")
    public ApiResponse<PositionDto> approve(@PathVariable Long id) {
        return ApiResponse.ok("Đã duyệt vị trí tuyển dụng", positionService.approvePosition(id));
    }

    @PutMapping("/{id}/reject")
    @PreAuthorize("hasRole('GIANGVIEN')")
    public ApiResponse<PositionDto> reject(
            @PathVariable Long id,
            @RequestBody(required = false) RejectRequest request
    ) {
        String reason = request != null ? request.getReason() : null;
        return ApiResponse.ok("Đã từ chối vị trí tuyển dụng", positionService.rejectPosition(id, reason));
    }
}
