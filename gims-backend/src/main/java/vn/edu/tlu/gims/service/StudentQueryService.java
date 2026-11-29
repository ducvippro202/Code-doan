package vn.edu.tlu.gims.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.tlu.gims.dto.student.StudentSummaryDto;
import vn.edu.tlu.gims.entity.*;
import vn.edu.tlu.gims.entity.enums.ApplicationStatus;
import vn.edu.tlu.gims.exception.ResourceNotFoundException;
import vn.edu.tlu.gims.repository.*;

import java.util.List;
import java.util.Optional;

@Service
public class StudentQueryService {

    private final StudentRepository studentRepository;
    private final CompanyRepository companyRepository;
    private final ApplicationRepository applicationRepository;
    private final TaskRepository taskRepository;
    private final SubmissionRepository submissionRepository;
    private final EvaluationRepository evaluationRepository;

    public StudentQueryService(
            StudentRepository studentRepository,
            CompanyRepository companyRepository,
            ApplicationRepository applicationRepository,
            TaskRepository taskRepository,
            SubmissionRepository submissionRepository,
            EvaluationRepository evaluationRepository
    ) {
        this.studentRepository = studentRepository;
        this.companyRepository = companyRepository;
        this.applicationRepository = applicationRepository;
        this.taskRepository = taskRepository;
        this.submissionRepository = submissionRepository;
        this.evaluationRepository = evaluationRepository;
    }

    @Transactional(readOnly = true)
    public List<StudentSummaryDto> getAllStudentsForFaculty(String keyword, Long majorId) {
        String q = keyword == null ? "" : keyword.trim().toLowerCase();
        return studentRepository.findAllByOrderByIdAsc().stream()
                .filter(s -> majorId == null || s.getMajor().getId().equals(majorId))
                .filter(s -> q.isEmpty()
                        || s.getUser().getFullName().toLowerCase().contains(q)
                        || s.getStudentCode().toLowerCase().contains(q))
                .map(this::buildSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StudentSummaryDto> getCompanyInterns(Long companyUserId) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));

        return applicationRepository.findByPositionCompanyIdOrderByIdAsc(company.getId()).stream()
                .filter(a -> a.getStatus() != ApplicationStatus.REJECTED)
                .map(a -> buildSummary(a.getStudent()))
                .toList();
    }

    private StudentSummaryDto buildSummary(Student sv) {
        StudentSummaryDto dto = new StudentSummaryDto();
        dto.setId(sv.getId());
        dto.setName(sv.getUser().getFullName());
        dto.setAvatarLetter(sv.getAvatarLetter());
        dto.setStudentCode(sv.getStudentCode());
        dto.setEmail(sv.getUser().getEmail());
        dto.setMajorId(sv.getMajor().getId());
        dto.setMajorName(sv.getMajor().getName());
        dto.setClassName(sv.getClassName());
        dto.setGpa(sv.getGpa());
        dto.setInternStatus(sv.getInternStatus().name());

        Optional<Application> appOpt = applicationRepository.findFirstByStudentIdOrderByIdDesc(sv.getId());
        long totalTasks = 5;
        if (appOpt.isPresent()) {
            Application app = appOpt.get();
            dto.setPositionId(app.getPosition().getId());
            dto.setPositionTitle(app.getPosition().getTitle());
            dto.setCompanyName(app.getPosition().getCompany().getName());
            dto.setCompanyShortName(app.getPosition().getCompany().getShortName());
            dto.setApprovalStatus(app.getStatus().name());

            long companyTasks = taskRepository.countByCompanyId(app.getPosition().getCompany().getId());
            if (companyTasks > 0) {
                totalTasks = companyTasks;
            }
        } else {
            dto.setApprovalStatus("NONE");
        }

        long submitted = submissionRepository.countByStudentId(sv.getId());
        dto.setSubmittedTasks(submitted);
        dto.setTotalTasks(totalTasks);
        int progress = totalTasks > 0 ? (int) Math.min(100, Math.round((submitted * 100.0) / totalTasks)) : 0;
        dto.setProgressPercent(progress);

        evaluationRepository.findFirstByStudentIdOrderByIdDesc(sv.getId()).ifPresent((Evaluation ev) -> {
            dto.setCompanyScore(ev.getCompanyScore());
            dto.setCompanyComment(ev.getCompanyComment());
            dto.setLecturerScore(ev.getLecturerScore());
            dto.setFinalScore(ev.getFinalScore());
            dto.setRankLabel(ev.getRankLabel());
        });

        return dto;
    }
}
