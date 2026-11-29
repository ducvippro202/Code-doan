package vn.edu.tlu.gims.controller;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.tlu.gims.dto.batch.BatchDto;
import vn.edu.tlu.gims.dto.batch.BatchRequest;
import vn.edu.tlu.gims.dto.common.ApiResponse;
import vn.edu.tlu.gims.service.BatchService;

import java.util.List;

@RestController
@RequestMapping("/api/batches")
public class BatchController {

    private final BatchService batchService;

    public BatchController(BatchService batchService) {
        this.batchService = batchService;
    }

    @GetMapping
    public ApiResponse<List<BatchDto>> getAll() {
        return ApiResponse.ok(batchService.getAllBatches());
    }

    @GetMapping("/active")
    public ApiResponse<BatchDto> getActive() {
        return ApiResponse.ok(batchService.getActiveBatch());
    }

    @PostMapping
    @PreAuthorize("hasRole('GIANGVIEN')")
    public ApiResponse<BatchDto> create(@Valid @RequestBody BatchRequest request) {
        return ApiResponse.ok("Đã tạo đợt đăng ký mới", batchService.createBatch(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('GIANGVIEN')")
    public ApiResponse<BatchDto> update(@PathVariable Long id, @Valid @RequestBody BatchRequest request) {
        return ApiResponse.ok("Đã cập nhật đợt đăng ký", batchService.updateBatch(id, request));
    }

    @PatchMapping("/{id}/toggle-status")
    @PreAuthorize("hasRole('GIANGVIEN')")
    public ApiResponse<BatchDto> toggleStatus(@PathVariable Long id) {
        return ApiResponse.ok("Đã cập nhật trạng thái đợt đăng ký", batchService.toggleStatus(id));
    }
}
