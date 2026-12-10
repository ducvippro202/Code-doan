package vn.edu.tlu.gims.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.tlu.gims.dto.position.PositionDto;
import vn.edu.tlu.gims.dto.position.PositionRequest;
import vn.edu.tlu.gims.entity.Company;
import vn.edu.tlu.gims.entity.InternshipBatch;
import vn.edu.tlu.gims.entity.InternshipPosition;
import vn.edu.tlu.gims.entity.Major;
import vn.edu.tlu.gims.entity.enums.ApplicationStatus;
import vn.edu.tlu.gims.entity.enums.NotificationType;
import vn.edu.tlu.gims.entity.enums.PositionStatus;
import vn.edu.tlu.gims.entity.enums.Role;
import vn.edu.tlu.gims.exception.BusinessException;
import vn.edu.tlu.gims.exception.ResourceNotFoundException;
import vn.edu.tlu.gims.repository.ApplicationRepository;
import vn.edu.tlu.gims.repository.CompanyRepository;
import vn.edu.tlu.gims.repository.InternshipPositionRepository;
import vn.edu.tlu.gims.repository.MajorRepository;
import vn.edu.tlu.gims.security.GimsUserDetails;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

@Service
public class PositionService {

    private static final DateTimeFormatter VN_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final InternshipPositionRepository positionRepository;
    private final CompanyRepository companyRepository;
    private final MajorRepository majorRepository;
    private final ApplicationRepository applicationRepository;
    private final BatchService batchService;
    private final NotificationService notificationService;

