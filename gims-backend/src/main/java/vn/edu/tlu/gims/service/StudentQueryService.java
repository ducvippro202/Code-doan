package vn.edu.tlu.gims.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.tlu.gims.dto.common.PageResponse;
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
import java.util.function.Function;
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
        String kwPattern = toLikePattern(keyword);
        InternshipBatch activeBatch = findActiveBatchOrNull();
        List<Student> students = studentRepository.findAllFiltered(majorId, kwPattern);
        return buildSummariesBatch(students, activeBatch, null);
    }

    @Transactional(readOnly = true)
    public PageResponse<StudentSummaryDto> getStudentsPagedForFaculty(
            String keyword,
            Long majorId,
            int page,
            int size
    ) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        String kwPattern = toLikePattern(keyword);
        InternshipBatch activeBatch = findActiveBatchOrNull();

        Page<Student> studentPage = studentRepository.findPageFiltered(
                majorId, kwPattern, PageRequest.of(safePage, safeSize)
        );
        List<StudentSummaryDto> content = buildSummariesBatch(studentPage.getContent(), activeBatch, null);
        return PageResponse.from(studentPage, content);
    }

    @Transactional(readOnly = true)
    public List<StudentSummaryDto> getCompanyInterns(Long companyUserId) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
        InternshipBatch activeBatch = findActiveBatchOrNull();
        if (activeBatch == null) {
            return Collections.emptyList();
        }

        List<Application> approvedApps = applicationRepository
                .findApprovedByCompanyIdAndBatchIdWithStudentDetails(company.getId(), activeBatch.getId());
        if (approvedApps.isEmpty()) {
            return Collections.emptyList();
        }

        List<Student> students = approvedApps.stream().map(Application::getStudent).toList();
        Map<Long, Application> preloadedApps = approvedApps.stream()
                .collect(Collectors.toMap(a -> a.getStudent().getId(), Function.identity(), (a, b) -> a));
        return buildSummariesBatch(students, activeBatch, preloadedApps);
    }

    @Transactional
    public StudentSummaryDto updateInternStatus(Long studentId, String statusStr, GimsUserDetails principal) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sinh viên ID=" + studentId));
        InternStatus nextStatus;
        try {
            nextStatus = InternStatus.valueOf(statusStr.trim().toUpperCase(Locale.ROOT));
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
        return buildSummariesBatch(List.of(student), activeBatch, null).get(0);
    }

    @Transactional(readOnly = true)
    public List<LecturerDto> getAllLecturers() {
        return lecturerRepository.findAllApprovedActiveWithUserOrderByIdAsc().stream()
                .map(LecturerDto::fromEntity)
                .toList();
    }

    private List<StudentSummaryDto> buildSummariesBatch(
            List<Student> students,
            InternshipBatch activeBatch,
            Map<Long, Application> preloadedAppMap
    ) {
        if (students == null || students.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> studentIds = students.stream().map(Student::getId).toList();
        Map<Long, Application> appByStudentId = Collections.emptyMap();
        Map<Long, List<Task>> tasksByCompanyId = Collections.emptyMap();
        Map<Long, Set<Long>> submittedTaskIdsByStudent = Collections.emptyMap();
        Map<Long, Evaluation> evalByStudentId = Collections.emptyMap();

        if (activeBatch != null) {
            if (preloadedAppMap != null) {
                appByStudentId = preloadedAppMap;
            } else {
                appByStudentId = applicationRepository
                        .findByStudentIdInAndBatchIdWithDetails(studentIds, activeBatch.getId())
                        .stream()
                        .collect(Collectors.toMap(
                                a -> a.getStudent().getId(),
                                Function.identity(),
                                (a, b) -> a
                        ));
            }

            Set<Long> approvedCompanyIds = new HashSet<>();
            List<Long> approvedStudentIds = new ArrayList<>();
            for (Application app : appByStudentId.values()) {
                if (app.getStatus() == ApplicationStatus.APPROVED) {
                    approvedCompanyIds.add(app.getPosition().getCompany().getId());
                    approvedStudentIds.add(app.getStudent().getId());
                }
            }

            if (!approvedCompanyIds.isEmpty()) {
                tasksByCompanyId = taskRepository
                        .findByCompanyIdInAndBatchIdWithPosition(approvedCompanyIds, activeBatch.getId())
                        .stream()
                        .collect(Collectors.groupingBy(t -> t.getCompany().getId()));
            }

            if (!approvedStudentIds.isEmpty()) {
                submittedTaskIdsByStudent = submissionRepository
                        .findByStudentIdInAndTaskBatchIdWithTask(approvedStudentIds, activeBatch.getId())
                        .stream()
                        .collect(Collectors.groupingBy(
                                sub -> sub.getStudent().getId(),
                                Collectors.mapping(sub -> sub.getTask().getId(), Collectors.toSet())
                        ));
            }

            evalByStudentId = evaluationRepository
                    .findByStudentIdInAndBatchIdWithCompany(studentIds, activeBatch.getId())
                    .stream()
                    .collect(Collectors.toMap(
                            e -> e.getStudent().getId(),
                            Function.identity(),
                            (a, b) -> a
                    ));
        }

        List<StudentSummaryDto> result = new ArrayList<>(students.size());
        for (Student sv : students) {
            Application app = appByStudentId.get(sv.getId());
            Evaluation eval = evalByStudentId.get(sv.getId());
            result.add(mapSummary(sv, app, tasksByCompanyId, submittedTaskIdsByStudent, eval));
        }
        return result;
    }

    private StudentSummaryDto mapSummary(
            Student sv,
            Application app,
            Map<Long, List<Task>> tasksByCompanyId,
            Map<Long, Set<Long>> submittedTaskIdsByStudent,
            Evaluation ev
    ) {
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

        long totalTasks = 0;
        long submitted = 0;
        if (app != null) {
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

            if (app.getStatus() == ApplicationStatus.APPROVED) {
                Long companyId = app.getPosition().getCompany().getId();
                Long positionId = app.getPosition().getId();
                List<Task> companyTasks = tasksByCompanyId.getOrDefault(companyId, Collections.emptyList());
                Set<Long> studentSubmittedTaskIds = submittedTaskIdsByStudent.getOrDefault(sv.getId(), Collections.emptySet());
                for (Task task : companyTasks) {
                    if (task.getPosition() == null || task.getPosition().getId().equals(positionId)) {
                        totalTasks++;
                        if (studentSubmittedTaskIds.contains(task.getId())) {
                            submitted++;
                        }
                    }
                }
            }
        } else {
            dto.setApprovalStatus("NONE");
        }

        dto.setSubmittedTasks(submitted);
        dto.setTotalTasks(totalTasks);
        int progress = totalTasks > 0 ? (int) Math.min(100, Math.round((submitted * 100.0) / totalTasks)) : 0;
        dto.setProgressPercent(progress);

        if (ev != null) {
            dto.setCompanyScore(ev.getCompanyScore());
            dto.setCompanyComment(ev.getCompanyComment());
            dto.setLecturerScore(ev.getLecturerScore());
            dto.setLecturerComment(ev.getLecturerComment());
            dto.setFinalScore(ev.getFinalScore());
            dto.setRankLabel(ev.getRankLabel());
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

    private String toLikePattern(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        return "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
    }

    private List<String> splitSkills(String raw) {
        if (raw == null || raw.isBlank()) return Collections.emptyList();
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
