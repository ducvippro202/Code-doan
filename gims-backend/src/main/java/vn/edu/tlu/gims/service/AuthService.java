package vn.edu.tlu.gims.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.tlu.gims.dto.auth.ChangePasswordRequest;
import vn.edu.tlu.gims.dto.auth.LoginRequest;
import vn.edu.tlu.gims.dto.auth.LoginResponse;
import vn.edu.tlu.gims.entity.Company;
import vn.edu.tlu.gims.entity.Lecturer;
import vn.edu.tlu.gims.entity.Student;
import vn.edu.tlu.gims.entity.User;
import vn.edu.tlu.gims.entity.enums.Role;
import vn.edu.tlu.gims.exception.BusinessException;
import vn.edu.tlu.gims.exception.ResourceNotFoundException;
import vn.edu.tlu.gims.repository.CompanyRepository;
import vn.edu.tlu.gims.repository.LecturerRepository;
import vn.edu.tlu.gims.repository.StudentRepository;
import vn.edu.tlu.gims.repository.UserRepository;
import vn.edu.tlu.gims.security.JwtService;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final CompanyRepository companyRepository;
    private final LecturerRepository lecturerRepository;

    public AuthService(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            PasswordEncoder passwordEncoder,
            UserRepository userRepository,
            StudentRepository studentRepository,
            CompanyRepository companyRepository,
            LecturerRepository lecturerRepository
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.companyRepository = companyRepository;
        this.lecturerRepository = lecturerRepository;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername().trim(), request.getPassword())
        );

        User user = userRepository.findByUsername(request.getUsername().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));

        String token = jwtService.generateToken(user);
        return buildUserResponse(user, token);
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
        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(user);
    }

    private LoginResponse buildUserResponse(User user, String token) {
        LoginResponse resp = new LoginResponse();
        resp.setToken(token);
        resp.setUserId(user.getId());
        resp.setUsername(user.getUsername());
        resp.setFullName(user.getFullName());
        resp.setEmail(user.getEmail());
        resp.setRole(user.getRole().name());

        if (user.getRole() == Role.STUDENT) {
            studentRepository.findByUserId(user.getId()).ifPresent((Student s) -> {
                resp.setProfileId(s.getId());
                resp.setCode(s.getStudentCode());
            });
        } else if (user.getRole() == Role.COMPANY) {
            companyRepository.findByUserId(user.getId()).ifPresent((Company c) -> {
                resp.setProfileId(c.getId());
                resp.setCode(c.getShortName());
            });
        } else if (user.getRole() == Role.FACULTY) {
            lecturerRepository.findByUserId(user.getId()).ifPresent((Lecturer l) -> {
                resp.setProfileId(l.getId());
                resp.setCode(l.getLecturerCode());
            });
        }
        return resp;
    }
}
