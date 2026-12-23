package vn.rikkeijb.renti.identity_service.service;

import java.time.Clock;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkeijb.renti.identity_service.common.exception.BusinessException;
import vn.rikkeijb.renti.identity_service.common.security.SecureTokens;
import vn.rikkeijb.renti.identity_service.dto.auth.LoginRequest;
import vn.rikkeijb.renti.identity_service.dto.auth.LoginResponse;
import vn.rikkeijb.renti.identity_service.dto.auth.TokenResponse;
import vn.rikkeijb.renti.identity_service.dto.auth.UserSummary;
import vn.rikkeijb.renti.identity_service.entity.RefreshToken;
import vn.rikkeijb.renti.identity_service.entity.User;
import vn.rikkeijb.renti.identity_service.entity.UserStatus;
import vn.rikkeijb.renti.identity_service.repository.RefreshTokenRepository;
import vn.rikkeijb.renti.identity_service.repository.UserRepository;

/** FC-02: đăng nhập, cấp lại access token, đăng xuất */
@Service
public class SessionService {

    private static final String TOKEN_TYPE = "Bearer";

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final Clock clock;
    private final Duration refreshTokenTtl;

    public SessionService(UserRepository users,
                          RefreshTokenRepository refreshTokens,
                          PasswordEncoder passwordEncoder,
                          JwtTokenService jwtTokenService,
                          Clock clock,
                          @Value("${app.jwt.refresh-token-ttl}") Duration refreshTokenTtl) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.clock = clock;
        this.refreshTokenTtl = refreshTokenTtl;
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        User user = users.findByEmailNormalized(request.email())
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "ACCOUNT_NOT_FOUND", "Tài khoản không tồn tại"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "WRONG_PASSWORD", "Mật khẩu không đúng");
        }
        // Chỉ báo trạng thái tài khoản khi mật khẩu đã đúng
        if (user.isLocked()) {
            throw accountLocked();
        }
        if (user.getStatus() == UserStatus.UNVERIFIED) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED",
                    "Tài khoản chưa xác thực email. Vui lòng kiểm tra hộp thư hoặc yêu cầu gửi lại email xác thực.");
        }

        AccessToken accessToken = jwtTokenService.issueAccessToken(user);
        String refreshToken = SecureTokens.newToken();
        refreshTokens.save(new RefreshToken(user, SecureTokens.sha256Hex(refreshToken), clock.instant().plus(refreshTokenTtl)));

        return new LoginResponse(accessToken.value(), refreshToken, TOKEN_TYPE, accessToken.expiresInSeconds(),
                UserSummary.from(user));
    }

    /** Chỉ cấp access token mới; refresh token giữ nguyên tới khi hết hạn hoặc bị thu hồi */
    @Transactional(readOnly = true)
    public TokenResponse refresh(String rawRefreshToken) {
        RefreshToken refreshToken = refreshTokens.findByTokenHash(SecureTokens.sha256Hex(rawRefreshToken))
                .filter(token -> token.isUsable(clock.instant()))
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN",
                        "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại"));

        User user = refreshToken.getUser();
        if (user.isLocked()) {
            throw accountLocked();
        }

        AccessToken accessToken = jwtTokenService.issueAccessToken(user);
        return new TokenResponse(accessToken.value(), rawRefreshToken, TOKEN_TYPE, accessToken.expiresInSeconds());
    }

    /** Thu hồi phiên. Token không tồn tại hoặc đã thu hồi thì bỏ qua, để đăng xuất lần hai vẫn thành công. */
    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokens.findByTokenHash(SecureTokens.sha256Hex(rawRefreshToken)).ifPresent(RefreshToken::revoke);
    }

    private static BusinessException accountLocked() {
        return new BusinessException(HttpStatus.FORBIDDEN, "ACCOUNT_LOCKED", "Tài khoản đã bị khóa");
    }
}