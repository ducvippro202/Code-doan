package vn.edu.tlu.gims.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.edu.tlu.gims.dto.common.ApiResponse;
import vn.edu.tlu.gims.dto.student.StudentSummaryDto;
import vn.edu.tlu.gims.entity.Company;
import vn.edu.tlu.gims.repository.CompanyRepository;
import vn.edu.tlu.gims.security.GimsUserDetails;
import vn.edu.tlu.gims.service.StudentQueryService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/companies")
public class CompanyController {

    private final CompanyRepository companyRepository;
    private final StudentQueryService studentQueryService;

    public CompanyController(CompanyRepository companyRepository, StudentQueryService studentQueryService) {
        this.companyRepository = companyRepository;
        this.studentQueryService = studentQueryService;
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> getAllCompanies() {
        List<Map<String, Object>> list = companyRepository.findAll().stream()
                .map((Company c) -> Map.<String, Object>of(
                        "id", c.getId(),
                        "name", c.getName(),
                        "shortName", c.getShortName(),
                        "address", c.getAddress() != null ? c.getAddress() : "",
                        "contactEmail", c.getContactEmail() != null ? c.getContactEmail() : "",
                        "representative", c.getRepresentative() != null ? c.getRepresentative() : "",
                        "approved", c.isApproved()
                ))
                .toList();
        return ApiResponse.ok(list);
    }

    @GetMapping("/me/interns")
    @PreAuthorize("hasRole('DOANHNGHIEP')")
    public ApiResponse<List<StudentSummaryDto>> getMyInterns(@AuthenticationPrincipal GimsUserDetails principal) {
        return ApiResponse.ok(studentQueryService.getCompanyInterns(principal.getId()));
    }
}
