package vn.edu.tlu.gims.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.edu.tlu.gims.dto.auth.ChangePasswordRequest;
import vn.edu.tlu.gims.dto.auth.LoginRequest;
import vn.edu.tlu.gims.dto.auth.LoginResponse;
import vn.edu.tlu.gims.dto.auth.RegisterLecturerRequest;
import vn.edu.tlu.gims.dto.common.ApiResponse;
import vn.edu.tlu.gims.exception.BusinessException;
import vn.edu.tlu.gims.security.GimsUserDetails;
import vn.edu.tlu.gims.security.LoginRateLimitService;
import vn.edu.tlu.gims.security.TokenRevocationService;
import vn.edu.tlu.gims.service.AuthService;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService authService;
    private final LoginRateLimitService loginRateLimitService;
    private final TokenRevocationService tokenRevocationService;

    public AuthController(
            AuthService authService,
            LoginRateLimitService loginRateLimitService,
            TokenRevocationService tokenRevocationService
    ) {
        this.authService = authService;
        this.loginRateLimitService = loginRateLimitService;
        this.tokenRevocationService = tokenRevocationService;
    }

    @GetMapping("/health")
    public ApiResponse<Map<String, String>> health() {
        return ApiResponse.ok(Map.of("status", "UP", "service", "GIMS Backend"));
    }

    @PostMapping("/auth/login")
    public ApiResponse<LoginResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest
    ) {
        String clientIp = httpRequest.getRemoteAddr();
        loginRateLimitService.checkAllowed(clientIp, request.getUsername());
        try {
            LoginResponse response = authService.login(request);
            loginRateLimitService.recordSuccess(clientIp, request.getUsername());
            return ApiResponse.ok("Đăng nhập thành công", response);
        } catch (BadCredentialsException | DisabledException | LockedException | BusinessException ex) {
            loginRateLimitService.recordFailure(clientIp, request.getUsername());
            throw ex;
        }
    }

    @PostMapping("/auth/register-lecturer")
    public ApiResponse<Map<String, String>> registerLecturer(
            @Valid @RequestBody RegisterLecturerRequest request,
            HttpServletRequest httpRequest
    ) {
        String clientIp = httpRequest.getRemoteAddr();
        loginRateLimitService.checkRegisterAllowed(clientIp);
        loginRateLimitService.recordRegisterAttempt(clientIp);
        Map<String, String> result = authService.registerLecturer(request);
        return ApiResponse.ok(
                "Đã gửi yêu cầu đăng ký tài khoản Giảng viên. Vui lòng chờ Khoa phê duyệt trước khi đăng nhập.",
                result
        );
    }

    @PostMapping("/auth/logout")
    public ApiResponse<Void> logout(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        tokenRevocationService.revokeToken(authHeader);
        return ApiResponse.ok("Đăng xuất thành công, phiên JWT đã được thu hồi", null);
    }

    @GetMapping("/auth/me")
    public ApiResponse<LoginResponse> me(@AuthenticationPrincipal GimsUserDetails principal) {
        return ApiResponse.ok(authService.getCurrentProfile(principal.getId()));
    }

    @PostMapping("/auth/change-password")
    public ApiResponse<Void> changePassword(
            @AuthenticationPrincipal GimsUserDetails principal,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        authService.changePassword(principal.getId(), request);
        return ApiResponse.ok("Đổi mật khẩu thành công", null);
    }
}
