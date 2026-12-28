package vn.rikkeijb.renti.identity_service.controller;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.rikkeijb.renti.identity_service.common.api.ApiResponse;
//import vn.rikkeijb.renti.identity_service.common.security.CurrentUser; - class này bị xóa và được thay thế bằng thư viện mới
import vn.rikkeijb.renti.common.security.CurrentUser;
import vn.rikkeijb.renti.identity_service.dto.profile.ProfileResponse;
import vn.rikkeijb.renti.identity_service.dto.profile.UpdateProfileRequest;
import vn.rikkeijb.renti.identity_service.service.ProfileService;

@RestController
@RequestMapping("/api/v1/me/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public ApiResponse<ProfileResponse> getProfile(@AuthenticationPrincipal CurrentUser user) {
        return new ApiResponse<>(true, profileService.getProfile(user.id()), null, null, null);
    }

    @PutMapping
    public ApiResponse<ProfileResponse> updateProfile(@AuthenticationPrincipal CurrentUser user,
                                                      @Valid @RequestBody UpdateProfileRequest request) {
        return new ApiResponse<>(true, profileService.updateProfile(user.id(), request),
                "Cập nhật hồ sơ thành công", null, null);
    }
}