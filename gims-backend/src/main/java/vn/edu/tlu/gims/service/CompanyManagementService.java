package vn.edu.tlu.gims.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.tlu.gims.dto.company.CompanyDto;
import vn.edu.tlu.gims.dto.company.CompanyUpsertRequest;
import vn.edu.tlu.gims.entity.Company;
import vn.edu.tlu.gims.entity.User;
import vn.edu.tlu.gims.entity.enums.NotificationType;
import vn.edu.tlu.gims.entity.enums.Role;
import vn.edu.tlu.gims.exception.BusinessException;
import vn.edu.tlu.gims.exception.ResourceNotFoundException;
import vn.edu.tlu.gims.repository.CompanyRepository;
import vn.edu.tlu.gims.repository.UserRepository;

import java.util.List;
import java.util.Locale;

@Service
public class CompanyManagementService {

    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    public CompanyManagementService(
            CompanyRepository companyRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            NotificationService notificationService
    ) {
        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<CompanyDto> getAllCompanies() {
        return companyRepository.findAllWithUserOrderByIdDesc().stream()
                .map(CompanyDto::fromEntity)
                .toList();
    }

    @Transactional
    public CompanyDto createCompany(CompanyUpsertRequest req) {
        String name = req.getName().trim();
        String shortName = req.getShortName().trim();
        if (companyRepository.findByName(name).isPresent()) {
            throw new BusinessException("Doanh nghiệp \"" + name + "\" đã tồn tại trong hệ thống");
        }

        String contactEmail = normalizeNullable(req.getContactEmail());
        String website = normalizeWebsite(req.getWebsite());

        User linkedUser = null;
        String username = normalizeNullable(req.getUsername());
        if (username != null) {
            String normalizedUsername = username.toLowerCase(Locale.ROOT);
            if (userRepository.existsByUsername(normalizedUsername)) {
                throw new BusinessException("Tên đăng nhập \"" + normalizedUsername + "\" đã tồn tại trong hệ thống");
            }
            String rawPassword = (req.getPassword() != null && !req.getPassword().isBlank())
                    ? req.getPassword()
                    : AccountManagementService.DEFAULT_COMPANY_PASSWORD;
            linkedUser = new User(
                    normalizedUsername,
                    passwordEncoder.encode(rawPassword),
                    name,
                    contactEmail,
                    Role.DOANHNGHIEP
            );
            linkedUser.setPhone(normalizeNullable(req.getPhone()));
            linkedUser = userRepository.save(linkedUser);
        }

        Company c = new Company();
        c.setUser(linkedUser);
        c.setName(name);
        c.setShortName(shortName);
        c.setRepresentative(normalizeNullable(req.getRepresentative()));
        c.setContactEmail(contactEmail);
        c.setAddress(normalizeNullable(req.getAddress()));
        c.setWebsite(website);
        c.setApproved(req.getApproved() == null || req.getApproved());

        return CompanyDto.fromEntity(companyRepository.save(c));
    }

    @Transactional
    public CompanyDto updateCompany(Long companyId, CompanyUpsertRequest req) {
        Company c = companyRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy doanh nghiệp ID=" + companyId));

        String name = req.getName().trim();
        companyRepository.findByName(name).ifPresent(existing -> {
            if (!existing.getId().equals(c.getId())) {
                throw new BusinessException("Doanh nghiệp \"" + name + "\" đã tồn tại trong hệ thống");
            }
        });

        String contactEmail = normalizeNullable(req.getContactEmail());
        String website = normalizeWebsite(req.getWebsite());

        c.setName(name);
        c.setShortName(req.getShortName().trim());
        c.setRepresentative(normalizeNullable(req.getRepresentative()));
        c.setContactEmail(contactEmail);
        c.setAddress(normalizeNullable(req.getAddress()));
        c.setWebsite(website);
        if (req.getApproved() != null) {
            c.setApproved(req.getApproved());
        }

        User user = c.getUser();
        if (user != null) {
            user.setFullName(name);
            user.setEmail(contactEmail);
            user.setPhone(normalizeNullable(req.getPhone()));
            userRepository.save(user);
        } else {
            String username = normalizeNullable(req.getUsername());
            if (username != null) {
                String normalizedUsername = username.toLowerCase(Locale.ROOT);
                if (userRepository.existsByUsername(normalizedUsername)) {
                    throw new BusinessException("Tên đăng nhập \"" + normalizedUsername + "\" đã tồn tại trong hệ thống");
                }
                String rawPassword = (req.getPassword() != null && !req.getPassword().isBlank())
                        ? req.getPassword()
                        : AccountManagementService.DEFAULT_COMPANY_PASSWORD;
                User newUser = new User(
                        normalizedUsername,
                        passwordEncoder.encode(rawPassword),
                        name,
                        contactEmail,
                        Role.DOANHNGHIEP
                );
                newUser.setPhone(normalizeNullable(req.getPhone()));
                c.setUser(userRepository.save(newUser));
            }
        }

        return CompanyDto.fromEntity(companyRepository.save(c));
    }

    @Transactional
    public CompanyDto toggleApproved(Long companyId) {
        Company c = companyRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy doanh nghiệp ID=" + companyId));
        c.setApproved(!c.isApproved());
        Company saved = companyRepository.save(c);
        if (saved.getUser() != null) {
            notificationService.notifyUser(
                    saved.getUser(),
                    saved.isApproved()
                            ? "Khoa đã duyệt hợp tác doanh nghiệp"
                            : "Khoa đã tạm ngưng hợp tác doanh nghiệp",
                    saved.isApproved()
                            ? "Đơn vị " + saved.getName() + " đã được Khoa phê duyệt hợp tác và có thể đăng vị trí thực tập."
                            : "Đơn vị " + saved.getName() + " đang tạm ngưng trạng thái liên kết, tạm thời chưa thể đăng vị trí mới.",
                    NotificationType.SYSTEM
            );
        }
        return CompanyDto.fromEntity(saved);
    }

    private String normalizeNullable(String val) {
        if (val == null) return null;
        String trimmed = val.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String normalizeWebsite(String raw) {
        String trimmed = normalizeNullable(raw);
        if (trimmed == null) return null;
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return trimmed;
        }
        if (lower.contains("://") || lower.startsWith("javascript:") || lower.startsWith("data:")) {
            throw new BusinessException("Địa chỉ website phải bắt đầu bằng http:// hoặc https://");
        }
        return "https://" + trimmed;
    }
}
