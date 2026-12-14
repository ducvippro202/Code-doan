package vn.edu.tlu.gims.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.tlu.gims.dto.account.*;
import vn.edu.tlu.gims.dto.common.PageResponse;
import vn.edu.tlu.gims.entity.*;
import vn.edu.tlu.gims.entity.enums.InternStatus;
import vn.edu.tlu.gims.entity.enums.NotificationType;
import vn.edu.tlu.gims.entity.enums.Role;
import vn.edu.tlu.gims.exception.BusinessException;
import vn.edu.tlu.gims.exception.ResourceNotFoundException;
import vn.edu.tlu.gims.repository.*;

import java.math.RoundingMode;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AccountManagementService {

    public static final String DEFAULT_STUDENT_PASSWORD = "sinhvien123";
    public static final String DEFAULT_COMPANY_PASSWORD = "123456";
    public static final String DEFAULT_LECTURER_PASSWORD = "123456";

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final CompanyRepository companyRepository;
    private final LecturerRepository lecturerRepository;
    private final MajorRepository majorRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    public AccountManagementService(
            UserRepository userRepository,
            StudentRepository studentRepository,
            CompanyRepository companyRepository,
            LecturerRepository lecturerRepository,
            MajorRepository majorRepository,
            PasswordEncoder passwordEncoder,
            NotificationService notificationService
    ) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.companyRepository = companyRepository;
        this.lecturerRepository = lecturerRepository;
        this.majorRepository = majorRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<AccountDto> getManagedAccounts(String roleFilter, String keyword) {
        List<Role> targetRoles = resolveTargetRoles(roleFilter);
        String kwPattern = toLikePattern(keyword);
        List<User> users = userRepository.findManagedAccountsFiltered(targetRoles, kwPattern);
        return mapUsersBatch(users);
    }

    @Transactional(readOnly = true)
    public PageResponse<AccountDto> getManagedAccountsPaged(
            String roleFilter,
            String keyword,
            int page,
            int size
    ) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        List<Role> targetRoles = resolveTargetRoles(roleFilter);
        String kwPattern = toLikePattern(keyword);
        Page<User> userPage = userRepository.findManagedAccountsFilteredPage(
                targetRoles, kwPattern, PageRequest.of(safePage, safeSize)
        );
        return PageResponse.from(userPage, mapUsersBatch(userPage.getContent()));
    }

    private List<AccountDto> mapUsersBatch(List<User> users) {
        if (users == null || users.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> studentUserIds = new ArrayList<>();
        List<Long> companyUserIds = new ArrayList<>();
        List<Long> lecturerUserIds = new ArrayList<>();
        for (User u : users) {
            if (u.getRole() == Role.SINHVIEN) studentUserIds.add(u.getId());
            else if (u.getRole() == Role.DOANHNGHIEP) companyUserIds.add(u.getId());
            else if (u.getRole() == Role.GIANGVIEN) lecturerUserIds.add(u.getId());
        }

        Map<Long, Student> studentByUserId = studentUserIds.isEmpty()
                ? Collections.emptyMap()
                : studentRepository.findByUserIdInWithMajor(studentUserIds).stream()
                .collect(Collectors.toMap(s -> s.getUser().getId(), Function.identity(), (a, b) -> a));

        Map<Long, Company> companyByUserId = companyUserIds.isEmpty()
                ? Collections.emptyMap()
                : companyRepository.findByUserIdIn(companyUserIds).stream()
                .collect(Collectors.toMap(c -> c.getUser().getId(), Function.identity(), (a, b) -> a));

        Map<Long, Lecturer> lecturerByUserId = lecturerUserIds.isEmpty()
                ? Collections.emptyMap()
                : lecturerRepository.findByUserIdIn(lecturerUserIds).stream()
                .collect(Collectors.toMap(l -> l.getUser().getId(), Function.identity(), (a, b) -> a));

        return users.stream()
                .map(u -> toDto(u, studentByUserId.get(u.getId()), companyByUserId.get(u.getId()), lecturerByUserId.get(u.getId())))
                .toList();
    }

    private String toLikePattern(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        return "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
    }

    @Transactional
    public AccountDto createStudentAccount(CreateStudentAccountRequest req) {
        String username = req.getUsername().trim().toLowerCase(Locale.ROOT);
        String studentCode = req.getStudentCode().trim();
        String fullName = req.getFullName().trim();

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new BusinessException("Tên đăng nhập \"" + username + "\" đã tồn tại trong hệ thống");
        }
        if (studentRepository.existsByStudentCode(studentCode)) {
            throw new BusinessException("Mã số sinh viên \"" + studentCode + "\" đã tồn tại trong hệ thống");
        }

        Major major = resolveMajor(req.getMajorId());

        String rawPassword = (req.getPassword() != null && !req.getPassword().isBlank())
                ? req.getPassword()
                : (studentCode.length() >= 6 ? studentCode : DEFAULT_STUDENT_PASSWORD);

        String email = normalizeNullable(req.getEmail());
        if (email == null && username.contains("@")) {
            email = username;
        }

        User user = new User(
                username,
                passwordEncoder.encode(rawPassword),
                fullName,
                email,
                Role.SINHVIEN
        );
        user.setPhone(normalizeNullable(req.getPhone()));
        user = userRepository.save(user);

        Student student = new Student();
        student.setUser(user);
        student.setStudentCode(studentCode);
        student.setMajor(major);
        student.setClassName(normalizeNullable(req.getClassName()));
        if (req.getGpa() != null) {
            student.setGpa(req.getGpa().setScale(2, RoundingMode.HALF_UP));
        }
        student.setInternStatus(InternStatus.NOT_STARTED);
        student.setAvatarLetter(extractAvatarLetter(fullName));
        student = studentRepository.save(student);

        return toDto(user, student, null, null);
    }

    @Transactional
    public AccountDto updateStudentAccount(Long userId, UpdateStudentAccountRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản ID=" + userId));
        if (user.getRole() != Role.SINHVIEN) {
            throw new BusinessException("Tài khoản này không thuộc vai trò Sinh viên");
        }
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ sinh viên"));

        String studentCode = req.getStudentCode().trim();
        if (!studentCode.equalsIgnoreCase(student.getStudentCode()) && studentRepository.existsByStudentCode(studentCode)) {
            throw new BusinessException("Mã số sinh viên \"" + studentCode + "\" đã tồn tại trong hệ thống");
        }

        Major major = resolveMajor(req.getMajorId());

        String fullName = req.getFullName().trim();
        user.setFullName(fullName);
        user.setEmail(normalizeNullable(req.getEmail()));
        user.setPhone(normalizeNullable(req.getPhone()));
        user = userRepository.save(user);

        student.setStudentCode(studentCode);
        student.setMajor(major);
        student.setClassName(normalizeNullable(req.getClassName()));
        student.setGpa(req.getGpa() != null ? req.getGpa().setScale(2, RoundingMode.HALF_UP) : null);
        student.setAvatarLetter(extractAvatarLetter(fullName));
        student = studentRepository.save(student);

        return toDto(user, student, null, null);
    }

    @Transactional
    public AccountDto createCompanyAccount(CreateCompanyAccountRequest req) {
        String username = req.getUsername().trim().toLowerCase(Locale.ROOT);
        String companyName = req.getCompanyName().trim();
        String shortName = req.getCompanyShortName().trim();

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new BusinessException("Tên đăng nhập \"" + username + "\" đã tồn tại trong hệ thống");
        }
        if (companyRepository.findByName(companyName).isPresent()) {
            throw new BusinessException("Doanh nghiệp \"" + companyName + "\" đã tồn tại trong hệ thống");
        }

        String rawPassword = (req.getPassword() != null && !req.getPassword().isBlank())
                ? req.getPassword()
                : DEFAULT_COMPANY_PASSWORD;
        String contactEmail = normalizeNullable(req.getContactEmail());
        String website = normalizeWebsite(req.getWebsite());

        User user = new User(
                username,
                passwordEncoder.encode(rawPassword),
                companyName,
                contactEmail,
                Role.DOANHNGHIEP
        );
        user.setPhone(normalizeNullable(req.getPhone()));
        user = userRepository.save(user);

        Company company = new Company();
        company.setUser(user);
        company.setName(companyName);
        company.setShortName(shortName);
        company.setRepresentative(normalizeNullable(req.getRepresentative()));
        company.setContactEmail(contactEmail);
        company.setAddress(normalizeNullable(req.getAddress()));
        company.setWebsite(website);
        company.setApproved(true);
        company = companyRepository.save(company);

        return toDto(user, null, company, null);
    }

    @Transactional
    public AccountDto updateCompanyAccount(Long userId, UpdateCompanyAccountRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản ID=" + userId));
        if (user.getRole() != Role.DOANHNGHIEP) {
            throw new BusinessException("Tài khoản này không thuộc vai trò Doanh nghiệp");
        }
        Company company = companyRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp"));

        String companyName = req.getCompanyName().trim();
        companyRepository.findByName(companyName).ifPresent(existing -> {
            if (!existing.getId().equals(company.getId())) {
                throw new BusinessException("Doanh nghiệp \"" + companyName + "\" đã tồn tại trong hệ thống");
            }
        });

        String contactEmail = normalizeNullable(req.getContactEmail());
        String website = normalizeWebsite(req.getWebsite());

        user.setFullName(companyName);
        user.setEmail(contactEmail);
        user.setPhone(normalizeNullable(req.getPhone()));
        user = userRepository.save(user);

        company.setName(companyName);
        company.setShortName(req.getCompanyShortName().trim());
        company.setRepresentative(normalizeNullable(req.getRepresentative()));
        company.setContactEmail(contactEmail);
        company.setAddress(normalizeNullable(req.getAddress()));
        company.setWebsite(website);
        Company savedCompany = companyRepository.save(company);

        return toDto(user, null, savedCompany, null);
    }

    @Transactional
    public AccountDto createLecturerAccount(CreateLecturerAccountRequest req) {
        String rawUsername = req.getUsername().trim();
        String username = rawUsername.contains("@") ? rawUsername.toLowerCase(Locale.ROOT) : rawUsername;
        String lecturerCode = req.getLecturerCode().trim().toUpperCase(Locale.ROOT);
        String fullName = req.getFullName().trim();

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new BusinessException("Tên đăng nhập \"" + username + "\" đã tồn tại trong hệ thống");
        }
        if (lecturerRepository.existsByLecturerCode(lecturerCode)) {
            throw new BusinessException("Mã giảng viên \"" + lecturerCode + "\" đã tồn tại trong hệ thống");
        }

        String rawPassword = (req.getPassword() != null && !req.getPassword().isBlank())
                ? req.getPassword()
                : DEFAULT_LECTURER_PASSWORD;

        String email = normalizeNullable(req.getEmail());
        if (email == null && username.contains("@")) {
            email = username;
        }

        User user = new User(
                username,
                passwordEncoder.encode(rawPassword),
                fullName,
                email,
                Role.GIANGVIEN
        );
        user.setPhone(normalizeNullable(req.getPhone()));
        user = userRepository.save(user);

        Lecturer lecturer = new Lecturer();
        lecturer.setUser(user);
        lecturer.setLecturerCode(lecturerCode);
        lecturer.setDegree(normalizeNullable(req.getDegree()));
        lecturer.setDepartment(normalizeNullable(req.getDepartment()));
        lecturer.setApproved(true);
        lecturer = lecturerRepository.save(lecturer);

        return toDto(user, null, null, lecturer);
    }

    @Transactional
    public AccountDto updateLecturerAccount(Long userId, UpdateLecturerAccountRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản ID=" + userId));
        if (user.getRole() != Role.GIANGVIEN) {
            throw new BusinessException("Tài khoản này không thuộc vai trò Giảng viên / Khoa");
        }
        Lecturer lecturer = lecturerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ giảng viên"));

        String lecturerCode = req.getLecturerCode().trim().toUpperCase(Locale.ROOT);
        if (!lecturerCode.equalsIgnoreCase(lecturer.getLecturerCode()) && lecturerRepository.existsByLecturerCode(lecturerCode)) {
            throw new BusinessException("Mã giảng viên \"" + lecturerCode + "\" đã tồn tại trong hệ thống");
        }

        user.setFullName(req.getFullName().trim());
        user.setEmail(normalizeNullable(req.getEmail()));
        user.setPhone(normalizeNullable(req.getPhone()));
        user = userRepository.save(user);

        lecturer.setLecturerCode(lecturerCode);
        lecturer.setDegree(normalizeNullable(req.getDegree()));
        lecturer.setDepartment(normalizeNullable(req.getDepartment()));
        lecturer = lecturerRepository.save(lecturer);

        return toDto(user, null, null, lecturer);
    }

    @Transactional
    public AccountDto approveLecturerAccount(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản ID=" + userId));
        if (user.getRole() != Role.GIANGVIEN) {
            throw new BusinessException("Tài khoản này không thuộc vai trò Giảng viên / Khoa");
        }
        Lecturer lecturer = lecturerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ giảng viên"));

        lecturer.setApproved(true);
        user.setActive(true);
        user = userRepository.save(user);
        lecturer = lecturerRepository.save(lecturer);

        notificationService.notifyUser(
                user,
                "Tài khoản Giảng viên đã được phê duyệt",
                "Khoa Công nghệ thông tin đã phê duyệt tài khoản \"" + user.getUsername()
                        + "\". Bạn đã có thể sử dụng đầy đủ chức năng của hệ thống GIMS.",
                NotificationType.APPROVAL
        );
        return toDto(user, null, null, lecturer);
    }

    @Transactional
    public void rejectLecturerAccount(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản ID=" + userId));
        if (user.getRole() != Role.GIANGVIEN) {
            throw new BusinessException("Tài khoản này không thuộc vai trò Giảng viên / Khoa");
        }
        Lecturer lecturer = lecturerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ giảng viên"));
        if (lecturer.isApproved()) {
            throw new BusinessException("Chỉ có thể từ chối yêu cầu đăng ký chưa được phê duyệt. Với tài khoản đã hoạt động, hãy dùng thao tác Khóa.");
        }
        lecturerRepository.delete(lecturer);
        userRepository.delete(user);
    }

    @Transactional
    public AccountDto toggleAccountActive(Long userId, Long currentUserId) {
        if (userId.equals(currentUserId)) {
            throw new BusinessException("Bạn không thể tự khóa tài khoản đang đăng nhập của chính mình");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản ID=" + userId));
        Lecturer lecturer = user.getRole() == Role.GIANGVIEN
                ? lecturerRepository.findByUserId(user.getId()).orElse(null) : null;
        if (lecturer != null && !lecturer.isApproved()) {
            throw new BusinessException("Tài khoản giảng viên này đang chờ duyệt. Vui lòng dùng thao tác Duyệt hoặc Từ chối.");
        }

        user.setActive(!user.isActive());
        user = userRepository.save(user);

        Student student = user.getRole() == Role.SINHVIEN
                ? studentRepository.findByUserId(user.getId()).orElse(null) : null;
        Company company = user.getRole() == Role.DOANHNGHIEP
                ? companyRepository.findByUserId(user.getId()).orElse(null) : null;
        return toDto(user, student, company, lecturer);
    }

    @Transactional
    public String resetDefaultPassword(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản ID=" + userId));
        if (user.getRole() == Role.GIANGVIEN) {
            boolean unapproved = lecturerRepository.findByUserId(user.getId())
                    .map(l -> !l.isApproved())
                    .orElse(false);
            if (unapproved) {
                throw new BusinessException("Không thể đặt lại mật khẩu cho tài khoản giảng viên chưa được phê duyệt");
            }
        }
        String defaultPass;
        if (user.getRole() == Role.SINHVIEN) {
            defaultPass = studentRepository.findByUserId(user.getId())
                    .map(Student::getStudentCode)
                    .filter(code -> code != null && !code.isBlank())
                    .orElse(DEFAULT_STUDENT_PASSWORD);
        } else if (user.getRole() == Role.GIANGVIEN) {
            defaultPass = DEFAULT_LECTURER_PASSWORD;
        } else {
            defaultPass = DEFAULT_COMPANY_PASSWORD;
        }
        user.setPasswordHash(passwordEncoder.encode(defaultPass));
        userRepository.save(user);
        return defaultPass;
    }

    private List<Role> resolveTargetRoles(String roleFilter) {
        if (roleFilter == null || roleFilter.isBlank() || "ALL".equalsIgnoreCase(roleFilter)) {
            return List.of(Role.SINHVIEN, Role.DOANHNGHIEP, Role.GIANGVIEN);
        }
        try {
            return List.of(Role.valueOf(roleFilter.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("Vai trò lọc tài khoản không hợp lệ: " + roleFilter);
        }
    }

    private AccountDto toDto(User user, Student student, Company company, Lecturer lecturer) {
        AccountDto dto = new AccountDto();
        dto.setUserId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setFullName(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        dto.setRole(user.getRole().name());
        dto.setActive(user.isActive());
        dto.setCreatedAt(user.getCreatedAt());

        if (student != null) {
            dto.setStudentId(student.getId());
            dto.setStudentCode(student.getStudentCode());
            if (student.getMajor() != null) {
                dto.setMajorId(student.getMajor().getId());
                dto.setMajorName(student.getMajor().getName());
            }
            dto.setClassName(student.getClassName());
            dto.setGpa(student.getGpa());
            dto.setInternStatus(student.getInternStatus().name());
        }

        if (company != null) {
            dto.setCompanyId(company.getId());
            dto.setCompanyName(company.getName());
            dto.setCompanyShortName(company.getShortName());
            dto.setRepresentative(company.getRepresentative());
            dto.setAddress(company.getAddress());
            dto.setWebsite(company.getWebsite());
            dto.setCompanyApproved(company.isApproved());
        }

        if (lecturer != null) {
            dto.setLecturerId(lecturer.getId());
            dto.setLecturerCode(lecturer.getLecturerCode());
            dto.setDegree(lecturer.getDegree());
            dto.setDepartment(lecturer.getDepartment());
            dto.setLecturerApproved(lecturer.isApproved());
        }

        return dto;
    }

    private Major resolveMajor(Long majorId) {
        if (majorId != null) {
            return majorRepository.findById(majorId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyên ngành ID=" + majorId));
        }
        return majorRepository.findByCode("CNTT")
                .orElseGet(() -> majorRepository.findAll().stream()
                        .findFirst()
                        .orElseGet(() -> majorRepository.save(new Major(
                                "CNTT",
                                "Công nghệ thông tin",
                                "Đào tạo kỹ sư Công nghệ thông tin — Trường Đại học Thủy Lợi"
                        ))));
    }

    private String extractAvatarLetter(String fullName) {
        if (fullName == null || fullName.isBlank()) return "S";
        String[] parts = fullName.trim().split("\\s+");
        String lastWord = parts[parts.length - 1];
        return lastWord.substring(0, 1).toUpperCase(Locale.ROOT);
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
