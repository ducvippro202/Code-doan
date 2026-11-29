package vn.edu.tlu.gims.controller;

import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.tlu.gims.dto.common.ApiResponse;
import vn.edu.tlu.gims.dto.task.FeedbackRequest;
import vn.edu.tlu.gims.dto.task.SubmissionDto;
import vn.edu.tlu.gims.security.GimsUserDetails;
import vn.edu.tlu.gims.service.TaskSubmissionService;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/submissions")
public class SubmissionController {

    private final TaskSubmissionService taskSubmissionService;

    public SubmissionController(TaskSubmissionService taskSubmissionService) {
        this.taskSubmissionService = taskSubmissionService;
    }

    @PostMapping(value = "/task/{taskId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('SINHVIEN')")
    public ApiResponse<SubmissionDto> submitTask(
            @AuthenticationPrincipal GimsUserDetails principal,
            @PathVariable Long taskId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "studentNote", required = false) String studentNote
    ) {
        return ApiResponse.ok("Nộp báo cáo thực tập thành công",
                taskSubmissionService.submitTask(principal.getId(), taskId, file, studentNote));
    }

    @PutMapping("/{id}/feedback")
    @PreAuthorize("hasRole('DOANHNGHIEP')")
    public ApiResponse<SubmissionDto> saveFeedback(
            @AuthenticationPrincipal GimsUserDetails principal,
            @PathVariable Long id,
            @Valid @RequestBody FeedbackRequest request
    ) {
        return ApiResponse.ok("Đã lưu nhận xét cho bài nộp",
                taskSubmissionService.saveSubmissionFeedback(principal.getId(), id, request.getFeedback()));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadSubmission(
            @AuthenticationPrincipal GimsUserDetails principal,
            @PathVariable Long id
    ) {
        TaskSubmissionService.DownloadFileResult result = taskSubmissionService.loadSubmissionFile(id, principal);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(result.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(result.resource());
    }
}
