package vn.edu.tlu.gims.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.tlu.gims.dto.student.LecturerDto;
import vn.edu.tlu.gims.dto.student.StudentSummaryDto;
import vn.edu.tlu.gims.entity.*;
import vn.edu.tlu.gims.entity.enums.ApplicationStatus;
import vn.edu.tlu.gims.entity.enums.InternStatus;
import vn.edu.tlu.gims.entity.enums.Role;
import vn.edu.tlu.gims.exception.BusinessException;
import vn.edu.tlu.gims.exception.ResourceNotFoundException;
import vn.edu.tlu.gims.repository.*;
import vn.edu.tlu.gims.security.GimsUserDetails;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class StudentQueryService {

    private final StudentRepository studentRepository;
    private final CompanyRepository companyRepository;
    private final LecturerRepository lecturerRepository;
    private final ApplicationRepository applicationRepository;
    private final TaskRepository taskRepository;
    private final SubmissionRepository submissionRepository;
    private final EvaluationRepository evaluationRepository;
    private final BatchService batchService;

    public StudentQueryService(
            StudentRepository studentRepository,
            CompanyRepository companyRepository,
            LecturerRepository lecturerRepository,
            ApplicationRepository applicationRepository,
            TaskRepository taskRepository,
            SubmissionRepository submissionRepository,
            EvaluationRepository evaluationRepository,
            BatchService batchService
    ) {
        this.studentRepository = studentRepository;
        this.companyRepository = companyRepository;
        this.lecturerRepository = lecturerRepository;
        this.applicationRepository = applicationRepository;
        this.taskRepository = taskRepository;
        this.submissionRepository = submissionRepository;
        this.evaluationRepository = evaluationRepository;
        this.batchService = batchService;
    }

    @Transactional(readOnly = true)
    public List<StudentSummaryDto> getAllStudentsForFaculty(String keyword, Long majorId) {
        String q = keyword == null ? "" : keyword.trim().toLowerCase();
        InternshipBatch activeBatch = findActiveBatchOrNull();
        return studentRepository.findAllByOrderByIdAsc().stream()
                .filter(s -> majorId == null || s.getMajor().getId().equals(majorId))
                .filter(s -> q.isEmpty()
                        || s.getUser().getFullName().toLowerCase().contains(q)
                        || s.getStudentCode().toLowerCase().contains(q))
                .map(s -> buildSummary(s, activeBatch))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StudentSummaryDto> getCompanyInterns(Long companyUserId) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
        InternshipBatch activeBatch = findActiveBatchOrNull();
        if (activeBatch == null) {
            return Collections.emptyList();
        }

        return applicationRepository.findByPositionCompanyIdAndBatchIdAndStatusOrderByIdAsc(
                        company.getId(), activeBatch.getId(), ApplicationStatus.APPROVED
                ).stream()
                .map(a -> buildSummary(a.getStudent(), activeBatch))
                .toList();
    }

    @Transactional
    public StudentSummaryDto updateInternStatus(Long studentId, String statusStr, GimsUserDetails principal) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sinh viên ID=" + studentId));
        InternStatus nextStatus;
        try {
            nextStatus = InternStatus.valueOf(statusStr.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("Trạng thái thực tập không hợp lệ: " + statusStr);
        }

        InternshipBatch activeBatch = findActiveBatchOrNull();
        if (principal.getRole() == Role.DOANHNGHIEP) {
            Company company = companyRepository.findByUserId(principal.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
            Application app = activeBatch == null ? null : applicationRepository
                    .findByStudentIdAndBatchId(student.getId(), activeBatch.getId())
                    .orElse(null);
            if (app == null || app.getStatus() != ApplicationStatus.APPROVED
                    || !app.getPosition().getCompany().getId().equals(company.getId())) {
                throw new AccessDeniedException("Bạn chỉ có thể cập nhật trạng thái cho sinh viên đã được duyệt thực tập tại doanh nghiệp của mình");
            }
        }

        student.setInternStatus(nextStatus);
        studentRepository.save(student);
        return buildSummary(student, activeBatch);
    }

    @Transactional(readOnly = true)
    public List<LecturerDto> getAllLecturers() {
        return lecturerRepository.findAll().stream()
                .map(LecturerDto::fromEntity)
                .toList();
    }

    private StudentSummaryDto buildSummary(Student sv, InternshipBatch activeBatch) {
        StudentSummaryDto dto = new StudentSummaryDto();
        dto.setId(sv.getId());
        dto.setName(sv.getUser().getFullName());
        dto.setAvatarLetter(sv.getAvatarLetter());
        dto.setStudentCode(sv.getStudentCode());
        dto.setEmail(sv.getUser().getEmail());
        dto.setPhone(sv.getUser().getPhone());
        dto.setSkills(splitSkills(sv.getSkillsText()));
        dto.setBio(sv.getBio());
        dto.setMajorId(sv.getMajor().getId());
        dto.setMajorName(sv.getMajor().getName());
        dto.setClassName(sv.getClassName());
        dto.setGpa(sv.getGpa());
        dto.setInternStatus(sv.getInternStatus().name());

        Optional<Application> appOpt = activeBatch != null
                ? applicationRepository.findByStudentIdAndBatchId(sv.getId(), activeBatch.getId())
                : Optional.empty();

        long totalTasks = 0;
        long submitted = 0;
        if (appOpt.isPresent()) {
            Application app = appOpt.get();
            dto.setApplicationId(app.getId());
            if (app.getLecturer() != null) {
                dto.setLecturerId(app.getLecturer().getId());
                dto.setLecturerName(app.getLecturer().getUser().getFullName());
            }
            dto.setPositionId(app.getPosition().getId());
            dto.setPositionTitle(app.getPosition().getTitle());
            dto.setCompanyName(app.getPosition().getCompany().getName());
            dto.setCompanyShortName(app.getPosition().getCompany().getShortName());
            dto.setApprovalStatus(app.getStatus().name());

            if (app.getStatus() == ApplicationStatus.APPROVED && activeBatch != null) {
                Long companyId = app.getPosition().getCompany().getId();
                Long positionId = app.getPosition().getId();
                Set<Long> applicableTaskIds = taskRepository
                        .findByCompanyIdAndBatchIdOrderByDeadlineAsc(companyId, activeBatch.getId()).stream()
                        .filter(t -> t.getPosition() == null || t.getPosition().getId().equals(positionId))
                        .map(Task::getId)
                        .collect(Collectors.toSet());
                totalTasks = applicableTaskIds.size();
                if (!applicableTaskIds.isEmpty()) {
                    submitted = submissionRepository
                            .findByStudentIdAndTaskBatchId(sv.getId(), activeBatch.getId()).stream()
                            .filter(sub -> applicableTaskIds.contains(sub.getTask().getId()))
                            .count();
                }
            }
        } else {
            dto.setApprovalStatus("NONE");
        }

        dto.setSubmittedTasks(submitted);
        dto.setTotalTasks(totalTasks);
        int progress = totalTasks > 0 ? (int) Math.min(100, Math.round((submitted * 100.0) / totalTasks)) : 0;
        dto.setProgressPercent(progress);

        if (activeBatch != null) {
            evaluationRepository.findByStudentIdAndBatchId(sv.getId(), activeBatch.getId()).ifPresent((Evaluation ev) -> {
                dto.setCompanyScore(ev.getCompanyScore());
                dto.setCompanyComment(ev.getCompanyComment());
                dto.setLecturerScore(ev.getLecturerScore());
                dto.setLecturerComment(ev.getLecturerComment());
                dto.setFinalScore(ev.getFinalScore());
                dto.setRankLabel(ev.getRankLabel());
            });
        }

        return dto;
    }

    private InternshipBatch findActiveBatchOrNull() {
        try {
            return batchService.findActiveOrLatestBatch();
        } catch (ResourceNotFoundException ex) {
            return null;
        }
    }

    private List<String> splitSkills(String raw) {
        if (raw == null || raw.isBlank()) return Collections.emptyList();
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
