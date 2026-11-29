package vn.edu.tlu.gims.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.tlu.gims.dto.common.ApiResponse;
import vn.edu.tlu.gims.dto.student.StudentSummaryDto;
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
}
