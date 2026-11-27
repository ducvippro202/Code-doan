package vn.edu.tlu.gims.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.tlu.gims.dto.common.ApiResponse;
import vn.edu.tlu.gims.entity.Major;
import vn.edu.tlu.gims.repository.MajorRepository;

import java.util.List;

@RestController
@RequestMapping("/api/majors")
public class MajorController {

    private final MajorRepository majorRepository;

    public MajorController(MajorRepository majorRepository) {
        this.majorRepository = majorRepository;
    }

    @GetMapping
    public ApiResponse<List<Major>> getAllMajors() {
        return ApiResponse.ok(majorRepository.findAll());
    }
}
