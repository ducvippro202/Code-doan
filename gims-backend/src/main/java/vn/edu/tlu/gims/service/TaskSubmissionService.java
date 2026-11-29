package vn.edu.tlu.gims.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.tlu.gims.dto.task.SubmissionDto;
import vn.edu.tlu.gims.dto.task.TaskDto;
import vn.edu.tlu.gims.dto.task.TaskRequest;
import vn.edu.tlu.gims.entity.*;
import vn.edu.tlu.gims.entity.enums.ApplicationStatus;
import vn.edu.tlu.gims.entity.enums.Role;
import vn.edu.tlu.gims.entity.enums.SubmissionStatus;
import vn.edu.tlu.gims.entity.enums.TaskStatus;
import vn.edu.tlu.gims.exception.BusinessException;
import vn.edu.tlu.gims.exception.ResourceNotFoundException;
import vn.edu.tlu.gims.repository.*;
import vn.edu.tlu.gims.security.GimsUserDetails;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class TaskSubmissionService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "pdf", "doc", "docx", "ppt", "pptx", "xls", "xlsx", "dwg", "zip", "rar", "png", "jpg", "jpeg", "txt"
    );

    private final Path uploadRoot;
    private final TaskRepository taskRepository;
    private final SubmissionRepository submissionRepository;
    private final StudentRepository studentRepository;
    private final CompanyRepository companyRepository;
    private final ApplicationRepository applicationRepository;
    private final InternshipPositionRepository positionRepository;
    private final BatchService batchService;

    public TaskSubmissionService(
            @Value("${app.upload-dir:./uploads}") String uploadDir,
            TaskRepository taskRepository,
            SubmissionRepository submissionRepository,
            StudentRepository studentRepository,
            CompanyRepository companyRepository,
            ApplicationRepository applicationRepository,
            InternshipPositionRepository positionRepository,
            BatchService batchService
    ) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.taskRepository = taskRepository;
        this.submissionRepository = submissionRepository;
        this.studentRepository = studentRepository;
        this.companyRepository = companyRepository;
        this.applicationRepository = applicationRepository;
        this.positionRepository = positionRepository;
        this.batchService = batchService;
    }

    @Transactional(readOnly = true)
    public List<TaskDto> getMyTasks(Long studentUserId) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ sinh viên"));
        InternshipBatch batch = batchService.findActiveOrLatestBatch();

        Optional<Application> appOpt = applicationRepository.findByStudentIdAndBatchId(student.getId(), batch.getId());
        if (appOpt.isEmpty() || appOpt.get().getStatus() == ApplicationStatus.REJECTED) {
            return Collections.emptyList();
        }

        Application app = appOpt.get();
        Long companyId = app.getPosition().getCompany().getId();
        Long positionId = app.getPosition().getId();

        long totalAssigned = applicationRepository.findByPositionCompanyIdOrderByIdAsc(companyId).stream()
                .filter(a -> a.getStatus() != ApplicationStatus.REJECTED)
                .count();

        return taskRepository.findByCompanyIdOrderByDeadlineAsc(companyId).stream()
                .filter(t -> t.getBatch().getId().equals(batch.getId()))
                .filter(t -> t.getPosition() == null || t.getPosition().getId().equals(positionId))
                .map(task -> {
                    long submittedCount = submissionRepository.countByTaskId(task.getId());
                    SubmissionDto mySub = submissionRepository.findByTaskIdAndStudentId(task.getId(), student.getId())
                            .map(SubmissionDto::fromEntity)
                            .orElse(null);
                    return TaskDto.fromEntity(task, submittedCount, totalAssigned, mySub, null);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskDto> getCompanyTasks(Long companyUserId) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
        InternshipBatch batch = batchService.findActiveOrLatestBatch();

        long totalAssigned = applicationRepository.findByPositionCompanyIdOrderByIdAsc(company.getId()).stream()
                .filter(a -> a.getBatch().getId().equals(batch.getId()) && a.getStatus() != ApplicationStatus.REJECTED)
                .count();

        return taskRepository.findByCompanyIdOrderByDeadlineAsc(company.getId()).stream()
                .filter(t -> t.getBatch().getId().equals(batch.getId()))
                .map(task -> {
                    List<SubmissionDto> subs = submissionRepository.findByTaskId(task.getId()).stream()
                            .map(SubmissionDto::fromEntity)
                            .toList();
                    return TaskDto.fromEntity(task, subs.size(), totalAssigned, null, subs);
                })
                .toList();
    }

    @Transactional
    public TaskDto createTask(Long companyUserId, TaskRequest req) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
        InternshipBatch batch = batchService.findActiveOrLatestBatch();

        Task task = new Task();
        task.setCompany(company);
        task.setBatch(batch);
        applyTaskRequest(task, req, company.getId());

        Task saved = taskRepository.save(task);
        long totalAssigned = applicationRepository.findByPositionCompanyIdOrderByIdAsc(company.getId()).stream()
                .filter(a -> a.getBatch().getId().equals(batch.getId()) && a.getStatus() != ApplicationStatus.REJECTED)
                .count();
        return TaskDto.fromEntity(saved, 0, totalAssigned, null, Collections.emptyList());
    }

    @Transactional
    public TaskDto updateTask(Long companyUserId, Long taskId, TaskRequest req) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhiệm vụ ID=" + taskId));

        if (!task.getCompany().getId().equals(company.getId())) {
            throw new AccessDeniedException("Bạn không có quyền sửa nhiệm vụ của doanh nghiệp khác");
        }

        applyTaskRequest(task, req, company.getId());
        Task saved = taskRepository.save(task);
        List<SubmissionDto> subs = submissionRepository.findByTaskId(saved.getId()).stream()
                .map(SubmissionDto::fromEntity)
                .toList();
        long totalAssigned = applicationRepository.findByPositionCompanyIdOrderByIdAsc(company.getId()).stream()
                .filter(a -> a.getBatch().getId().equals(saved.getBatch().getId()) && a.getStatus() != ApplicationStatus.REJECTED)
                .count();
        return TaskDto.fromEntity(saved, subs.size(), totalAssigned, null, subs);
    }

    @Transactional
    public SubmissionDto submitTask(Long studentUserId, Long taskId, MultipartFile file, String studentNote) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ sinh viên"));
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhiệm vụ ID=" + taskId));

        InternshipBatch batch = batchService.findActiveOrLatestBatch();
        Application app = applicationRepository.findByStudentIdAndBatchId(student.getId(), batch.getId())
                .orElseThrow(() -> new BusinessException("Bạn chưa đăng ký vị trí thực tập nào trong đợt hiện tại"));

        if (app.getStatus() == ApplicationStatus.REJECTED
                || !app.getPosition().getCompany().getId().equals(task.getCompany().getId())) {
            throw new AccessDeniedException("Nhiệm vụ này không thuộc doanh nghiệp bạn đang thực tập");
        }
        if (task.getStatus() == TaskStatus.UPCOMING) {
            throw new BusinessException("Nhiệm vụ này chưa mở nộp");
        }
        if (task.getStatus() == TaskStatus.CLOSED) {
            throw new BusinessException("Nhiệm vụ này đã đóng, không thể nộp bài");
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Vui lòng chọn tệp báo cáo cần nộp");
        }

        String originalName = sanitizeFilename(file.getOriginalFilename());
        String ext = getFileExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BusinessException("Định dạng tệp không được hỗ trợ (." + ext + "). Chấp nhận: PDF, DOCX, PPTX, XLSX, DWG, ZIP, RAR, PNG, JPG.");
        }

        String storedFileName = UUID.randomUUID() + "_" + originalName;
        Path targetPath = uploadRoot.resolve(storedFileName).normalize();
        if (!targetPath.startsWith(uploadRoot)) {
            throw new BusinessException("Tên tệp không hợp lệ");
        }

        try {
            Files.createDirectories(uploadRoot);
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new BusinessException("Không thể lưu tệp báo cáo, vui lòng thử lại");
        }

        Submission submission = submissionRepository.findByTaskIdAndStudentId(task.getId(), student.getId())
                .orElseGet(Submission::new);
        submission.setTask(task);
        submission.setStudent(student);
        submission.setFileName(originalName);
        submission.setFilePath("uploads/" + storedFileName);
        submission.setStudentNote(studentNote != null ? studentNote.trim() : "");
        submission.setSubmittedAt(LocalDateTime.now());
        submission.setStatus(LocalDate.now().isAfter(task.getDeadline())
                ? SubmissionStatus.LATE : SubmissionStatus.SUBMITTED);

        return SubmissionDto.fromEntity(submissionRepository.save(submission));
    }

    @Transactional
    public SubmissionDto saveSubmissionFeedback(Long companyUserId, Long submissionId, String feedback) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài nộp ID=" + submissionId));

        if (!submission.getTask().getCompany().getId().equals(company.getId())) {
            throw new AccessDeniedException("Bạn không có quyền nhận xét bài nộp của doanh nghiệp khác");
        }

        submission.setCompanyFeedback(feedback.trim());
        submission.setStatus(SubmissionStatus.REVIEWED);
        return SubmissionDto.fromEntity(submissionRepository.save(submission));
    }

    @Transactional(readOnly = true)
    public DownloadFileResult loadSubmissionFile(Long submissionId, GimsUserDetails principal) {
        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài nộp ID=" + submissionId));

        if (principal.getRole() == Role.SINHVIEN) {
            Student student = studentRepository.findByUserId(principal.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ sinh viên"));
            if (!submission.getStudent().getId().equals(student.getId())) {
                throw new AccessDeniedException("Bạn không có quyền tải bài nộp của sinh viên khác");
            }
        } else if (principal.getRole() == Role.DOANHNGHIEP) {
            Company company = companyRepository.findByUserId(principal.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
            if (!submission.getTask().getCompany().getId().equals(company.getId())) {
                throw new AccessDeniedException("Bạn không có quyền tải bài nộp thuộc doanh nghiệp khác");
            }
        }

        String storedRel = submission.getFilePath().replaceFirst("^uploads[/\\\\]", "");
        Path resolved = uploadRoot.resolve(storedRel).normalize();
        if (!resolved.startsWith(uploadRoot) || !Files.exists(resolved)) {
            throw new ResourceNotFoundException("Tệp báo cáo chưa có trên máy chủ (dữ liệu mẫu chưa upload tệp vật lý)");
        }
        try {
            Resource resource = new UrlResource(resolved.toUri());
            return new DownloadFileResult(submission.getFileName(), resource);
        } catch (IOException ex) {
            throw new BusinessException("Không thể đọc tệp báo cáo");
        }
    }

    private void applyTaskRequest(Task task, TaskRequest req, Long companyId) {
        task.setTitle(req.getTitle().trim());
        task.setDescription(req.getDescription() != null ? req.getDescription().trim() : "");
        task.setRequirementsText(req.getRequirements() == null ? "" : String.join("\n", req.getRequirements()));
        task.setDeadline(req.getDeadline());

        if (req.getPositionId() != null) {
            InternshipPosition pos = positionRepository.findById(req.getPositionId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vị trí ID=" + req.getPositionId()));
            if (!pos.getCompany().getId().equals(companyId)) {
                throw new AccessDeniedException("Vị trí không thuộc doanh nghiệp của bạn");
            }
            task.setPosition(pos);
        } else {
            task.setPosition(null);
        }

        if (req.getStatus() != null && !req.getStatus().isBlank()) {
            try {
                task.setStatus(TaskStatus.valueOf(req.getStatus().trim().toUpperCase()));
            } catch (IllegalArgumentException ex) {
                throw new BusinessException("Trạng thái nhiệm vụ không hợp lệ: " + req.getStatus());
            }
        } else if (task.getStatus() == null) {
            task.setStatus(TaskStatus.OPEN);
        }
    }

    private String sanitizeFilename(String original) {
        if (original == null || original.isBlank()) {
            return "baocao.pdf";
        }
        String baseName = Paths.get(original).getFileName().toString();
        return baseName.replaceAll("[^a-zA-Z0-9._\\-\\p{L} ]", "_");
    }

    private String getFileExtension(String fileName) {
        int idx = fileName.lastIndexOf('.');
        if (idx < 0 || idx == fileName.length() - 1) return "";
        return fileName.substring(idx + 1).toLowerCase(Locale.ROOT);
    }

    public record DownloadFileResult(String fileName, Resource resource) {}
}
