package vn.edu.tlu.gims.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.tlu.gims.dto.auth.ChangePasswordRequest;
import vn.edu.tlu.gims.dto.auth.LoginRequest;
import vn.edu.tlu.gims.dto.auth.LoginResponse;
import vn.edu.tlu.gims.dto.auth.RegisterLecturerRequest;
import vn.edu.tlu.gims.entity.Company;
import vn.edu.tlu.gims.entity.Lecturer;
import vn.edu.tlu.gims.entity.Student;
import vn.edu.tlu.gims.entity.User;
import vn.edu.tlu.gims.entity.enums.NotificationType;
import vn.edu.tlu.gims.entity.enums.Role;
import vn.edu.tlu.gims.exception.BusinessException;
import vn.edu.tlu.gims.exception.ResourceNotFoundException;
import vn.edu.tlu.gims.repository.CompanyRepository;
import vn.edu.tlu.gims.repository.LecturerRepository;
import vn.edu.tlu.gims.repository.StudentRepository;
import vn.edu.tlu.gims.repository.UserRepository;
import vn.edu.tlu.gims.security.JwtService;

import java.util.Locale;
import java.util.Map;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final CompanyRepository companyRepository;
    private final LecturerRepository lecturerRepository;
    private final NotificationService notificationService;

    public AuthService(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            PasswordEncoder passwordEncoder,
            UserRepository userRepository,
            StudentRepository studentRepository,
            CompanyRepository companyRepository,
            LecturerRepository lecturerRepository,
            NotificationService notificationService
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.companyRepository = companyRepository;
        this.lecturerRepository = lecturerRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String trimmedUsername = request.getUsername().trim();
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(trimmedUsername, request.getPassword())
            );
        } catch (DisabledException | LockedException ex) {
            User disabledUser = userRepository.findByUsernameIgnoreCase(trimmedUsername).orElse(null);
            if (disabledUser != null && disabledUser.getRole() == Role.GIANGVIEN) {
                boolean pendingApproval = lecturerRepository.findByUserId(disabledUser.getId())
                        .map(l -> !l.isApproved())
                        .orElse(false);
                if (pendingApproval) {
                    throw new BusinessException(
                            "Tài khoản giảng viên của bạn đang chờ Khoa xét duyệt. Vui lòng thử lại sau khi được phê duyệt."
                    );
                }
            }
            throw ex;
        }

        User user = userRepository.findByUsernameIgnoreCase(trimmedUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));

        if (request.getRole() != null && !request.getRole().isBlank()) {
            Role expectedRole;
            try {
                expectedRole = Role.valueOf(request.getRole().trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw new BusinessException("Vai trò đăng nhập không hợp lệ");
            }
            if (user.getRole() != expectedRole) {
                throw new BusinessException("Tài khoản này thuộc vai trò " + getRoleDisplayName(user.getRole())
                        + ", vui lòng chọn đúng vai trò để đăng nhập");
            }
        }

        String token = jwtService.generateToken(user);
        return buildUserResponse(user, token);
    }

    @Transactional
    public Map<String, String> registerLecturer(RegisterLecturerRequest req) {
        String email = req.getEmail().trim().toLowerCase(Locale.ROOT);
        String fullName = req.getFullName().trim();

        if (!email.endsWith("@tlu.edu.vn")) {
            throw new BusinessException("Vui lòng sử dụng email trường Đại học Thủy Lợi (@tlu.edu.vn)");
        }
        if (userRepository.existsByUsernameIgnoreCase(email)) {
            throw new BusinessException("Email trường \"" + email + "\" đã tồn tại hoặc đang chờ xét duyệt trong hệ thống");
        }

        String lecturerCode;
        if (req.getLecturerCode() != null && !req.getLecturerCode().isBlank()) {
            lecturerCode = req.getLecturerCode().trim().toUpperCase(Locale.ROOT);
            if (lecturerRepository.existsByLecturerCode(lecturerCode)) {
                throw new BusinessException("Mã giảng viên \"" + lecturerCode + "\" đã tồn tại trong hệ thống");
            }
        } else {
            lecturerCode = generateNextLecturerCode();
        }

        User user = new User(
                email,
                passwordEncoder.encode(req.getPassword()),
                fullName,
                email,
                Role.GIANGVIEN
        );
        user.setActive(false);
        user.setPhone(normalizeNullable(req.getPhone()));
        user = userRepository.save(user);

        Lecturer lecturer = new Lecturer();
        lecturer.setUser(user);
        lecturer.setLecturerCode(lecturerCode);
        lecturer.setDegree(normalizeNullable(req.getDegree()));
        String dept = normalizeNullable(req.getDepartment());
        lecturer.setDepartment(dept != null ? dept : "Khoa Công nghệ thông tin – Trường Đại học Thủy Lợi");
        lecturer.setApproved(false);
        lecturer = lecturerRepository.save(lecturer);

        notificationService.notifyAllLecturers(
                "Yêu cầu đăng ký Giảng viên mới: " + fullName,
                fullName + " (" + email + ", mã " + lecturerCode
                        + ") vừa gửi đăng ký tài khoản Giảng viên. Vui lòng vào mục Tài khoản & Doanh nghiệp để phê duyệt.",
                NotificationType.APPROVAL
        );

        return Map.of(
                "username", user.getUsername(),
                "fullName", user.getFullName(),
                "lecturerCode", lecturer.getLecturerCode(),
                "status", "PENDING_APPROVAL"
        );
    }

    private String generateNextLecturerCode() {
        int seq = 209;
        while (lecturerRepository.existsByLecturerCode("GV" + seq)) {
            seq++;
        }
        return "GV" + seq;
    }

    private String normalizeNullable(String val) {
        if (val == null) return null;
        String trimmed = val.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    @Transactional(readOnly = true)
    public LoginResponse getCurrentProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));
        return buildUserResponse(user, null);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));
        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPasswordHash())) {
            throw new BusinessException("Mật khẩu hiện tại không đúng");
        }
        if (passwordEncoder.matches(req.getNewPassword(), user.getPasswordHash())) {
            throw new BusinessException("Mật khẩu mới không được trùng với mật khẩu hiện tại");
        }
        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(user);
    }

    private String getRoleDisplayName(Role role) {
        return switch (role) {
            case SINHVIEN -> "Sinh viên";
            case DOANHNGHIEP -> "Doanh nghiệp";
            case GIANGVIEN -> "Giảng viên / Khoa";
        };
    }

    private LoginResponse buildUserResponse(User user, String token) {
        LoginResponse resp = new LoginResponse();
        resp.setToken(token);
        resp.setUserId(user.getId());
        resp.setUsername(user.getUsername());
        resp.setFullName(user.getFullName());
        resp.setEmail(user.getEmail());
        resp.setRole(user.getRole().name());

        if (user.getRole() == Role.SINHVIEN) {
            studentRepository.findByUserId(user.getId()).ifPresent((Student s) -> {
                resp.setProfileId(s.getId());
                resp.setCode(s.getStudentCode());
            });
        } else if (user.getRole() == Role.DOANHNGHIEP) {
            companyRepository.findByUserId(user.getId()).ifPresent((Company c) -> {
                resp.setProfileId(c.getId());
                resp.setCode(c.getShortName());
                resp.setCompanyName(c.getName());
                resp.setCompanyShortName(c.getShortName());
            });
        } else if (user.getRole() == Role.GIANGVIEN) {
            lecturerRepository.findByUserId(user.getId()).ifPresent((Lecturer l) -> {
                resp.setProfileId(l.getId());
                resp.setCode(l.getLecturerCode());
            });
        }
        return resp;
    }
}
