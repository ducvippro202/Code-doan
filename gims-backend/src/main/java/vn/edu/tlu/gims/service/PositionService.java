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
import java.util.List;

@Service
public class PositionService {

    private static final DateTimeFormatter VN_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final InternshipPositionRepository positionRepository;
    private final CompanyRepository companyRepository;
    private final MajorRepository majorRepository;
    private final ApplicationRepository applicationRepository;
    private final BatchService batchService;

    public PositionService(
            InternshipPositionRepository positionRepository,
            CompanyRepository companyRepository,
            MajorRepository majorRepository,
            ApplicationRepository applicationRepository,
            BatchService batchService
    ) {
        this.positionRepository = positionRepository;
        this.companyRepository = companyRepository;
        this.majorRepository = majorRepository;
        this.applicationRepository = applicationRepository;
        this.batchService = batchService;
    }

    @Transactional(readOnly = true)
    public List<PositionDto> getApprovedPositions(String field, String keyword, Long majorId) {
        String q = keyword == null ? "" : keyword.trim().toLowerCase();
        String f = field == null ? "" : field.trim();

        return positionRepository.findByStatusOrderByIdAsc(PositionStatus.APPROVED).stream()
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
    public List<PositionDto> getMyCompanyPositions(Long companyUserId) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
        return positionRepository.findByCompanyIdOrderByIdDesc(company.getId()).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public PositionDto createPosition(Long companyUserId, PositionRequest req) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));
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

        return toDto(positionRepository.save(pos));
    }

    @Transactional
    public PositionDto updatePosition(Long companyUserId, Long positionId, PositionRequest req) {
        InternshipPosition pos = getOwnedPosition(companyUserId, positionId);
        Major major = majorRepository.findById(req.getMajorId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyên ngành ID=" + req.getMajorId()));

        long approvedCount = applicationRepository.countByPositionIdAndStatus(pos.getId(), ApplicationStatus.APPROVED);
        if (req.getQuota() < approvedCount) {
            throw new BusinessException("Chỉ tiêu mới (" + req.getQuota() + ") không được nhỏ hơn số sinh viên đã duyệt (" + approvedCount + ")");
        }

        pos.setMajor(major);
        applyRequest(pos, req, pos.getBatch());
        if (req.isSubmitForApproval()) {
            pos.setStatus(PositionStatus.PENDING);
            pos.setRejectionReason(null);
            pos.setSubmittedDate(LocalDate.now());
        } else if (pos.getStatus() == PositionStatus.REJECTED) {
            pos.setStatus(PositionStatus.DRAFT);
        }
        return toDto(positionRepository.save(pos));
    }

    @Transactional
    public PositionDto submitForApproval(Long companyUserId, Long positionId) {
        InternshipPosition pos = getOwnedPosition(companyUserId, positionId);
        if (pos.getStatus() == PositionStatus.APPROVED) {
            throw new BusinessException("Vị trí này đã được Khoa phê duyệt");
        }
        pos.setStatus(PositionStatus.PENDING);
        pos.setRejectionReason(null);
        pos.setSubmittedDate(LocalDate.now());
        return toDto(positionRepository.save(pos));
    }

    @Transactional
    public PositionDto recallPosition(Long companyUserId, Long positionId) {
        InternshipPosition pos = getOwnedPosition(companyUserId, positionId);
        pos.setStatus(PositionStatus.CLOSED);
        return toDto(positionRepository.save(pos));
    }

    @Transactional(readOnly = true)
    public List<PositionDto> getPositionsForFaculty(String statusFilter) {
        List<InternshipPosition> list = positionRepository.findByStatusNotOrderByIdDesc(PositionStatus.DRAFT);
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

    @Transactional
    public PositionDto approvePosition(Long positionId) {
        InternshipPosition pos = positionRepository.findById(positionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vị trí ID=" + positionId));
        if (pos.getStatus() == PositionStatus.DRAFT) {
            throw new BusinessException("Vị trí đang ở trạng thái bản nháp, chưa được doanh nghiệp gửi duyệt");
        }
        pos.setStatus(PositionStatus.APPROVED);
        pos.setRejectionReason(null);
        return toDto(positionRepository.save(pos));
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
        return toDto(positionRepository.save(pos));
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
