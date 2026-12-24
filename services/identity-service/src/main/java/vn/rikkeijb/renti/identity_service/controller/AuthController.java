package vn.rikkeijb.renti.identity_service.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.rikkeijb.renti.identity_service.common.api.ApiResponse;
import vn.rikkeijb.renti.identity_service.dto.auth.ForgotPasswordRequest;
import vn.rikkeijb.renti.identity_service.dto.auth.LoginRequest;
import vn.rikkeijb.renti.identity_service.dto.auth.LoginResponse;
import vn.rikkeijb.renti.identity_service.dto.auth.RefreshTokenRequest;
import vn.rikkeijb.renti.identity_service.dto.auth.RegisterRequest;
import vn.rikkeijb.renti.identity_service.dto.auth.RegisterResponse;
import vn.rikkeijb.renti.identity_service.dto.auth.ResendVerificationRequest;
import vn.rikkeijb.renti.identity_service.dto.auth.ResetPasswordRequest;
import vn.rikkeijb.renti.identity_service.dto.auth.TokenResponse;
import vn.rikkeijb.renti.identity_service.dto.auth.VerifyEmailRequest;
import vn.rikkeijb.renti.identity_service.service.AuthService;
import vn.rikkeijb.renti.identity_service.service.SessionService;
import vn.rikkeijb.renti.identity_service.service.PasswordResetService;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final SessionService sessionService;
    private final PasswordResetService passwordResetService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok(authService.register(request),
                "Đăng ký thành công. Vui lòng kiểm tra email để xác thực tài khoản.");
    }

    @PostMapping("/verify-email")
    public ApiResponse<Void> verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        authService.verifyEmail(request.token());
        return ApiResponse.ok(null, "Xác thực email thành công. Bạn có thể đăng nhập.");
    }

    @PostMapping("/resend-verification")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ApiResponse<Void> resendVerification(@Valid @RequestBody ResendVerificationRequest request) {
        authService.resendVerification(request.email());
        return ApiResponse.ok(null, "Nếu email đã đăng ký và chưa xác thực, đường dẫn xác thực mới đã được gửi.");
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(sessionService.login(request));
    }

    @PostMapping("/refresh")
    public ApiResponse<TokenResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ApiResponse.ok(sessionService.refresh(request.refreshToken()));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@Valid @RequestBody RefreshTokenRequest request) {
        sessionService.logout(request.refreshToken());
        return ApiResponse.ok(null, "Đã đăng xuất");
    }
        @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ApiResponse<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        passwordResetService.requestReset(request);
        return new ApiResponse<>(true, null,
                "Nếu email đã được đăng ký, bạn sẽ nhận được liên kết đặt lại mật khẩu", null, null);
    }

    @PostMapping("/reset-password")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.resetPassword(request);
        return new ApiResponse<>(true, null,
                "Đặt lại mật khẩu thành công, vui lòng đăng nhập lại", null, null);
    }
}