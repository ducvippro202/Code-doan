package vn.edu.tlu.gims.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.tlu.gims.dto.application.ApplicationDto;
import vn.edu.tlu.gims.dto.common.PageResponse;
import vn.edu.tlu.gims.entity.*;
import vn.edu.tlu.gims.entity.enums.ApplicationStatus;
import vn.edu.tlu.gims.entity.enums.BatchStatus;
import vn.edu.tlu.gims.entity.enums.InternStatus;
import vn.edu.tlu.gims.entity.enums.NotificationType;
import vn.edu.tlu.gims.entity.enums.PositionStatus;
import vn.edu.tlu.gims.exception.BusinessException;
import vn.edu.tlu.gims.exception.ResourceNotFoundException;
import vn.edu.tlu.gims.repository.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ApplicationService {

    private static final DateTimeFormatter VN_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ApplicationRepository applicationRepository;
    private final StudentRepository studentRepository;
    private final InternshipPositionRepository positionRepository;
    private final CompanyRepository companyRepository;
    private final LecturerRepository lecturerRepository;
    private final EvaluationRepository evaluationRepository;
    private final BatchService batchService;
    private final NotificationService notificationService;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            StudentRepository studentRepository,
            InternshipPositionRepository positionRepository,
            CompanyRepository companyRepository,
            LecturerRepository lecturerRepository,
            EvaluationRepository evaluationRepository,
            BatchService batchService,
            NotificationService notificationService
    ) {
        this.applicationRepository = applicationRepository;
        this.studentRepository = studentRepository;
        this.positionRepository = positionRepository;
        this.companyRepository = companyRepository;
        this.lecturerRepository = lecturerRepository;
        this.evaluationRepository = evaluationRepository;
        this.batchService = batchService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public ApplicationDto getMyApplication(Long studentUserId) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ sinh viên"));
        InternshipBatch batch = findActiveBatchOrNull();
        if (batch == null) {
            return null;
        }
        return applicationRepository.findByStudentIdAndBatchId(student.getId(), batch.getId())
                .map(ApplicationDto::fromEntity)
                .orElse(null);
    }

    @Transactional
    public ApplicationDto registerPosition(Long studentUserId, Long positionId, String note) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ sinh viên"));
        InternshipBatch batch = batchService.findActiveOrLatestBatch();
        if (batch.getStatus() != BatchStatus.OPEN) {
            throw new BusinessException("Đợt đăng ký hiện đã đóng, không thể đăng ký vị trí mới");
        }
        if (batch.getRegEnd() != null && LocalDate.now().isAfter(batch.getRegEnd())) {
            throw new BusinessException("Đã quá hạn đăng ký (" + batch.getRegEnd().format(VN_DATE)
                    + "), hệ thống không tiếp nhận đăng ký mới");
        }

        InternshipPosition position = positionRepository.findByIdForUpdate(positionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vị trí tuyển dụng ID=" + positionId));
        if (position.getStatus() != PositionStatus.APPROVED) {
            throw new BusinessException("Vị trí thực tập này chưa được Khoa duyệt hoặc đã ngừng tuyển");
        }
        if (!position.getBatch().getId().equals(batch.getId())) {
            throw new BusinessException("Vị trí thực tập này không thuộc đợt đăng ký hiện hành");
        }

        Optional<Application> existing = applicationRepository.findByStudentIdAndBatchId(student.getId(), batch.getId());
        if (existing.isPresent()) {
            throw new BusinessException("Mỗi sinh viên chỉ được đăng ký tối đa một vị trí trong mỗi đợt. Vui lòng hủy đăng ký hiện tại nếu muốn đổi.");
        }

        long approvedCount = applicationRepository.countByPositionIdAndStatus(position.getId(), ApplicationStatus.APPROVED);
        if (approvedCount >= position.getQuota()) {
            throw new BusinessException("Vị trí tuyển dụng này đã đủ chỉ tiêu");
        }

        Application app = new Application();
        app.setStudent(student);
        app.setPosition(position);
        app.setBatch(batch);
        pickDefaultLecturer(batch.getId()).ifPresent(app::setLecturer);
        app.setStatus(ApplicationStatus.PENDING);
        app.setRegisteredDate(LocalDate.now());
        app.setNote(note);

        Application saved = applicationRepository.save(app);
        notificationService.notifyUser(
                position.getCompany().getUser(),
                "Sinh viên đăng ký mới: " + student.getUser().getFullName(),
                student.getUser().getFullName() + " (" + student.getStudentCode() + ") vừa đăng ký vị trí \"" + position.getTitle() + "\".",
                NotificationType.APPROVAL
        );
        return ApplicationDto.fromEntity(saved);
    }

    @Transactional
    public void cancelMyApplication(Long studentUserId) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ sinh viên"));
        InternshipBatch batch = batchService.findActiveOrLatestBatch();
        Application app = applicationRepository.findByStudentIdAndBatchId(student.getId(), batch.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Bạn chưa đăng ký vị trí thực tập nào trong đợt hiện tại"));
        if (app.getStatus() == ApplicationStatus.APPROVED) {
            throw new BusinessException("Hồ sơ đã được doanh nghiệp duyệt tiếp nhận, không thể tự hủy");
        }
        if (batch.getStatus() != BatchStatus.OPEN && app.getStatus() != ApplicationStatus.REJECTED) {
            throw new BusinessException("Đợt đăng ký đã đóng, không thể tự hủy hồ sơ đang chờ duyệt");
        }
        applicationRepository.delete(app);
    }

    @Transactional(readOnly = true)
    public List<ApplicationDto> getCompanyApplications(Long companyUserId, Long positionId, String statusFilter) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
        InternshipBatch batch = findActiveBatchOrNull();
        if (batch == null) {
            return java.util.Collections.emptyList();
        }
        ApplicationStatus status = parseOptionalApplicationStatus(statusFilter);

        return applicationRepository
                .findCompanyApplicationsFiltered(company.getId(), batch.getId(), positionId, status)
                .stream()
                .map(ApplicationDto::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<ApplicationDto> getCompanyApplicationsPaged(
            Long companyUserId,
            Long positionId,
            String statusFilter,
            int page,
            int size
    ) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
        InternshipBatch batch = findActiveBatchOrNull();
        if (batch == null) {
            return PageResponse.empty(safePage, safeSize);
        }
        ApplicationStatus status = parseOptionalApplicationStatus(statusFilter);

        Page<Application> pageData = applicationRepository.findCompanyApplicationsFilteredPage(
                company.getId(), batch.getId(), positionId, status, PageRequest.of(safePage, safeSize)
        );
        List<ApplicationDto> mapped = pageData.getContent().stream()
                .map(ApplicationDto::fromEntity)
                .toList();
        return PageResponse.from(pageData, mapped);
    }

    private InternshipBatch findActiveBatchOrNull() {
        try {
            return batchService.findActiveOrLatestBatch();
        } catch (ResourceNotFoundException ex) {
            return null;
        }
    }

    private ApplicationStatus parseOptionalApplicationStatus(String statusFilter) {
        if (statusFilter == null || statusFilter.isBlank() || "ALL".equalsIgnoreCase(statusFilter.trim())) {
            return null;
        }
        try {
            return ApplicationStatus.valueOf(statusFilter.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("Trạng thái lọc hồ sơ không hợp lệ: " + statusFilter);
        }
    }

    @Transactional
    public ApplicationDto reviewApplication(Long companyUserId, Long applicationId, boolean approve) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ đăng ký ID=" + applicationId));

        if (!app.getPosition().getCompany().getId().equals(company.getId())) {
            throw new AccessDeniedException("Bạn không có quyền duyệt hồ sơ thuộc doanh nghiệp khác");
        }
        if (app.getBatch().getStatus() == BatchStatus.OPEN) {
            throw new BusinessException("Đợt đăng ký đang mở, chỉ có thể duyệt hồ sơ sau khi Khoa đóng đợt");
        }

        if (approve) {
            // Khóa dòng vị trí (SELECT ... FOR UPDATE) để tuần tự hóa các luồng duyệt đồng thời, chống vượt chỉ tiêu
            InternshipPosition lockedPosition = positionRepository.findByIdForUpdate(app.getPosition().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vị trí tuyển dụng ID=" + app.getPosition().getId()));
            long approvedCount = applicationRepository.countByPositionIdAndStatus(
                    lockedPosition.getId(), ApplicationStatus.APPROVED);
            if (app.getStatus() != ApplicationStatus.APPROVED && approvedCount >= lockedPosition.getQuota()) {
                throw new BusinessException("Vị trí \"" + lockedPosition.getTitle() + "\" đã đủ chỉ tiêu (" + lockedPosition.getQuota() + ")");
            }
            app.setStatus(ApplicationStatus.APPROVED);
            if (app.getStudent().getInternStatus() == InternStatus.NOT_STARTED) {
                app.getStudent().setInternStatus(InternStatus.IN_PROGRESS);
                studentRepository.save(app.getStudent());
            }
        } else {
            app.setStatus(ApplicationStatus.REJECTED);
        }
        app.setReviewedAt(LocalDateTime.now());
        Application saved = applicationRepository.saveAndFlush(app);
        notificationService.notifyUser(
                saved.getStudent().getUser(),
                approve
                        ? "Doanh nghiệp đã duyệt hồ sơ thực tập"
                        : "Hồ sơ thực tập chưa được doanh nghiệp tiếp nhận",
                approve
                        ? company.getName() + " đã tiếp nhận bạn vào vị trí \"" + saved.getPosition().getTitle() + "\". Bạn có thể theo dõi nhiệm vụ thực tập ngay."
                        : company.getName() + " đã từ chối hồ sơ đăng ký vị trí \"" + saved.getPosition().getTitle() + "\".",
                NotificationType.APPROVAL
        );
        return ApplicationDto.fromEntity(saved);
    }

    @Transactional
    public int approveAllPendingForCompany(Long companyUserId) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
        InternshipBatch batch = batchService.findActiveOrLatestBatch();
        if (batch.getStatus() == BatchStatus.OPEN) {
            throw new BusinessException("Đợt đăng ký đang mở, chỉ có thể duyệt hồ sơ sau khi Khoa đóng đợt");
        }

        List<Application> pendingList = applicationRepository.findByPositionCompanyIdAndBatchIdAndStatusOrderByIdAsc(
                company.getId(), batch.getId(), ApplicationStatus.PENDING);

        // Khóa trước toàn bộ vị trí liên quan theo thứ tự ID tăng dần để chống Race Condition & deadlock
        List<Long> sortedPositionIds = pendingList.stream()
                .map(a -> a.getPosition().getId())
                .distinct()
                .sorted()
                .toList();
        Map<Long, InternshipPosition> lockedPositions = new java.util.HashMap<>();
        for (Long posId : sortedPositionIds) {
            positionRepository.findByIdForUpdate(posId).ifPresent(p -> lockedPositions.put(posId, p));
        }

        int count = 0;
        for (Application app : pendingList) {
            InternshipPosition lockedPos = lockedPositions.getOrDefault(app.getPosition().getId(), app.getPosition());
            long approvedCount = applicationRepository.countByPositionIdAndStatus(
                    lockedPos.getId(), ApplicationStatus.APPROVED);
            if (approvedCount < lockedPos.getQuota()) {
                app.setStatus(ApplicationStatus.APPROVED);
                app.setReviewedAt(LocalDateTime.now());
                applicationRepository.saveAndFlush(app);
                if (app.getStudent().getInternStatus() == InternStatus.NOT_STARTED) {
                    app.getStudent().setInternStatus(InternStatus.IN_PROGRESS);
                    studentRepository.save(app.getStudent());
                }
                notificationService.notifyUser(
                        app.getStudent().getUser(),
                        "Doanh nghiệp đã duyệt hồ sơ thực tập",
                        company.getName() + " đã tiếp nhận bạn vào vị trí \"" + lockedPos.getTitle() + "\".",
                        NotificationType.APPROVAL
                );
                count++;
            }
        }
        return count;
    }

    @Transactional
    public ApplicationDto assignLecturer(Long applicationId, Long lecturerId) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ đăng ký ID=" + applicationId));
        Lecturer lecturer = lecturerRepository.findById(lecturerId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giảng viên hướng dẫn ID=" + lecturerId));
        if (!lecturer.isApproved() || lecturer.getUser() == null || !lecturer.getUser().isActive()) {
            throw new BusinessException("Không thể phân công giảng viên chưa được duyệt hoặc đang bị khóa");
        }

        app.setLecturer(lecturer);
        Application saved = applicationRepository.save(app);

        evaluationRepository.findByStudentIdAndBatchId(app.getStudent().getId(), app.getBatch().getId())
                .ifPresent(eval -> {
                    eval.setLecturer(lecturer);
                    evaluationRepository.save(eval);
                });

        notificationService.notifyUser(
                saved.getStudent().getUser(),
                "Cập nhật giảng viên hướng dẫn",
                "Khoa đã phân công " + lecturer.getUser().getFullName() + " (" + lecturer.getLecturerCode() + ") hướng dẫn thực tập cho bạn.",
                NotificationType.SYSTEM
        );

        return ApplicationDto.fromEntity(saved);
    }

    private Optional<Lecturer> pickDefaultLecturer(Long batchId) {
        List<Lecturer> lecturers = lecturerRepository.findAllApprovedActiveWithUserOrderByIdAsc();
        if (lecturers.isEmpty()) {
            return Optional.empty();
        }
        if (lecturers.size() == 1) {
            return Optional.of(lecturers.get(0));
        }
        Map<Long, Long> loadByLecturer = applicationRepository.findByBatchIdOrderByIdAsc(batchId).stream()
                .filter(a -> a.getLecturer() != null)
                .collect(Collectors.groupingBy(a -> a.getLecturer().getId(), Collectors.counting()));
        return lecturers.stream()
                .min(Comparator.comparingLong((Lecturer l) -> loadByLecturer.getOrDefault(l.getId(), 0L))
                        .thenComparing(Lecturer::getId));
    }
}