    public PositionService(
            InternshipPositionRepository positionRepository,
            CompanyRepository companyRepository,
            MajorRepository majorRepository,
            ApplicationRepository applicationRepository,
            BatchService batchService,
            NotificationService notificationService
    ) {
        this.positionRepository = positionRepository;
        this.companyRepository = companyRepository;
        this.majorRepository = majorRepository;
        this.applicationRepository = applicationRepository;
        this.batchService = batchService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<PositionDto> getApprovedPositions(String field, String keyword, Long majorId, Long batchId) {
        String q = keyword == null ? "" : keyword.trim().toLowerCase();
        String f = field == null ? "" : field.trim();
        Long targetBatchId = resolveTargetBatchId(batchId);
        if (targetBatchId == null) {
            return Collections.emptyList();
        }

        return positionRepository.findByStatusAndBatchIdOrderByIdAsc(PositionStatus.APPROVED, targetBatchId).stream()
                .filter(p -> f.isEmpty() || "Tất cả lĩnh vực".equalsIgnoreCase(f)
                        || p.getFieldName().equalsIgnoreCase(f))
                .filter(p -> majorId == null || p.getMajor().getId().equals(majorId))
                .filter(p -> q.isEmpty()
                        || p.getTitle().toLowerCase().contains(q)
                        || p.getCompany().getName().toLowerCase().contains(q)
                        || (p.getSkillsText() != null && p.getSkillsText().toLowerCase().contains(q)))
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public PositionDto getById(Long id, GimsUserDetails principal) {
        InternshipPosition pos = positionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vị trí tuyển dụng ID=" + id));

        if (principal != null && principal.getRole() != Role.GIANGVIEN && pos.getStatus() != PositionStatus.APPROVED) {
            if (principal.getRole() == Role.DOANHNGHIEP) {
                Company company = companyRepository.findByUserId(principal.getId()).orElse(null);
                if (company == null || !pos.getCompany().getId().equals(company.getId())) {
                    throw new AccessDeniedException("Bạn không có quyền xem vị trí chưa công khai của doanh nghiệp khác");
                }
            } else {
                throw new AccessDeniedException("Vị trí tuyển dụng này chưa được Khoa duyệt công khai");
            }
        }
        return toDto(pos);
    }

    @Transactional(readOnly = true)
    public List<PositionDto> getMyCompanyPositions(Long companyUserId, Long batchId) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
        Long targetBatchId = resolveTargetBatchId(batchId);
        if (targetBatchId == null) {
            return Collections.emptyList();
        }
        return positionRepository.findByCompanyIdAndBatchIdOrderByIdDesc(company.getId(), targetBatchId).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public PositionDto createPosition(Long companyUserId, PositionRequest req) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
        if (!company.isApproved()) {
            throw new BusinessException("Doanh nghiệp đang tạm ngưng liên kết với Khoa, chưa thể đăng vị trí tuyển dụng mới");
        }
        Major major = majorRepository.findById(req.getMajorId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyên ngành ID=" + req.getMajorId()));
        InternshipBatch batch = batchService.findActiveOrLatestBatch();

        InternshipPosition pos = new InternshipPosition();
        pos.setCompany(company);
        pos.setBatch(batch);
        pos.setMajor(major);
        applyRequest(pos, req, batch);
        pos.setStatus(req.isSubmitForApproval() ? PositionStatus.PENDING : PositionStatus.DRAFT);
        pos.setSubmittedDate(LocalDate.now());

        InternshipPosition saved = positionRepository.save(pos);
        if (saved.getStatus() == PositionStatus.PENDING) {
            notificationService.notifyAllLecturers(
                    "Vị trí mới chờ duyệt: " + saved.getTitle(),
                    company.getName() + " vừa gửi duyệt vị trí \"" + saved.getTitle() + "\" (chỉ tiêu " + saved.getQuota() + " SV).",
                    NotificationType.APPROVAL
            );
        }
        return toDto(saved);
    }

    @Transactional
    public PositionDto updatePosition(Long companyUserId, Long positionId, PositionRequest req) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
        InternshipPosition pos = positionRepository.findByIdForUpdate(positionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vị trí ID=" + positionId));
        if (!pos.getCompany().getId().equals(company.getId())) {
            throw new AccessDeniedException("Bạn không có quyền thao tác vị trí của doanh nghiệp khác");
        }
        Major major = majorRepository.findById(req.getMajorId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyên ngành ID=" + req.getMajorId()));

        long approvedCount = applicationRepository.countByPositionIdAndStatus(pos.getId(), ApplicationStatus.APPROVED);
        if (req.getQuota() < approvedCount) {
            throw new BusinessException("Chỉ tiêu mới (" + req.getQuota() + ") không được nhỏ hơn số sinh viên đã duyệt (" + approvedCount + ")");
        }

        pos.setMajor(major);
        applyRequest(pos, req, pos.getBatch());
        if (req.isSubmitForApproval()) {
            if (!pos.getCompany().isApproved()) {
                throw new BusinessException("Doanh nghiệp đang tạm ngưng liên kết với Khoa, chưa thể gửi duyệt vị trí");
            }
            pos.setStatus(PositionStatus.PENDING);
            pos.setRejectionReason(null);
            pos.setSubmittedDate(LocalDate.now());
        } else {
            // Mọi chỉnh sửa lưu nháp (kể cả vị trí đã APPROVED) đều trở về DRAFT để bắt buộc qua bước Khoa duyệt lại
            pos.setStatus(PositionStatus.DRAFT);
        }
        InternshipPosition saved = positionRepository.save(pos);
        if (saved.getStatus() == PositionStatus.PENDING) {
            notificationService.notifyAllLecturers(
                    "Vị trí chỉnh sửa chờ duyệt: " + saved.getTitle(),
                    saved.getCompany().getName() + " vừa cập nhật và gửi lại vị trí \"" + saved.getTitle() + "\" để Khoa duyệt.",
                    NotificationType.APPROVAL
            );
        }
        return toDto(saved);
    }

    @Transactional
    public PositionDto submitForApproval(Long companyUserId, Long positionId) {
        InternshipPosition pos = getOwnedPosition(companyUserId, positionId);
        if (!pos.getCompany().isApproved()) {
            throw new BusinessException("Doanh nghiệp đang tạm ngưng liên kết với Khoa, chưa thể gửi duyệt vị trí");
        }
        if (pos.getStatus() == PositionStatus.APPROVED) {
            throw new BusinessException("Vị trí này đã được Khoa phê duyệt");
        }
        pos.setStatus(PositionStatus.PENDING);
        pos.setRejectionReason(null);
        pos.setSubmittedDate(LocalDate.now());
        InternshipPosition saved = positionRepository.save(pos);
        notificationService.notifyAllLecturers(
                "Vị trí mới chờ duyệt: " + saved.getTitle(),
                saved.getCompany().getName() + " vừa gửi duyệt vị trí \"" + saved.getTitle() + "\".",
                NotificationType.APPROVAL
        );
        return toDto(saved);
    }

    @Transactional
    public PositionDto recallPosition(Long companyUserId, Long positionId) {
        InternshipPosition pos = getOwnedPosition(companyUserId, positionId);
        pos.setStatus(PositionStatus.CLOSED);
        return toDto(positionRepository.save(pos));
    }

    @Transactional(readOnly = true)
    public List<PositionDto> getPositionsForFaculty(String statusFilter, Long batchId) {
        Long targetBatchId = resolveTargetBatchId(batchId);
        if (targetBatchId == null) {
            return Collections.emptyList();
        }
        List<InternshipPosition> list = positionRepository.findByStatusNotAndBatchIdOrderByIdDesc(
                PositionStatus.DRAFT, targetBatchId);
        if (statusFilter != null && !statusFilter.isBlank() && !"ALL".equalsIgnoreCase(statusFilter)) {
            PositionStatus st;
            try {
                st = PositionStatus.valueOf(statusFilter.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new BusinessException("Trạng thái lọc vị trí không hợp lệ: " + statusFilter);
            }
            list = list.stream().filter(p -> p.getStatus() == st).toList();
        }
        return list.stream().map(this::toDto).toList();
    }

    private Long resolveTargetBatchId(Long batchId) {
        if (batchId != null) {
            return batchId;
        }
        try {
            return batchService.findActiveOrLatestBatch().getId();
        } catch (ResourceNotFoundException ex) {
            return null;
        }
    }

    @Transactional
    public PositionDto approvePosition(Long positionId) {
        InternshipPosition pos = positionRepository.findById(positionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vị trí ID=" + positionId));
        if (pos.getStatus() == PositionStatus.DRAFT) {
            throw new BusinessException("Vị trí đang ở trạng thái bản nháp, chưa được doanh nghiệp gửi duyệt");
        }
        pos.setStatus(PositionStatus.APPROVED);
        pos.setRejectionReason(null);
        InternshipPosition saved = positionRepository.save(pos);
        notificationService.notifyUser(
                saved.getCompany().getUser(),
                "Khoa đã phê duyệt vị trí: " + saved.getTitle(),
                "Vị trí \"" + saved.getTitle() + "\" đã được Khoa phê duyệt và hiển thị công khai để sinh viên đăng ký.",
                NotificationType.APPROVAL
        );
        return toDto(saved);
    }

    @Transactional
    public PositionDto rejectPosition(Long positionId, String reason) {
        InternshipPosition pos = positionRepository.findById(positionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vị trí ID=" + positionId));
        if (pos.getStatus() == PositionStatus.DRAFT) {
            throw new BusinessException("Không thể từ chối vị trí đang ở trạng thái bản nháp");
        }
        pos.setStatus(PositionStatus.REJECTED);
        pos.setRejectionReason(reason != null ? reason.trim() : null);
        InternshipPosition saved = positionRepository.save(pos);
        String reasonText = (saved.getRejectionReason() != null && !saved.getRejectionReason().isBlank())
                ? " Lý do: " + saved.getRejectionReason()
                : "";
        notificationService.notifyUser(
                saved.getCompany().getUser(),
                "Khoa từ chối vị trí: " + saved.getTitle(),
                "Vị trí \"" + saved.getTitle() + "\" chưa được duyệt." + reasonText,
                NotificationType.APPROVAL
        );
        return toDto(saved);
    }

    private InternshipPosition getOwnedPosition(Long companyUserId, Long positionId) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
        InternshipPosition pos = positionRepository.findById(positionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vị trí ID=" + positionId));
        if (!pos.getCompany().getId().equals(company.getId())) {
            throw new AccessDeniedException("Bạn không có quyền thao tác vị trí của doanh nghiệp khác");
        }
        return pos;
    }

    private void applyRequest(InternshipPosition pos, PositionRequest req, InternshipBatch batch) {
        pos.setTitle(req.getTitle().trim());
        pos.setFieldName(req.getFieldName() != null && !req.getFieldName().isBlank()
                ? req.getFieldName().trim() : pos.getMajor().getName());
        pos.setLocation(req.getLocation() != null && !req.getLocation().isBlank()
                ? req.getLocation().trim() : "Hà Nội");
        pos.setDuration(req.getDuration() != null && !req.getDuration().isBlank()
                ? req.getDuration().trim() : "3 tháng");
        pos.setPeriodText(batch.getInternStart().format(VN_DATE) + " – " + batch.getInternEnd().format(VN_DATE));
        pos.setMentorName(req.getMentorName());
        pos.setQuota(req.getQuota());
        pos.setSkillsText(req.getSkills() == null ? "" : String.join(",", req.getSkills()));
        pos.setDescription(req.getDescription());
        pos.setResponsibilitiesText(req.getResponsibilities() == null ? "" : String.join("\n", req.getResponsibilities()));
        pos.setRequirementsText(req.getRequirements() == null ? "" : String.join("\n", req.getRequirements()));
    }

    private PositionDto toDto(InternshipPosition pos) {
        long regCount = applicationRepository.countByPositionId(pos.getId());
        long appCount = applicationRepository.countByPositionIdAndStatus(pos.getId(), ApplicationStatus.APPROVED);
        long pendingCount = applicationRepository.countByPositionIdAndStatus(pos.getId(), ApplicationStatus.PENDING);
        return PositionDto.fromEntity(pos, regCount, appCount, pendingCount);
    }
}
