package vn.rikkeijb.renti.identity_service.flow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import vn.rikkeijb.renti.identity_service.IntegrationTest;
import vn.rikkeijb.renti.identity_service.common.id.SnowflakeIdGenerator;
import vn.rikkeijb.renti.identity_service.common.security.SecureTokens;

/**
 * Kiểm thử trọn luồng tài khoản trên PostgreSQL thật (Testcontainers, migration V1–V4).
 * Token xác thực và token đặt lại mật khẩu được tạo thẳng trong DB đúng như backend lưu (SHA-256),
 * nên test không phụ thuộc RabbitMQ hay notification-service.
 */
@IntegrationTest
class AccountFlowIntegrationTest {

    private static final String PASSWORD = "matkhau123";
    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime());

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void fullAccountLifecycle() throws Exception {
        String email = uniqueEmail();
        register(email, "TENANT").andExpect(status().isCreated());

        // Chưa xác thực email thì chưa đăng nhập được
        login(email, PASSWORD)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("EMAIL_NOT_VERIFIED"));

        String verificationToken = insertVerificationToken(email, Instant.now().plus(Duration.ofHours(1)));
        postJson("/api/v1/auth/verify-email", "{\"token\":\"%s\"}".formatted(verificationToken))
                .andExpect(status().is2xxSuccessful());

        String loginBody = login(email, PASSWORD).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String userId = JsonPath.read(loginBody, "$.data.user.id");
        String refreshToken = JsonPath.read(loginBody, "$.data.refreshToken");
        assertThat(userId).as("id là Snowflake dạng chuỗi").matches("\\d{15,19}");

        // Refresh cấp access token mới, giữ nguyên refresh token (không xoay vòng)
        postJson("/api/v1/auth/refresh", "{\"refreshToken\":\"%s\"}".formatted(refreshToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").value(refreshToken));

        mockMvc.perform(get("/api/v1/me/profile").header("X-User-Id", userId).header("X-User-Role", "TENANT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value(email))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        updateProfile(userId, "VN_CITIZEN_ID", "001 234 567 890".replace("001", randomDigits(3)), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.idDocumentType").value("VN_CITIZEN_ID"))
                .andExpect(jsonPath("$.data.idDocumentCountry").value("VN"));

        // Đăng xuất thu hồi refresh token
        postJson("/api/v1/auth/logout", "{\"refreshToken\":\"%s\"}".formatted(refreshToken))
                .andExpect(status().is2xxSuccessful());
        postJson("/api/v1/auth/refresh", "{\"refreshToken\":\"%s\"}".formatted(refreshToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
    }

    @Test
    void expiredVerificationTokenIsRejected() throws Exception {
        String email = uniqueEmail();
        register(email, "LANDLORD").andExpect(status().isCreated());
        String token = insertVerificationToken(email, Instant.now().minus(Duration.ofMinutes(1)));

        postJson("/api/v1/auth/verify-email", "{\"token\":\"%s\"}".formatted(token))
                .andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.code").value("VERIFICATION_TOKEN_EXPIRED"));
    }

    @Test
    void passwordResetChangesPasswordAndRevokesAllSessions() throws Exception {
        String email = uniqueEmail();
        registerActive(email);
        String oldRefreshToken = JsonPath.read(
                login(email, PASSWORD).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(),
                "$.data.refreshToken");

        postJson("/api/v1/auth/forgot-password", "{\"email\":\"%s\"}".formatted(email))
                .andExpect(status().isAccepted());
        assertThat(countResetTokens(email)).as("forgot-password tạo đúng một token").isEqualTo(1);

        String resetToken = insertResetToken(email, Instant.now().plus(Duration.ofMinutes(30)));
        postJson("/api/v1/auth/reset-password", "{\"token\":\"%s\",\"newPassword\":\"matkhaumoi456\"}".formatted(resetToken))
                .andExpect(status().isOk());

        login(email, PASSWORD).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("WRONG_PASSWORD"));
        login(email, "matkhaumoi456").andExpect(status().isOk());
        postJson("/api/v1/auth/refresh", "{\"refreshToken\":\"%s\"}".formatted(oldRefreshToken))
                .andExpect(status().isUnauthorized());

        // Token chỉ dùng được một lần
        postJson("/api/v1/auth/reset-password", "{\"token\":\"%s\",\"newPassword\":\"matkhaukhac789\"}".formatted(resetToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_RESET_TOKEN"));
    }

    @Test
    void idDocumentBelongsToOnlyOneAccount() throws Exception {
        String userA = registerActive(uniqueEmail());
        String userB = registerActive(uniqueEmail());
        String number = randomDigits(12);

        updateProfile(userA, "VN_CITIZEN_ID", number, null).andExpect(status().isOk());

        // Cùng số (có khoảng trắng) ở tài khoản khác: bị chặn
        String spaced = number.substring(0, 4) + " " + number.substring(4);
        updateProfile(userB, "VN_CITIZEN_ID", spaced, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ID_DOCUMENT_ALREADY_USED"));

        // Lưu lại chính giấy tờ của mình: vẫn được
        updateProfile(userA, "VN_CITIZEN_ID", number, null).andExpect(status().isOk());

        // Ràng buộc trong DB (V4): khai loại giấy tờ mà thiếu số thì DB từ chối
        assertThatThrownBy(() -> jdbc.update(
                "update users set id_document_type = 'VN_PASSPORT', id_document_number = null, id_document_country = 'VN' where id = ?",
                Long.parseLong(userB)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void emailIsCaseInsensitive() throws Exception {
        long n = SEQ.incrementAndGet();
        register("Mixed.Case." + n + "@Test.VN", "TENANT").andExpect(status().isCreated());

        register("mixed.case." + n + "@test.vn", "TENANT")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_EXISTS"));

        jdbc.update("update users set status = 'ACTIVE' where email = ?", "mixed.case." + n + "@test.vn");
        login("MIXED.case." + n + "@test.VN", PASSWORD).andExpect(status().isOk());
    }

    @Test
    void cannotRegisterAsAdmin() throws Exception {
        register(uniqueEmail(), "ADMIN")
                .andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.code").value("ROLE_NOT_ALLOWED"));
    }

    // ---- Tiện ích ----

    private ResultActions register(String email, String role) throws Exception {
        return postJson("/api/v1/auth/register", """
                {"email":"%s","password":"%s","fullName":"Người Kiểm Thử","phone":"0912345678","role":"%s"}
                """.formatted(email, PASSWORD, role));
    }

    /** Đăng ký rồi kích hoạt thẳng trong DB, trả về id người dùng */
    private String registerActive(String email) throws Exception {
        register(email, "TENANT").andExpect(status().isCreated());
        jdbc.update("update users set status = 'ACTIVE' where email = ?", email);
        return String.valueOf(jdbc.queryForObject("select id from users where email = ?", Long.class, email));
    }

    private ResultActions login(String email, String password) throws Exception {
        return postJson("/api/v1/auth/login", "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password));
    }

    private ResultActions updateProfile(String userId, String docType, String docNumber, String docCountry) throws Exception {
        String country = docCountry == null ? "null" : "\"" + docCountry + "\"";
        return mockMvc.perform(put("/api/v1/me/profile")
                .header("X-User-Id", userId).header("X-User-Role", "TENANT")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"fullName":"Người Kiểm Thử","phone":null,"avatarUrl":null,
                         "idDocumentType":"%s","idDocumentNumber":"%s","idDocumentCountry":%s}
                        """.formatted(docType, docNumber, country)));
    }

    private ResultActions postJson(String path, String json) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String insertVerificationToken(String email, Instant expiresAt) {
        return insertToken("email_verification_tokens", email, expiresAt);
    }

    private String insertResetToken(String email, Instant expiresAt) {
        return insertToken("password_reset_tokens", email, expiresAt);
    }

    /** Ghi token vào DB giống backend: chỉ lưu SHA-256, trả về token gốc để gửi lên API */
    private String insertToken(String table, String email, Instant expiresAt) {
        String raw = SecureTokens.newToken();
        jdbc.update("insert into " + table + " (id, user_id, token_hash, expires_at, created_at) "
                        + "values (?, (select id from users where email = ?), ?, ?, ?)",
                SnowflakeIdGenerator.nextId(), email, SecureTokens.sha256Hex(raw),
                Timestamp.from(expiresAt), Timestamp.from(Instant.now()));
        return raw;
    }

    private int countResetTokens(String email) {
        Integer count = jdbc.queryForObject(
                "select count(*) from password_reset_tokens t join users u on u.id = t.user_id where u.email = ?",
                Integer.class, email);
        return count == null ? 0 : count;
    }

    private static String uniqueEmail() {
        return "flow-" + SEQ.incrementAndGet() + "@test.vn";
    }

    /** Số ngẫu nhiên đủ dài để mỗi lần chạy không đụng giấy tờ của test khác */
    private static String randomDigits(int length) {
        StringBuilder sb = new StringBuilder();
        while (sb.length() < length) {
            sb.append(Long.toString(Math.abs(SEQ.incrementAndGet() * 7919L)));
        }
        return sb.substring(sb.length() - length);
    }
}