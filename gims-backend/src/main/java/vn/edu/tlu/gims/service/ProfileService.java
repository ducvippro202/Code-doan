package vn.edu.tlu.gims.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.tlu.gims.dto.profile.ProfileDto;
import vn.edu.tlu.gims.dto.profile.UpdateProfileRequest;
import vn.edu.tlu.gims.entity.*;
import vn.edu.tlu.gims.entity.enums.ApplicationStatus;
import vn.edu.tlu.gims.entity.enums.PositionStatus;
import vn.edu.tlu.gims.entity.enums.Role;
import vn.edu.tlu.gims.exception.BusinessException;
import vn.edu.tlu.gims.exception.ResourceNotFoundException;
import vn.edu.tlu.gims.repository.*;

@Service
public class ProfileService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final CompanyRepository companyRepository;
    private final LecturerRepository lecturerRepository;
    private final ApplicationRepository applicationRepository;
    private final InternshipPositionRepository positionRepository;
    private final BatchService batchService;

    public ProfileService(
            UserRepository userRepository,
            StudentRepository studentRepository,
            CompanyRepository companyRepository,
            LecturerRepository lecturerRepository,
            ApplicationRepository applicationRepository,
            InternshipPositionRepository positionRepository,
            BatchService batchService
    ) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.companyRepository = companyRepository;
        this.lecturerRepository = lecturerRepository;
        this.applicationRepository = applicationRepository;
        this.positionRepository = positionRepository;
        this.batchService = batchService;
    }

    @Transactional(readOnly = true)
    public ProfileDto getMyProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản người dùng"));
        return buildProfileDto(user);
    }

    @Transactional
    public ProfileDto updateMyProfile(Long userId, UpdateProfileRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản người dùng"));

        if (req.getPhone() != null) {
            user.setPhone(normalizeNullable(req.getPhone()));
        }

        if (user.getRole() == Role.SINHVIEN) {
            if (req.getEmail() != null) {
                user.setEmail(normalizeNullable(req.getEmail()));
            }
            Student student = studentRepository.findByUserId(user.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ sinh viên"));
            if (req.getSkillsText() != null) {
                student.setSkillsText(normalizeNullable(req.getSkillsText()));
            }
            if (req.getBio() != null) {
                student.setBio(normalizeNullable(req.getBio()));
            }
            userRepository.save(user);
            studentRepository.save(student);
        } else if (user.getRole() == Role.DOANHNGHIEP) {
            Company company = companyRepository.findByUserId(user.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));

            String companyName = normalizeNullable(req.getCompanyName());
            if (companyName == null) {
                throw new BusinessException("Tên đầy đủ doanh nghiệp không được để trống");
            }
            String shortName = normalizeNullable(req.getCompanyShortName());
            if (shortName == null) {
                shortName = companyName;
            }
            String website = normalizeWebsite(req.getWebsite());
            String contactEmail = normalizeNullable(req.getContactEmail());

            company.setName(companyName);
            company.setShortName(shortName);
            company.setRepresentative(normalizeNullable(req.getRepresentative()));
            company.setContactEmail(contactEmail);
            company.setAddress(normalizeNullable(req.getAddress()));
            company.setWebsite(website);

            user.setFullName(companyName);
            user.setEmail(contactEmail);
            userRepository.save(user);
            companyRepository.save(company);
        } else if (user.getRole() == Role.GIANGVIEN) {
            String fullName = normalizeNullable(req.getFullName());
            if (fullName == null) {
                throw new BusinessException("Họ và tên giảng viên không được để trống");
            }
            user.setFullName(fullName);
            if (req.getEmail() != null) {
                user.setEmail(normalizeNullable(req.getEmail()));
            }
            userRepository.save(user);
        }

        return buildProfileDto(user);
    }

    private ProfileDto buildProfileDto(User user) {
        ProfileDto dto = new ProfileDto();
        dto.setUserId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setFullName(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        dto.setRole(user.getRole().name());
        dto.setActive(user.isActive());
        dto.setCreatedAt(user.getCreatedAt());

        InternshipBatch activeBatch = findActiveBatchOrNull();
        if (activeBatch != null) {
            dto.setCurrentBatchName(activeBatch.getName());
            dto.setCurrentBatchShortName(activeBatch.getShortName());
        }

        if (user.getRole() == Role.SINHVIEN) {
            studentRepository.findByUserId(user.getId()).ifPresent((Student s) -> {
                dto.setStudentId(s.getId());
                dto.setStudentCode(s.getStudentCode());
                dto.setMajorId(s.getMajor().getId());
                dto.setMajorName(s.getMajor().getName());
                dto.setClassName(s.getClassName());
                dto.setGpa(s.getGpa());
                dto.setInternStatus(s.getInternStatus().name());
                dto.setAvatarLetter(s.getAvatarLetter());
                dto.setSkillsText(s.getSkillsText());
                dto.setBio(s.getBio());

                if (activeBatch != null) {
                    applicationRepository.findByStudentIdAndBatchId(s.getId(), activeBatch.getId())
                            .ifPresent((Application app) -> {
                                dto.setCurrentPositionTitle(app.getPosition().getTitle());
                                dto.setCurrentCompanyName(app.getPosition().getCompany().getName());
                                dto.setCurrentApplicationStatus(app.getStatus().name());
                                if (app.getLecturer() != null) {
                                    dto.setAssignedLecturerName(app.getLecturer().getUser().getFullName());
                                }
                            });
                }
            });
        } else if (user.getRole() == Role.DOANHNGHIEP) {
            companyRepository.findByUserId(user.getId()).ifPresent((Company c) -> {
                dto.setCompanyId(c.getId());
                dto.setCompanyName(c.getName());
                dto.setCompanyShortName(c.getShortName());
                dto.setRepresentative(c.getRepresentative());
                dto.setContactEmail(c.getContactEmail());
                dto.setAddress(c.getAddress());
                dto.setWebsite(c.getWebsite());
                dto.setCompanyApproved(c.isApproved());

                Long activeBatchId = activeBatch != null ? activeBatch.getId() : null;
                long activePositions = positionRepository.findByCompanyIdOrderByIdDesc(c.getId()).stream()
                        .filter(p -> p.getStatus() == PositionStatus.APPROVED)
                        .filter(p -> activeBatchId == null || p.getBatch().getId().equals(activeBatchId))
                        .count();
                long internsCount = applicationRepository.findByPositionCompanyIdOrderByIdAsc(c.getId()).stream()
                        .filter(a -> a.getStatus() == ApplicationStatus.APPROVED)
                        .filter(a -> activeBatchId == null || a.getBatch().getId().equals(activeBatchId))
                        .count();
                dto.setActivePositionsCount(activePositions);
                dto.setCurrentInternsCount(internsCount);
            });
        } else if (user.getRole() == Role.GIANGVIEN) {
            lecturerRepository.findByUserId(user.getId()).ifPresent((Lecturer l) -> {
                dto.setLecturerId(l.getId());
                dto.setLecturerCode(l.getLecturerCode());
                dto.setDegree(l.getDegree());
                dto.setDepartment(l.getDepartment());
            });
            long pendingPositions = activeBatch != null
                    ? positionRepository.findByStatusAndBatchIdOrderByIdAsc(PositionStatus.PENDING, activeBatch.getId()).size()
                    : positionRepository.findByStatusOrderByIdAsc(PositionStatus.PENDING).size();
            long totalStudents = studentRepository.count();
            dto.setPendingPositionsCount(pendingPositions);
            dto.setTotalStudentsCount(totalStudents);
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

    private String normalizeNullable(String val) {
        if (val == null) return null;
        String trimmed = val.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String normalizeWebsite(String raw) {
        String trimmed = normalizeNullable(raw);
        if (trimmed == null) return null;
        String lower = trimmed.toLowerCase();
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return trimmed;
        }
        if (lower.contains("://") || lower.startsWith("javascript:") || lower.startsWith("data:")) {
            throw new BusinessException("Địa chỉ website phải bắt đầu bằng http:// hoặc https://");
        }
        return "https://" + trimmed;
    }
}
