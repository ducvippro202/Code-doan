package vn.edu.tlu.gims.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.tlu.gims.dto.application.ApplicationDto;
import vn.edu.tlu.gims.entity.*;
import vn.edu.tlu.gims.entity.enums.ApplicationStatus;
import vn.edu.tlu.gims.entity.enums.BatchStatus;
import vn.edu.tlu.gims.entity.enums.InternStatus;
import vn.edu.tlu.gims.entity.enums.PositionStatus;
import vn.edu.tlu.gims.exception.BusinessException;
import vn.edu.tlu.gims.exception.ResourceNotFoundException;
import vn.edu.tlu.gims.repository.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final StudentRepository studentRepository;
    private final InternshipPositionRepository positionRepository;
    private final CompanyRepository companyRepository;
    private final LecturerRepository lecturerRepository;
    private final BatchService batchService;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            StudentRepository studentRepository,
            InternshipPositionRepository positionRepository,
            CompanyRepository companyRepository,
            LecturerRepository lecturerRepository,
            BatchService batchService
    ) {
        this.applicationRepository = applicationRepository;
        this.studentRepository = studentRepository;
        this.positionRepository = positionRepository;
        this.companyRepository = companyRepository;
        this.lecturerRepository = lecturerRepository;
        this.batchService = batchService;
    }

    @Transactional(readOnly = true)
    public ApplicationDto getMyApplication(Long studentUserId) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ sinh viên"));
        InternshipBatch batch = batchService.findActiveOrLatestBatch();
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

        InternshipPosition position = positionRepository.findById(positionId)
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
        lecturerRepository.findAll().stream().findFirst().ifPresent(app::setLecturer);
        app.setStatus(ApplicationStatus.PENDING);
        app.setRegisteredDate(LocalDate.now());
        app.setNote(note);

        return ApplicationDto.fromEntity(applicationRepository.save(app));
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

        return applicationRepository.findByPositionCompanyIdOrderByIdAsc(company.getId()).stream()
                .filter(a -> positionId == null || a.getPosition().getId().equals(positionId))
                .filter(a -> statusFilter == null || statusFilter.isBlank() || "ALL".equalsIgnoreCase(statusFilter)
                        || a.getStatus().name().equalsIgnoreCase(statusFilter))
                .map(ApplicationDto::fromEntity)
                .toList();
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
            long approvedCount = applicationRepository.countByPositionIdAndStatus(
                    app.getPosition().getId(), ApplicationStatus.APPROVED);
            if (app.getStatus() != ApplicationStatus.APPROVED && approvedCount >= app.getPosition().getQuota()) {
                throw new BusinessException("Vị trí \"" + app.getPosition().getTitle() + "\" đã đủ chỉ tiêu (" + app.getPosition().getQuota() + ")");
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
        return ApplicationDto.fromEntity(applicationRepository.save(app));
    }

    @Transactional
    public int approveAllPendingForCompany(Long companyUserId) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
        InternshipBatch batch = batchService.findActiveOrLatestBatch();
        if (batch.getStatus() == BatchStatus.OPEN) {
            throw new BusinessException("Đợt đăng ký đang mở, chỉ có thể duyệt hồ sơ sau khi Khoa đóng đợt");
        }

        List<Application> pendingList = applicationRepository.findByPositionCompanyIdAndStatusOrderByIdAsc(
                company.getId(), ApplicationStatus.PENDING);

        int count = 0;
        for (Application app : pendingList) {
            long approvedCount = applicationRepository.countByPositionIdAndStatus(
                    app.getPosition().getId(), ApplicationStatus.APPROVED);
            if (approvedCount < app.getPosition().getQuota()) {
                app.setStatus(ApplicationStatus.APPROVED);
                app.setReviewedAt(LocalDateTime.now());
                applicationRepository.save(app);
                if (app.getStudent().getInternStatus() == InternStatus.NOT_STARTED) {
                    app.getStudent().setInternStatus(InternStatus.IN_PROGRESS);
                    studentRepository.save(app.getStudent());
                }
                count++;
            }
        }
        return count;
    }
}
