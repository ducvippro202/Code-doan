package vn.edu.tlu.gims.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import vn.edu.tlu.gims.entity.enums.NotificationType;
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
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class TaskSubmissionService {

    private static final Logger log = LoggerFactory.getLogger(TaskSubmissionService.class);
    private static final DateTimeFormatter VN_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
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
    private final NotificationService notificationService;
    private final FileSignatureValidator fileSignatureValidator;

    public TaskSubmissionService(
            @Value("${app.upload-dir:./uploads}") String uploadDir,
            TaskRepository taskRepository,
            SubmissionRepository submissionRepository,
            StudentRepository studentRepository,
            CompanyRepository companyRepository,
            ApplicationRepository applicationRepository,
            InternshipPositionRepository positionRepository,
            BatchService batchService,
            NotificationService notificationService,
            FileSignatureValidator fileSignatureValidator
    ) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.taskRepository = taskRepository;
        this.submissionRepository = submissionRepository;
        this.studentRepository = studentRepository;
        this.companyRepository = companyRepository;
        this.applicationRepository = applicationRepository;
        this.positionRepository = positionRepository;
        this.batchService = batchService;
        this.notificationService = notificationService;
        this.fileSignatureValidator = fileSignatureValidator;
    }

    @Transactional(readOnly = true)
    public List<TaskDto> getMyTasks(Long studentUserId) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ sinh viên"));
        InternshipBatch batch = findActiveBatchOrNull();
        if (batch == null) {
            return Collections.emptyList();
        }

        Optional<Application> appOpt = applicationRepository.findByStudentIdAndBatchId(student.getId(), batch.getId());
        if (appOpt.isEmpty() || appOpt.get().getStatus() != ApplicationStatus.APPROVED) {
            return Collections.emptyList();
        }

        Application app = appOpt.get();
        Long companyId = app.getPosition().getCompany().getId();
        Long positionId = app.getPosition().getId();

        List<Task> tasks = taskRepository
                .findByCompanyIdAndBatchIdWithDetailsOrderByDeadlineAsc(companyId, batch.getId()).stream()
                .filter(t -> t.getPosition() == null || t.getPosition().getId().equals(positionId))
                .toList();
        if (tasks.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> taskIds = tasks.stream().map(Task::getId).toList();
        Map<Long, Long> subCountByTaskId = loadSubmissionCountsByTaskId(taskIds);
        Map<Long, SubmissionDto> mySubByTaskId = new HashMap<>();
        for (Submission s : submissionRepository.findByTaskIdInAndStudentIdWithDetails(taskIds, student.getId())) {
            mySubByTaskId.put(s.getTask().getId(), SubmissionDto.fromEntity(s));
        }
        AssignedInternCounts assignedCounts = loadAssignedInternCounts(companyId, batch.getId());

        return tasks.stream()
                .map(task -> TaskDto.fromEntity(
                        task,
                        subCountByTaskId.getOrDefault(task.getId(), 0L),
                        assignedCounts.countFor(task.getPosition()),
                        mySubByTaskId.get(task.getId()),
                        null
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskDto> getCompanyTasks(Long companyUserId) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
        InternshipBatch batch = findActiveBatchOrNull();
        if (batch == null) {
            return Collections.emptyList();
        }

        List<Task> tasks = taskRepository
                .findByCompanyIdAndBatchIdWithDetailsOrderByDeadlineAsc(company.getId(), batch.getId());
        if (tasks.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> taskIds = tasks.stream().map(Task::getId).toList();
        Map<Long, List<SubmissionDto>> subsByTaskId = new HashMap<>();
        for (Submission s : submissionRepository.findByTaskIdInWithDetails(taskIds)) {
            subsByTaskId.computeIfAbsent(s.getTask().getId(), k -> new ArrayList<>())
                    .add(SubmissionDto.fromEntity(s));
        }
        AssignedInternCounts assignedCounts = loadAssignedInternCounts(company.getId(), batch.getId());

        return tasks.stream()
                .map(task -> {
                    List<SubmissionDto> subs = subsByTaskId.getOrDefault(task.getId(), Collections.emptyList());
                    return TaskDto.fromEntity(
                            task,
                            subs.size(),
                            assignedCounts.countFor(task.getPosition()),
                            null,
                            subs
                    );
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
        applyTaskRequest(task, req, company.getId(), batch.getId());

        Task saved = taskRepository.save(task);
        List<Application> assignedApps = applicationRepository
                .findByPositionCompanyIdAndBatchIdAndStatusOrderByIdAsc(company.getId(), batch.getId(), ApplicationStatus.APPROVED)
                .stream()
                .filter(a -> saved.getPosition() == null || a.getPosition().getId().equals(saved.getPosition().getId()))
                .toList();
        for (Application a : assignedApps) {
            notificationService.notifyUser(
                    a.getStudent().getUser(),
                    "Nhiệm vụ mới: " + saved.getTitle(),
                    company.getShortName() + " vừa giao nhiệm vụ \"" + saved.getTitle()
                            + "\" (hạn nộp: " + saved.getDeadline().format(VN_DATE) + ").",
                    NotificationType.DEADLINE
            );
        }
        return TaskDto.fromEntity(saved, 0, assignedApps.size(), null, Collections.emptyList());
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

        applyTaskRequest(task, req, company.getId(), task.getBatch().getId());
        Task saved = taskRepository.save(task);
        List<SubmissionDto> subs = submissionRepository.findByTaskId(saved.getId()).stream()
                .map(SubmissionDto::fromEntity)
                .toList();
        long totalAssigned = countAssignedApprovedInterns(company.getId(), saved.getBatch().getId(), saved.getPosition());
        return TaskDto.fromEntity(saved, subs.size(), totalAssigned, null, subs);
    }

    @Transactional
    public void deleteTask(Long companyUserId, Long taskId) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhiệm vụ ID=" + taskId));

        if (!task.getCompany().getId().equals(company.getId())) {
            throw new AccessDeniedException("Bạn không có quyền xóa nhiệm vụ của doanh nghiệp khác");
        }
        long submittedCount = submissionRepository.countByTaskId(taskId);
        if (submittedCount > 0) {
            throw new BusinessException("Không thể xóa nhiệm vụ đã có " + submittedCount + " bài nộp của sinh viên");
        }
        taskRepository.delete(task);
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

        if (app.getStatus() != ApplicationStatus.APPROVED) {
            throw new AccessDeniedException("Hồ sơ thực tập của bạn chưa được doanh nghiệp duyệt tiếp nhận, chưa thể nộp bài");
        }
        if (!task.getBatch().getId().equals(batch.getId())
                || !app.getPosition().getCompany().getId().equals(task.getCompany().getId())) {
            throw new AccessDeniedException("Nhiệm vụ này không thuộc doanh nghiệp hoặc đợt thực tập hiện tại của bạn");
        }
        if (task.getPosition() != null && !task.getPosition().getId().equals(app.getPosition().getId())) {
            throw new AccessDeniedException("Nhiệm vụ này chỉ áp dụng cho vị trí \"" + task.getPosition().getTitle() + "\"");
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
        // Kiểm tra Magic Bytes đầu tệp (chặn .exe/script đổi đuôi giả danh)
        fileSignatureValidator.validate(file, ext);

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

        Optional<Submission> existingOpt = submissionRepository.findByTaskIdAndStudentId(task.getId(), student.getId());
        String previousFilePath = existingOpt.map(Submission::getFilePath).orElse(null);

        Submission submission = existingOpt.orElseGet(Submission::new);
        submission.setTask(task);
        submission.setStudent(student);
        submission.setFileName(originalName);
        String newFilePath = "uploads/" + storedFileName;
        submission.setFilePath(newFilePath);
        submission.setStudentNote(studentNote != null ? studentNote.trim() : "");
        submission.setSubmittedAt(LocalDateTime.now());
        submission.setStatus(LocalDate.now().isAfter(task.getDeadline())
                ? SubmissionStatus.LATE : SubmissionStatus.SUBMITTED);

        Submission saved;
        try {
            saved = submissionRepository.saveAndFlush(submission);
        } catch (RuntimeException ex) {
            deleteStoredFileQuietly(newFilePath);
            throw ex;
        }

        if (previousFilePath != null && !previousFilePath.equals(newFilePath)) {
            deleteStoredFileQuietly(previousFilePath);
        }
        return SubmissionDto.fromEntity(saved);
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
        Submission saved = submissionRepository.save(submission);
        notificationService.notifyUser(
                saved.getStudent().getUser(),
                "Doanh nghiệp đã nhận xét bài nộp",
                company.getShortName() + " vừa cập nhật nhận xét cho bài nộp \"" + saved.getTask().getTitle() + "\".",
                NotificationType.EVALUATION
        );
        return SubmissionDto.fromEntity(saved);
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

    private InternshipBatch findActiveBatchOrNull() {
        try {
            return batchService.findActiveOrLatestBatch();
        } catch (ResourceNotFoundException ex) {
            return null;
        }
    }

    private Map<Long, Long> loadSubmissionCountsByTaskId(List<Long> taskIds) {
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : submissionRepository.countGroupedByTaskIds(taskIds)) {
            counts.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
        }
        return counts;
    }

    private AssignedInternCounts loadAssignedInternCounts(Long companyId, Long batchId) {
        Map<Long, Long> byPosition = new HashMap<>();
        long total = 0L;
        for (Object[] row : applicationRepository.countApprovedGroupedByPositionForCompany(companyId, batchId)) {
            Long posId = ((Number) row[0]).longValue();
            long cnt = ((Number) row[1]).longValue();
            byPosition.put(posId, cnt);
            total += cnt;
        }
        return new AssignedInternCounts(total, byPosition);
    }

    private long countAssignedApprovedInterns(Long companyId, Long batchId, InternshipPosition position) {
        return loadAssignedInternCounts(companyId, batchId).countFor(position);
    }

    private record AssignedInternCounts(long totalCompanyApproved, Map<Long, Long> approvedByPositionId) {
        long countFor(InternshipPosition position) {
            if (position == null) {
                return totalCompanyApproved;
            }
            return approvedByPositionId.getOrDefault(position.getId(), 0L);
        }
    }

    private void applyTaskRequest(Task task, TaskRequest req, Long companyId, Long batchId) {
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
            if (!pos.getBatch().getId().equals(batchId)) {
                throw new BusinessException("Vị trí không thuộc đợt thực tập của nhiệm vụ này");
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

    private void deleteStoredFileQuietly(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return;
        }
        try {
            String storedRel = filePath.replaceFirst("^uploads[/\\\\]", "");
            Path resolved = uploadRoot.resolve(storedRel).normalize();
            if (resolved.startsWith(uploadRoot)) {
                Files.deleteIfExists(resolved);
            }
        } catch (IOException ex) {
            log.warn("Không thể xóa tệp bài nộp cũ {}: {}", filePath, ex.getMessage());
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
