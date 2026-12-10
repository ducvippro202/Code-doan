package vn.edu.tlu.gims.controller;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.edu.tlu.gims.dto.common.ApiResponse;
import vn.edu.tlu.gims.dto.common.PageResponse;
import vn.edu.tlu.gims.dto.student.LecturerDto;
import vn.edu.tlu.gims.dto.student.StudentSummaryDto;
import vn.edu.tlu.gims.dto.student.UpdateInternStatusRequest;
import vn.edu.tlu.gims.security.GimsUserDetails;
import vn.edu.tlu.gims.service.StudentQueryService;

import java.util.List;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentQueryService studentQueryService;

    public StudentController(StudentQueryService studentQueryService) {
        this.studentQueryService = studentQueryService;
    }

    @GetMapping
    @PreAuthorize("hasRole('GIANGVIEN')")
    public ApiResponse<List<StudentSummaryDto>> getAllStudents(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long majorId
    ) {
        return ApiResponse.ok(studentQueryService.getAllStudentsForFaculty(keyword, majorId));
    }

    @GetMapping("/paged")
    @PreAuthorize("hasRole('GIANGVIEN')")
    public ApiResponse<PageResponse<StudentSummaryDto>> getStudentsPaged(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long majorId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(studentQueryService.getStudentsPagedForFaculty(keyword, majorId, page, size));
    }

    @PatchMapping("/{studentId}/intern-status")
    @PreAuthorize("hasAnyRole('GIANGVIEN','DOANHNGHIEP')")
    public ApiResponse<StudentSummaryDto> updateInternStatus(
            @PathVariable Long studentId,
            @Valid @RequestBody UpdateInternStatusRequest request,
            @AuthenticationPrincipal GimsUserDetails principal
    ) {
        return ApiResponse.ok("Đã cập nhật trạng thái thực tập của sinh viên",
                studentQueryService.updateInternStatus(studentId, request.getInternStatus(), principal));
    }

    @GetMapping("/lecturers")
    @PreAuthorize("hasRole('GIANGVIEN')")
    public ApiResponse<List<LecturerDto>> getLecturers() {
        return ApiResponse.ok(studentQueryService.getAllLecturers());
    }
}
