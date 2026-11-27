package vn.edu.tlu.gims.controller;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.edu.tlu.gims.dto.auth.ChangePasswordRequest;
import vn.edu.tlu.gims.dto.auth.LoginRequest;
import vn.edu.tlu.gims.dto.auth.LoginResponse;
import vn.edu.tlu.gims.dto.common.ApiResponse;
import vn.edu.tlu.gims.security.GimsUserDetails;
import vn.edu.tlu.gims.service.AuthService;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/health")
    public ApiResponse<Map<String, String>> health() {
        return ApiResponse.ok(Map.of("status", "UP", "service", "GIMS Backend"));
    }

    @PostMapping("/auth/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok("Đăng nhập thành công", authService.login(request));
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
