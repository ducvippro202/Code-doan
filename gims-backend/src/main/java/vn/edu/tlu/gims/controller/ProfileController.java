package vn.edu.tlu.gims.controller;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.edu.tlu.gims.dto.common.ApiResponse;
import vn.edu.tlu.gims.dto.profile.ProfileDto;
import vn.edu.tlu.gims.dto.profile.UpdateProfileRequest;
import vn.edu.tlu.gims.security.GimsUserDetails;
import vn.edu.tlu.gims.service.ProfileService;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping("/me")
    public ApiResponse<ProfileDto> getMyProfile(@AuthenticationPrincipal GimsUserDetails principal) {
        return ApiResponse.ok(profileService.getMyProfile(principal.getId()));
    }

    @PutMapping("/me")
    public ApiResponse<ProfileDto> updateMyProfile(
            @AuthenticationPrincipal GimsUserDetails principal,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return ApiResponse.ok("Đã cập nhật hồ sơ thành công",
                profileService.updateMyProfile(principal.getId(), request));
    }
}
