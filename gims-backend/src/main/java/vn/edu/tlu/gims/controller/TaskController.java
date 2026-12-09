package vn.edu.tlu.gims.controller;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.edu.tlu.gims.dto.common.ApiResponse;
import vn.edu.tlu.gims.dto.task.TaskDto;
import vn.edu.tlu.gims.dto.task.TaskRequest;
import vn.edu.tlu.gims.security.GimsUserDetails;
import vn.edu.tlu.gims.service.TaskSubmissionService;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskSubmissionService taskSubmissionService;

    public TaskController(TaskSubmissionService taskSubmissionService) {
        this.taskSubmissionService = taskSubmissionService;
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('SINHVIEN')")
    public ApiResponse<List<TaskDto>> getMyTasks(@AuthenticationPrincipal GimsUserDetails principal) {
        return ApiResponse.ok(taskSubmissionService.getMyTasks(principal.getId()));
    }

    @GetMapping("/company")
    @PreAuthorize("hasRole('DOANHNGHIEP')")
    public ApiResponse<List<TaskDto>> getCompanyTasks(@AuthenticationPrincipal GimsUserDetails principal) {
        return ApiResponse.ok(taskSubmissionService.getCompanyTasks(principal.getId()));
    }

    @PostMapping
    @PreAuthorize("hasRole('DOANHNGHIEP')")
    public ApiResponse<TaskDto> createTask(
            @AuthenticationPrincipal GimsUserDetails principal,
            @Valid @RequestBody TaskRequest request
    ) {
        return ApiResponse.ok("Đã giao nhiệm vụ mới", taskSubmissionService.createTask(principal.getId(), request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('DOANHNGHIEP')")
    public ApiResponse<TaskDto> updateTask(
            @AuthenticationPrincipal GimsUserDetails principal,
            @PathVariable Long id,
            @Valid @RequestBody TaskRequest request
    ) {
        return ApiResponse.ok("Đã cập nhật nhiệm vụ", taskSubmissionService.updateTask(principal.getId(), id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('DOANHNGHIEP')")
    public ApiResponse<Void> deleteTask(
            @AuthenticationPrincipal GimsUserDetails principal,
            @PathVariable Long id
    ) {
        taskSubmissionService.deleteTask(principal.getId(), id);
        return ApiResponse.ok("Đã xóa nhiệm vụ thực tập", null);
    }
}
